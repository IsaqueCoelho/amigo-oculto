package com.cdi.amigooculto.feature.revelacao.domain

import com.cdi.amigooculto.feature.grupo.domain.ErroGrupo
import com.cdi.amigooculto.feature.grupo.domain.GeradorDeSeedFixo
import com.cdi.amigooculto.feature.grupo.domain.Grupo
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepositoryFalso
import com.cdi.amigooculto.feature.grupo.domain.RefazerSorteio
import com.cdi.amigooculto.feature.grupo.domain.RelogioFalso
import com.cdi.amigooculto.feature.grupo.domain.Situacao
import com.cdi.amigooculto.feature.grupo.domain.SorteadorFalso
import com.cdi.amigooculto.feature.grupo.domain.SortearGrupo
import com.cdi.amigooculto.feature.grupo.domain.VezEmAndamento
import com.cdi.amigooculto.feature.grupo.domain.erro
import com.cdi.amigooculto.feature.grupo.domain.grupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.participantes
import com.cdi.amigooculto.feature.grupo.domain.sorteioDeTeste
import com.cdi.amigooculto.feature.grupo.domain.valor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun grupoDe(vararg nomes: String, revelados: Set<String> = emptySet(), vez: VezEmAndamento? = null): Grupo {
    val gente = participantes(*nomes)
    val sorteio = sorteioDeTeste(gente, revelados = revelados).copy(vezEmAndamento = vez)
    return grupoCompleto(participantes = gente, sorteio = sorteio).paraLeitura()
}

private fun grupoComPin(vararg comPin: String, revelados: Set<String>, vez: VezEmAndamento? = null): Grupo {
    val gente = participantes("Ana", "Beto", "Carla Souza")
    val sorteio = sorteioDeTeste(gente, revelados = revelados).copy(
        vezEmAndamento = vez,
        credenciais = comPin.associateWith { HasherDePinFalso().credencialDe(PIN_SENTINELA) },
    )
    return grupoCompleto(participantes = gente, sorteio = sorteio).paraLeitura()
}

private fun ObterPassagem.emCurso(grupo: Grupo): Passagem = (this(grupo) as EtapaDaPassagem.EmCurso).passagem

/** Tela 7: pendentes A→Z, "Já revelaram" A→Z, N de M, "primeira vez" e o aviso da tela 13; nunca um par. */
class ObterPassagemTest {
    private val obterPassagem = ObterPassagem()

    @Test
    fun lista_os_pendentes_de_A_a_Z_e_depois_os_que_ja_revelaram_de_A_a_Z() {
        val passagem = obterPassagem.emCurso(
            grupoDe("Zeca", "ana", "Carla Souza", "Beto", "Davi", revelados = setOf("p1", "p3")),
        )

        assertEquals(listOf("ana", "Beto", "Davi"), passagem.pendentes.map { it.nome })
        assertEquals(listOf("Carla Souza", "Zeca"), passagem.reveladas.map { it.nome })
        assertEquals("Família 2026", passagem.nomeDoGrupo)
        assertEquals("g1", passagem.grupoId)
    }

    @Test
    fun a_ordem_ignora_a_caixa_e_desempata_pelo_id() {
        val passagem = obterPassagem.emCurso(grupoDe("beto", "Beto", "ANA", "carla"))

        assertEquals(listOf("p3", "p1", "p2", "p4"), passagem.pendentes.map { it.id })
    }

    @Test
    fun conta_N_de_M_e_primeira_vez_so_enquanto_ninguem_revelou() {
        val primeira = obterPassagem.emCurso(grupoDe("Ana", "Beto", "Carla"))
        assertEquals(0, primeira.revelaram)
        assertEquals(3, primeira.total)
        assertTrue(primeira.primeiraVez)

        val andamento = obterPassagem.emCurso(grupoDe("Ana", "Beto", "Carla", revelados = setOf("p2")))
        assertEquals(1, andamento.revelaram)
        assertEquals(3, andamento.total)
        assertEquals(false, andamento.primeiraVez)
    }

    @Test
    fun com_N_igual_a_M_o_destino_e_o_fim() {
        val concluido = grupoDe("Ana", "Beto", "Carla", revelados = setOf("p1", "p2", "p3"))

        assertEquals(EtapaDaPassagem.Concluida("Família 2026", 3), obterPassagem(concluido))
    }

    @Test
    fun sem_grupo_ou_sem_sorteio_nao_ha_passagem() {
        val montando = grupoCompleto(sorteio = null).paraLeitura()

        assertEquals(EtapaDaPassagem.Indisponivel, obterPassagem(null))
        assertEquals(EtapaDaPassagem.Indisponivel, obterPassagem(montando))
    }

    @Test
    fun um_grupo_refeito_nao_tem_mais_passagem_nem_fim_e_depois_de_sortear_de_novo_volta_a_0_de_n() = runTest {
        val gente = participantes("Ana", "Beto", "Carla")
        val repositorio = GrupoRepositoryFalso(
            listOf(
                grupoCompleto(
                    participantes = gente,
                    sorteio = sorteioDeTeste(gente, revelados = setOf("p1", "p2", "p3"))
                        .copy(vezEmAndamento = VezEmAndamento("p3", jaTocou = true)),
                ),
            ),
        )
        assertEquals(EtapaDaPassagem.Concluida("Família 2026", 3), obterPassagem(repositorio.observar("g1").first()))

        RefazerSorteio(repositorio, RelogioFalso())("g1").valor()
        assertEquals(EtapaDaPassagem.Indisponivel, obterPassagem(repositorio.observar("g1").first()))

        SortearGrupo(repositorio, SorteadorFalso(), GeradorDeSeedFixo(seed = 7L), RelogioFalso())("g1").valor()
        val passagem = obterPassagem.emCurso(repositorio.observar("g1").first()!!)
        assertEquals(0, passagem.revelaram)
        assertEquals(3, passagem.total)
        assertNull(passagem.interrupcao)
    }

    @Test
    fun o_aviso_de_interrupcao_antes_do_toque_nomeia_so_quem_estava_na_vez() {
        val grupo = grupoDe("Ana", "Beto", "Carla Souza", vez = VezEmAndamento("p3", jaTocou = false))

        assertEquals(AvisoDeInterrupcao("Carla Souza", jaTocou = false), obterPassagem.emCurso(grupo).interrupcao)
    }

    @Test
    fun o_aviso_depois_do_toque_vale_para_quem_ja_consta_como_revelado() {
        val grupo = grupoDe(
            "Ana",
            "Beto",
            "Carla Souza",
            revelados = setOf("p3"),
            vez = VezEmAndamento("p3", jaTocou = true),
        )

        assertEquals(AvisoDeInterrupcao("Carla Souza", jaTocou = true), obterPassagem.emCurso(grupo).interrupcao)
    }

    @Test
    fun a_passagem_diz_quem_tem_pin_so_entre_quem_ja_revelou_e_nunca_o_pin() {
        val grupo = grupoComPin("p1", revelados = setOf("p1", "p2"))

        val passagem = obterPassagem.emCurso(grupo)

        assertEquals(listOf("Ana" to true, "Beto" to false), passagem.reveladas.map { it.nome to it.comPin })
        assertEquals(listOf("Carla Souza" to false), passagem.pendentes.map { it.nome to it.comPin })
    }

    @Test
    fun o_aviso_depois_do_toque_escolhe_a_variante_com_ou_sem_pin_da_pessoa_da_vez() {
        val vez = VezEmAndamento("p3", jaTocou = true)
        val com = grupoComPin("p3", revelados = setOf("p3"), vez = vez)
        val sem = grupoComPin("p1", revelados = setOf("p3"), vez = vez)

        assertEquals(
            AvisoDeInterrupcao("Carla Souza", jaTocou = true, comPin = true),
            obterPassagem.emCurso(com).interrupcao,
        )
        assertEquals(
            AvisoDeInterrupcao("Carla Souza", jaTocou = true, comPin = false),
            obterPassagem.emCurso(sem).interrupcao,
        )
    }

    @Test
    fun sinal_que_nao_bate_com_o_grupo_e_ignorado() {
        val dizTocouMasPendente = grupoDe("Ana", "Beto", "Carla", vez = VezEmAndamento("p3", jaTocou = true))
        val dizNaoTocouMasRevelou = grupoDe(
            "Ana",
            "Beto",
            "Carla",
            revelados = setOf("p3"),
            vez = VezEmAndamento("p3", jaTocou = false),
        )
        val deQuemNaoExiste = grupoDe("Ana", "Beto", "Carla", vez = VezEmAndamento("outro", jaTocou = false))

        assertNull(obterPassagem.emCurso(dizTocouMasPendente).interrupcao)
        assertNull(obterPassagem.emCurso(dizNaoTocouMasRevelou).interrupcao)
        assertNull(obterPassagem.emCurso(deQuemNaoExiste).interrupcao)
    }

    @Test
    fun a_passagem_so_tem_nome_e_id_nunca_um_par() {
        val grupo = grupoDe("Ana", "Beto", "Carla")
        val passagem = obterPassagem.emCurso(grupo)

        // Cada pessoa é só (id, nome, tem PIN): o modelo de leitura não tem pares, nem hash, nem sal, nem PIN.
        val campos = PessoaDaPassagem::class.java.declaredFields.map { it.name }.filterNot { it.startsWith("$") }
        assertEquals(setOf("id", "nome", "comPin"), campos.toSet())
        assertEquals(setOf("p1", "p2", "p3"), (passagem.pendentes + passagem.reveladas).map { it.id }.toSet())
        assertTrue(grupo.situacao is Situacao.Sorteado)
    }
}

/** O pé da vez de uma pessoa, antes de qualquer segredo: nome, se já revelou e se é a última. */
class ObterVezTest {
    private val repositorio = GrupoRepositoryFalso()
    private val obterVez = ObterVez(repositorio)

    private fun semear(vararg nomes: String, revelados: Set<String> = emptySet()) {
        val gente = participantes(*nomes)
        repositorio.substituir(
            grupoCompleto(participantes = gente, sorteio = sorteioDeTeste(gente, revelados = revelados)),
        )
    }

    @Test
    fun pessoa_pendente_esta_pronta_e_nao_e_a_ultima_se_ha_mais_gente() = runTest {
        semear("Ana", "Beto", "Carla")

        assertEquals(DadosDaVez.Pronta("Beto", ultimaPendente = false), obterVez("g1", "p2"))
    }

    @Test
    fun a_unica_pendente_e_a_ultima() = runTest {
        semear("Ana", "Beto", "Carla", revelados = setOf("p1", "p3"))

        assertEquals(DadosDaVez.Pronta("Beto", ultimaPendente = true), obterVez("g1", "p2"))
    }

    @Test
    fun quem_ja_revelou_nao_tem_mais_vez() = runTest {
        semear("Ana", "Beto", "Carla", revelados = setOf("p2"))

        assertEquals(DadosDaVez.JaRevelou("Beto"), obterVez("g1", "p2"))
    }

    @Test
    fun grupo_concluido_diz_que_ja_revelou() = runTest {
        semear("Ana", "Beto", "Carla", revelados = setOf("p1", "p2", "p3"))

        assertEquals(DadosDaVez.JaRevelou("Ana"), obterVez("g1", "p1"))
    }

    @Test
    fun a_vez_de_um_grupo_refeito_e_indisponivel_e_depois_de_sortear_de_novo_quem_revelou_antes_volta_a_ser_pendente() =
        runTest {
            semear("Ana", "Beto", "Carla", revelados = setOf("p1"))
            assertEquals(DadosDaVez.JaRevelou("Ana"), obterVez("g1", "p1"))

            RefazerSorteio(repositorio, RelogioFalso())("g1").valor()
            assertEquals(DadosDaVez.Indisponivel, obterVez("g1", "p1"))

            SortearGrupo(repositorio, SorteadorFalso(), GeradorDeSeedFixo(seed = 7L), RelogioFalso())("g1").valor()
            assertEquals(DadosDaVez.Pronta("Ana", ultimaPendente = false), obterVez("g1", "p1"))
        }

    @Test
    fun grupo_pessoa_ou_sorteio_que_nao_existem_sao_indisponiveis() = runTest {
        semear("Ana", "Beto", "Carla")
        repositorio.substituir(grupoCompleto(id = "g2", sorteio = null))

        assertEquals(DadosDaVez.Indisponivel, obterVez("g1", "ninguem"))
        assertEquals(DadosDaVez.Indisponivel, obterVez("nenhum", "p1"))
        assertEquals(DadosDaVez.Indisponivel, obterVez("g2", "p1"))
    }
}

/** O sinal persistente da tela 13: gravado ao entrar na raspadinha, apagado ao esconder ou ao dispensar o aviso. */
class SinalDaVezTest {
    private val gente = participantes("Ana", "Beto", "Carla")
    private val repositorio = GrupoRepositoryFalso(
        listOf(grupoCompleto(participantes = gente, sorteio = sorteioDeTeste(gente, revelados = setOf("p3")))),
    )
    private val iniciarVez = IniciarVez(repositorio)
    private val encerrarVez = EncerrarVez(repositorio)
    private val dispensar = DispensarAvisoDaVez(repositorio)

    private fun sinal() = repositorio.completo("g1")!!.sorteio!!.vezEmAndamento

    @Test
    fun iniciar_a_vez_grava_o_sinal_sem_toque() = runTest {
        iniciarVez("g1", "p1").valor()

        assertEquals(VezEmAndamento("p1", jaTocou = false), sinal())
    }

    @Test
    fun iniciar_a_vez_de_quem_ja_revelou_ou_de_fora_do_grupo_nao_grava_nada() = runTest {
        assertEquals(ErroGrupo.JaRevelado, iniciarVez("g1", "p3").erro())
        assertEquals(ErroGrupo.NaoEncontrado, iniciarVez("g1", "ninguem").erro())
        assertEquals(ErroGrupo.NaoEncontrado, iniciarVez("nenhum", "p1").erro())
        assertNull(sinal())
    }

    @Test
    fun a_vez_de_outra_pessoa_substitui_o_sinal_anterior() = runTest {
        iniciarVez("g1", "p1").valor()
        iniciarVez("g1", "p2").valor()

        assertEquals(VezEmAndamento("p2", jaTocou = false), sinal())
    }

    @Test
    fun encerrar_a_vez_apaga_so_o_sinal_de_quem_encerrou() = runTest {
        iniciarVez("g1", "p1").valor()

        encerrarVez("g1", "p2").valor()
        assertEquals(VezEmAndamento("p1", jaTocou = false), sinal())

        encerrarVez("g1", "p1").valor()
        assertNull(sinal())
    }

    @Test
    fun dispensar_o_aviso_apaga_o_sinal_de_quem_for() = runTest {
        iniciarVez("g1", "p2").valor()

        dispensar("g1").valor()

        assertNull(sinal())
    }

    @Test
    fun sem_sinal_encerrar_e_dispensar_nao_mudam_o_grupo() = runTest {
        val antes = repositorio.completo("g1")

        encerrarVez("g1", "p1").valor()
        dispensar("g1").valor()

        assertEquals(antes, repositorio.completo("g1"))
    }

    @Test
    fun falha_ao_gravar_o_sinal_e_so_um_erro_e_nada_muda() = runTest {
        repositorio.falharAoGravar = true

        assertEquals(ErroGrupo.FalhaAoSalvar, iniciarVez("g1", "p1").erro())
        assertNull(sinal())
    }
}

class AvisosDaPassagemTest {
    private val avisos = AvisosDaPassagem()

    @Test
    fun o_recado_vale_uma_vez_e_so_para_quem_o_mostrou() {
        assertNull(avisos.jaRevelou.value)

        avisos.avisarQueJaRevelou("p3")
        assertEquals("p3", avisos.jaRevelou.value)

        avisos.recadoMostrado("outro")
        assertEquals("p3", avisos.jaRevelou.value)

        avisos.recadoMostrado("p3")
        assertNull(avisos.jaRevelou.value)
    }
}

/** ADR-13, RN14: ter PIN, errar o PIN ou estar bloqueado não muda a Passagem nem a vez, nem vira nome ou par. */
class PassagemEVezComPinTest {
    private val gente = participantes("Ana", "Beto", "Carla")
    private val hasher = HasherDePinFalso()
    private val relogio = RelogioMonotonicoFalso()

    private fun repositorio(com: SorteioSeladoMutavel.() -> Unit = {}): GrupoRepositoryFalso {
        val selado = sorteioDeTeste(gente, revelados = setOf("p1", "p2"))
        val montado = SorteioSeladoMutavel(selado).apply(com).selado
        return GrupoRepositoryFalso(listOf(grupoCompleto(participantes = gente, sorteio = montado)))
    }

    class SorteioSeladoMutavel(var selado: com.cdi.amigooculto.feature.grupo.domain.SorteioSelado) {
        fun pin(id: String, texto: String, hasher: HasherDePinFalso) {
            selado = selado.copy(credenciais = selado.credenciais + (id to hasher.credencialDe(texto)))
        }
    }

    @Test
    fun a_passagem_tem_a_mesma_contagem_com_ou_sem_pin_e_so_diz_quem_tem_pin_nunca_o_pin() = runTest {
        val sem = repositorio()
        val com = repositorio { pin("p1", PIN_SENTINELA, hasher) }

        val passagemSem = ObterPassagem().emCurso(sem.observar("g1").first()!!)
        val passagemCom = ObterPassagem().emCurso(com.observar("g1").first()!!)

        // Mesma contagem e mesmas pessoas; só o "tem PIN" de quem criou muda (público, como o "revelou": RN14).
        assertEquals(passagemSem.pendentes, passagemCom.pendentes)
        assertEquals(passagemSem.reveladas.map { it.id to it.nome }, passagemCom.reveladas.map { it.id to it.nome })
        assertEquals(listOf("p1"), passagemCom.reveladas.filter { it.comPin }.map { it.id })
        assertEquals(emptyList<String>(), passagemSem.reveladas.filter { it.comPin }.map { it.id })
        assertEquals(
            Situacao.Sorteado(revelados = setOf("p1", "p2"), comPin = setOf("p1")),
            com.observar("g1").first()!!.situacao,
        )
    }

    @Test
    fun errar_o_pin_ou_estar_bloqueado_nao_muda_a_passagem_nem_a_vez() = runTest {
        val repositorio = repositorio { pin("p1", PIN_SENTINELA, hasher) }
        val antes = ObterPassagem().emCurso(repositorio.observar("g1").first()!!)

        repeat(3) { ReverAmigo(repositorio, hasher, relogio)("g1", "p1", pinDe("1357")) }

        assertEquals(antes, ObterPassagem().emCurso(repositorio.observar("g1").first()!!))
        assertEquals(DadosDaVez.Pronta("Carla", ultimaPendente = true), ObterVez(repositorio)("g1", "p3"))
        assertEquals(DadosDaVez.JaRevelou("Ana"), ObterVez(repositorio)("g1", "p1"))
    }
}
