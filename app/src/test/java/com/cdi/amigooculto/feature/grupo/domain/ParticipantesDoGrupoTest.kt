package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.Restricao
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** As regras da lista de participantes, pelos casos de uso e com o repositório falso (RN4, S2, S3, T8, T13). */
class ParticipantesDoGrupoTest {
    private val repositorio = GrupoRepositoryFalso(listOf(grupoCompleto(id = "g1", participantes = emptyList())))
    private val relogio = RelogioFalso()
    private val ids = GeradorDeIdSequencial("novo")
    private val adicionar = AdicionarParticipante(repositorio, ids, relogio)
    private val editar = EditarParticipante(repositorio, relogio)
    private val remover = RemoverParticipante(repositorio, relogio)
    private val restaurar = RestaurarParticipante(repositorio, relogio)

    private val nomes: List<String>
        get() = repositorio.completo("g1")!!.participantes.map { it.nome }

    private suspend fun adicionarTodos(vararg nomes: String) = nomes.forEach { adicionar("g1", it).valor() }

    private fun montarGrupoSorteado(participantes: List<Participante>) {
        val sorteado = grupoCompleto(id = "g1", participantes = participantes, sorteio = sorteioDeTeste(participantes))
        repositorio.substituir(sorteado)
    }

    @Test
    fun adicionar_poe_no_fim_da_lista_com_id_novo_e_atualiza_a_data() = runTest {
        adicionarTodos("Ana", "Beto")
        relogio.avancar()

        val carla = adicionar("g1", "Carla Souza").valor()

        assertEquals(Participante("novo-3", "Carla Souza"), carla)
        assertEquals(listOf("Ana", "Beto", "Carla Souza"), nomes)
        assertEquals(relogio.agora, repositorio.completo("g1")!!.atualizadoEm)
    }

    @Test
    fun nome_vazio_ou_so_de_espacos_e_de_invisiveis_e_recusado() = runTest {
        for (vazio in listOf("", "   ", "​‮\u0000", "\t\n")) {
            assertEquals(ErroGrupo.NomeVazio, adicionar("g1", vazio).erro())
        }
        assertEquals(emptyList<String>(), nomes)
    }

    @Test
    fun nome_repetido_ignora_caixa_espacos_e_invisiveis() = runTest {
        adicionarTodos("Ana")
        for (repetido in listOf("Ana", "ana ", "  ANA", "Ana​", "A‮n\u0000a")) {
            assertEquals(ErroGrupo.NomeRepetido, adicionar("g1", repetido).erro())
        }
        assertEquals(listOf("Ana"), nomes)
    }

    @Test
    fun nome_com_invisivel_repete_nome_limpo() = runTest {
        adicionarTodos("Ana")
        assertEquals(ErroGrupo.NomeRepetido, adicionar("g1", "Ana​").erro())
        assertEquals(ErroGrupo.NomeRepetido, adicionar("g1", "‮Ana").erro())
    }

    @Test
    fun lucia_com_acento_e_lucia_sem_acento_sao_pessoas_diferentes() = runTest {
        adicionarTodos("Lúcia", "Lucia")
        assertEquals(listOf("Lúcia", "Lucia"), nomes)
    }

    @Test
    fun nome_de_quarenta_caracteres_entra_inteiro_e_o_de_quarenta_e_um_e_cortado() = runTest {
        val quarenta = "b".repeat(TAMANHO_MAXIMO_DO_NOME)
        assertEquals(quarenta, adicionar("g1", quarenta).valor().nome)
        assertEquals("c".repeat(TAMANHO_MAXIMO_DO_NOME), adicionar("g1", "c".repeat(60)).valor().nome)
    }

    @Test
    fun o_grupo_aceita_cinquenta_pessoas_e_recusa_a_quinquagesima_primeira() = runTest {
        repeat(LIMITE_DE_PARTICIPANTES) { adicionar("g1", "Pessoa $it").valor() }
        assertEquals(LIMITE_DE_PARTICIPANTES, nomes.size)

        assertEquals(ErroGrupo.GrupoCheio, adicionar("g1", "Uma a mais").erro())
        assertEquals(LIMITE_DE_PARTICIPANTES, nomes.size)
    }

    @Test
    fun grupo_cheio_ainda_diz_que_o_nome_esta_vazio_ou_repetido_antes_de_dizer_que_esta_cheio() = runTest {
        repeat(LIMITE_DE_PARTICIPANTES) { adicionar("g1", "Pessoa $it").valor() }
        assertEquals(ErroGrupo.NomeVazio, adicionar("g1", " ").erro())
        assertEquals(ErroGrupo.NomeRepetido, adicionar("g1", "pessoa 3").erro())
    }

    @Test
    fun grupo_inexistente_e_nao_encontrado() = runTest {
        assertEquals(ErroGrupo.NaoEncontrado, adicionar("nao-existe", "Ana").erro())
        assertEquals(ErroGrupo.NaoEncontrado, editar("nao-existe", "p1", "Ana").erro())
        assertEquals(ErroGrupo.NaoEncontrado, remover("nao-existe", "p1").erro())
    }

    @Test
    fun editar_mantem_o_id_e_a_posicao() = runTest {
        adicionarTodos("Ana", "Beto", "Carla")

        val editado = editar("g1", "novo-2", "  Roberto ").valor()

        assertEquals(Participante("novo-2", "Roberto"), editado)
        assertEquals(listOf("Ana", "Roberto", "Carla"), nomes)
    }

    @Test
    fun editar_o_proprio_nome_so_na_caixa_nao_e_repetido() = runTest {
        adicionarTodos("Ana", "Beto")
        assertEquals("ANA", editar("g1", "novo-1", "ANA").valor().nome)
    }

    @Test
    fun editar_para_o_nome_de_outra_pessoa_e_repetido_e_para_vazio_e_recusado() = runTest {
        adicionarTodos("Ana", "Beto")
        assertEquals(ErroGrupo.NomeRepetido, editar("g1", "novo-2", "ana​").erro())
        assertEquals(ErroGrupo.NomeVazio, editar("g1", "novo-2", " ​ ").erro())
        assertEquals(listOf("Ana", "Beto"), nomes)
    }

    @Test
    fun editar_quem_nao_esta_no_grupo_e_nao_encontrado() = runTest {
        adicionarTodos("Ana")
        assertEquals(ErroGrupo.NaoEncontrado, editar("g1", "fantasma", "Beto").erro())
    }

    @Test
    fun remover_devolve_quem_saiu_e_a_posicao() = runTest {
        adicionarTodos("Ana", "Beto", "Carla")

        val removido = remover("g1", "novo-2").valor()

        assertEquals(ParticipanteRemovido(Participante("novo-2", "Beto"), posicao = 1), removido)
        assertEquals(listOf("Ana", "Carla"), nomes)
    }

    @Test
    fun remover_quem_nao_esta_no_grupo_e_nao_encontrado() = runTest {
        adicionarTodos("Ana")
        assertEquals(ErroGrupo.NaoEncontrado, remover("g1", "fantasma").erro())
    }

    @Test
    fun restaurar_devolve_a_pessoa_com_o_mesmo_id_nome_e_posicao() = runTest {
        adicionarTodos("Ana", "Beto", "Carla", "Davi")
        val removido = remover("g1", "novo-2").valor()
        assertEquals(listOf("Ana", "Carla", "Davi"), nomes)

        restaurar("g1", removido.participante, removido.posicao).valor()

        assertEquals(
            listOf(
                Participante("novo-1", "Ana"),
                Participante("novo-2", "Beto"),
                Participante("novo-3", "Carla"),
                Participante("novo-4", "Davi"),
            ),
            repositorio.completo("g1")!!.participantes,
        )
    }

    @Test
    fun restaurar_a_primeira_e_a_ultima_posicao() = runTest {
        adicionarTodos("Ana", "Beto", "Carla")
        val primeira = remover("g1", "novo-1").valor()
        restaurar("g1", primeira.participante, primeira.posicao).valor()
        assertEquals(listOf("Ana", "Beto", "Carla"), nomes)

        val ultima = remover("g1", "novo-3").valor()
        restaurar("g1", ultima.participante, ultima.posicao).valor()
        assertEquals(listOf("Ana", "Beto", "Carla"), nomes)
    }

    @Test
    fun restaurar_com_posicao_alem_do_fim_poe_no_fim() = runTest {
        adicionarTodos("Ana", "Beto")
        val ana = remover("g1", "novo-1").valor().participante

        restaurar("g1", ana, posicao = 99).valor()

        assertEquals(listOf("Beto", "Ana"), nomes)
    }

    @Test
    fun restaurar_nao_passa_por_cima_de_quem_entrou_com_o_mesmo_nome_nem_do_limite() = runTest {
        adicionarTodos("Ana", "Beto")
        val ana = remover("g1", "novo-1").valor()
        adicionar("g1", "ana").valor()

        assertEquals(ErroGrupo.NomeRepetido, restaurar("g1", ana.participante, ana.posicao).erro())
        // o "Desfazer" duas vezes seguidas também não duplica
        val beto = remover("g1", "novo-2").valor()
        restaurar("g1", beto.participante, beto.posicao).valor()
        assertEquals(ErroGrupo.NomeRepetido, restaurar("g1", beto.participante, beto.posicao).erro())
    }

    @Test
    fun restaurar_respeita_o_limite_de_cinquenta() = runTest {
        repeat(LIMITE_DE_PARTICIPANTES) { adicionar("g1", "Pessoa $it").valor() }
        val removido = remover("g1", "novo-10").valor()
        adicionar("g1", "Entrou no lugar").valor()

        assertEquals(ErroGrupo.GrupoCheio, restaurar("g1", removido.participante, removido.posicao).erro())
    }

    @Test
    fun depois_do_sorteio_adicionar_editar_remover_e_restaurar_dao_GrupoJaSorteado() = runTest {
        val lista = participantes("Ana", "Beto", "Carla Souza")
        montarGrupoSorteado(lista)
        val antes = repositorio.completo("g1")
        val gravacoesAntes = repositorio.gravacoes

        assertEquals(ErroGrupo.GrupoJaSorteado, adicionar("g1", "Davi").erro())
        assertEquals(ErroGrupo.GrupoJaSorteado, editar("g1", "p1", "Aninha").erro())
        assertEquals(ErroGrupo.GrupoJaSorteado, remover("g1", "p1").erro())
        assertEquals(ErroGrupo.GrupoJaSorteado, restaurar("g1", Participante("p9", "Davi"), 0).erro())

        assertEquals(antes, repositorio.completo("g1"))
        assertEquals(gravacoesAntes, repositorio.gravacoes)
    }

    @Test
    fun depois_de_refazer_o_sorteio_adicionar_editar_e_remover_voltam_a_valer() = runTest {
        val lista = participantes("Ana", "Beto", "Carla Souza")
        montarGrupoSorteado(lista)
        assertEquals(ErroGrupo.GrupoJaSorteado, adicionar("g1", "Davi").erro())

        RefazerSorteio(repositorio, relogio)("g1").valor()

        assertEquals("Davi", adicionar("g1", "Davi").valor().nome)
        editar("g1", "p1", "Aninha").valor()
        remover("g1", "p2").valor()
        assertEquals(listOf("Aninha", "Carla Souza", "Davi"), nomes)
        // Sorteada de novo, a lista trava outra vez.
        montarGrupoSorteado(repositorio.completo("g1")!!.participantes)
        assertEquals(ErroGrupo.GrupoJaSorteado, remover("g1", "p1").erro())
    }

    @Test
    fun falha_ao_gravar_devolve_FalhaAoSalvar_e_nao_muda_a_lista() = runTest {
        adicionarTodos("Ana")
        repositorio.falharAoGravar = true

        assertEquals(ErroGrupo.FalhaAoSalvar, adicionar("g1", "Beto").erro())

        assertEquals(listOf("Ana"), nomes)
    }

    // --- remover e desfazer com dupla (RN2, tela 3) ---

    private val marcar = MarcarDupla(repositorio, relogio)

    private val restricoes: List<Restricao>
        get() = repositorio.completo("g1")!!.restricoes

    @Test
    fun remover_tira_as_duplas_dele_e_diz_com_quem_formava_dupla() = runTest {
        adicionarTodos("Ana", "Beto", "Carla", "Davi")
        marcar("g1", "novo-1", "novo-2").valor()
        marcar("g1", "novo-2", "novo-3").valor()
        marcar("g1", "novo-3", "novo-4").valor()

        val removido = remover("g1", "novo-2").valor()

        assertEquals(Participante("novo-2", "Beto"), removido.participante)
        assertEquals(1, removido.posicao)
        assertEquals(listOf(Participante("novo-1", "Ana"), Participante("novo-3", "Carla")), removido.duplasCom)
        assertEquals(
            listOf(
                Restricao("novo-1", "novo-2"),
                Restricao("novo-2", "novo-1"),
                Restricao("novo-2", "novo-3"),
                Restricao("novo-3", "novo-2"),
            ),
            removido.restricoes,
        )
        assertEquals(listOf(Restricao("novo-3", "novo-4"), Restricao("novo-4", "novo-3")), restricoes)
    }

    @Test
    fun remover_quem_nao_tem_dupla_nao_mexe_nas_restricoes_dos_outros() = runTest {
        adicionarTodos("Ana", "Beto", "Carla")
        marcar("g1", "novo-1", "novo-2").valor()

        val removido = remover("g1", "novo-3").valor()

        assertEquals(emptyList<Participante>(), removido.duplasCom)
        assertEquals(emptyList<Restricao>(), removido.restricoes)
        assertEquals(2, restricoes.size)
    }

    @Test
    fun desfazer_devolve_nome_posicao_e_duplas_de_quem_saiu() = runTest {
        adicionarTodos("Ana", "Beto", "Carla", "Davi")
        marcar("g1", "novo-2", "novo-3").valor()
        marcar("g1", "novo-1", "novo-2").valor()
        val removido = remover("g1", "novo-2").valor()
        assertEquals(emptyList<Restricao>(), restricoes)

        restaurar("g1", removido.participante, removido.posicao, removido.restricoes).valor()

        assertEquals(listOf("Ana", "Beto", "Carla", "Davi"), nomes)
        assertEquals(
            listOf(
                Restricao("novo-2", "novo-3"),
                Restricao("novo-3", "novo-2"),
                Restricao("novo-1", "novo-2"),
                Restricao("novo-2", "novo-1"),
            ),
            restricoes,
        )
        assertEquals(
            listOf("Ana e Beto", "Beto e Carla"),
            duplasDe(restricoes, repositorio.completo("g1")!!.participantes)
                .map { "${it.primeira.nome} e ${it.segunda.nome}" }
                .sorted(),
        )
    }

    @Test
    fun desfazer_nao_devolve_a_dupla_cuja_outra_ponta_tambem_saiu_nem_a_que_ja_existe() = runTest {
        adicionarTodos("Ana", "Beto", "Carla")
        marcar("g1", "novo-1", "novo-2").valor()
        marcar("g1", "novo-2", "novo-3").valor()
        val removido = remover("g1", "novo-2").valor()
        remover("g1", "novo-3").valor()

        restaurar("g1", removido.participante, removido.posicao, removido.restricoes).valor()

        assertEquals(
            "a dupla com Carla não volta: Carla não está mais no grupo",
            listOf(Restricao("novo-1", "novo-2"), Restricao("novo-2", "novo-1")),
            restricoes,
        )
    }

    @Test
    fun desfazer_so_aceita_restricoes_que_citam_quem_esta_voltando() = runTest {
        adicionarTodos("Ana", "Beto", "Carla")
        val removido = remover("g1", "novo-3").valor()

        restaurar(
            "g1",
            removido.participante,
            removido.posicao,
            listOf(Restricao("novo-1", "novo-2"), Restricao("novo-3", "novo-3"), Restricao("novo-3", "novo-1")),
        ).valor()

        assertEquals(listOf(Restricao("novo-3", "novo-1")), restricoes)
    }

    @Test
    fun desfazer_sem_restricoes_continua_devolvendo_so_a_pessoa() = runTest {
        adicionarTodos("Ana", "Beto")
        val removido = remover("g1", "novo-1").valor()

        restaurar("g1", removido.participante, removido.posicao).valor()

        assertEquals(listOf("Ana", "Beto"), nomes)
        assertEquals(emptyList<Restricao>(), restricoes)
    }
}
