package com.orcaconfort.app.ui.screens.orcamento

import android.app.DatePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.orcaconfort.app.R
import com.orcaconfort.app.core.util.Formatadores
import com.orcaconfort.app.domain.model.CategoriaMaterial
import com.orcaconfort.app.domain.model.ItemMaterialOrcamento
import com.orcaconfort.app.domain.model.ModeloSofa
import com.orcaconfort.app.domain.model.ResumoFinanceiro
import com.orcaconfort.app.domain.model.TipoServico
import com.orcaconfort.app.domain.usecase.PdfOrcamentoGerado
import com.orcaconfort.app.ui.components.AppIcons
import com.orcaconfort.app.ui.components.BottomActionButtons
import com.orcaconfort.app.ui.components.CompartilhamentoPdfHelper
import com.orcaconfort.app.ui.components.DataVisualTransformation
import com.orcaconfort.app.ui.components.DialogoEscolhaWhatsApp
import com.orcaconfort.app.ui.components.OpcaoWhatsApp
import com.orcaconfort.app.ui.components.OrcaDropdownField
import com.orcaconfort.app.ui.components.OrcaTextField
import com.orcaconfort.app.ui.components.ScreenTopBar
import com.orcaconfort.app.ui.components.StatusBadge
import com.orcaconfort.app.ui.components.StepperHeader
import com.orcaconfort.app.ui.components.TelefoneVisualTransformation
import com.orcaconfort.app.ui.theme.BackgroundGray
import com.orcaconfort.app.ui.theme.BadgeBackground
import com.orcaconfort.app.ui.theme.BorderDark
import com.orcaconfort.app.ui.theme.BorderGray
import com.orcaconfort.app.ui.theme.CardSelectedGray
import com.orcaconfort.app.ui.theme.DividerLight
import com.orcaconfort.app.ui.theme.OrcaConfortTheme
import com.orcaconfort.app.ui.theme.PrimaryBlack
import com.orcaconfort.app.ui.theme.SurfaceWhite
import com.orcaconfort.app.ui.theme.TextMuted
import com.orcaconfort.app.ui.theme.TextPrimary
import com.orcaconfort.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale

@Composable
fun OrcamentoScreen(
    onBackToHome: () -> Unit,
    viewModel: OrcamentoViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    var dialogoWhatsApp by remember {
        mutableStateOf<Pair<PdfOrcamentoGerado, List<OpcaoWhatsApp>>?>(null)
    }
    var mostrarDialogoConfirmarSaida by remember { mutableStateOf(false) }

    val mostrarErro: (String) -> Unit = { erro ->
        coroutineScope.launch {
            snackbarHostState.showSnackbar(erro)
        }
    }

    LaunchedEffect(state.mensagemErro) {
        state.mensagemErro?.let { erro ->
            snackbarHostState.showSnackbar(erro)
            viewModel.limparMensagemErro()
        }
    }

    val solicitarSaidaParaHome: () -> Unit = {
        if (!state.salvando && !state.gerandoPdf) {
            if (state.possuiAlteracoesOuProgresso) {
                mostrarDialogoConfirmarSaida = true
            } else {
                onBackToHome()
            }
        }
    }

    val handleVoltar = {
        if (!viewModel.passoAnterior()) {
            solicitarSaidaParaHome()
        }
    }

    BackHandler(onBack = handleVoltar)

    Box(modifier = Modifier.fillMaxSize()) {
        OrcamentoScreenContent(
            state = state,
            onBackClick = handleVoltar,
            onHomeClick = solicitarSaidaParaHome,
            onVoltarPasso = handleVoltar,
            onStepClick = viewModel::irParaPasso,
            onProximoClick = viewModel::proximoPasso,
            onSalvarOrcamento = {
                viewModel.salvarOrcamento(onSucesso = { onBackToHome() })
            },
            onGerarPdf = {
                viewModel.salvarEGerarPdf { pdfGerado ->
                    CompartilhamentoPdfHelper.enviarOuSelecionarWhatsApp(
                        context = context,
                        pdf = pdfGerado,
                        onSolicitarEscolha = { opcoes ->
                            dialogoWhatsApp = pdfGerado to opcoes
                        },
                        onErro = mostrarErro,
                    )
                }
            },
            onUpdateCliente = viewModel::atualizarDadosCliente,
            onUpdateModelo = viewModel::atualizarModeloAcabamento,
            onUpdateNumeroPecas = viewModel::atualizarNumeroPecas,
            onUpdateDimensaoPeca = viewModel::atualizarDimensaoPeca,
            onUpdateItensSubstituidos = viewModel::atualizarItensSubstituidos,
            onUpdateQuantidadeMaterial = viewModel::atualizarQuantidadeItemMaterial,
            onRecalcularMateriais = viewModel::recalcularMateriaisAutomaticamente,
            onUpdateParametrosFinanceiros = viewModel::atualizarParametrosFinanceiros,
            onUpdateValorArredondado = viewModel::atualizarValorArredondado,
        )

        if (mostrarDialogoConfirmarSaida) {
            DialogoConfirmarSaidaOrcamento(
                modoEdicao = state.modoEdicao,
                onConfirmarSaida = {
                    mostrarDialogoConfirmarSaida = false
                    onBackToHome()
                },
                onContinuarEditando = {
                    mostrarDialogoConfirmarSaida = false
                },
            )
        }

        dialogoWhatsApp?.let { (pdfGerado, opcoes) ->
            DialogoEscolhaWhatsApp(
                opcoes = opcoes,
                onSelecionarWhatsApp = { opcao ->
                    dialogoWhatsApp = null
                    CompartilhamentoPdfHelper.enviarParaPacote(
                        context = context,
                        pdf = pdfGerado,
                        pacoteDestino = opcao.pacote,
                        onErro = mostrarErro,
                    )
                },
                onCompartilharOutros = {
                    dialogoWhatsApp = null
                    CompartilhamentoPdfHelper.enviarParaPacote(
                        context = context,
                        pdf = pdfGerado,
                        pacoteDestino = null,
                        onErro = mostrarErro,
                    )
                },
                onDismiss = { dialogoWhatsApp = null },
            )
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 76.dp),
        )
    }
}

@Composable
private fun DialogoConfirmarSaidaOrcamento(
    modoEdicao: Boolean,
    onConfirmarSaida: () -> Unit,
    onContinuarEditando: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onContinuarEditando,
        containerColor = SurfaceWhite,
        title = {
            Text(
                text = "Sair sem salvar?",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
            )
        },
        text = {
            Text(
                text = if (modoEdicao) {
                    "As alterações feitas neste orçamento serão descartadas se você voltar para a tela inicial agora."
                } else {
                    "Os dados preenchidos neste orçamento serão descartados se você voltar para a tela inicial agora."
                },
                fontSize = 13.sp,
                color = TextSecondary,
                lineHeight = 19.sp,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmarSaida,
                shape = RoundedCornerShape(6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryBlack,
                    contentColor = SurfaceWhite,
                ),
            ) {
                Text(
                    text = "Sair sem salvar",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onContinuarEditando,
                shape = RoundedCornerShape(6.dp),
                border = BorderStroke(1.dp, BorderDark),
            ) {
                Text(
                    text = "Continuar editando",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
            }
        },
    )
}

@Composable
fun OrcamentoScreenContent(
    state: OrcamentoUiState,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    onVoltarPasso: () -> Unit,
    onStepClick: (Int) -> Unit,
    onProximoClick: () -> Unit,
    onSalvarOrcamento: () -> Unit,
    onGerarPdf: () -> Unit,
    onUpdateCliente: (String, String, String, String, TipoServico) -> Unit,
    onUpdateModelo: (ModeloSofa, Boolean, String, TecidoOpcaoUi?, String) -> Unit,
    onUpdateNumeroPecas: (String) -> Unit,
    onUpdateDimensaoPeca: (Int, String, String, String) -> Unit,
    onUpdateItensSubstituidos: (Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onUpdateQuantidadeMaterial: (Int, String) -> Unit,
    onRecalcularMateriais: () -> Unit,
    onUpdateParametrosFinanceiros: (String, String, String, String) -> Unit,
    onUpdateValorArredondado: (String) -> Unit,
) {
    val tituloTopo = if (state.modoEdicao) "Editar orçamento" else "Novo orçamento"
    val subtituloTopo =
        "${state.numeroOrcamento} • ${state.nomeCliente.ifBlank { "Cliente" }} • ${state.tipoServico.tituloExibicao}"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundGray)
            // Reserva a área do teclado (edge-to-edge) para nenhum input ficar escondido atrás dele.
            .imePadding(),
    ) {
        ScreenTopBar(
            title = tituloTopo,
            subtitle = subtituloTopo,
            onBackClick = onBackClick,
            trailingContent = {
                IconButton(
                    onClick = onHomeClick,
                    modifier = Modifier.size(40.dp),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_logo_estofados),
                        contentDescription = "Voltar para a tela inicial",
                        tint = PrimaryBlack,
                        modifier = Modifier.size(width = 26.dp, height = 20.dp),
                    )
                }
            },
        )

        StepperHeader(
            currentStep = state.passoAtual,
            onStepClick = onStepClick,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            when (state.passoAtual) {
                1 -> PassoClienteContent(
                    state = state,
                    onUpdateCliente = onUpdateCliente,
                )
                2 -> PassoModeloContent(
                    state = state,
                    onUpdateModelo = onUpdateModelo,
                    onUpdateNumeroPecas = onUpdateNumeroPecas,
                )
                3 -> PassoPecasContent(
                    state = state,
                    onUpdateDimensaoPeca = onUpdateDimensaoPeca,
                    onProximoClick = onProximoClick,
                )
                4 -> PassoMateriaisContent(
                    state = state,
                    onUpdateQuantidadeMaterial = onUpdateQuantidadeMaterial,
                    onUpdateItensSubstituidos = onUpdateItensSubstituidos,
                    onRecalcularMateriais = onRecalcularMateriais,
                    onUpdateParametrosFinanceiros = onUpdateParametrosFinanceiros,
                    onProximoClick = onProximoClick,
                )
                5 -> PassoResumoContent(
                    state = state,
                    onUpdateValorArredondado = onUpdateValorArredondado,
                )
            }
        }

        when (state.passoAtual) {
            1 -> BottomActionButtons(
                primaryText = "Próximo",
                onPrimaryClick = onProximoClick,
            )
            in 2..4 -> BottomActionButtons(
                primaryText = "Próximo",
                onPrimaryClick = onProximoClick,
                secondaryText = "Voltar",
                onSecondaryClick = onVoltarPasso,
                secondaryOnRight = false,
            )
            5 -> BottomActionButtons(
                primaryText = if (state.salvando) "Salvando..." else "Salvar Orçamento",
                onPrimaryClick = onSalvarOrcamento,
                secondaryText = if (state.gerandoPdf) "Gerando PDF..." else "Gerar PDF",
                onSecondaryClick = onGerarPdf,
                secondaryOnRight = true,
            )
        }
    }
}

@Composable
private fun PassoClienteContent(
    state: OrcamentoUiState,
    onUpdateCliente: (String, String, String, String, TipoServico) -> Unit,
) {
    val context = LocalContext.current
    val abrirSeletorData = {
        val calendario = Calendar.getInstance()
        Formatadores.parseDataParaTimestamp(state.dataEntrega)?.let { timestamp ->
            calendario.timeInMillis = timestamp
        }
        DatePickerDialog(
            context,
            { _, ano, mesZeroBased, dia ->
                val dataDigitos = String.format(
                    Locale.US,
                    "%02d%02d%04d",
                    dia,
                    mesZeroBased + 1,
                    ano,
                )
                onUpdateCliente(
                    state.nomeCliente,
                    state.telefone,
                    dataDigitos,
                    state.observacoes,
                    state.tipoServico,
                )
            },
            calendario.get(Calendar.YEAR),
            calendario.get(Calendar.MONTH),
            calendario.get(Calendar.DAY_OF_MONTH),
        ).show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Dados do cliente",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
        )

        OrcaTextField(
            label = "Nome",
            value = state.nomeCliente,
            onValueChange = {
                onUpdateCliente(it, state.telefone, state.dataEntrega, state.observacoes, state.tipoServico)
            },
            placeholder = "Ex.: Ana Souza",
            imeAction = ImeAction.Next,
        )

        OrcaTextField(
            label = "Telefone",
            value = state.telefone,
            onValueChange = {
                onUpdateCliente(state.nomeCliente, it, state.dataEntrega, state.observacoes, state.tipoServico)
            },
            placeholder = "(00)00000-0000",
            keyboardType = KeyboardType.Phone,
            visualTransformation = TelefoneVisualTransformation(),
            inputFilter = { Formatadores.somenteDigitos(it).take(11) },
            imeAction = ImeAction.Next,
        )

        OrcaTextField(
            label = "Data de entrega",
            value = state.dataEntrega,
            onValueChange = {
                onUpdateCliente(state.nomeCliente, state.telefone, it, state.observacoes, state.tipoServico)
            },
            placeholder = "dd/mm/aaaa",
            keyboardType = KeyboardType.Number,
            visualTransformation = DataVisualTransformation(),
            inputFilter = { Formatadores.somenteDigitos(it).take(8) },
            trailingIcon = {
                IconButton(
                    onClick = abrirSeletorData,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = AppIcons.Calendar,
                        contentDescription = "Selecionar data de entrega",
                        tint = PrimaryBlack,
                        modifier = Modifier.size(18.dp),
                    )
                }
            },
            imeAction = ImeAction.Next,
        )

        OrcaTextField(
            label = "Obs.",
            value = state.observacoes,
            onValueChange = {
                onUpdateCliente(state.nomeCliente, state.telefone, state.dataEntrega, it, state.tipoServico)
            },
            placeholder = "Detalhes combinados com o cliente",
            singleLine = false,
            minHeight = 68.dp,
        )

        Column {
            Text(
                text = "Tipo de serviço *",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .border(1.dp, BorderDark, RoundedCornerShape(6.dp)),
            ) {
                val isReforma = state.tipoServico == TipoServico.REFORMA
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(if (isReforma) PrimaryBlack else SurfaceWhite)
                        .clickable {
                            onUpdateCliente(
                                state.nomeCliente,
                                state.telefone,
                                state.dataEntrega,
                                state.observacoes,
                                TipoServico.REFORMA,
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (isReforma) "✓ Reforma" else "Reforma",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isReforma) SurfaceWhite else TextPrimary,
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .background(if (!isReforma) PrimaryBlack else SurfaceWhite)
                        .clickable {
                            onUpdateCliente(
                                state.nomeCliente,
                                state.telefone,
                                state.dataEntrega,
                                state.observacoes,
                                TipoServico.SOFA_NOVO,
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (!isReforma) "✓ Sofá Novo" else "Sofá Novo",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (!isReforma) SurfaceWhite else TextPrimary,
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "* Selecione uma opção para continuar.",
                fontSize = 11.sp,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun PassoModeloContent(
    state: OrcamentoUiState,
    onUpdateModelo: (ModeloSofa, Boolean, String, TecidoOpcaoUi?, String) -> Unit,
    onUpdateNumeroPecas: (String) -> Unit,
) {
    val cores = listOf("Cinza", "Bege", "Marrom", "Preto", "Azul Marinho", "Terracota")
    val opcoesTecidoRotulos = state.tecidosDisponiveis.map { it.rotuloDropdown }
    val rotuloTecidoAtual = state.tecidoSelecionado?.rotuloDropdown ?: "Selecione um tecido"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column {
            Text(
                text = "Modelo e acabamento",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (state.tipoServico == TipoServico.REFORMA) {
                    "Selecione o modelo do sofá a reformar."
                } else {
                    "Selecione o modelo do sofá a fabricar."
                },
                fontSize = 12.sp,
                color = TextSecondary,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ModeloSofa.entries.forEach { modelo ->
                val selecionado = state.modeloSofa == modelo
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (selecionado) CardSelectedGray else SurfaceWhite,
                    border = BorderStroke(
                        width = if (selecionado) 1.5.dp else 1.dp,
                        color = if (selecionado) BorderDark else BorderGray,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(106.dp)
                        .clickable {
                            onUpdateModelo(
                                modelo,
                                state.possuiAlmofadas,
                                state.qtdAlmofadas,
                                state.tecidoSelecionado,
                                state.corSelecionada,
                            )
                        },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (selecionado) 1.5.dp else 1.dp,
                                    color = if (selecionado) PrimaryBlack else TextMuted,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selecionado) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(PrimaryBlack),
                                )
                            }
                        }

                        Column {
                            Text(
                                text = modelo.tituloCurto,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = modelo.descricaoCurta,
                                fontSize = 11.sp,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }
        }

        OrcaTextField(
            label = "Número de peças",
            value = state.numeroPecas,
            onValueChange = onUpdateNumeroPecas,
            keyboardType = KeyboardType.Number,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Almofadas?",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable {
                        onUpdateModelo(
                            state.modeloSofa,
                            !state.possuiAlmofadas,
                            state.qtdAlmofadas,
                            state.tecidoSelecionado,
                            state.corSelecionada,
                        )
                    },
                ) {
                    CustomSwitch(
                        checked = state.possuiAlmofadas,
                        onCheckedChange = {
                            onUpdateModelo(
                                state.modeloSofa,
                                it,
                                state.qtdAlmofadas,
                                state.tecidoSelecionado,
                                state.corSelecionada,
                            )
                        },
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (state.possuiAlmofadas) "Sim" else "Não",
                        fontSize = 13.sp,
                        color = TextPrimary,
                    )
                }
            }

            if (state.possuiAlmofadas) {
                OrcaTextField(
                    label = "Qtd. de Almofadas",
                    value = state.qtdAlmofadas,
                    onValueChange = {
                        onUpdateModelo(
                            state.modeloSofa,
                            state.possuiAlmofadas,
                            it,
                            state.tecidoSelecionado,
                            state.corSelecionada,
                        )
                    },
                    placeholder = "0",
                    suffix = "un.",
                    keyboardType = KeyboardType.Number,
                    modifier = Modifier.width(140.dp),
                )
            }
        }

        OrcaDropdownField(
            label = "Tecido",
            selectedValue = rotuloTecidoAtual,
            options = opcoesTecidoRotulos,
            onOptionSelected = { rotuloEscolhido ->
                val tecidoEscolhido = state.tecidosDisponiveis
                    .firstOrNull { it.rotuloDropdown == rotuloEscolhido }
                onUpdateModelo(
                    state.modeloSofa,
                    state.possuiAlmofadas,
                    state.qtdAlmofadas,
                    tecidoEscolhido,
                    state.corSelecionada,
                )
            },
        )

        OrcaDropdownField(
            label = "Cor",
            selectedValue = state.corSelecionada,
            options = cores,
            onOptionSelected = {
                onUpdateModelo(
                    state.modeloSofa,
                    state.possuiAlmofadas,
                    state.qtdAlmofadas,
                    state.tecidoSelecionado,
                    it,
                )
            },
        )
    }
}

@Composable
private fun CustomSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Box(
        modifier = Modifier
            .width(42.dp)
            .height(24.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (checked) PrimaryBlack else BorderGray)
            .clickable { onCheckedChange(!checked) }
            .padding(3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(SurfaceWhite),
        )
    }
}

@Composable
private fun PassoPecasContent(
    state: OrcamentoUiState,
    onUpdateDimensaoPeca: (Int, String, String, String) -> Unit,
    onProximoClick: () -> Unit,
) {
    val totalPecas = state.dimensoesPecas.size.coerceAtLeast(1)
    val indicePeca = state.subPassoPeca.coerceIn(0, totalPecas - 1)
    val peca = state.dimensoesPecas.getOrNull(indicePeca) ?: DimensaoPecaUi()

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    // Passo-a-passo automático por peça: ao avançar, o teclado abre automaticamente no próximo campo.
    LaunchedEffect(indicePeca) {
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Peças",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (totalPecas > 1) {
                        "Informe as medidas individuais de cada peça com o sofá fechado."
                    } else {
                        "Informe as medidas totais com o sofá fechado."
                    },
                    fontSize = 12.sp,
                    color = TextSecondary,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            // Indicador do passo-a-passo automático: Peça N de M
            Text(
                text = "Peça ${indicePeca + 1} de $totalPecas",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary,
            )
        }

        // Uma peça por tela; medidas L • P • A lado a lado para a Altura não ficar sob o teclado.
        key(indicePeca) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OrcaTextField(
                    label = "L • Largura",
                    value = peca.larguraCm,
                    onValueChange = { onUpdateDimensaoPeca(indicePeca, it, peca.profundidadeCm, peca.alturaCm) },
                    placeholder = "0",
                    suffix = "cm",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                    focusRequester = focusRequester,
                    imeAction = ImeAction.Next,
                )
                OrcaTextField(
                    label = "P • Profund.",
                    value = peca.profundidadeCm,
                    onValueChange = { onUpdateDimensaoPeca(indicePeca, peca.larguraCm, it, peca.alturaCm) },
                    placeholder = "0",
                    suffix = "cm",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                    imeAction = ImeAction.Next,
                )
                OrcaTextField(
                    label = "A • Altura",
                    value = peca.alturaCm,
                    onValueChange = { onUpdateDimensaoPeca(indicePeca, peca.larguraCm, peca.profundidadeCm, it) },
                    placeholder = "0",
                    suffix = "cm",
                    keyboardType = KeyboardType.Decimal,
                    modifier = Modifier.weight(1f),
                    imeAction = if (indicePeca < totalPecas - 1) ImeAction.Next else ImeAction.Done,
                    onImeAction = onProximoClick,
                )
            }
        }
    }
}

@Composable
private fun OrcaCheckboxRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(if (checked) PrimaryBlack else SurfaceWhite)
                .border(
                    width = 1.dp,
                    color = if (checked) PrimaryBlack else BorderGray,
                    shape = RoundedCornerShape(4.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) {
                Icon(
                    imageVector = AppIcons.Check,
                    contentDescription = null,
                    tint = SurfaceWhite,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            fontSize = 14.sp,
            color = TextPrimary,
        )
    }
}

@Composable
private fun PassoMateriaisContent(
    state: OrcamentoUiState,
    onUpdateQuantidadeMaterial: (Int, String) -> Unit,
    onUpdateItensSubstituidos: (Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
    onRecalcularMateriais: () -> Unit,
    onUpdateParametrosFinanceiros: (String, String, String, String) -> Unit,
    onProximoClick: () -> Unit,
) {
    val isReforma = state.tipoServico == TipoServico.REFORMA

    // Sequência automática de sub-passos (um input por tela), montada pelo ViewModel.
    val subPassos = remember(
        state.itensMateriais,
        state.tipoServico,
        state.substituirTecido,
        state.substituirFibra,
        state.substituirEspuma,
        state.substituirPercinta,
        state.substituirMadeira,
        state.substituirChapas,
        state.substituirMolas,
        state.substituirPes,
    ) {
        montarSubPassosMateriais(state)
    }
    val totalSubPassos = subPassos.size.coerceAtLeast(1)
    val subPassoAtual = state.subPassoMateriais.coerceIn(0, totalSubPassos - 1)
    val subPasso = subPassos.getOrNull(subPassoAtual)

    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val subPassoComTeclado = subPasso != null && subPasso !is SubPassoMateriais.OQueSeraSubstituido

    // Passo-a-passo automático: ao avançar, o próximo input recebe foco e o teclado abre automaticamente.
    LaunchedEffect(subPassoAtual, subPasso) {
        if (subPassoComTeclado) {
            runCatching { focusRequester.requestFocus() }
            keyboardController?.show()
        } else {
            keyboardController?.hide()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Materiais",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
            )
            Text(
                text = "Recalcular",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextSecondary,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier.clickable { onRecalcularMateriais() },
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Indicador do passo-a-passo automático: Passo-a-passo N de M
        Text(
            text = "Passo-a-passo ${subPassoAtual + 1} de $totalSubPassos",
            fontSize = 12.sp,
            color = TextSecondary,
        )

        Spacer(modifier = Modifier.height(12.dp))

        key(subPasso) {
            when (subPasso) {
                // Em reformas, o checklist vem primeiro para filtrar quais materiais serão perguntados.
                SubPassoMateriais.OQueSeraSubstituido -> if (isReforma) {
                    OQueSeraSubstituidoStep(
                        state = state,
                        onUpdateItensSubstituidos = onUpdateItensSubstituidos,
                    )
                }

                is SubPassoMateriais.QuantidadeMaterial -> {
                    val itemUi = state.itensMateriais.getOrNull(subPasso.indiceMaterial)
                    if (itemUi != null) {
                        val item = itemUi.item
                        val subtituloPreco =
                            "${Formatadores.formatarMoeda(item.precoUnitarioSnapshot)}/${item.unidade}"
                        val custoTexto = if (item.custoTotal > 0.0) {
                            Formatadores.formatarValorSemSimbolo(item.custoTotal)
                        } else {
                            "--"
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SurfaceWhite,
                            border = BorderStroke(1.dp, BorderGray),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Column {
                                    Text(
                                        text = item.descricao,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = subtituloPreco,
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                    )
                                }
                                OrcaTextField(
                                    label = "Quantidade",
                                    value = itemUi.quantidadeTexto,
                                    onValueChange = { novoTexto ->
                                        onUpdateQuantidadeMaterial(subPasso.indiceMaterial, novoTexto)
                                    },
                                    suffix = item.unidade,
                                    keyboardType = KeyboardType.Decimal,
                                    modifier = Modifier.fillMaxWidth(),
                                    focusRequester = focusRequester,
                                    imeAction = ImeAction.Next,
                                    onImeAction = onProximoClick,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Custo (R$)",
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                    )
                                    Text(
                                        text = custoTexto,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextPrimary,
                                    )
                                }
                            }
                        }
                    }
                }

                SubPassoMateriais.DiasTrabalhados -> CampoUnicoMaterial(
                    titulo = "Dias trabalhados",
                    label = "Dias Trab",
                    valor = state.diasTrabalhados,
                    suffix = "dias",
                    focusRequester = focusRequester,
                    onImeAction = onProximoClick,
                    onValorChange = { novo ->
                        onUpdateParametrosFinanceiros(
                            state.margemMateriaisExtras,
                            novo,
                            state.valorDiaria,
                            state.valorFrete,
                        )
                    },
                )

                SubPassoMateriais.ValorDiaria -> CampoUnicoMaterial(
                    titulo = "Valor Diária",
                    label = "Valor Diária (R$)",
                    valor = state.valorDiaria,
                    focusRequester = focusRequester,
                    onImeAction = onProximoClick,
                    onValorChange = { novo ->
                        onUpdateParametrosFinanceiros(
                            state.margemMateriaisExtras,
                            state.diasTrabalhados,
                            novo,
                            state.valorFrete,
                        )
                    },
                )

                SubPassoMateriais.Frete -> CampoUnicoMaterial(
                    titulo = "Frete",
                    label = "Frete (R$)",
                    valor = state.valorFrete,
                    focusRequester = focusRequester,
                    onImeAction = onProximoClick,
                    onValorChange = { novo ->
                        onUpdateParametrosFinanceiros(
                            state.margemMateriaisExtras,
                            state.diasTrabalhados,
                            state.valorDiaria,
                            novo,
                        )
                    },
                )

                SubPassoMateriais.MargemMateriais -> CampoUnicoMaterial(
                    titulo = "Margem de materiais",
                    label = "Margem de materiais extras (%)",
                    valor = state.margemMateriaisExtras,
                    suffix = "%",
                    focusRequester = focusRequester,
                    onImeAction = onProximoClick,
                    onValorChange = { novo ->
                        onUpdateParametrosFinanceiros(
                            novo,
                            state.diasTrabalhados,
                            state.valorDiaria,
                            state.valorFrete,
                        )
                    },
                )

                null -> Unit
            }
        }
    }
}

/** Campo numérico único de um sub-passo da Etapa 4, com foco e teclado automáticos. */
@Composable
private fun CampoUnicoMaterial(
    titulo: String,
    label: String,
    valor: String,
    suffix: String? = null,
    focusRequester: FocusRequester,
    onImeAction: () -> Unit,
    onValorChange: (String) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = titulo,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
        )
        Spacer(modifier = Modifier.height(10.dp))
        OrcaTextField(
            label = label,
            value = valor,
            onValueChange = onValorChange,
            suffix = suffix,
            keyboardType = KeyboardType.Decimal,
            modifier = Modifier.fillMaxWidth(),
            focusRequester = focusRequester,
            imeAction = ImeAction.Next,
            onImeAction = onImeAction,
        )
    }
}

/** Primeiro sub-passo da Etapa 4 em reformas: seleciona quais materiais serão substituídos. */
@Composable
private fun OQueSeraSubstituidoStep(
    state: OrcamentoUiState,
    onUpdateItensSubstituidos: (Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean, Boolean) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderGray),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "O que será substituído?",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                )
                StatusBadge(text = state.tipoServico.tituloExibicao)
            }

            Text(
                text = "Marque os materiais que serão trocados nesta reforma. A seguir, perguntaremos apenas sobre os itens selecionados.",
                fontSize = 12.sp,
                color = TextSecondary,
                lineHeight = 16.sp,
            )

            OrcaCheckboxRow(
                label = "Tecido",
                checked = state.substituirTecido,
                onCheckedChange = {
                    onUpdateItensSubstituidos(
                        it,
                        state.substituirFibra,
                        state.substituirEspuma,
                        state.substituirPercinta,
                        state.substituirMadeira,
                        state.substituirChapas,
                        state.substituirMolas,
                        state.substituirPes,
                    )
                },
            )
            OrcaCheckboxRow(
                label = "Fibra siliconada",
                checked = state.substituirFibra,
                onCheckedChange = {
                    onUpdateItensSubstituidos(
                        state.substituirTecido,
                        it,
                        state.substituirEspuma,
                        state.substituirPercinta,
                        state.substituirMadeira,
                        state.substituirChapas,
                        state.substituirMolas,
                        state.substituirPes,
                    )
                },
            )
            OrcaCheckboxRow(
                label = "Espuma",
                checked = state.substituirEspuma,
                onCheckedChange = {
                    onUpdateItensSubstituidos(
                        state.substituirTecido,
                        state.substituirFibra,
                        it,
                        state.substituirPercinta,
                        state.substituirMadeira,
                        state.substituirChapas,
                        state.substituirMolas,
                        state.substituirPes,
                    )
                },
            )
            OrcaCheckboxRow(
                label = "Percinta",
                checked = state.substituirPercinta,
                onCheckedChange = {
                    onUpdateItensSubstituidos(
                        state.substituirTecido,
                        state.substituirFibra,
                        state.substituirEspuma,
                        it,
                        state.substituirMadeira,
                        state.substituirChapas,
                        state.substituirMolas,
                        state.substituirPes,
                    )
                },
            )
            OrcaCheckboxRow(
                label = "Madeira",
                checked = state.substituirMadeira,
                onCheckedChange = {
                    onUpdateItensSubstituidos(
                        state.substituirTecido,
                        state.substituirFibra,
                        state.substituirEspuma,
                        state.substituirPercinta,
                        it,
                        state.substituirChapas,
                        state.substituirMolas,
                        state.substituirPes,
                    )
                },
            )
            OrcaCheckboxRow(
                label = "Chapas",
                checked = state.substituirChapas,
                onCheckedChange = {
                    onUpdateItensSubstituidos(
                        state.substituirTecido,
                        state.substituirFibra,
                        state.substituirEspuma,
                        state.substituirPercinta,
                        state.substituirMadeira,
                        it,
                        state.substituirMolas,
                        state.substituirPes,
                    )
                },
            )
            OrcaCheckboxRow(
                label = "Molas",
                checked = state.substituirMolas,
                onCheckedChange = {
                    onUpdateItensSubstituidos(
                        state.substituirTecido,
                        state.substituirFibra,
                        state.substituirEspuma,
                        state.substituirPercinta,
                        state.substituirMadeira,
                        state.substituirChapas,
                        it,
                        state.substituirPes,
                    )
                },
            )
            OrcaCheckboxRow(
                label = "Pés",
                checked = state.substituirPes,
                onCheckedChange = {
                    onUpdateItensSubstituidos(
                        state.substituirTecido,
                        state.substituirFibra,
                        state.substituirEspuma,
                        state.substituirPercinta,
                        state.substituirMadeira,
                        state.substituirChapas,
                        state.substituirMolas,
                        it,
                    )
                },
            )

            Text(
                text = "Itens desmarcados permanecem zerados e são pulados nas próximas telas.",
                fontSize = 11.sp,
                color = TextSecondary,
                lineHeight = 15.sp,
            )
        }
    }
}

@Composable
private fun PassoResumoContent(
    state: OrcamentoUiState,
    onUpdateValorArredondado: (String) -> Unit,
) {
    val resumo = state.resumoFinanceiro
    val dataEntregaFormatada = Formatadores.formatarDataEntrada(state.dataEntrega)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Resumo do orçamento",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextPrimary,
        )

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val resumoDimensoes = if (state.dimensoesPecas.size == 1) {
                val peca = state.dimensoesPecas.first()
                "${peca.larguraCm.ifBlank { "-" }} × ${peca.profundidadeCm.ifBlank { "-" }} × ${peca.alturaCm.ifBlank { "-" }} cm"
            } else {
                val somaLarguraCm = state.dimensoesPecas.sumOf { Formatadores.parseNumeroPtBr(it.larguraCm) }
                "${state.dimensoesPecas.size} peças (${Formatadores.formatarQuantidade(somaLarguraCm)} cm total)"
            }
            val tecidoTexto = listOfNotNull(
                state.tecidoSelecionado?.nome?.takeIf { it.isNotBlank() },
                state.corSelecionada.lowercase().takeIf { it.isNotBlank() },
            ).joinToString(" ").ifBlank { "Tecido não selecionado" }
            val almofadasTexto = if (state.possuiAlmofadas) {
                "${state.qtdAlmofadas.ifBlank { "0" }} almofadas"
            } else {
                "sem almofadas"
            }

            Text(
                text = "${state.nomeCliente.ifBlank { "Cliente" }} • ${state.modeloSofa.tituloCurto} • ${state.tipoServico.tituloExibicao}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
            )
            Text(
                text = "$resumoDimensoes • $tecidoTexto • $almofadasTexto",
                fontSize = 12.sp,
                color = TextSecondary,
            )
            Text(
                text = "Entrega: ${dataEntregaFormatada.ifBlank { "Não informada" }}",
                fontSize = 12.sp,
                color = TextSecondary,
            )
        }

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, BorderGray),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                ResumoLinhaCusto(
                    label = "Materiais",
                    valor = Formatadores.formatarMoeda(resumo.subtotalMateriais),
                )
                ResumoLinhaCusto(
                    label = if (resumo.acrescimoMateriaisExtras > 0.0) {
                        "Materiais extras (com arredondamento)"
                    } else {
                        "Margem Extras (${Formatadores.formatarQuantidade(resumo.margemExtrasPercentual)}%)"
                    },
                    valor = Formatadores.formatarMoeda(resumo.valorMateriaisExtrasEfetivo),
                )
                ResumoLinhaCusto(
                    label = "Mão de obra (${Formatadores.formatarQuantidade(resumo.diasTrabalhados)} × ${Formatadores.formatarMoeda(resumo.valorDiaria)})",
                    valor = Formatadores.formatarMoeda(resumo.totalMaoDeObra),
                )
                ResumoLinhaCusto(
                    label = "Frete",
                    valor = Formatadores.formatarMoeda(resumo.custoFrete),
                )

                HorizontalDivider(
                    color = DividerLight,
                    thickness = 1.dp,
                    modifier = Modifier.padding(vertical = 4.dp),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Valor Sugerido",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                    Text(
                        text = Formatadores.formatarMoeda(resumo.totalCalculado),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OrcaTextField(
                label = "Arredondar? (R$)",
                value = state.valorArredondado,
                onValueChange = onUpdateValorArredondado,
                placeholder = Formatadores.formatarValorSemSimbolo(resumo.totalCalculado),
                keyboardType = KeyboardType.Decimal,
            )

            val textoArredondamento = when {
                resumo.descontoArredondamentoValor > 0.0 -> {
                    "Abaixo do sugerido: desconto de ${Formatadores.formatarQuantidade(resumo.descontoArredondamentoPercentual)}% " +
                        "(- ${Formatadores.formatarMoeda(resumo.descontoArredondamentoValor)}) será exibido no PDF."
                }
                resumo.acrescimoMateriaisExtras > 0.0 -> {
                    "Acima do sugerido: + ${Formatadores.formatarMoeda(resumo.acrescimoMateriaisExtras)} " +
                        "aplicado diretamente em Materiais Extras (${Formatadores.formatarMoeda(resumo.valorMateriaisExtrasEfetivo)}) no PDF."
                }
                else -> {
                    "Deixe em branco para manter o valor sugerido (${Formatadores.formatarMoeda(resumo.totalCalculado)})."
                }
            }
            Text(
                text = textoArredondamento,
                fontSize = 11.sp,
                color = TextSecondary,
                lineHeight = 15.sp,
            )
        }

        Surface(
            shape = RoundedCornerShape(6.dp),
            color = BadgeBackground,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Valor a salvar",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Text(
                    text = Formatadores.formatarMoeda(resumo.valorFinalSalvo),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                )
            }
        }
    }
}

@Composable
private fun ResumoLinhaCusto(label: String, valor: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = TextSecondary,
        )
        Text(
            text = valor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
        )
    }
}

private fun estadoPreview(passo: Int): OrcamentoUiState {
    val linho = TecidoOpcaoUi(1L, "Linho", 45.0, "m")
    return OrcamentoUiState(
        passoAtual = passo,
        numeroOrcamento = "#024",
        nomeCliente = "Ana Souza",
        telefone = "11987654321",
        dataEntrega = "20112026",
        observacoes = "Reformar assentos e trocar o tecido.",
        tipoServico = TipoServico.REFORMA,
        modeloSofa = ModeloSofa.RETRATIL,
        numeroPecas = "1",
        possuiAlmofadas = true,
        qtdAlmofadas = "4",
        tecidosDisponiveis = listOf(linho),
        tecidoSelecionado = linho,
        corSelecionada = "Cinza",
        dimensoesPecas = listOf(DimensaoPecaUi("220", "95", "90")),
        substituirTecido = true,
        substituirFibra = true,
        substituirMadeira = true,
        substituirEspuma = true,
        substituirPercinta = true,
        itensMateriais = listOf(
            ItemMaterialUi(
                ItemMaterialOrcamento(
                    categoria = CategoriaMaterial.TECIDO,
                    chaveMaterial = "TECIDO",
                    descricao = "Tecido: Linho / Cor: Cinza",
                    unidade = "m",
                    precoUnitarioSnapshot = 45.0,
                    quantidade = 15.0,
                    custoTotal = 675.0,
                ),
                quantidadeTexto = "15",
            ),
            ItemMaterialUi(
                ItemMaterialOrcamento(
                    categoria = CategoriaMaterial.FIBRA,
                    chaveMaterial = "FIBRA",
                    descricao = "Fibra siliconada",
                    unidade = "kg",
                    precoUnitarioSnapshot = 28.0,
                    quantidade = 8.0,
                    custoTotal = 224.0,
                ),
                quantidadeTexto = "8",
            ),
        ),
        margemMateriaisExtras = "10",
        diasTrabalhados = "3",
        valorDiaria = "200,00",
        valorFrete = "120,00",
        valorArredondado = "1650,00",
        resumoFinanceiro = ResumoFinanceiro(
            subtotalMateriais = 899.0,
            margemExtrasPercentual = 10.0,
            valorMargemExtras = 89.9,
            valorDiaria = 200.0,
            diasTrabalhados = 3.0,
            totalMaoDeObra = 600.0,
            custoFrete = 120.0,
            totalCalculado = 1708.9,
            valorSobrescritoManual = 1650.0,
            valorFinalSalvo = 1650.0,
        ),
    )
}

@Preview(showBackground = true, heightDp = 840)
@Composable
private fun Passo4MateriaisPreview() {
    OrcaConfortTheme {
        OrcamentoScreenContent(
            state = estadoPreview(4),
            onBackClick = {},
            onHomeClick = {},
            onVoltarPasso = {},
            onStepClick = {},
            onProximoClick = {},
            onSalvarOrcamento = {},
            onGerarPdf = {},
            onUpdateCliente = { _, _, _, _, _ -> },
            onUpdateModelo = { _, _, _, _, _ -> },
            onUpdateNumeroPecas = {},
            onUpdateDimensaoPeca = { _, _, _, _ -> },
            onUpdateItensSubstituidos = { _, _, _, _, _, _, _, _ -> },
            onUpdateQuantidadeMaterial = { _, _ -> },
            onRecalcularMateriais = {},
            onUpdateParametrosFinanceiros = { _, _, _, _ -> },
            onUpdateValorArredondado = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 840)
@Composable
private fun Passo5ResumoPreview() {
    OrcaConfortTheme {
        OrcamentoScreenContent(
            state = estadoPreview(5),
            onBackClick = {},
            onHomeClick = {},
            onVoltarPasso = {},
            onStepClick = {},
            onProximoClick = {},
            onSalvarOrcamento = {},
            onGerarPdf = {},
            onUpdateCliente = { _, _, _, _, _ -> },
            onUpdateModelo = { _, _, _, _, _ -> },
            onUpdateNumeroPecas = {},
            onUpdateDimensaoPeca = { _, _, _, _ -> },
            onUpdateItensSubstituidos = { _, _, _, _, _, _, _, _ -> },
            onUpdateQuantidadeMaterial = { _, _ -> },
            onRecalcularMateriais = {},
            onUpdateParametrosFinanceiros = { _, _, _, _ -> },
            onUpdateValorArredondado = {},
        )
    }
}
