package com.orcaconfort.app.ui.screens.historico

import com.orcaconfort.app.domain.model.ChecklistReforma
import com.orcaconfort.app.domain.model.DadosCliente
import com.orcaconfort.app.domain.model.EspecificacoesSofa
import com.orcaconfort.app.domain.model.ModeloSofa
import com.orcaconfort.app.domain.model.Orcamento
import com.orcaconfort.app.domain.model.ResumoFinanceiro
import com.orcaconfort.app.domain.model.StatusOrcamento
import com.orcaconfort.app.domain.model.TipoServico
import com.orcaconfort.app.ui.screens.orcamento.OrcamentoUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoricoFiltroResumoTest {

    private fun criarOrcamento(
        id: Long,
        nome: String,
        status: StatusOrcamento,
        valorFinal: Double,
    ): Orcamento = Orcamento(
        id = id,
        status = status,
        tipoServico = TipoServico.REFORMA,
        cliente = DadosCliente(nome = nome),
        sofa = EspecificacoesSofa(modelo = ModeloSofa.RETRATIL),
        checklistReforma = ChecklistReforma(),
        financeiro = ResumoFinanceiro(valorFinalSalvo = valorFinal),
    )

    @Test
    fun `busca por cliente ignora acentos e maiusculas e aceita codigo`() {
        val lista = listOf(
            criarOrcamento(12L, "João Conceição", StatusOrcamento.APROVADO, 1800.0),
            criarOrcamento(24L, "Ana Souza", StatusOrcamento.PENDENTE, 2200.0),
        )

        val porNomeSemAcento = filtrarOrcamentosHistorico(lista, "joao conceicao", null)
        assertEquals(listOf(12L), porNomeSemAcento.map { it.id })

        val porCodigo = filtrarOrcamentosHistorico(lista, "#024", null)
        assertEquals(listOf(24L), porCodigo.map { it.id })

        val porNumeroPuro = filtrarOrcamentosHistorico(lista, "24", null)
        assertEquals(listOf(24L), porNumeroPuro.map { it.id })
    }

    @Test
    fun `filtro por status combina corretamente com busca por texto`() {
        val lista = listOf(
            criarOrcamento(1L, "Ana Paula", StatusOrcamento.PENDENTE, 1500.0),
            criarOrcamento(2L, "Ana Clara", StatusOrcamento.APROVADO, 2500.0),
            criarOrcamento(3L, "Carlos Silva", StatusOrcamento.APROVADO, 3000.0),
        )

        val apenasAprovados = filtrarOrcamentosHistorico(lista, "", StatusOrcamento.APROVADO)
        assertEquals(listOf(2L, 3L), apenasAprovados.map { it.id })

        val anaAprovada = filtrarOrcamentosHistorico(lista, "ana", StatusOrcamento.APROVADO)
        assertEquals(listOf(2L), anaAprovada.map { it.id })
    }

    @Test
    fun `confirmacao de saida so dispara quando ha progresso ou modo edicao`() {
        val vazio = OrcamentoUiState()
        assertFalse(vazio.possuiAlteracoesOuProgresso)

        assertTrue(vazio.copy(nomeCliente = "Maria").possuiAlteracoesOuProgresso)
        assertTrue(vazio.copy(passoAtual = 2).possuiAlteracoesOuProgresso)
        assertTrue(vazio.copy(orcamentoId = 10L).possuiAlteracoesOuProgresso)
        assertTrue(vazio.copy(tipoServico = TipoServico.SOFA_NOVO).possuiAlteracoesOuProgresso)
    }
}
