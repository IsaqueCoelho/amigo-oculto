# TASK-007 (T20, MASVS-CODE-3): varredura local da cadeia de suprimentos e dos segredos.
#
# Uso (PowerShell, na raiz do repositorio):  .\scripts\seguranca.ps1
#
# Imprime UMA linha por ferramenta: OK, ACHADOS, ERRO ou "NOT RUN (ausente)". Ferramenta ausente
# nunca conta como verde. O JSON bruto vai para uma pasta temporaria apagada ao final: nada disso
# entra no repositorio. Codigo de saida: 0 so quando nenhuma linha for ACHADOS/ERRO e nada ficar
# sem rodar; 1 com achados ou erro; 2 quando algo nao rodou (ausente) e o resto esta limpo.
#
# Ferramentas: gitleaks (historico inteiro), osv-scanner (sobre os lockfiles), semgrep --config
# p/default (precisa de rede para baixar as regras), e a conferencia do gradle-wrapper.jar.

$ErrorActionPreference = 'Continue'
$raiz = Split-Path -Parent $PSScriptRoot
Set-Location $raiz
$tmp = Join-Path ([IO.Path]::GetTempPath()) ("amigo-seguranca-" + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path $tmp | Out-Null

$linhas = New-Object System.Collections.Generic.List[string]
$achados = 0
$ausentes = 0

function Registrar([string]$estado, [string]$ferramenta, [string]$detalhe) {
    $linhas.Add(("{0,-14} {1,-22} {2}" -f $ferramenta, $estado, $detalhe))
    if ($estado -like 'ACHADOS*' -or $estado -like 'ERRO*') { $script:achados++ }
    if ($estado -like 'NOT RUN*') { $script:ausentes++ }
}

# Resolve para o executavel real (.exe/.cmd/.bat): no PATH pode haver um atalho sem extensao que o
# PowerShell nao executa.
function Resolver([string]$nome) {
    $c = Get-Command $nome -CommandType Application -All -ErrorAction SilentlyContinue |
        Where-Object { $_.Source -match '\.(exe|cmd|bat)$' } | Select-Object -First 1
    if ($c) { return $c.Source }
    return $null
}

try {
    # 1. gitleaks: historico inteiro, valores redigidos.
    $bin_gitleaks = Resolver 'gitleaks'
    if (-not $bin_gitleaks) {
        Registrar 'NOT RUN (ausente)' 'gitleaks' 'binario nao encontrado no PATH'
    } else {
        $rel = Join-Path $tmp 'gitleaks.json'
        & $bin_gitleaks detect --source . --no-banner --redact --report-format json --report-path $rel --exit-code 1 *> $null
        $codigo = $LASTEXITCODE
        if ($codigo -eq 0) {
            Registrar 'OK' 'gitleaks' 'historico inteiro, 0 segredos'
        } elseif ($codigo -eq 1) {
            $n = if (Test-Path $rel) { @(Get-Content $rel -Raw | ConvertFrom-Json).Count } else { '?' }
            Registrar 'ACHADOS' 'gitleaks' "$n segredo(s) no historico (valores redigidos; rode gitleaks detect --redact para ver)"
        } else {
            Registrar "ERRO (codigo $codigo)" 'gitleaks' 'a ferramenta falhou, nao ha resultado'
        }
    }

    # 2. osv-scanner sobre os lockfiles do Gradle; so conta alto/critico (CVSS >= 7.0).
    $bin_osv_scanner = (Resolver 'osv-scanner'), (Resolver 'osv-scanner-bin') | Where-Object { $_ } | Select-Object -First 1
    if (-not $bin_osv_scanner) {
        Registrar 'NOT RUN (ausente)' 'osv-scanner' 'binario nao encontrado no PATH'
    } else {
        $locks = @(Get-ChildItem -Path $raiz -Recurse -Filter 'gradle.lockfile' -File |
            Where-Object { $_.FullName.Substring($raiz.Length) -notmatch '[\\/](build|\.gradle|\.worktrees)[\\/]' })
        if ($locks.Count -eq 0) {
            Registrar 'ERRO (sem lockfile)' 'osv-scanner' 'nenhum gradle.lockfile encontrado'
        } else {
            $rel = Join-Path $tmp 'osv.json'
            $argsOsv = @('scan', 'source', '--format', 'json', '--output-file', $rel)
            foreach ($l in $locks) { $argsOsv += @('-L', $l.FullName) }
            & $bin_osv_scanner @argsOsv *> $null
            $codigo = $LASTEXITCODE
            if (($codigo -ne 0 -and $codigo -ne 1) -or -not (Test-Path $rel)) {
                Registrar "ERRO (codigo $codigo)" 'osv-scanner' 'a ferramenta falhou, nao ha resultado'
            } else {
                $json = Get-Content $rel -Raw | ConvertFrom-Json
                $altos = New-Object System.Collections.Generic.List[string]
                $total = 0
                foreach ($r in @($json.results)) {
                    foreach ($p in @($r.packages)) {
                        foreach ($g in @($p.groups)) {
                            $total++
                            $sev = 0.0
                            [void][double]::TryParse([string]$g.max_severity, [Globalization.NumberStyles]::Float, [Globalization.CultureInfo]::InvariantCulture, [ref]$sev)
                            if ($sev -ge 7.0) { $altos.Add("$($p.package.name)@$($p.package.version) [$($g.ids -join ',')] CVSS $sev") }
                        }
                    }
                }
                if ($altos.Count -eq 0) {
                    Registrar 'OK' 'osv-scanner' "$($locks.Count) lockfile(s), 0 alto/critico ($total avisos menores)"
                } else {
                    Registrar 'ACHADOS' 'osv-scanner' "$($altos.Count) alto/critico: $($altos -join '; ')"
                }
            }
        }
    }

    # 3. semgrep com o conjunto padrao.
    $bin_semgrep = Resolver 'semgrep'
    if (-not $bin_semgrep) {
        Registrar 'NOT RUN (ausente)' 'semgrep' 'binario nao encontrado no PATH'
    } else {
        $rel = Join-Path $tmp 'semgrep.json'
        $env:PYTHONUTF8 = '1'
        & $bin_semgrep --config p/default --metrics off --quiet --json --output $rel --exclude .worktrees --exclude build --exclude .gradle --exclude docs/design . *> $null
        $codigo = $LASTEXITCODE
        if ($codigo -ne 0 -or -not (Test-Path $rel)) {
            Registrar "ERRO (codigo $codigo)" 'semgrep' 'a ferramenta falhou, nao ha resultado (precisa de rede para as regras)'
        } else {
            $json = Get-Content $rel -Raw | ConvertFrom-Json
            # Unica aceitacao (TASK-007): a MainActivity e a launcher e precisa ser exportada; o
            # ManifestoMescladoTest garante que e a unica. Qualquer outro achado reprova.
            $todos = @($json.results)
            $aceitos = @($todos | Where-Object { $_.path.Replace('\', '/') -eq 'app/src/main/AndroidManifest.xml' -and $_.check_id -like '*exported_activity' })
            $n = $todos.Count - $aceitos.Count
            if ($n -eq 0) { Registrar 'OK' 'semgrep' "p/default, 0 achados ($($aceitos.Count) aceito: launcher exportada)" }
            else { Registrar 'ACHADOS' 'semgrep' "$n achado(s) em p/default: $((@($todos | ForEach-Object { "$($_.path):$($_.start.line)" })) -join '; ')" }
        }
    }

    # 4. gradle-wrapper.jar contra o hash registrado no repositorio.
    $registro = Join-Path $raiz 'gradle/wrapper/gradle-wrapper.jar.sha256'
    $jar = Join-Path $raiz 'gradle/wrapper/gradle-wrapper.jar'
    if (-not (Test-Path $registro)) {
        Registrar 'ERRO (sem registro)' 'wrapper-jar' 'gradle/wrapper/gradle-wrapper.jar.sha256 nao existe'
    } else {
        $esperado = ((Get-Content $registro -Raw).Trim() -split '\s+')[0].ToLowerInvariant()
        $real = (Get-FileHash -Algorithm SHA256 $jar).Hash.ToLowerInvariant()
        if ($esperado -eq $real) { Registrar 'OK' 'wrapper-jar' "sha256 $real" }
        else { Registrar 'ACHADOS' 'wrapper-jar' "sha256 $real difere do registrado $esperado" }
    }
} finally {
    Remove-Item -Recurse -Force $tmp -ErrorAction SilentlyContinue
}

$linhas | ForEach-Object { Write-Output $_ }
if ($achados -gt 0) { exit 1 }
if ($ausentes -gt 0) { exit 2 }
exit 0
