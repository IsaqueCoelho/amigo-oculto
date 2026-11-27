package com.cdi.amigooculto.feature.grupo.domain

/**
 * O sorteio feito, selado dentro do [GrupoCompleto] (ADR-4, ADR-13): a [seed] (RN9), os [pares] (quem tira → quem foi
 * tirado), quem já [revelados] e, ainda vazios na W1, as [credenciais] e as [tentativas] de PIN de cada pessoa.
 * Por viverem aqui dentro, refazer o sorteio e excluir o grupo apagam tudo junto (RN10, RN11). O [toString] é
 * redigido (T6).
 */
data class SorteioSelado(
    val seed: Long,
    val pares: Map<String, String>,
    val realizadoEm: Long,
    val revelados: Set<String> = emptySet(),
    val credenciais: Map<String, CredencialPin> = emptyMap(),
    val tentativas: Map<String, TentativasPin> = emptyMap(),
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
