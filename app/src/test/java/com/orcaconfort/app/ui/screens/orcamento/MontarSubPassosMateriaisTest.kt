package com.orcaconfort.app.ui.screens.orcamento

import com.orcaconfort.app.domain.model.CategoriaMaterial
import com.orcaconfort.app.domain.model.ItemMaterialOrcamento
import com.orcaconfort.app.domain.model.TipoServico
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MontarSubPassosMateriaisTest {

    private fun itemUi(categoria: CategoriaMaterial, chave: String) = ItemMaterialUi(
        item = ItemMaterialOrcamento(
            categoria = categoria,
            chaveMaterial = chave,
            descricao = chave,
            unidade = "un",
            precoUnitarioSnapshot = 10.0,
            quantidade = 1.0,
            custoTotal = 10.0,
        ),
        quantidadeTexto = "1",
    )

    private val listaCompletaMateriais = listOf(
        itemUi(CategoriaMaterial.TECIDO, "TECIDO"),
        itemUi(CategoriaMaterial.FIBRA, "FIBRA"),
        itemUi(CategoriaMaterial.ESPUMA, "ESPUMA_5CM"),
        itemUi(CategoriaMaterial.PERCINTA, "PERCINTA"),
        itemUi(CategoriaMaterial.MADEIRA, "MADEIRA"),
        itemUi(CategoriaMaterial.FOLHA, "CHAPAS"),
        itemUi(CategoriaMaterial.MOLA, "MOLAS"),
        itemUi(CategoriaMaterial.PE, "PES"),
    )

    @Test
    fun `em reforma o que sera substituido vem primeiro e filtra apenas materiais marcados`() {
        val estadoReforma = OrcamentoUiState(
            tipoServico = TipoServico.REFORMA,
            substituirTecido = true,
            substituirFibra = false,
            substituirEspuma = true,
            substituirPercinta = false,
            substituirMadeira = false,
            substituirChapas = false,
            substituirMolas = false,
            substituirPes = true,
            itensMateriais = listaCompletaMateriais,
        )

        val subPassos = montarSubPassosMateriais(estadoReforma)

        assertEquals(
            listOf(
                SubPassoMateriais.OQueSeraSubstituido,
                SubPassoMateriais.QuantidadeMaterial(0), // TECIDO
                SubPassoMateriais.QuantidadeMaterial(2), // ESPUMA
                SubPassoMateriais.QuantidadeMaterial(7), // PES
                SubPassoMateriais.DiasTrabalhados,
                SubPassoMateriais.ValorDiaria,
                SubPassoMateriais.Frete,
                SubPassoMateriais.MargemMateriais,
            ),
            subPassos,
        )
    }

    @Test
    fun `em reforma sem nenhum material marcado pergunta apenas checklist e servicos`() {
        val estadoReforma = OrcamentoUiState(
            tipoServico = TipoServico.REFORMA,
            substituirTecido = false,
            substituirFibra = false,
            substituirEspuma = false,
            substituirPercinta = false,
            substituirMadeira = false,
            substituirChapas = false,
            substituirMolas = false,
            substituirPes = false,
            itensMateriais = listaCompletaMateriais,
        )

        val subPassos = montarSubPassosMateriais(estadoReforma)

        assertEquals(
            listOf(
                SubPassoMateriais.OQueSeraSubstituido,
                SubPassoMateriais.DiasTrabalhados,
                SubPassoMateriais.ValorDiaria,
                SubPassoMateriais.Frete,
                SubPassoMateriais.MargemMateriais,
            ),
            subPassos,
        )
    }

    @Test
    fun `em sofa novo pula o checklist e pergunta sobre todos os materiais`() {
        val estadoSofaNovo = OrcamentoUiState(
            tipoServico = TipoServico.SOFA_NOVO,
            substituirTecido = false,
            substituirEspuma = false,
            itensMateriais = listaCompletaMateriais,
        )

        val subPassos = montarSubPassosMateriais(estadoSofaNovo)

        assertFalse(subPassos.contains(SubPassoMateriais.OQueSeraSubstituido))
        assertEquals(SubPassoMateriais.QuantidadeMaterial(0), subPassos.first())
        val materiaisPerguntados = subPassos.filterIsInstance<SubPassoMateriais.QuantidadeMaterial>()
        assertEquals(listaCompletaMateriais.size, materiaisPerguntados.size)
        assertTrue(subPassos.contains(SubPassoMateriais.DiasTrabalhados))
        assertTrue(subPassos.contains(SubPassoMateriais.ValorDiaria))
        assertTrue(subPassos.contains(SubPassoMateriais.Frete))
        assertEquals(SubPassoMateriais.MargemMateriais, subPassos.last())
    }
}
