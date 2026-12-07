package com.rhoaias.webview.permissions

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

/**
 * Manejo centralizado de permisos runtime para la app generada.
 * Mapea permisos declarados en Manifest a solicitudes runtime.
 */
class PermissionHandler(private val activity: Activity) {

    private val tag = "PermissionHandler"
    private val permissionCallbacks = mutableMapOf<Int, (Boolean) -> Unit>()
    private var nextRequestCode = 2000

    // Mapeo de permisos a sus descripciones para UI
    private val permissionDescriptions = mapOf(
        "android.permission.CAMERA" to "Cámara",
        "android.permission.RECORD_AUDIO" to "Micrófono",
        "android.permission.ACCESS_FINE_LOCATION" to "Ubicación precisa",
        "android.permission.ACCESS_COARSE_LOCATION" to "Ubicación aproximada",
        "android.permission.READ_EXTERNAL_STORAGE" to "Leer almacenamiento",
        "android.permission.WRITE_EXTERNAL_STORAGE" to "Escribir almacenamiento",
        "android.permission.BLUETOOTH_CONNECT" to "Bluetooth (conectar)",
        "android.permission.BLUETOOTH_SCAN" to "Bluetooth (escanear)",
        "android.permission.ACCESS_WIFI_STATE" to "Estado Wi-Fi",
        "android.permission.WAKE_LOCK" to "Mantener pantalla encendida",
        "android.permission.SYSTEM_ALERT_WINDOW" to "Superposición (ventana flotante)",
        "android.permission.POST_NOTIFICATIONS" to "Notificaciones",
        "android.permission.VIBRATE" to "Vibración",
        "android.permission.REQUEST_INSTALL_PACKAGES" to "Instalar apps",
    )

    /**
     * Verifica si un permiso ya está concedido.
     */
    fun isGranted(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(activity, permission) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Verifica múltiples permisos.
     */
    fun areAllGranted(permissions: List<String>): Boolean {
        return permissions.all { isGranted(it) }
    }

    /**
     * Solicita permisos con callback.
     */
    fun requestPermissions(
        permissions: List<String>,
        onResult: (Boolean) -> Unit
    ) {
        val needed = permissions.filter { !isGranted(it) }
        
        if (needed.isEmpty()) {
            onResult(true)
            return
        }
        
        val requestCode = nextRequestCode++
        permissionCallbacks[requestCode] = onResult
        
        ActivityCompat.requestPermissions(
            activity,
            needed.toTypedArray(),
            requestCode
        )
    }

    /**
     * Debe llamarse desde Activity.onRequestPermissionsResult.
     */
    fun onRequestPermissionsResult(requestCode: Int, grantResults: IntArray): Boolean {
        val callback = permissionCallbacks.remove(requestCode)
            ?: return false
        
        val allGranted = grantResults.all { it == PackageManager.PERMISSION_GRANTED }
        callback(allGranted)
        return true
    }

    /**
     * Verifica si se debe mostrar rationale (explicación) para un permiso.
     */
    fun shouldShowRationale(permission: String): Boolean {
        return ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
    }

    /**
     * Obtiene descripción amigable de un permiso.
     */
    fun getPermissionDescription(permission: String): String {
        return permissionDescriptions[permission] ?: permission
    }

    /**
     * Obtiene lista de permisos peligrosos que requieren runtime request.
     */
    fun getDangerousPermissions(): List<String> {
        return permissionDescriptions.keys.toList()
    }

    /**
     * Abre configuración de permisos de la app (para permisos denegados permanentemente).
     */
    fun openAppSettings() {
        val intent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
        intent.data = android.net.Uri.fromParts("package", activity.packageName, null)
        intent.flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK
        activity.startActivity(intent)
    }
}