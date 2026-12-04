package com.shenlong.movil.launcher.util

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.app.role.RoleManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.shenlong.movil.launcher.LockAdminReceiver
import com.shenlong.movil.launcher.data.AppEntry
import java.security.MessageDigest

object Utils {

    // Datos de donación (tal como aparecen en la imagen)
    const val DONATION_ACCOUNT = "5195377314527450"
    const val DONATION_ACCOUNT_SHOWN = "5195 3773 1452 7450"
    const val DONATION_SPEI = "638180010171917003"

    fun launchApp(ctx: Context, app: AppEntry) {
        try {
            val i = Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(app.component)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            ctx.startActivity(i)
        } catch (e: Exception) {
            toast(ctx, "No se pudo abrir ${app.label}")
        }
    }

    fun openAppInfo(ctx: Context, pkg: String) {
        try {
            ctx.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            toast(ctx, "No se pudo abrir la información de la app")
        }
    }

    @Suppress("DEPRECATION")
    fun uninstall(ctx: Context, pkg: String) {
        try {
            ctx.startActivity(
                Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            toast(ctx, "No se pudo desinstalar")
        }
    }

    fun copyToClipboard(ctx: Context, label: String, text: String) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        toast(ctx, "$label copiado")
    }

    fun toast(ctx: Context, msg: String) {
        Toast.makeText(ctx, msg, Toast.LENGTH_SHORT).show()
    }

    // ------------------------------------------------------------------ Bloqueo de pantalla (Administrador de dispositivo)

    private fun adminComponent(ctx: Context) = ComponentName(ctx, LockAdminReceiver::class.java)

    private fun dpm(ctx: Context) = ctx.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager

    fun isLockAdminActive(ctx: Context): Boolean =
        try {
            dpm(ctx).isAdminActive(adminComponent(ctx))
        } catch (e: Exception) {
            false
        }

    /** Abre la pantalla del sistema que pide activar el administrador (solo bloqueo de pantalla). */
    fun requestLockAdmin(ctx: Context) {
        try {
            val i = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent(ctx))
                .putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    "Solo se usa para bloquear la pantalla con doble toque. No puede borrar ni leer nada de tu teléfono."
                )
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
        } catch (e: Exception) {
            toast(ctx, "Tu teléfono no permite activar el administrador de dispositivo")
        }
    }

    fun removeLockAdmin(ctx: Context) {
        try {
            dpm(ctx).removeActiveAdmin(adminComponent(ctx))
            toast(ctx, "Administrador desactivado")
        } catch (e: Exception) {
            toast(ctx, "No se pudo desactivar")
        }
    }

    fun lockScreen(ctx: Context) {
        if (isLockAdminActive(ctx)) {
            try {
                dpm(ctx).lockNow()
            } catch (e: Exception) {
                toast(ctx, "No se pudo bloquear la pantalla")
            }
        } else {
            toast(ctx, "Para bloquear con doble toque, actívalo en Ajustes > Gestos")
        }
    }

    // ------------------------------------------------------------------ Notificaciones

    /** Abre el panel de notificaciones (permiso EXPAND_STATUS_BAR; algunos teléfonos lo bloquean). */
    @Suppress("PrivateApi")
    fun openNotifications(ctx: Context) {
        try {
            val sbs = ctx.getSystemService("statusbar")
            val cls = Class.forName("android.app.StatusBarManager")
            cls.getMethod("expandNotificationsPanel").invoke(sbs)
        } catch (e: Throwable) {
            // sin permiso o bloqueado por el sistema
        }
    }

    // ------------------------------------------------------------------ Launcher predeterminado

    fun isDefaultLauncher(ctx: Context): Boolean {
        val i = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val ri = ctx.packageManager.resolveActivity(i, android.content.pm.PackageManager.MATCH_DEFAULT_ONLY)
        return ri?.activityInfo?.packageName == ctx.packageName
    }

    fun requestDefaultLauncher(activity: Activity) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                val rm = activity.getSystemService(Context.ROLE_SERVICE) as RoleManager
                if (rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                    @Suppress("DEPRECATION")
                    activity.startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME), 4711)
                    return
                }
            }
            activity.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        } catch (e: Exception) {
            try {
                activity.startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (_: Exception) {
            }
        }
    }

    // ------------------------------------------------------------------ PIN y biometría

    fun hashPin(pin: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val bytes = md.digest(("shenlong-salt:$pin").toByteArray())
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun biometricAvailable(ctx: Context): Boolean =
        BiometricManager.from(ctx).canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
            BiometricManager.BIOMETRIC_SUCCESS

    fun authenticate(activity: FragmentActivity, title: String, onSuccess: () -> Unit) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(activity, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onSuccess()
            }
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setNegativeButtonText("Cancelar")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK)
            .build()
        prompt.authenticate(info)
    }
}
