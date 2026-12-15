package com.teqmed.teqruta.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.teqmed.teqruta.data.network.dto.ViajeApiDto
import com.teqmed.teqruta.ui.components.MetricSummaryCard
import com.teqmed.teqruta.ui.components.StatusChip
import com.teqmed.teqruta.ui.components.clearFocusOnTap
import com.teqmed.teqruta.ui.theme.ErrorRed
import com.teqmed.teqruta.ui.theme.InfoBlue
import com.teqmed.teqruta.ui.theme.SuccessGreen
import com.teqmed.teqruta.ui.theme.WarningYellow
import com.teqmed.teqruta.utils.FormatUtils
import com.teqmed.teqruta.utils.ValidationUtils
import com.teqmed.teqruta.viewmodel.ViajeViewModel
import java.time.YearMonth
import java.util.Locale

@Composable
fun TecnicoDashboard(viewModel: ViajeViewModel) {
    var selectedItem by remember { mutableIntStateOf(0) }
    val items = listOf("Viaje Actual", "Historial")
    val haptic = LocalHapticFeedback.current

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            AnimatedContent(
                targetState = selectedItem,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tecnico_tab"
            ) { tab ->
                if (tab == 0) {
                    ActiveTripScreen(viewModel)
                } else {
                    HistoryScreen(viewModel)
                }
            }
        }
        NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
            NavigationBarItem(
                icon = { Icon(Icons.Filled.DirectionsCar, contentDescription = "Viaje Actual") },
                label = { Text(items[0], fontWeight = FontWeight.Bold) },
                selected = selectedItem == 0,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    selectedItem = 0
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
            NavigationBarItem(
                icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Historial") },
                label = { Text(items[1], fontWeight = FontWeight.Bold) },
                selected = selectedItem == 1,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    selectedItem = 1
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    }
}

@Composable
fun JefeDashboard(viewModel: ViajeViewModel = androidx.lifecycle.viewmodel.compose.viewModel()) {
    val haptic = LocalHapticFeedback.current

    val pendientes by viewModel.viajesPendientesJefatura.collectAsState()
    val aprobados by viewModel.viajesAprobadosJefatura.collectAsState()
    val cargando by viewModel.jefaturaCargando.collectAsState()
    val error by viewModel.jefaturaError.collectAsState()

    LaunchedEffect(Unit) { viewModel.cargarViajesJefatura() }

    var selectedViajeForObserveDialog by remember { mutableStateOf<ViajeApiDto?>(null) }
    var selectedViajeForDetailModal by remember { mutableStateOf<ViajeApiDto?>(null) }
    var observeReasonText by remember { mutableStateOf("") }
    var observeError by remember { mutableStateOf<String?>(null) }
    var procesando by remember { mutableStateOf(false) }

    var resultTitle by remember { mutableStateOf("") }
    var resultMessage by remember { mutableStateOf("") }
    var resultIsError by remember { mutableStateOf(false) }
    var showResultPopup by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clearFocusOnTap()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Panel de Jefatura de Terreno",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Validación y control de kilometraje técnico",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = { viewModel.cargarViajesJefatura() }, enabled = !cargando) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Actualizar", style = MaterialTheme.typography.labelMedium)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricSummaryCard(
                title = "Por Aprobar",
                value = pendientes.size.toString(),
                subtitle = "Viajes pendientes",
                icon = Icons.Default.FactCheck,
                accentColor = WarningYellow,
                modifier = Modifier.weight(1f)
            )
            MetricSummaryCard(
                title = "Aprobados",
                value = aprobados.size.toString(),
                subtitle = "Conformes",
                icon = Icons.Outlined.CheckCircle,
                accentColor = SuccessGreen,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Viajes Pendientes de Validación",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))

        if (cargando) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Cargando viajes desde el servidor...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        error?.let { mensaje ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = mensaje,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = { viewModel.cargarViajesJefatura() }) {
                        Text("Reintentar")
                    }
                }
            }
        }

        if (!cargando && error == null && pendientes.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("No hay viajes pendientes de aprobación.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            pendientes.forEach { viaje ->
                val dist = if (viaje.distanciaDeclaradaKm > 0.0) {
                    viaje.distanciaDeclaradaKm
                } else {
                    (viaje.odometroFin - viaje.odometroInicio).coerceAtLeast(0).toDouble()
                }
                ElevatedCard(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                viaje.rutaSeleccionada,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            StatusChip("Pendiente", Icons.Outlined.HourglassEmpty, WarningYellow)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Técnico: ${viaje.tecnicoEmail}", style = MaterialTheme.typography.bodySmall)
                        Text("Vehículo: ${viaje.vehiculoPatente}", style = MaterialTheme.typography.bodySmall)
                        Text(
                            "Recorrido: ${FormatUtils.formatDecimal(dist)} km (${FormatUtils.formatNumber(viaje.odometroInicio)} → ${FormatUtils.formatNumber(viaje.odometroFin)} km)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Monto Peajes: ${FormatUtils.formatCurrency(viaje.totalMontoPeajes)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen
                        )
                        if (viaje.alertaDesviacion) {
                            Spacer(modifier = Modifier.height(4.dp))
                            StatusChip(
                                text = "Desviación ${FormatUtils.formatDecimal(viaje.desviacionPorcentaje ?: 0.0)}%",
                                icon = Icons.Default.Warning,
                                color = ErrorRed
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { selectedViajeForDetailModal = viaje },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Detalle", style = MaterialTheme.typography.labelMedium)
                            }

                            OutlinedButton(
                                onClick = {
                                    selectedViajeForObserveDialog = viaje
                                    observeReasonText = ""
                                    observeError = null
                                },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Observar", style = MaterialTheme.typography.labelMedium)
                            }

                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (!procesando) {
                                        procesando = true
                                        viewModel.actualizarAprobacion(viaje.uuid, "APROBADO") { resultado ->
                                            procesando = false
                                            resultado
                                                .onSuccess {
                                                    resultIsError = false
                                                    resultTitle = "Viaje Aprobado"
                                                    resultMessage = "El viaje de ${viaje.tecnicoEmail} quedó APROBADO en el servidor."
                                                    showResultPopup = true
                                                }
                                                .onFailure { errorAprobacion ->
                                                    resultIsError = true
                                                    resultTitle = "No se pudo aprobar"
                                                    resultMessage = errorAprobacion.message
                                                        ?: "No se pudo contactar al servidor."
                                                    showResultPopup = true
                                                }
                                        }
                                    }
                                },
                                enabled = !procesando,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Aprobar", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectedViajeForObserveDialog != null) {
        val viajeObservar = selectedViajeForObserveDialog!!
        AlertDialog(
            onDismissRequest = { if (!procesando) selectedViajeForObserveDialog = null },
            title = { Text("Observar Viaje") },
            text = {
                Column {
                    Text("Indique el motivo de la observación para el viaje de ${viajeObservar.tecnicoEmail}:")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = observeReasonText,
                        onValueChange = {
                            observeReasonText = it
                            observeError = ValidationUtils.validateObservacionJefe(it).errorMessage
                        },
                        label = { Text("Motivo / Discrepancia") },
                        isError = observeError != null,
                        supportingText = {
                            observeError?.let { Text(it) }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !procesando,
                    onClick = {
                        val validacion = ValidationUtils.validateObservacionJefe(observeReasonText)
                        if (!validacion.isValid) {
                            observeError = validacion.errorMessage
                            return@Button
                        }
                        procesando = true
                        viewModel.actualizarAprobacion(
                            viajeObservar.uuid,
                            "OBSERVADO",
                            observeReasonText.trim()
                        ) { resultado ->
                            procesando = false
                            resultado
                                .onSuccess { actualizado ->
                                    selectedViajeForObserveDialog = null
                                    observeReasonText = ""
                                    observeError = null
                                    resultIsError = false
                                    resultTitle = "Viaje Observado"
                                    resultMessage = "El viaje de ${actualizado.tecnicoEmail} quedó OBSERVADO en el servidor con la observación: \"${actualizado.observacionJefe}\"."
                                    showResultPopup = true
                                }
                                .onFailure { errorObservacion ->
                                    observeError = errorObservacion.message
                                        ?: "No se pudo registrar la observación."
                                }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(if (procesando) "Guardando..." else "Confirmar Observación")
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !procesando,
                    onClick = { selectedViajeForObserveDialog = null }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showResultPopup) {
        AlertDialog(
            onDismissRequest = { showResultPopup = false },
            icon = {
                Icon(
                    imageVector = if (resultIsError) Icons.Default.Error else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = if (resultIsError) ErrorRed else SuccessGreen,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = { Text(text = resultTitle, fontWeight = FontWeight.Bold) },
            text = { Text(text = resultMessage, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(onClick = { showResultPopup = false }, shape = RoundedCornerShape(10.dp)) {
                    Text("Entendido")
                }
            }
        )
    }

    if (selectedViajeForDetailModal != null) {
        val viaje = selectedViajeForDetailModal!!
        val dist = if (viaje.distanciaDeclaradaKm > 0.0) {
            viaje.distanciaDeclaradaKm
        } else {
            (viaje.odometroFin - viaje.odometroInicio).coerceAtLeast(0).toDouble()
        }

        AlertDialog(
            onDismissRequest = { selectedViajeForDetailModal = null },
            title = { Text(text = "Detalle Completo del Viaje", fontWeight = FontWeight.Bold) },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Text("Ruta: ${viaje.rutaSeleccionada}", fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Técnico: ${viaje.tecnicoEmail}", style = MaterialTheme.typography.bodySmall)
                    Text("Patente Vehículo: ${viaje.vehiculoPatente}", style = MaterialTheme.typography.bodySmall)
                    Text("Fecha: ${FormatUtils.formatDateTime(viaje.horaInicio)}", style = MaterialTheme.typography.bodySmall)

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Odometría Inicial: ${FormatUtils.formatNumber(viaje.odometroInicio)} km", style = MaterialTheme.typography.bodySmall)
                    Text("Odometría Final: ${FormatUtils.formatNumber(viaje.odometroFin)} km", style = MaterialTheme.typography.bodySmall)
                    Text("Distancia Declarada: ${FormatUtils.formatDecimal(dist)} km", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    viaje.distanciaOficialKm?.let { oficial ->
                        Text("Distancia Oficial: ${FormatUtils.formatDecimal(oficial)} km", style = MaterialTheme.typography.bodySmall)
                    }
                    viaje.desviacionPorcentaje?.let { desviacion ->
                        Text(
                            "Desviación: ${FormatUtils.formatDecimal(desviacion)}%${if (viaje.alertaDesviacion) " (alerta)" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (viaje.alertaDesviacion) ErrorRed else MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text("Total Peajes: ${FormatUtils.formatCurrency(viaje.totalMontoPeajes)}", style = MaterialTheme.typography.bodySmall, color = SuccessGreen)
                    Text("Costo Combustible Estimado: ${FormatUtils.formatCurrency(viaje.costoCombustibleEstimado)}", style = MaterialTheme.typography.bodySmall)
                    Text("Costo Total Calculado: ${FormatUtils.formatCurrency(viaje.costoTotalCalculado)}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    if (viaje.tarifaUsadaClpL > 0.0) {
                        Text(
                            "Tarifa usada: ${FormatUtils.formatCurrency(viaje.tarifaUsadaClpL)} / L (${viaje.fuenteTarifa})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    if (viaje.rendimientoUsadoKmL > 0.0) {
                        Text(
                            "Rendimiento usado: ${FormatUtils.formatDecimal(viaje.rendimientoUsadoKmL)} km/L",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Ubicación GPS Inicio:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                    Text(if (viaje.latitudInicio != null && viaje.longitudInicio != null) FormatUtils.formatGps(viaje.latitudInicio, viaje.longitudInicio) else "No disponible", style = MaterialTheme.typography.bodySmall)

                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Ubicación GPS Fin:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                    Text(if (viaje.latitudFin != null && viaje.longitudFin != null) FormatUtils.formatGps(viaje.latitudFin, viaje.longitudFin) else "Pendiente", style = MaterialTheme.typography.bodySmall)

                    if (viaje.eventosExtra.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Bitácora / Observaciones:", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                        Text(viaje.eventosExtra.replace(";", "\n• "), style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { selectedViajeForDetailModal = null }, shape = RoundedCornerShape(10.dp)) {
                    Text("Cerrar")
                }
            }
        )
    }
}

@Composable
fun GerenciaDashboard(viewModel: ViajeViewModel = androidx.lifecycle.viewmodel.compose.viewModel()) {
    val haptic = LocalHapticFeedback.current
    val reporte by viewModel.reporteMensual.collectAsState()
    val desviaciones by viewModel.desviaciones.collectAsState()
    val cargando by viewModel.gerenciaCargando.collectAsState()
    val error by viewModel.gerenciaError.collectAsState()
    val csvGenerando by viewModel.csvGenerando.collectAsState()

    var periodo by remember { mutableStateOf(YearMonth.now()) }
    var showExportPopup by remember { mutableStateOf(false) }
    var csvRuta by remember { mutableStateOf<String?>(null) }
    var csvError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(periodo) {
        viewModel.cargarReporteGerencia(periodo.year, periodo.monthValue)
    }

    val locale = remember { Locale.forLanguageTag("es-CL") }
    val nombreMes = remember(periodo) {
        periodo.month.getDisplayName(java.time.format.TextStyle.FULL, locale)
            .replaceFirstChar { it.titlecase(locale) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clearFocusOnTap()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Gerencia & Control Financiero",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Análisis mensual de costos de traslados médicos · datos desde la API",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Selector de período (año/mes)
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = { periodo = periodo.minusMonths(1) }, enabled = !cargando) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Mes anterior")
                }
                Text(
                    text = "$nombreMes ${periodo.year}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                IconButton(onClick = { periodo = periodo.plusMonths(1) }, enabled = !cargando) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Mes siguiente")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (cargando) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Cargando reporte desde el servidor...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        error?.let { mensaje ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = mensaje,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = { viewModel.cargarReporteGerencia(periodo.year, periodo.monthValue) }) {
                        Text("Reintentar")
                    }
                }
            }
        }

        val resumen = reporte?.resumen
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricSummaryCard(
                title = "Gasto Total Mes",
                value = FormatUtils.formatCurrency(resumen?.costoTotal ?: 0.0),
                subtitle = "Peajes: ${FormatUtils.formatCurrency(resumen?.totalPeajes ?: 0.0)} · Combustible: ${FormatUtils.formatCurrency(resumen?.costoCombustible ?: 0.0)}",
                icon = Icons.Outlined.AttachMoney,
                accentColor = InfoBlue
            )
            MetricSummaryCard(
                title = "Costo Promedio / Viaje",
                value = FormatUtils.formatCurrency(resumen?.promedioPorVisita ?: 0.0),
                subtitle = "${resumen?.viajesAprobados ?: 0} viaje(s) aprobado(s)",
                icon = Icons.Outlined.Analytics,
                accentColor = SuccessGreen
            )
            MetricSummaryCard(
                title = "Distancia Total Aprobada",
                value = "${FormatUtils.formatDecimal(resumen?.distanciaTotalKm ?: 0.0)} km",
                subtitle = "Viajes aprobados en el período",
                icon = Icons.Outlined.DirectionsCar,
                accentColor = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Desviaciones detectadas por la API
        ElevatedCard(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Desviaciones de Kilometraje",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val totalDesviaciones = desviaciones?.total ?: 0
                    StatusChip(
                        text = "$totalDesviaciones caso(s)",
                        icon = Icons.Default.Warning,
                        color = if (totalDesviaciones > 0) ErrorRed else SuccessGreen
                    )
                }
                val umbral = desviaciones?.umbralPct
                if (umbral != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Umbral configurado: ${FormatUtils.formatDecimal(umbral)}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val viajesDesviados = desviaciones?.viajes.orEmpty()
                if (viajesDesviados.isEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Sin viajes aprobados sobre el umbral de desviación.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                    viajesDesviados.forEach { viaje ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                        ) {
                            Text(
                                text = viaje.rutaSeleccionada.ifBlank { "Viaje ${viaje.uuid.take(8)}" },
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Técnico: ${viaje.tecnicoEmail.ifBlank { "No informado" }} · Patente: ${viaje.vehiculoPatente.ifBlank { "No informada" }}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Declarada ${FormatUtils.formatDecimal(viaje.distanciaDeclaradaKm)} km · Oficial ${FormatUtils.formatDecimal(viaje.distanciaOficialKm ?: 0.0)} km · Desviación ${FormatUtils.formatDecimal(viaje.desviacionPorcentaje ?: 0.0)}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorRed
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Desglose por cliente
        ElevatedCard(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Desglose por Cliente",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                val porCliente = reporte?.porCliente.orEmpty()
                if (porCliente.isEmpty()) {
                    Text(
                        text = "Sin viajes aprobados en el período seleccionado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    porCliente.forEach { grupo ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = grupo.grupo,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${grupo.viajes} viaje(s) · ${FormatUtils.formatDecimal(grupo.distanciaKm)} km",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = FormatUtils.formatCurrency(grupo.costoTotal),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        ElevatedCard(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Reportes & Exportación",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Descargar el CSV real del período ($nombreMes ${periodo.year}) para auditoría contable y reembolso de peajes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        csvRuta = null
                        csvError = null
                        viewModel.exportarCsv(periodo.year, periodo.monthValue) { resultado ->
                            resultado
                                .onSuccess { ruta ->
                                    csvRuta = ruta
                                    csvError = null
                                }
                                .onFailure { fallo ->
                                    csvRuta = null
                                    csvError = fallo.message ?: "No se pudo exportar el reporte."
                                }
                            showExportPopup = true
                        }
                    },
                    enabled = !csvGenerando,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (csvGenerando) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Default.Download, contentDescription = null)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (csvGenerando) "Generando reporte..." else "Exportar Reporte Mensual (CSV)",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showExportPopup) {
        val exportado = csvRuta != null
        AlertDialog(
            onDismissRequest = { showExportPopup = false },
            icon = {
                Icon(
                    imageVector = if (exportado) Icons.Default.CheckCircle else Icons.Default.Error,
                    contentDescription = null,
                    tint = if (exportado) SuccessGreen else ErrorRed,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    text = if (exportado) "¡Reporte Exportado!" else "No se pudo exportar",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (exportado) {
                        "El archivo CSV fue descargado desde la API y guardado en: $csvRuta"
                    } else {
                        csvError ?: "Ocurrió un error al descargar el CSV."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        showExportPopup = false
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Entendido")
                }
            }
        )
    }
}

@Composable
fun AdminDashboard(viewModel: ViajeViewModel) {
    val haptic = LocalHapticFeedback.current
    var showAddVehicleDialog by remember { mutableStateOf(false) }
    var showAddDestinoDialog by remember { mutableStateOf(false) }
    var showEditTarifaDialog by remember { mutableStateOf(false) }

    // La flota es la fuente de verdad del backend; se recarga al entrar al panel.
    val flotaVehicular by viewModel.vehiculos.collectAsState()
    val cargandoFlota by viewModel.vehiculosCargando.collectAsState()
    val errorFlota by viewModel.vehiculosError.collectAsState()
    var mensajeFlota by remember { mutableStateOf<String?>(null) }

    // Catálogo de destinos y tarifa vigente desde la API.
    val destinos by viewModel.destinos.collectAsState()
    val cargandoDestinos by viewModel.destinosCargando.collectAsState()
    val errorDestinos by viewModel.destinosError.collectAsState()
    var mensajeDestinos by remember { mutableStateOf<String?>(null) }

    val tarifa by viewModel.tarifa.collectAsState()
    val cargandoTarifa by viewModel.tarifaCargando.collectAsState()
    val errorTarifa by viewModel.tarifaError.collectAsState()
    var mensajeTarifa by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.cargarVehiculos()
        viewModel.cargarDestinos()
        viewModel.cargarTarifa()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clearFocusOnTap()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = "Administración del Sistema",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Parámetros globales, vehículos, destinos y tarifa",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Cabecera Flota con Margen y Espaciado Corregido (Ya no está pegado)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Flota Vehicular Registrada",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Gestión y asignación de móviles",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showAddVehicleDialog = true
                },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Nuevo Vehículo", style = MaterialTheme.typography.labelMedium)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        mensajeFlota?.let { texto ->
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = texto,
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (cargandoFlota) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Cargando flota...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        errorFlota?.let { error ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Error, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(error, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        if (!cargandoFlota && flotaVehicular.isEmpty() && errorFlota == null) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No hay vehículos registrados. Agrega el primero con «Nuevo Vehículo».",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        flotaVehicular.forEach { vehiculo ->
            ElevatedCard(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.DirectionsCar, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(vehiculo.patente, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                                Text(vehiculo.modelo, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        StatusChip("${FormatUtils.formatDecimal(vehiculo.rendimiento)} km/L", Icons.Outlined.LocalGasStation, InfoBlue)
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Odómetro Actual:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${FormatUtils.formatNumber(vehiculo.kilometrajeActual)} km", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Técnico Asignado:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(vehiculo.tecnicoEmail ?: "Sin asignar", fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- TARIFA VIGENTE (API) ---
        Text(
            text = "Tarifa de Combustible Vigente",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        mensajeTarifa?.let { texto ->
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = texto,
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        ElevatedCard(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                if (cargandoTarifa) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Cargando tarifa vigente...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                errorTarifa?.let { error ->
                    Text(
                        text = error,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = { viewModel.cargarTarifa() }) {
                        Text("Reintentar")
                    }
                }
                val tarifaActual = tarifa
                if (tarifaActual != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${FormatUtils.formatCurrency(tarifaActual.precioPorLitro)} / L",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (tarifaActual.combustible.isNotBlank()) {
                                Text(
                                    text = "Combustible: ${tarifaActual.combustible}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (tarifaActual.fuente.isNotBlank()) {
                                Text(
                                    text = "Fuente: ${tarifaActual.fuente}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (tarifaActual.fecha.isNotBlank()) {
                                Text(
                                    text = "Vigente desde: ${tarifaActual.fecha}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                showEditTarifaDialog = true
                            },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Actualizar", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                } else if (!cargandoTarifa && errorTarifa == null) {
                    Text(
                        text = "No hay tarifa vigente disponible en la API.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- DESTINOS MÉDICOS (API) ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Destinos Médicos",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Catálogo oficial de destinos y distancias",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showAddDestinoDialog = true
                },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Nuevo Destino", style = MaterialTheme.typography.labelMedium)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        mensajeDestinos?.let { texto ->
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Text(
                    text = texto,
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        if (cargandoDestinos) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Cargando destinos...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        errorDestinos?.let { error ->
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(error, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { viewModel.cargarDestinos() }) {
                        Text("Reintentar")
                    }
                }
            }
        }

        if (!cargandoDestinos && errorDestinos == null && destinos.isEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(
                        text = "No hay destinos registrados. Agrega el primero con «Nuevo Destino».",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        destinos.forEach { destino ->
            ElevatedCard(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.LocalHospital, contentDescription = null, tint = ErrorRed)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = destino.nombre,
                                fontWeight = FontWeight.Medium,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            val ubicacion = listOfNotNull(destino.comuna, destino.region)
                                .filter { it.isNotBlank() }
                                .joinToString(", ")
                            if (ubicacion.isNotBlank()) {
                                Text(
                                    text = ubicacion,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!destino.activo) {
                                Text(
                                    text = "Inactivo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${FormatUtils.formatDecimal(destino.distanciaOficialKm)} km",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Espacio final para que el último bloque no quede bajo la barra del sistema.
        Spacer(modifier = Modifier.height(24.dp))
    }

    if (showAddVehicleDialog) {
        var nuevaPatente by remember { mutableStateOf("") }
        var nuevoModelo by remember { mutableStateOf("") }
        var nuevoRendimiento by remember { mutableStateOf("") }
        var nuevoKm by remember { mutableStateOf("") }
        var nuevoTecnico by remember { mutableStateOf("") }
        var errorDialogo by remember { mutableStateOf<String?>(null) }
        var guardando by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!guardando) showAddVehicleDialog = false },
            title = { Text("Registrar Nuevo Vehículo", fontWeight = FontWeight.Bold) },
            text = {
                // Desplazable: en pantallas pequeñas los 5 campos excedían el alto.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = nuevaPatente,
                        onValueChange = { nuevaPatente = it },
                        label = { Text("Patente (ej. AB-1234)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nuevoModelo,
                        onValueChange = { nuevoModelo = it },
                        label = { Text("Modelo / Marca") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nuevoRendimiento,
                        onValueChange = { nuevoRendimiento = it },
                        label = { Text("Rendimiento (km/L, ej. 11.5)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nuevoKm,
                        onValueChange = { nuevoKm = it },
                        label = { Text("Kilometraje Actual (km, ej. 15000)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nuevoTecnico,
                        onValueChange = { nuevoTecnico = it },
                        label = { Text("Correo Técnico (opcional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth()
                    )
                    errorDialogo?.let { error ->
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !guardando,
                    onClick = {
                        val rendimiento = nuevoRendimiento.replace(',', '.').toDoubleOrNull()
                        val km = nuevoKm.filter { it.isDigit() }.toIntOrNull()
                        errorDialogo = when {
                            nuevaPatente.isBlank() || nuevoModelo.isBlank() ->
                                "Patente y modelo son obligatorios."
                            rendimiento == null || rendimiento <= 0 ->
                                "El rendimiento debe ser un número mayor que 0."
                            km == null ->
                                "El kilometraje debe ser un número entero (0 o mayor)."
                            else -> null
                        }
                        if (errorDialogo == null && rendimiento != null && km != null) {
                            guardando = true
                            viewModel.crearVehiculo(
                                patente = nuevaPatente,
                                modelo = nuevoModelo,
                                rendimiento = rendimiento,
                                kilometrajeActual = km,
                                tecnicoEmail = nuevoTecnico
                            ) { resultado ->
                                guardando = false
                                resultado
                                    .onSuccess { creado ->
                                        mensajeFlota = "Vehículo ${creado.patente} agregado correctamente."
                                        showAddVehicleDialog = false
                                    }
                                    .onFailure {
                                        errorDialogo = it.message ?: "No se pudo crear el vehículo."
                                    }
                            }
                        }
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(if (guardando) "Guardando..." else "Guardar Vehículo")
                }
            },
            dismissButton = {
                TextButton(onClick = { if (!guardando) showAddVehicleDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showAddDestinoDialog) {
        var nombreDestino by remember { mutableStateOf("") }
        var distanciaDestino by remember { mutableStateOf("") }
        var regionDestino by remember { mutableStateOf("") }
        var comunaDestino by remember { mutableStateOf("") }
        var errorDialogo by remember { mutableStateOf<String?>(null) }
        var guardando by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!guardando) showAddDestinoDialog = false },
            title = { Text("Registrar Nuevo Destino", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = nombreDestino,
                        onValueChange = { nombreDestino = it },
                        label = { Text("Nombre del destino") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = distanciaDestino,
                        onValueChange = { distanciaDestino = it },
                        label = { Text("Distancia oficial (km, ej. 87.5)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = comunaDestino,
                        onValueChange = { comunaDestino = it },
                        label = { Text("Comuna (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = regionDestino,
                        onValueChange = { regionDestino = it },
                        label = { Text("Región (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    errorDialogo?.let { error ->
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !guardando,
                    onClick = {
                        val distancia = distanciaDestino.replace(',', '.').toDoubleOrNull()
                        errorDialogo = when {
                            nombreDestino.isBlank() ->
                                "El nombre del destino es obligatorio."
                            distancia == null || distancia <= 0 ->
                                "La distancia oficial debe ser un número mayor que 0."
                            else -> null
                        }
                        if (errorDialogo == null && distancia != null) {
                            guardando = true
                            viewModel.crearDestino(
                                nombre = nombreDestino,
                                distanciaOficialKm = distancia,
                                region = regionDestino,
                                comuna = comunaDestino
                            ) { resultado ->
                                guardando = false
                                resultado
                                    .onSuccess { creado ->
                                        mensajeDestinos = "Destino «${creado.nombre}» agregado correctamente."
                                        showAddDestinoDialog = false
                                    }
                                    .onFailure {
                                        errorDialogo = it.message ?: "No se pudo crear el destino."
                                    }
                            }
                        }
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(if (guardando) "Guardando..." else "Guardar Destino")
                }
            },
            dismissButton = {
                TextButton(onClick = { if (!guardando) showAddDestinoDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showEditTarifaDialog) {
        var precioTarifa by remember {
            mutableStateOf(tarifa?.precioPorLitro?.let { FormatUtils.formatDecimal(it).replace(".", "") } ?: "")
        }
        var fuenteTarifa by remember { mutableStateOf("") }
        var errorDialogo by remember { mutableStateOf<String?>(null) }
        var guardando by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!guardando) showEditTarifaDialog = false },
            title = { Text("Actualizar Tarifa Vigente", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Se registrará una sobrescritura manual de la tarifa de combustible en el servidor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = precioTarifa,
                        onValueChange = { precioTarifa = it },
                        label = { Text("Precio por litro (CLP)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = fuenteTarifa,
                        onValueChange = { fuenteTarifa = it },
                        label = { Text("Fuente / motivo (opcional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    errorDialogo?.let { error ->
                        Text(
                            text = error,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !guardando,
                    onClick = {
                        val precio = precioTarifa.replace(',', '.').trim().toDoubleOrNull()
                        errorDialogo = when {
                            precio == null || precio <= 0 ->
                                "El precio debe ser un número mayor que 0."
                            else -> null
                        }
                        if (errorDialogo == null && precio != null) {
                            guardando = true
                            viewModel.actualizarTarifa(
                                precioLitro = precio,
                                fuente = fuenteTarifa.ifBlank { null }
                            ) { resultado ->
                                guardando = false
                                resultado
                                    .onSuccess { actualizada ->
                                        mensajeTarifa = "Tarifa actualizada a ${FormatUtils.formatCurrency(actualizada.precioPorLitro)} / L."
                                        showEditTarifaDialog = false
                                    }
                                    .onFailure {
                                        errorDialogo = it.message ?: "No se pudo actualizar la tarifa."
                                    }
                            }
                        }
                    },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(if (guardando) "Guardando..." else "Guardar Tarifa")
                }
            },
            dismissButton = {
                TextButton(onClick = { if (!guardando) showEditTarifaDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
