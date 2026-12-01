package app.smsbombshield.system

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

/** Two ways to reject calls: hold the call-screening role, or use phone permissions beside another caller-ID app. */
object CallSetup {
    val PHONE_PERMISSIONS = arrayOf(
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.ANSWER_PHONE_CALLS,
    )

    fun hasRole(context: Context): Boolean =
        context.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_CALL_SCREENING)

    fun hasPhonePermissions(context: Context): Boolean = PHONE_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }

    fun isConfigured(context: Context): Boolean = hasRole(context) || hasPhonePermissions(context)

    fun isTruecallerInstalled(context: Context): Boolean = try {
        context.packageManager.getPackageInfo("com.truecaller", 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
}
