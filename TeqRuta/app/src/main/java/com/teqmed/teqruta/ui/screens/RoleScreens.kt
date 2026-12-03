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
import com.teqmed.teqruta.model.Viaje
import com.teqmed.teqruta.ui.components.MetricSummaryCard
import com.teqmed.teqruta.ui.components.StatusChip
import com.teqmed.teqruta.ui.components.clearFocusOnTap
import com.teqmed.teqruta.ui.theme.ErrorRed
import com.teqmed.teqruta.ui.theme.InfoBlue
import com.teqmed.teqruta.ui.theme.SuccessGreen
import com.teqmed.teqruta.ui.theme.WarningYellow
import com.teqmed.teqruta.utils.FormatUtils
import com.teqmed.teqruta.viewmodel.ViajeViewModel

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
    val viajes by viewModel.viajesDb.collectAsState()
    val haptic = LocalHapticFeedback.current

    val pendientes = viajes.filter { it.estadoAprobacion == "PENDIENTE" }
    val aprobados = viajes.filter { it.estadoAprobacion == "APROBADO" }

    var selectedViajeForRejectDialog by remember { mutableStateOf<Viaje?>(null) }
    var selectedViajeForDetailModal by remember { mutableStateOf<Viaje?>(null) }
    var rejectionReasonText by remember { mutableStateOf("") }

    var showRejectNotificationPopup by remember { mutableStateOf(false) }
    var rejectedTechnicianEmail by remember { mutableStateOf("") }
    var rejectedRouteName by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .clearFocusOnTap()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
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

        if (pendientes.isEmpty()) {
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
                val dist = (viaje.odometroFin - viaje.odometroInicio).coerceAtLeast(0)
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
                        Text(
                            "Recorrido: ${FormatUtils.formatNumber(dist)} km (${FormatUtils.formatNumber(viaje.odometroInicio)} → ${FormatUtils.formatNumber(viaje.odometroFin)} km)",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            "Monto Peajes: ${FormatUtils.formatCurrency(viaje.totalMontoPeajes)}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen
                        )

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
                                onClick = { selectedViajeForRejectDialog = viaje },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Rechazar", style = MaterialTheme.typography.labelMedium)
                            }

                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.cambiarEstadoAprobacion(viaje.uuid, "APROBADO")
                                },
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

    if (selectedViajeForRejectDialog != null) {
        AlertDialog(
            onDismissRequest = { selectedViajeForRejectDialog = null },
            title = { Text("Rechazar Viaje") },
            text = {
                Column {
                    Text("Indique el motivo del rechazo para el viaje de ${selectedViajeForRejectDialog?.tecnicoEmail}:")
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = rejectionReasonText,
                        onValueChange = { rejectionReasonText = it },
                        label = { Text("Motivo / Discrepancia") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val viajeRechazado = selectedViajeForRejectDialog
                        viajeRechazado?.let {
                            viewModel.cambiarEstadoAprobacion(it.uuid, "RECHAZADO")
                            rejectedTechnicianEmail = it.tecnicoEmail
                            rejectedRouteName = it.rutaSeleccionada
                        }
                        selectedViajeForRejectDialog = null
                        rejectionReasonText = ""
                        showRejectNotificationPopup = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ErrorRed),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Confirmar Rechazo")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedViajeForRejectDialog = null }) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showRejectNotificationPopup) {
        AlertDialog(
            onDismissRequest = { showRejectNotificationPopup = false },
            icon = {
                Icon(Icons.Default.Email, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(36.dp))
            },
            title = { Text(text = "Notificación Enviada", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "Se ha enviado un correo electrónico de notificación a ($rejectedTechnicianEmail) solicitando la justificación y corrección del viaje ($rejectedRouteName).",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(onClick = { showRejectNotificationPopup = false }, shape = RoundedCornerShape(10.dp)) {
                    Text("Entendido")
                }
            }
        )
    }

    if (selectedViajeForDetailModal != null) {
        val viaje = selectedViajeForDetailModal!!
        val dist = (viaje.odometroFin - viaje.odometroInicio).coerceAtLeast(0)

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
                    Text("Distancia Total Recorrida: ${FormatUtils.formatNumber(dist)} km", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    Text("Total Peajes: ${FormatUtils.formatCurrency(viaje.totalMontoPeajes)}", style = MaterialTheme.typography.bodySmall, color = SuccessGreen)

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
fun GerenciaDashboard() {
    val haptic = LocalHapticFeedback.current
    var showExportPopup by remember { mutableStateOf(false) }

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
            text = "Análisis mensual de costos de traslados médicos",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            MetricSummaryCard(
                title = "Gasto Total Mes",
                value = FormatUtils.formatCurrency(428500.0),
                subtitle = "Peajes + Estimación Combustible",
                icon = Icons.Outlined.AttachMoney,
                accentColor = InfoBlue
            )
            MetricSummaryCard(
                title = "Costo Promedio / Viaje",
                value = FormatUtils.formatCurrency(14280.0),
                subtitle = "30 viajes realizados",
                icon = Icons.Outlined.Analytics,
                accentColor = SuccessGreen
            )
            MetricSummaryCard(
                title = "Rendimiento Flota",
                value = "12,4 Km/L",
                subtitle = "4 vehículos en operación",
                icon = Icons.Outlined.DirectionsCar,
                accentColor = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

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
                    text = "Generar archivo CSV granular para auditoría contable y reembolso de peajes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showExportPopup = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Exportar Reporte Mensual (CSV)", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showExportPopup) {
        AlertDialog(
            onDismissRequest = { showExportPopup = false },
            icon = { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(36.dp)) },
            title = { Text(text = "¡Reporte Exportado!", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "El archivo CSV ha sido generado correctamente y guardado en Descargas/TeqRuta_Mayo_2025.csv",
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
                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Abrir Reporte")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportPopup = false }) { Text("Cerrar") }
            }
        )
    }
}

@Composable
fun AdminDashboard(viewModel: ViajeViewModel) {
    val haptic = LocalHapticFeedback.current
    var showAddVehicleDialog by remember { mutableStateOf(false) }

    // La flota es la fuente de verdad del backend; se recarga al entrar al panel.
    val flotaVehicular by viewModel.vehiculos.collectAsState()
    val cargandoFlota by viewModel.vehiculosCargando.collectAsState()
    val errorFlota by viewModel.vehiculosError.collectAsState()
    var mensajeFlota by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.cargarVehiculos() }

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
            text = "Parámetros globales, vehículos y clínicas",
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

        Text(
            text = "Destinos Médicos Frecuentes",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(8.dp))

        listOf(
            "Clínica RedSalud Rancagua" to "87 km",
            "Hospital Clínico Chillán" to "400 km",
            "Centro Médico Viña del Mar" to "120 km"
        ).forEach { (clinica, dist) ->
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
                        Text(
                            text = clinica,
                            fontWeight = FontWeight.Medium,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = dist,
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
}