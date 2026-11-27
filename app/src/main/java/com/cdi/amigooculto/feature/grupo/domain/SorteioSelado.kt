package com.cdi.amigooculto.feature.grupo.domain

/**
 * O sorteio feito, selado dentro do [GrupoCompleto] (ADR-4, ADR-13): a [seed] (RN9), os [pares] (quem tira → quem foi
 * tirado), quem já [revelados] e, ainda vazios na W1, as [credenciais] e as [tentativas] de PIN de cada pessoa.
 * [vezEmAndamento] é o sinal de "revelação interrompida" (tela 13): quem estava com o celular e se já tinha tocado na
 * raspadinha. Não é segredo (só um id e um sim/não), mas mora aqui porque some junto com o sorteio ao refazer ou
 * excluir. Por viverem aqui dentro, refazer o sorteio e excluir o grupo apagam tudo junto (RN10, RN11). O [toString]
 * é redigido (T6).
 */
data class SorteioSelado(
    val seed: Long,
    val pares: Map<String, String>,
    val realizadoEm: Long,
    val revelados: Set<String> = emptySet(),
    val credenciais: Map<String, CredencialPin> = emptyMap(),
    val tentativas: Map<String, TentativasPin> = emptyMap(),
    val vezEmAndamento: VezEmAndamento? = null,
) {
    /**
     * Marca [id] como revelado e, na mesma operação, guarda a [credencial] dele (RN12: sem primeiro toque, nenhum
     * PIN; com `null`, só o "revelou"). Só se revela uma vez: a segunda chamada é [ErroGrupo.JaRevelado] e não troca
     * a credencial (T23).
     */
    fun revelar(id: String, credencial: CredencialPin? = null): ResultadoGrupo<SorteioSelado> = when {
        id !in pares -> ResultadoGrupo.Erro(ErroGrupo.NaoEncontrado)

        id in revelados -> ResultadoGrupo.Erro(ErroGrupo.JaRevelado)

        else -> ResultadoGrupo.Ok(
            copy(
                revelados = revelados + id,
                credenciais = if (credencial == null) credenciais else credenciais + (id to credencial),
            ),
        )
    }

    override fun toString(): String = "SorteioSelado(redigido)"
}

/**
 * Quem está com a vez de revelar ([participanteId]) e se já tocou na raspadinha ([jaTocou], o que faz a revelação
 * contar, RN6). Informação pública: nunca diz quem a pessoa tirou. Gravada ao entrar na raspadinha, atualizada no
 * mesmo `alterar` do primeiro toque e apagada quando a vez termina por "Esconder" ou Voltar; se o app sai da frente
 * ou morre antes disso, o sinal fica e a Passagem avisa (spec, tela 13).
 */
data class VezEmAndamento(val participanteId: String, val jaTocou: Boolean) {
    override fun toString(): String = "VezEmAndamento(redigido)"
}
