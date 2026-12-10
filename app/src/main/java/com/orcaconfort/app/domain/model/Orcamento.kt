package com.orcaconfort.app.domain.model

import com.orcaconfort.app.core.util.Formatadores
import kotlin.math.abs

/**
 * Bloco da Etapa 1: Dados cadastrais do cliente e entrega.
 * Para incluir novos campos no futuro (ex.: endereço, CPF), basta estender esta classe.
 */
data class DadosCliente(
    val nome: String,
    val telefone: String = "",
    val dataEntregaTimestamp: Long? = null,
    val observacoes: String = "",
)

/**
 * Dimensões individuais de uma peça do sofá (em centímetros).
 */
data class DimensaoPeca(
    val ordem: Int,
    val larguraCm: Double,
    val profundidadeCm: Double,
    val alturaCm: Double,
)

/**
 * Bloco das Etapas 2 e 3: Modelo, acabamento, tecido escolhido e dimensões por peça.
 */
data class EspecificacoesSofa(
    val modelo: ModeloSofa,
    val numeroPecas: Int = 1,
    val pecas: List<DimensaoPeca> = emptyList(),
    val possuiAlmofadas: Boolean = false,
    val qtdAlmofadas: Int = 0,
    val nomeTecidoSelecionado: String = "",
    val precoTecidoSelecionado: Double = 0.0,
    val corTecido: String = "",
) {
    /** Largura total somando todas as peças, convertida para metros (`L`). */
    val larguraTotalMetros: Double
        get() = pecas.sumOf { it.larguraCm } / 100.0

    /** Profundidade principal em cm (da primeira peça, ou 0 se vazio). */
    val profundidadePrincipalCm: Double
        get() = pecas.firstOrNull()?.profundidadeCm ?: 0.0

    /** Altura principal em cm (da primeira peça, ou 0 se vazio). */
    val alturaPrincipalCm: Double
        get() = pecas.firstOrNull()?.alturaCm ?: 0.0
}

/**
 * Checklist condicional exibido no início da Etapa 4 somente quando `tipoServico == TipoServico.REFORMA`.
 *
 * Contempla todos os grupos de materiais do orçamento para definir quais itens entram no cálculo
 * e terão suas quantidades perguntadas ao tapeceiro.
 */
data class ChecklistReforma(
    val substituirTecido: Boolean = true,
    val substituirFibra: Boolean = false,
    val substituirEspuma: Boolean = false,
    val substituirPercinta: Boolean = false,
    val substituirMadeira: Boolean = false,
    val substituirChapas: Boolean = false,
    val substituirMolas: Boolean = false,
    val substituirPes: Boolean = false,
)

/**
 * Item de material calculado ou editado manualmente na Etapa 4 (Padrão Snapshot - RN05).
 *
 * Guarda o preço unitário congelado ([precoUnitarioSnapshot]) da data em que o orçamento
 * foi montado, garantindo imutabilidade histórica mesmo se a Tabela de Preços mudar depois.
 */
data class ItemMaterialOrcamento(
    val id: Long = 0L,
    val categoria: CategoriaMaterial,
    val chaveMaterial: String,
    val descricao: String,
    val unidade: String,
    val precoUnitarioSnapshot: Double,
    val quantidade: Double,
    val custoTotal: Double,
    val editadoManualmente: Boolean = false,
)

/**
 * Bloco financeiro consolidado das Etapas 4 e 5 (Seção 3 da especificação).
 *
 * Regras de arredondamento (Etapa 5 — "Arredondar?"):
 * - Valor abaixo do sugerido ([totalCalculado]): aplicado como desconto em porcentagem do valor total.
 * - Valor acima do sugerido ([totalCalculado]): diferença aplicada diretamente em materiais extras.
 */
data class ResumoFinanceiro(
    val subtotalMateriais: Double = 0.0,
    val margemExtrasPercentual: Double = 10.0,
    val valorMargemExtras: Double = 0.0,
    val valorDiaria: Double = 200.0,
    val diasTrabalhados: Double = 1.0,
    val totalMaoDeObra: Double = 0.0,
    val custoFrete: Double = 0.0,
    val totalCalculado: Double = 0.0,
    val valorSobrescritoManual: Double? = null,
    val valorFinalSalvo: Double = 0.0,
) {
    /**
     * Diferença entre o valor arredondado manualmente e o total sugerido (`valorSobrescritoManual - totalCalculado`).
     * Retorna `null` quando não há arredondamento manual ou a diferença é zero.
     */
    val ajusteComercial: Double?
        get() {
            val manual = valorSobrescritoManual ?: return null
            val diferenca = Formatadores.arredondar2Casas(manual - totalCalculado)
            return if (abs(diferenca) < 0.005) null else diferenca
        }

    /** Valor do desconto em reais (positivo) quando o valor arredondado fica abaixo do sugerido. */
    val descontoArredondamentoValor: Double
        get() = ajusteComercial?.takeIf { it < 0.0 }?.let { Formatadores.arredondar2Casas(-it) } ?: 0.0

    /** Percentual de desconto sobre o total sugerido quando arredondado para baixo. */
    val descontoArredondamentoPercentual: Double
        get() {
            val desconto = descontoArredondamentoValor
            if (desconto <= 0.0 || totalCalculado <= 0.0) return 0.0
            return Formatadores.arredondar2Casas((desconto / totalCalculado) * 100.0)
        }

    /** Valor positivo acrescido diretamente aos materiais extras quando arredondado para cima. */
    val acrescimoMateriaisExtras: Double
        get() = ajusteComercial?.takeIf { it > 0.0 } ?: 0.0

    /** Valor final de materiais extras (reserva padrão + eventual arredondamento para cima). */
    val valorMateriaisExtrasEfetivo: Double
        get() = Formatadores.arredondar2Casas(valorMargemExtras + acrescimoMateriaisExtras)
}

/**
 * Entidade agregada principal de domínio representando um orçamento completo.
 */
data class Orcamento(
    val id: Long = 0L,
    val criadoEm: Long = System.currentTimeMillis(),
    val status: StatusOrcamento = StatusOrcamento.PENDENTE,
    val tipoServico: TipoServico,
    val cliente: DadosCliente,
    val sofa: EspecificacoesSofa,
    val checklistReforma: ChecklistReforma,
    val itens: List<ItemMaterialOrcamento> = emptyList(),
    val financeiro: ResumoFinanceiro = ResumoFinanceiro(),
)
