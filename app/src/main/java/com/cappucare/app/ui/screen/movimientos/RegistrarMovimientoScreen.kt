package com.cappucare.app.ui.screen.movimientos

import android.Manifest
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.cappucare.app.model.ErroresMovimiento
import com.cappucare.app.model.MotivoSalida
import com.cappucare.app.model.Perfil
import com.cappucare.app.model.Producto
import com.cappucare.app.model.TipoMovimiento
import com.cappucare.app.ui.components.BarraSuperior
import com.cappucare.app.ui.components.NotificacionStockHelper
import com.cappucare.app.ui.components.SelectorDesplegable
import com.cappucare.app.viewmodel.CappucareViewModel

@Composable
fun RegistrarMovimientoScreen(navController: NavHostController, viewModel: CappucareViewModel) {
    val context = LocalContext.current
    val productos by viewModel.productos.collectAsState()
    val seleccionadoId by viewModel.productoSeleccionadoId.collectAsState()
    val usuario by viewModel.usuarioActivo.collectAsState()
    val mensajeFeedback by viewModel.mensajeRetroalimentacion.collectAsState()

    val esUsuarioAutorizado = usuario?.perfil == Perfil.USUARIO_AUTORIZADO

    var producto by remember { mutableStateOf(productos.find { it.id == seleccionadoId }) }
    var tipo by remember {
        mutableStateOf(if (esUsuarioAutorizado) TipoMovimiento.SALIDA else TipoMovimiento.INGRESO)
    }
    var cantidad by remember { mutableStateOf("") }
    var motivo by remember { mutableStateOf<MotivoSalida?>(null) }
    var observacion by remember { mutableStateOf("") }
    var errores by remember { mutableStateOf(ErroresMovimiento()) }

    var mostrarDialogoQr by remember { mutableStateOf(false) }
    var codigoQrIngresado by remember { mutableStateOf("") }
    var avisoQr by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.limpiarMensajeRetroalimentacion()
    }

    fun seleccionarProductoPorQr(codigoCrudo: String) {
        val limpio = codigoCrudo.trim()
        val encontrado = productos.find {
            it.codigo.equals(limpio, ignoreCase = true) ||
                    it.id.equals(limpio, ignoreCase = true)
        }
        if (encontrado != null) {
            producto = encontrado
            avisoQr = null
        } else {
            avisoQr = "No se encontró ningún producto con el código QR '$limpio'."
        }
    }

    val escanerQrExternoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val contenidoQr = result.data?.getStringExtra("SCAN_RESULT")
            ?: result.data?.getStringExtra("com.google.zxing.client.android.SCAN.RESULT")
        if (!contenidoQr.isNullOrBlank()) {
            seleccionarProductoPorQr(contenidoQr)
            mostrarDialogoQr = false
        }
    }

    val permisoCamaraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            avisoQr = null
            val intentQr = Intent("com.google.zxing.client.android.SCAN").apply {
                putExtra("SCAN_MODE", "QR_CODE_MODE")
            }
            if (intentQr.resolveActivity(context.packageManager) != null) {
                escanerQrExternoLauncher.launch(intentQr)
            } else {
                codigoQrIngresado = ""
                mostrarDialogoQr = true
            }
        } else {
            avisoQr =
                "Permiso de cámara denegado: habilita CAMERA en Ajustes o ingresa el código manualmente."
            codigoQrIngresado = ""
            mostrarDialogoQr = true
        }
    }

    Scaffold(topBar = { BarraSuperior("Registrar movimiento", navController) }) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectorDesplegable<Producto>(
                    etiqueta = "Producto",
                    opciones = productos,
                    seleccion = producto,
                    textoDe = { "${it.codigo} · ${it.nombre}" },
                    onSeleccion = {
                        producto = it
                        avisoQr = null
                    },
                    error = errores.producto,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = { permisoCamaraLauncher.launch(Manifest.permission.CAMERA) }
                ) {
                    Icon(
                        imageVector = Icons.Filled.QrCodeScanner,
                        contentDescription = "Escanear QR del producto"
                    )
                }
            }

            AnimatedVisibility(
                visible = avisoQr != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Text(
                    text = avisoQr.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            producto?.let { item ->
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateContentSize()
                ) {
                    Text(
                        text = "Disponible actualmente: ${item.cantidadDisponible} ${item.unidadMedida.etiqueta.lowercase()} (Mínimo: ${item.nivelMinimo})",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Text("Tipo de movimiento", style = MaterialTheme.typography.titleSmall)
            TipoMovimiento.entries.forEach { opcion ->
                val permitido = viewModel.puedeRegistrarTipoMovimiento(opcion)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RadioButton(
                        selected = tipo == opcion,
                        onClick = {
                            tipo = opcion
                            if (!permitido) {
                                viewModel.registrarMovimiento(
                                    productoId = producto?.id.orEmpty(),
                                    tipo = opcion,
                                    cantidad = 1,
                                    motivo = null,
                                    observacion = ""
                                )
                            } else {
                                viewModel.limpiarMensajeRetroalimentacion()
                            }
                        }
                    )
                    Text(
                        text = if (permitido) {
                            opcion.etiqueta
                        } else {
                            "${opcion.etiqueta} (solo Encargado)"
                        },
                        color = if (permitido) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            OutlinedTextField(
                value = cantidad,
                onValueChange = { cantidad = it },
                label = { Text("Cantidad") },
                singleLine = true,
                isError = errores.cantidad != null,
                supportingText = if (errores.cantidad != null) {
                    { Text(errores.cantidad.orEmpty()) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(
                visible = tipo == TipoMovimiento.SALIDA,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                SelectorDesplegable(
                    etiqueta = "Motivo de la salida",
                    opciones = MotivoSalida.entries,
                    seleccion = motivo,
                    textoDe = { it.etiqueta },
                    onSeleccion = { motivo = it },
                    error = errores.motivo
                )
            }

            OutlinedTextField(
                value = observacion,
                onValueChange = { observacion = it },
                label = { Text("Observación (opcional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            AnimatedVisibility(
                visible = mensajeFeedback != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Error,
                            contentDescription = "Movimiento rechazado",
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            text = mensajeFeedback.orEmpty(),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Text(
                "Responsable: ${usuario?.nombre.orEmpty()} · La fecha se registra automáticamente.",
                style = MaterialTheme.typography.bodySmall
            )

            Button(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                onClick = {
                    val elegido = producto
                    errores = viewModel.validarMovimiento(elegido?.id, tipo, cantidad, motivo)
                    if (!errores.hayErrores && elegido != null) {
                        val registrado = viewModel.registrarMovimiento(
                            productoId = elegido.id,
                            tipo = tipo,
                            cantidad = cantidad.toIntOrNull() ?: 0,
                            motivo = if (tipo == TipoMovimiento.SALIDA) motivo else null,
                            observacion = observacion.trim()
                        )
                        if (registrado) {
                            val actualizado = viewModel.productoPorId(elegido.id)
                            if (actualizado != null) {
                                NotificacionStockHelper.notificarSiStockBajoMinimo(
                                    context,
                                    actualizado
                                )
                            }
                            navController.popBackStack()
                        }
                    }
                }
            ) {
                Text("Registrar movimiento")
            }
        }
    }

    if (mostrarDialogoQr) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoQr = false },
            title = { Text("Escanear QR de insumo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Ingresa o escanea el código QR del producto para seleccionarlo automáticamente (ej. PRO-002):",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = codigoQrIngresado,
                        onValueChange = { codigoQrIngresado = it },
                        label = { Text("Código QR / insumo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (codigoQrIngresado.isNotBlank()) {
                            seleccionarProductoPorQr(codigoQrIngresado)
                        }
                        mostrarDialogoQr = false
                    }
                ) {
                    Text("Seleccionar")
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoQr = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}