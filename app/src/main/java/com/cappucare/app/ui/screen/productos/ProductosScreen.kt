package com.cappucare.app.ui.screen.productos

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.cappucare.app.model.CategoriaInsumo
import com.cappucare.app.model.EstadoProducto
import com.cappucare.app.navigation.Rutas
import com.cappucare.app.ui.components.BarraSuperior
import com.cappucare.app.ui.components.NotificacionStockHelper
import com.cappucare.app.ui.components.SelectorDesplegable
import com.cappucare.app.viewmodel.CappucareViewModel

@Composable
fun ProductosScreen(navController: NavHostController, viewModel: CappucareViewModel) {
    val context = LocalContext.current
    val todos by viewModel.productos.collectAsState()
    var texto by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf<CategoriaInsumo?>(null) }
    var mostrarDialogoQr by remember { mutableStateOf(false) }
    var codigoQrIngresado by remember { mutableStateOf("") }
    var avisoPermisoQr by remember { mutableStateOf<String?>(null) }

    val resultado = remember(todos, texto, categoria) {
        viewModel.buscarProductos(texto, categoria)
    }

    val permisoNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        NotificacionStockHelper.crearCanalSiNoExiste(context)
    }

    val escanerQrExternoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val contenidoQr = result.data?.getStringExtra("SCAN_RESULT")
            ?: result.data?.getStringExtra("com.google.zxing.client.android.SCAN.RESULT")
        if (!contenidoQr.isNullOrBlank()) {
            texto = contenidoQr.trim()
            mostrarDialogoQr = false
        }
    }

    val permisoCamaraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) {
            avisoPermisoQr = null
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
            avisoPermisoQr =
                "Permiso de cámara denegado: puedes activar CAMERA en Ajustes o escribir el código manualmente."
            codigoQrIngresado = ""
            mostrarDialogoQr = true
        }
    }

    LaunchedEffect(Unit) {
        NotificacionStockHelper.crearCanalSiNoExiste(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificacionStockHelper.tienePermisoNotificaciones(context)
        ) {
            permisoNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        topBar = { BarraSuperior("Productos e insumos", navController) },
        floatingActionButton = {
            FloatingActionButton(onClick = {
                viewModel.seleccionarProducto(null)
                navController.navigate(Rutas.PRODUCTO_FORM)
            }) {
                Icon(Icons.Filled.Add, contentDescription = "Nuevo producto")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = texto,
                onValueChange = { texto = it },
                label = { Text("Buscar por nombre o código") },
                singleLine = true,
                trailingIcon = {
                    IconButton(
                        onClick = {
                            permisoCamaraLauncher.launch(Manifest.permission.CAMERA)
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.QrCodeScanner,
                            contentDescription = "Escanear código QR"
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )

            AnimatedVisibility(
                visible = avisoPermisoQr != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Text(
                    text = avisoPermisoQr.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            SelectorDesplegable<CategoriaInsumo?>(
                etiqueta = "Categoría",
                opciones = listOf<CategoriaInsumo?>(null) + CategoriaInsumo.entries,
                seleccion = categoria,
                textoDe = { it?.etiqueta ?: "Todas las categorías" },
                onSeleccion = { categoria = it },
                textoVacio = "Todas las categorías",
                modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
            )

            AnimatedVisibility(
                visible = resultado.isEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Text(
                    "No hay productos para mostrar.",
                    modifier = Modifier.padding(top = 24.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(resultado, key = { it.id }) { producto ->
                    val bajoMinimo =
                        producto.estado != EstadoProducto.DADO_DE_BAJA &&
                                producto.cantidadDisponible < producto.nivelMinimo

                    val colorFondo by animateColorAsState(
                        targetValue = if (bajoMinimo) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        label = "color_tarjeta_producto"
                    )

                    val colorBorde by animateColorAsState(
                        targetValue = if (bajoMinimo) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                        label = "borde_tarjeta_producto"
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = colorFondo),
                        border = BorderStroke(1.dp, colorBorde),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize()
                            .clickable {
                                viewModel.seleccionarProducto(producto.id)
                                navController.navigate(Rutas.PRODUCTO_DETALLE)
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = producto.nombre,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                if (bajoMinimo) {
                                    Icon(
                                        imageVector = Icons.Filled.Warning,
                                        contentDescription = "Stock bajo mínimo",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                            Text(
                                "${producto.codigo} · ${producto.categoria.etiqueta}",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                "Disponible: ${producto.cantidadDisponible} ${producto.unidadMedida.etiqueta.lowercase()} · Mínimo: ${producto.nivelMinimo}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (bajoMinimo) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Text(
                                "Estado: ${producto.estado.etiqueta}",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }
    }

    if (mostrarDialogoQr) {
        AlertDialog(
            onDismissRequest = { mostrarDialogoQr = false },
            title = { Text("Escáner QR de producto") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Permiso de cámara verificado. Escanea un código QR o ingresa el código del producto (ej. PRO-002):",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = codigoQrIngresado,
                        onValueChange = { codigoQrIngresado = it },
                        label = { Text("Código QR / código de insumo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (codigoQrIngresado.isNotBlank()) {
                            texto = codigoQrIngresado.trim()
                        }
                        mostrarDialogoQr = false
                    }
                ) {
                    Text("Buscar")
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