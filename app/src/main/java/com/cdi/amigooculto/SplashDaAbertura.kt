package com.cdi.amigooculto

/**
 * Quando a splash segura o primeiro desenho (S9): só na abertura a frio, até `Inicio` decidir a etapa.
 *
 * Numa recriação da atividade (girar a tela, claro/escuro, tamanho da fonte, processo restaurado) a pilha do
 * Navigation já voltou como estava e `Inicio` não decide de novo (ele sai da pilha ao decidir). Se o topo da pilha for
 * o Grupo ou Meus grupos, o `Inicio` nem é composto e ninguém chamaria [resolver]: a splash não pode segurar nada.
 */
internal class SplashDaAbertura(aberturaAFrio: Boolean) {
    @Volatile
    private var resolvida = !aberturaAFrio

    /** A splash ainda cobre a janela. */
    val segurando: Boolean get() = !resolvida

    /** A etapa foi decidida (ou o teto de segurança venceu): a splash sai. */
    fun resolver() {
        resolvida = true
    }
}
