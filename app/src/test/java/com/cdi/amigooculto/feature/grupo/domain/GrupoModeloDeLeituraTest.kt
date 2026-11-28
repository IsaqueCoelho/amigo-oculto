package com.cdi.amigooculto.feature.grupo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Field
import java.lang.reflect.GenericArrayType
import java.lang.reflect.Modifier
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.lang.reflect.WildcardType

/**
 * T4, T21, ADR-4, ADR-13: o modelo de leitura não tem como carregar um par, a seed nem uma credencial de PIN, nem por
 * tipo nem por campo. Por reflexão, para não depender de ninguém lembrar de conferir ao acrescentar um campo.
 */
class GrupoModeloDeLeituraTest {
    private val tiposSecretos = setOf(
        SorteioSelado::class.java,
        GrupoCompleto::class.java,
        CredencialPin::class.java,
        TentativasPin::class.java,
        MarcaMonotonica::class.java,
        ByteArray::class.java,
    )

    private val nomesSecretos = setOf("pares", "par", "seed", "credenciais", "credencial", "tentativas", "hash", "sal")

    /** Toda classe alcançável a partir de [tipo]: pelos campos, pelos argumentos genéricos e pelos subtipos. */
    private fun alcancaveis(tipo: Type, vistos: MutableSet<Class<*>> = mutableSetOf()): Set<Class<*>> {
        when (tipo) {
            is Class<*> -> if (vistos.add(tipo)) {
                if (doApp(tipo)) camposDe(tipo).forEach { alcancaveis(it.genericType, vistos) }
                tipo.permittedSubclasses.orEmpty().forEach { alcancaveis(it, vistos) }
                tipo.componentType?.let { alcancaveis(it, vistos) }
            }

            is ParameterizedType -> {
                alcancaveis(tipo.rawType, vistos)
                tipo.actualTypeArguments.forEach { alcancaveis(it, vistos) }
            }

            is WildcardType -> (tipo.upperBounds + tipo.lowerBounds).forEach { alcancaveis(it, vistos) }

            is GenericArrayType -> alcancaveis(tipo.genericComponentType, vistos)
        }
        return vistos
    }

    private fun doApp(classe: Class<*>) = classe.name.startsWith("com.cdi.amigooculto")

    /** Os campos de dados de [classe]: sem os estáticos (`INSTANCE`) nem os que o compilador acrescenta (`$stable`). */
    private fun camposDe(classe: Class<*>): List<Field> =
        classe.declaredFields.filter { !Modifier.isStatic(it.modifiers) && !it.isSynthetic && !it.name.startsWith("$") }

    private fun assertConjuntoDeTexto(campo: Field) {
        val tipo = campo.genericType as ParameterizedType
        assertEquals("${campo.name} devia ser Set<String>", Set::class.java, tipo.rawType)
        assertEquals(
            "${campo.name} devia ser Set<String>",
            listOf<Type>(String::class.java),
            tipo.actualTypeArguments.toList(),
        )
    }

    @Test
    fun grupo_e_tudo_que_se_alcanca_a_partir_dele_nao_tem_tipo_secreto_nem_bytearray() {
        val alcancados = alcancaveis(Grupo::class.java)

        assertTrue("a varredura devia chegar à Situacao", Situacao.Montando::class.java in alcancados)
        assertTrue("a varredura devia chegar ao Participante", alcancados.any { it.simpleName == "Participante" })
        assertEquals(emptySet<Class<*>>(), alcancados.intersect(tiposSecretos))
    }

    @Test
    fun grupo_e_tudo_que_se_alcanca_a_partir_dele_nao_tem_campo_de_pares_seed_nem_credencial() {
        val campos = alcancaveis(Grupo::class.java)
            .filter(::doApp)
            .flatMap { classe -> camposDe(classe).map { classe.simpleName + "." + it.name } }

        val proibidos = campos.filter { it.substringAfter('.').lowercase() in nomesSecretos }
        assertEquals(emptyList<String>(), proibidos)
    }

    @Test
    fun os_campos_do_grupo_sao_exatamente_os_do_modelo_de_leitura() {
        val campos = camposDe(Grupo::class.java).map { it.name }.toSet()
        assertEquals(
            setOf("id", "nome", "participantes", "restricoes", "situacao", "atualizadoEm", "troca"),
            campos,
        )
    }

    @Test
    fun a_troca_do_modelo_de_leitura_e_publica_so_data_local_e_valor() {
        // TASK-017: a troca não é segredo, mas também não pode carregar mais do que combinou.
        val campos = camposDe(Troca::class.java).associate { it.name to it.type }

        assertEquals(
            mapOf(
                "data" to java.time.LocalDate::class.java,
                "local" to String::class.java,
                "valorCentavos" to java.lang.Long::class.java,
            ),
            campos,
        )
    }

    @Test
    fun sorteado_e_concluido_so_carregam_ids() {
        val sorteado = camposDe(Situacao.Sorteado::class.java)
        assertEquals(setOf("revelados", "comPin", "vezEmAndamento"), sorteado.map { it.name }.toSet())
        sorteado.filter { it.name != "vezEmAndamento" }.forEach(::assertConjuntoDeTexto)

        // TASK-014: o sinal de revelação interrompida é público: só quem estava na vez e se já tocou, nenhum par.
        val sinal = camposDe(VezEmAndamento::class.java)
        val tiposDoSinal = mapOf("participanteId" to String::class.java, "jaTocou" to Boolean::class.javaPrimitiveType)
        assertEquals(tiposDoSinal, sinal.associate { it.name to it.type })

        val concluido = camposDe(Situacao.Concluido::class.java)
        assertEquals(setOf("comPin"), concluido.map { it.name }.toSet())
        concluido.forEach(::assertConjuntoDeTexto)
    }

    @Test
    fun as_leituras_do_repositorio_so_devolvem_grupo() {
        val leituras = GrupoRepository::class.java.methods.filter { it.name.startsWith("observar") }
        assertEquals(setOf("observarGrupos", "observar"), leituras.map { it.name }.toSet())

        for (metodo in leituras) {
            val alcancados = alcancaveis(metodo.genericReturnType)
            assertTrue("${metodo.name} não devolve Grupo", Grupo::class.java in alcancados)
            assertEquals(emptySet<Class<*>>(), alcancados.intersect(tiposSecretos))
        }
    }

    @Test
    fun so_o_alterar_e_o_criar_enxergam_o_grupo_completo() {
        val comGrupoCompleto = GrupoRepository::class.java.methods
            .filter { metodo -> metodo.genericParameterTypes.any { GrupoCompleto::class.java in alcancaveis(it) } }
            .map { it.name }
            .toSet()
        // `alterar` recebe a função que lê o grupo completo; `criar`, o grupo novo. Nenhuma leitura.
        assertEquals(setOf("alterar", "criar"), comGrupoCompleto)
    }

    @Test
    fun com_pin_vem_das_credenciais_reais_so_com_ids_nunca_hash_sal_ou_tentativas() {
        val gente = participantes("Ana", "Beto", "Carla Souza")
        val credencial = CredencialPin(ByteArray(32) { 9 }, ByteArray(16) { 8 }, iteracoes = 600_000)
        val selado = sorteioDeTeste(gente).revelar("p1", credencial).valor()
            .copy(tentativas = mapOf("p1" to TentativasPin(2, MarcaMonotonica(3, 4L))))

        val situacao = grupoCompleto(participantes = gente, sorteio = selado).paraLeitura().situacao

        assertEquals(Situacao.Sorteado(revelados = setOf("p1"), comPin = setOf("p1")), situacao)
        val concluido = grupoCompleto(
            participantes = gente,
            sorteio = selado.revelar("p2").valor().revelar("p3", credencial).valor(),
        ).paraLeitura().situacao
        assertEquals(Situacao.Concluido(comPin = setOf("p1", "p3")), concluido)
    }

    @Test
    fun quem_nao_criou_pin_nao_aparece_em_com_pin() {
        val gente = participantes("Ana", "Beto", "Carla Souza")
        val selado = sorteioDeTeste(gente).revelar("p1").valor()

        val situacao = grupoCompleto(participantes = gente, sorteio = selado).paraLeitura().situacao

        assertEquals(Situacao.Sorteado(revelados = setOf("p1"), comPin = emptySet()), situacao)
    }
}
