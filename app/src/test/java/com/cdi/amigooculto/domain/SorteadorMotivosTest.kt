package com.cdi.amigooculto.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Os textos exatos de `Falha.motivo` (DESIGN.md → "Falha.motivo — voz e redação" e "Formatos e plurais"). */
class SorteadorMotivosTest {
    private val sorteador: Sorteador = SorteadorPorBusca()

    private fun motivo(participantes: List<Participante>, restricoes: List<Restricao>, seed: Long = 11): String =
        motivoDe(sorteador.sortear(participantes, restricoes, seed))

    /** Cada um de [quem] não pode tirar ninguém de [alvos]. */
    private fun todosNaoPodem(quem: List<String>, alvos: List<String>): List<Restricao> =
        quem.flatMap { naoPodeTirar(it, *alvos.toTypedArray()) }

    // ---- os cinco casos da tabela ----

    @Test
    fun alguem_sem_opcao() {
        val grupo = pessoas("Ana", "Beto", "Carla")
        val restricoes = naoPodeTirar("Ana", "Beto", "Carla")

        assertEquals(
            "Com essas restrições, Ana não tem ninguém para tirar. Desmarque uma dupla de Ana ou chame mais gente.",
            motivo(grupo, restricoes),
        )
    }

    @Test
    fun ninguem_pode_tirar_alguem() {
        val grupo = pessoas("Ana", "Beto", "Carla")
        val restricoes = naoPodeTirar("Beto", "Ana") + naoPodeTirar("Carla", "Ana")

        assertEquals(
            "Com essas restrições, ninguém pode tirar Ana. Desmarque uma dupla de Ana ou chame mais gente.",
            motivo(grupo, restricoes),
        )
    }

    @Test
    fun grupo_travado_exemplo_da_spec() {
        val grupo = pessoas("Ana", "Beto", "Carla", "Davi")
        val restricoes = naoPodeTirar("Ana", "Beto", "Davi") + naoPodeTirar("Beto", "Ana", "Davi")

        assertEquals(
            "Ana e Beto só podem tirar Carla, e cada pessoa só pode ser tirada uma vez. " +
                "Desmarque uma dupla de um deles ou chame mais gente.",
            motivo(grupo, restricoes),
        )
    }

    @Test
    fun menos_de_duas_pessoas() {
        assertEquals("Precisa de pelo menos 2 pessoas para sortear.", motivo(emptyList(), emptyList()))
        assertEquals("Precisa de pelo menos 2 pessoas para sortear.", motivo(pessoas("Ana"), emptyList()))
    }

    @Test
    fun ids_repetidos() {
        val grupo = listOf(Participante("1", "Ana"), Participante("1", "Beto"), Participante("2", "Carla"))

        assertEquals("Tem alguém repetido na lista. Confira os nomes e tente de novo.", motivo(grupo, emptyList()))
    }

    // ---- listas de nomes em S e em N(S) ----

    @Test
    fun grupo_travado_com_tres_em_s_e_dois_em_ns() {
        val grupo = pessoas("Ana", "Beto", "Carla", "Davi", "Eva")
        val restricoes = todosNaoPodem(listOf("Ana", "Beto", "Carla"), listOf("Ana", "Beto", "Carla"))

        assertEquals(
            "Ana, Beto e Carla só podem tirar Davi ou Eva, e cada pessoa só pode ser tirada uma vez. " +
                "Desmarque uma dupla de um deles ou chame mais gente.",
            motivo(grupo, restricoes),
        )
    }

    @Test
    fun grupo_travado_com_quatro_em_s_e_tres_em_ns_conta_a_pessoa_no_singular() {
        val grupo = pessoas("Ana", "Beto", "Carla", "Davi", "Eva", "Fabio", "Gabi")
        val restricoes = todosNaoPodem(listOf("Ana", "Beto", "Carla", "Davi"), listOf("Ana", "Beto", "Carla", "Davi"))

        assertEquals(
            "Ana, Beto, Carla e mais 1 pessoa só podem tirar Eva, Fabio ou Gabi, e cada pessoa só pode ser tirada " +
                "uma vez. Desmarque uma dupla de um deles ou chame mais gente.",
            motivo(grupo, restricoes),
        )
    }

    @Test
    fun grupo_travado_com_cinco_em_s_e_dois_em_ns_usa_mais_n_pessoas() {
        val grupo = pessoas("Ana", "Beto", "Carla", "Davi", "Eva", "Fabio", "Gabi")
        val quemTrava = listOf("Ana", "Beto", "Carla", "Davi", "Eva")
        val restricoes = todosNaoPodem(quemTrava, quemTrava)

        assertEquals(
            "Ana, Beto, Carla e mais 2 pessoas só podem tirar Fabio ou Gabi, e cada pessoa só pode ser tirada " +
                "uma vez. Desmarque uma dupla de um deles ou chame mais gente.",
            motivo(grupo, restricoes),
        )
    }

    @Test
    fun grupo_travado_com_quatro_ou_mais_em_ns_usa_ou_mais() {
        val grupo = pessoas("Ana", "Beto", "Carla", "Davi", "Eva", "Fabio", "Gabi", "Helena", "Iara", "Joel")
        val quemTrava = listOf("Ana", "Beto", "Carla", "Davi", "Eva", "Fabio")
        val restricoes = todosNaoPodem(quemTrava, quemTrava)

        assertEquals(
            "Ana, Beto, Carla e mais 3 pessoas só podem tirar Gabi, Helena, Iara ou mais 1 pessoa, e cada pessoa " +
                "só pode ser tirada uma vez. Desmarque uma dupla de um deles ou chame mais gente.",
            motivo(grupo, restricoes),
        )
    }

    // ---- a componente travada mais enxuta, e não a união de tudo que trava ----

    @Test
    fun com_duas_travas_independentes_o_motivo_nomeia_so_a_menor() {
        val grupo = pessoas("Ana", "Beto", "Carla", "Davi", "Eva", "Fabio", "Gabi", "Helena", "Iara", "Joel")
        // Ana e Beto só tiram Carla; Davi, Eva e Fabio só tiram Gabi ou Helena.
        val restricoes = todosNaoPodem(
            listOf("Ana", "Beto"),
            listOf("Ana", "Beto", "Davi", "Eva", "Fabio", "Gabi", "Helena", "Iara", "Joel"),
        ) + todosNaoPodem(
            listOf("Davi", "Eva", "Fabio"),
            listOf("Ana", "Beto", "Carla", "Davi", "Eva", "Fabio", "Iara", "Joel"),
        )

        assertEquals(
            "Ana e Beto só podem tirar Carla, e cada pessoa só pode ser tirada uma vez. " +
                "Desmarque uma dupla de um deles ou chame mais gente.",
            motivo(grupo, restricoes),
        )
    }

    @Test
    fun com_duas_travas_do_mesmo_tamanho_vem_a_do_primeiro_id() {
        val grupo = pessoas("Ana", "Beto", "Carla", "Davi", "Eva", "Fabio", "Gabi", "Helena")
        // Davi e Eva só tiram Fabio; Ana e Beto só tiram Gabi.
        val restricoes = todosNaoPodem(
            listOf("Davi", "Eva"),
            listOf("Ana", "Beto", "Carla", "Davi", "Eva", "Gabi", "Helena"),
        ) + todosNaoPodem(
            listOf("Ana", "Beto"),
            listOf("Ana", "Beto", "Carla", "Davi", "Eva", "Fabio", "Helena"),
        )

        assertEquals(
            "Ana e Beto só podem tirar Gabi, e cada pessoa só pode ser tirada uma vez. " +
                "Desmarque uma dupla de um deles ou chame mais gente.",
            motivo(grupo, restricoes),
        )
    }

    // ---- ordem dos nomes ----

    @Test
    fun entre_varios_sem_opcao_vem_o_primeiro_pelo_nome_sem_diferenciar_caixa() {
        val grupo = listOf(pessoa("Carla"), pessoa("beto"), pessoa("Ana"), pessoa("Davi"))
        val restricoes = naoPodeTirar("Carla", "Ana", "beto", "Davi") + naoPodeTirar("beto", "Ana", "Carla", "Davi")

        val esperado =
            "Com essas restrições, beto não tem ninguém para tirar. Desmarque uma dupla de beto ou chame mais gente."

        assertEquals(esperado, motivo(grupo, restricoes))
        assertEquals(esperado, motivo(grupo.reversed(), restricoes.reversed()))
    }

    @Test
    fun entre_varios_que_ninguem_pode_tirar_vem_o_primeiro_pelo_nome() {
        val grupo = pessoas("Davi", "Carla", "Beto", "Ana")
        val restricoes = todosNaoPodem(listOf("Ana", "Beto", "Carla", "Davi"), listOf("Carla", "Davi"))

        // Carla e Davi são "tirados por ninguém"; cada um dos outros ainda tem opção.
        assertEquals(
            "Com essas restrições, ninguém pode tirar Carla. Desmarque uma dupla de Carla ou chame mais gente.",
            motivo(grupo, restricoes),
        )
    }

    @Test
    fun a_ordem_alfabetica_ignora_acento_e_o_nome_vem_como_digitado() {
        val grupo = listOf(pessoa("Zé"), pessoa("Álvaro"), pessoa("Beto"), pessoa("Carla"))
        val restricoes = todosNaoPodem(listOf("Zé", "Álvaro"), listOf("Zé", "Álvaro", "Beto", "Carla"))

        val esperado = "Com essas restrições, Álvaro não tem ninguém para tirar. " +
            "Desmarque uma dupla de Álvaro ou chame mais gente."

        assertEquals(esperado, motivo(grupo, restricoes))
    }

    @Test
    fun as_listas_saem_em_ordem_alfabetica_qualquer_que_seja_a_ordem_de_entrada() {
        val grupo = listOf(pessoa("Eva"), pessoa("davi"), pessoa("Carla"), pessoa("Beto"), pessoa("Ana"))
        val restricoes = todosNaoPodem(listOf("Eva", "davi", "Carla"), listOf("Eva", "davi", "Carla"))

        assertEquals(
            "Carla, davi e Eva só podem tirar Ana ou Beto, e cada pessoa só pode ser tirada uma vez. " +
                "Desmarque uma dupla de um deles ou chame mais gente.",
            motivo(grupo, restricoes),
        )
    }

    // ---- listaDeNomes ----

    @Test
    fun lista_de_nomes_com_e() {
        assertEquals("Ana", MotivosDoSorteio.listaDeNomes(listOf("Ana"), "e"))
        assertEquals("Ana e Beto", MotivosDoSorteio.listaDeNomes(listOf("Ana", "Beto"), "e"))
        assertEquals("Ana, Beto e Carla", MotivosDoSorteio.listaDeNomes(listOf("Ana", "Beto", "Carla"), "e"))
        assertEquals(
            "Ana, Beto, Carla e mais 1 pessoa",
            MotivosDoSorteio.listaDeNomes(listOf("Ana", "Beto", "Carla", "Davi"), "e"),
        )
        assertEquals(
            "Ana, Beto, Carla e mais 2 pessoas",
            MotivosDoSorteio.listaDeNomes(listOf("Ana", "Beto", "Carla", "Davi", "Eva"), "e"),
        )
    }

    @Test
    fun lista_de_nomes_com_ou() {
        assertEquals("Carla", MotivosDoSorteio.listaDeNomes(listOf("Carla"), "ou"))
        assertEquals("Carla ou Davi", MotivosDoSorteio.listaDeNomes(listOf("Carla", "Davi"), "ou"))
        assertEquals("Ana, Beto ou Carla", MotivosDoSorteio.listaDeNomes(listOf("Ana", "Beto", "Carla"), "ou"))
        assertEquals(
            "Ana, Beto, Carla ou mais 2 pessoas",
            MotivosDoSorteio.listaDeNomes(listOf("Ana", "Beto", "Carla", "Davi", "Eva"), "ou"),
        )
    }

    // ---- tamanho ----

    @Test
    fun os_motivos_com_nomes_curtos_cabem_em_160_caracteres() {
        val grupo = pessoas("Ana", "Beto", "Carla", "Davi")
        val casos = listOf(
            motivo(grupo, naoPodeTirar("Ana", "Beto", "Carla", "Davi")),
            motivo(grupo, naoPodeTirar("Beto", "Ana") + naoPodeTirar("Carla", "Ana") + naoPodeTirar("Davi", "Ana")),
            motivo(grupo, naoPodeTirar("Ana", "Beto", "Davi") + naoPodeTirar("Beto", "Ana", "Davi")),
        )

        casos.forEach { assertTrue("${it.length}: $it", it.length <= 160) }
    }
}
