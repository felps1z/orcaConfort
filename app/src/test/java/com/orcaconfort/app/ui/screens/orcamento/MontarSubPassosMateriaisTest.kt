package com.orcaconfort.app.ui.screens.orcamento

import com.orcaconfort.app.domain.model.CategoriaMaterial
import com.orcaconfort.app.domain.model.ItemMaterialOrcamento
import com.orcaconfort.app.domain.model.TipoServico
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MontarSubPassosMateriaisTest {

    private fun item(chave: String) = ItemMaterialOrcamento(
        categoria = CategoriaMaterial.TECIDO,
        chaveMaterial = chave,
        descricao = chave,
        unidade = "un",
        precoUnitarioSnapshot = 1.0,
        quantidade = 1.0,
        custoTotal = 1.0,
    )

    private fun estado(
        tipoServico: TipoServico,
        qtdMateriais: Int,
    ): OrcamentoUiState {
        val materiais = (0 until qtdMateriais).map { ItemMaterialUi(item("m$it"), "1") }
        return OrcamentoUiState(tipoServico = tipoServico, itensMateriais = materiais)
    }

    @Test
    fun `um input por tela e materiais primeiro`() {
        val subPassos = montarSubPassosMateriais(estado(TipoServico.SOFA_NOVO, 2))
        assertEquals(SubPassoMateriais.QuantidadeMaterial(0), subPassos[0])
        assertEquals(SubPassoMateriais.QuantidadeMaterial(1), subPassos[1])
        assertTrue(subPassos.contains(SubPassoMateriais.DiasTrabalhados))
        assertTrue(subPassos.contains(SubPassoMateriais.ValorDiaria))
        assertTrue(subPassos.contains(SubPassoMateriais.Frete))
    }

    @Test
    fun `margem de materiais fica no penultimo em reforma`() {
        val subPassos = montarSubPassosMateriais(estado(TipoServico.REFORMA, 3))
        val penultimo = subPassos[subPassos.lastIndex - 1]
        assertEquals(SubPassoMateriais.MargemMateriais, penultimo)
    }

    @Test
    fun `o que sera substituido fica como ultimo em reforma`() {
        val subPassos = montarSubPassosMateriais(estado(TipoServico.REFORMA, 3))
        assertEquals(SubPassoMateriais.OQueSeraSubstituido, subPassos.last())
        // e a margem imediatamente antes dele
        assertEquals(SubPassoMateriais.MargemMateriais, subPassos[subPassos.lastIndex - 1])
    }

    @Test
    fun `o que sera substituido so aparece se for reforma`() {
        val reforma = montarSubPassosMateriais(estado(TipoServico.REFORMA, 1))
        val sofaNovo = montarSubPassosMateriais(estado(TipoServico.SOFA_NOVO, 1))
        assertTrue(reforma.contains(SubPassoMateriais.OQueSeraSubstituido))
        assertTrue(!sofaNovo.contains(SubPassoMateriais.OQueSeraSubstituido))
    }

    @Test
    fun `em sofa novo sem substituido a margem e o ultimo sub-passo`() {
        val subPassos = montarSubPassosMateriais(estado(TipoServico.SOFA_NOVO, 2))
        // sem substituído, não há sub-passo depois da margem
        assertEquals(SubPassoMateriais.MargemMateriais, subPassos.last())
    }
}
