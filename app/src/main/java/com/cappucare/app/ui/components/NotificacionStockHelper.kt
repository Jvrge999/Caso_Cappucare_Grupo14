package com.cappucare.app.ui.components

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.cappucare.app.R
import com.cappucare.app.model.EstadoProducto
import com.cappucare.app.model.Producto

object NotificacionStockHelper {

    const val CANAL_STOCK_MINIMO_ID = "cappucare_stock_minimo_channel"
    private const val CANAL_STOCK_MINIMO_NOMBRE = "Alertas de stock mínimo"
    private const val CANAL_STOCK_MINIMO_DESC =
        "Notificaciones cuando un insumo queda por debajo de su nivel mínimo"

    fun tienePermisoNotificaciones(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun crearCanalSiNoExiste(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val canal = NotificationChannel(
                CANAL_STOCK_MINIMO_ID,
                CANAL_STOCK_MINIMO_NOMBRE,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CANAL_STOCK_MINIMO_DESC
            }
            val manager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(canal)
        }
    }

    fun notificarSiStockBajoMinimo(context: Context, producto: Producto): Boolean {
        val estaBajoMinimo =
            producto.estado != EstadoProducto.DADO_DE_BAJA &&
                    producto.cantidadDisponible < producto.nivelMinimo

        if (!estaBajoMinimo) return false

        crearCanalSiNoExiste(context)

        if (!tienePermisoNotificaciones(context)) {
            return false
        }

        val titulo = "Stock bajo mínimo: ${producto.codigo}"
        val texto =
            "${producto.nombre}: disponible ${producto.cantidadDisponible} " +
                    "${producto.unidadMedida.etiqueta.lowercase()} (mínimo: ${producto.nivelMinimo})"

        val notificacion = NotificationCompat.Builder(context, CANAL_STOCK_MINIMO_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(titulo)
            .setContentText(texto)
            .setStyle(NotificationCompat.BigTextStyle().bigText(texto))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(producto.id.hashCode(), notificacion)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}