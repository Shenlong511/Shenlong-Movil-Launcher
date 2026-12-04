package com.shenlong.movil.launcher

import android.app.admin.DeviceAdminReceiver

/**
 * Administrador de dispositivo con UNA sola política: bloquear la pantalla (force-lock).
 * No puede borrar datos, cambiar contraseñas ni leer nada del teléfono.
 */
class LockAdminReceiver : DeviceAdminReceiver()
