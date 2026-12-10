package com.orcaconfort.app.ui.screens.historico

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.orcaconfort.app.core.util.Formatadores
import com.orcaconfort.app.domain.model.Orcamento
import com.orcaconfort.app.domain.model.StatusOrcamento
import com.orcaconfort.app.domain.repository.OrcamentoRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.text.Normalizer
import java.util.Locale
import javax.inject.Inject

/** Resumo leve exibido em cada card do Histórico (Home). */
data class OrcamentoResumoUi(
    val id: Long,
    val clienteNome: String,
    val status: String,
    val dataEntrega: String,
    val subtituloModeloServico: String,
    val valorFormatado: String,
)

/** Estado completo da tela inicial (Home / Histórico). */
data class HistoricoUiState(
    val orcamentos: List<OrcamentoResumoUi> = emptyList(),
    val totalGeralOrcamentos: Int = 0,
    val termoBusca: String = "",
    val statusFiltro: StatusOrcamento? = null,
    val contagemPorStatus: Map<StatusOrcamento, Int> = emptyMap(),
) {
    val filtroAtivo: Boolean
        get() = termoBusca.isNotBlank() || statusFiltro != null
}

private val REGEX_ACENTOS = Regex("\\p{InCombiningDiacriticalMarks}+")

/**
 * Normaliza texto para busca tolerante a maiúsculas/minúsculas e acentuação
 * (ex.: `"João"` e `"joao"` produzem a mesma chave `"joao"`).
 */
internal fun normalizarParaBusca(texto: String): String {
    val semEspacos = texto.trim()
    if (semEspacos.isEmpty()) return ""
    val decomposto = Normalizer.normalize(semEspacos, Normalizer.Form.NFD)
    return REGEX_ACENTOS.replace(decomposto, "").lowercase(Locale.ROOT)
}

/**
 * Filtra os orçamentos por status selecionado e termo de busca (nome do cliente ou código).
 */
internal fun filtrarOrcamentosHistorico(
    orcamentos: List<Orcamento>,
    termoBusca: String,
    statusFiltro: StatusOrcamento?,
): List<Orcamento> {
    val buscaNormalizada = normalizarParaBusca(termoBusca)
    val buscaSemCerquilha = buscaNormalizada.removePrefix("#")

    return orcamentos.filter { orcamento ->
        val correspondeStatus = statusFiltro == null || orcamento.status == statusFiltro
        if (!correspondeStatus) return@filter false
        if (buscaNormalizada.isEmpty()) return@filter true

        val nomeNormalizado = normalizarParaBusca(orcamento.cliente.nome)
        val codigoFormatado = Formatadores.formatarCodigoOrcamento(orcamento.id)
            .lowercase(Locale.ROOT)
        val codigoSemCerquilha = codigoFormatado.removePrefix("#")

        nomeNormalizado.contains(buscaNormalizada) ||
            codigoFormatado.contains(buscaNormalizada) ||
            (buscaSemCerquilha.isNotEmpty() && (
                codigoSemCerquilha.contains(buscaSemCerquilha) ||
                    orcamento.id.toString() == buscaSemCerquilha
                ))
    }
}

/**
 * ViewModel da tela inicial (Histórico de Orçamentos).
 *
 * Observa reativamente os orçamentos salvos no banco local Room, já ordenados por
 * proximidade da data de entrega, aplicando busca por cliente/código e filtro por status.
 */
@HiltViewModel
class HistoricoViewModel @Inject constructor(
    orcamentoRepository: OrcamentoRepository,
) : ViewModel() {

    private val termoBusca = MutableStateFlow("")
    private val statusFiltro = MutableStateFlow<StatusOrcamento?>(null)

    val uiState: StateFlow<HistoricoUiState> = combine(
        orcamentoRepository.observarTodosOrcamentos(),
        termoBusca,
        statusFiltro,
    ) { todosOrcamentos, busca, status ->
        val filtrados = filtrarOrcamentosHistorico(
            orcamentos = todosOrcamentos,
            termoBusca = busca,
            statusFiltro = status,
        )
        val contagemPorStatus = StatusOrcamento.entries.associateWith { st ->
            todosOrcamentos.count { it.status == st }
        }

        HistoricoUiState(
            orcamentos = filtrados.map(::mapearResumo),
            totalGeralOrcamentos = todosOrcamentos.size,
            termoBusca = busca,
            statusFiltro = status,
            contagemPorStatus = contagemPorStatus,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoricoUiState(),
    )

    fun atualizarBusca(novoTermo: String) {
        termoBusca.value = novoTermo
    }

    fun selecionarFiltroStatus(status: StatusOrcamento?) {
        statusFiltro.value = status
    }

    fun limparFiltros() {
        termoBusca.value = ""
        statusFiltro.value = null
    }

    private fun mapearResumo(orcamento: Orcamento): OrcamentoResumoUi = OrcamentoResumoUi(
        id = orcamento.id,
        clienteNome = orcamento.cliente.nome,
        status = orcamento.status.tituloExibicao,
        dataEntrega = Formatadores.formatarData(orcamento.cliente.dataEntregaTimestamp),
        subtituloModeloServico = "${orcamento.sofa.modelo.tituloCurto} • ${orcamento.tipoServico.tituloExibicao}",
        valorFormatado = Formatadores.formatarMoeda(orcamento.financeiro.valorFinalSalvo),
    )
}
