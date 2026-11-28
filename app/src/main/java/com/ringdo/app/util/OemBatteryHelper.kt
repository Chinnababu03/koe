package com.ringdo.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

/**
 * Universal OEM Battery Optimisation & AutoStart helper.
 *
 * Works on every major Android manufacturer including:
 * Samsung (One UI), Xiaomi / MIUI, Realme / Oppo (ColorOS),
 * OnePlus (OxygenOS), Vivo (FuntouchOS / OriginOS),
 * Huawei / Honor (EMUI / MagicOS), Asus (ZenUI),
 * Motorola, Sony, Nokia — and plain AOSP / Pixel.
 *
 * Usage: OemBatteryHelper.openBatteryOptimisation(context)
 *        OemBatteryHelper.openAutoStart(context)
 */
object OemBatteryHelper {

    // ─── Manufacturer constants ───────────────────────────────────────────────
    private val mfr get() = Build.MANUFACTURER.lowercase()
    private val brand get() = Build.BRAND.lowercase()

    private val isSamsung get() = mfr.contains("samsung")
    private val isXiaomi get() = mfr.contains("xiaomi") || brand.contains("redmi") || brand.contains("poco")
    private val isRealme get() = mfr.contains("realme") || brand.contains("realme")
    private val isOppo get() = mfr.contains("oppo") || brand.contains("oppo")
    private val isOnePlus get() = mfr.contains("oneplus") || brand.contains("oneplus")
    private val isVivo get() = mfr.contains("vivo") || brand.contains("vivo")
    private val isHuawei get() = mfr.contains("huawei") || brand.contains("huawei")
    private val isHonor get() = mfr.contains("honor") || brand.contains("honor")
    private val isAsus get() = mfr.contains("asus") || brand.contains("asus")

    // ─── Battery optimisation ────────────────────────────────────────────────

    /**
     * Open the most specific battery-exemption screen for the current OEM.
     * Falls back to the standard Android battery optimisation screen.
     */
    fun openBatteryOptimisation(context: Context) {
        val intent = when {
            isXiaomi -> buildIntent(
                "com.miui.powerkeeper",
                "com.miui.powerkeeper.ui.HideAppNotificationPowerActivity"
            ) ?: buildMiuiBatteryIntent()

            isRealme || isOppo -> buildIntent(
                "com.coloros.oppoguardelf",
                "com.coloros.oppoguardelf.power.startupapp.StartupAppListActivity"
            ) ?: buildIntent(
                "com.coloros.safecenter",
                "com.coloros.safecenter.permission.startup.StartupAppListActivity"
            ) ?: buildIntent(
                "com.oplus.safe",
                "com.oplus.safe.permission.startup.StartupAppListActivity"
            )

            isOnePlus -> buildIntent(
                "com.oneplus.opti",
                "com.oneplus.opti.ui.AppStartMgrActivity"
            ) ?: buildIntent(
                "com.coloros.safecenter",
                "com.coloros.safecenter.permission.startup.StartupAppListActivity"
            )

            isSamsung -> buildIntent(
                "com.samsung.android.lool",
                "com.samsung.android.sm.battery.ui.BatteryActivity"
            ) ?: buildIntent(
                "com.samsung.android.sm_cn",
                "com.samsung.android.sm.battery.ui.BatteryActivity"
            )

            isVivo -> buildIntent(
                "com.iqoo.secure",
                "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity"
            ) ?: buildIntent(
                "com.vivo.permissionmanager",
                "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"
            )

            isHuawei -> buildIntent(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.optimize.process.ProtectActivity"
            )

            isHonor -> buildIntent(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.optimize.process.ProtectActivity"
            )

            isAsus -> buildIntent(
                "com.asus.mobilemanager",
                "com.asus.mobilemanager.powersaver.PowerSaverSettings"
            )

            else -> null
        } ?: standardBatteryOptimisationIntent(context)

        safeStart(context, intent)
    }

    /**
     * Open the OEM's AutoStart / Background App manager.
     * On stock Android there is no equivalent; falls back to App Info.
     */
    fun openAutoStart(context: Context) {
        val intent = when {
            isXiaomi -> buildIntent(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity"
            )

            isRealme || isOppo -> buildIntent(
                "com.coloros.oppoguardelf",
                "com.coloros.oppoguardelf.power.startupapp.StartupAppListActivity"
            ) ?: buildIntent(
                "com.oplus.safe",
                "com.oplus.safe.permission.startup.StartupAppListActivity"
            )

            isOnePlus -> buildIntent(
                "com.oneplus.opti",
                "com.oneplus.opti.ui.AppStartMgrActivity"
            )

            isSamsung -> buildIntent(
                "com.samsung.android.lool",
                "com.samsung.android.sm.battery.ui.BatteryActivity"
            )

            isVivo -> buildIntent(
                "com.vivo.permissionmanager",
                "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"
            )

            isHuawei -> buildIntent(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
            )

            isHonor -> buildIntent(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
            )

            else -> null
        } ?: appInfoIntent(context)

        safeStart(context, intent)
    }

    // ─── Standard fallbacks ──────────────────────────────────────────────────

    private fun standardBatteryOptimisationIntent(context: Context): Intent =
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }

    private fun appInfoIntent(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }

    private fun buildMiuiBatteryIntent(): Intent? =
        buildIntent("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HideAppNotificationPowerActivity")
            ?.apply { putExtra("package_name", "com.ringdo.app") }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private fun buildIntent(pkg: String, cls: String): Intent? = try {
        Intent().setClassName(pkg, cls).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    } catch (e: Exception) {
        null
    }

    private fun safeStart(context: Context, intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            // Ultimate fallback — open notification settings
            try {
                context.startActivity(
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    }
                )
            } catch (ignored: Exception) { /* nothing we can do */ }
        }
    }

    /** Human-readable OEM name for display in Settings UI */
    fun oemDisplayName(): String = when {
        isXiaomi -> "Xiaomi / MIUI"
        isRealme -> "Realme UI"
        isOppo -> "OPPO / ColorOS"
        isOnePlus -> "OnePlus / OxygenOS"
        isSamsung -> "Samsung / One UI"
        isVivo -> "Vivo / FuntouchOS"
        isHuawei -> "Huawei / EMUI"
        isHonor -> "Honor / MagicOS"
        isAsus -> "Asus / ZenUI"
        else -> "Android"
    }

    /** Whether this OEM is known to aggressively kill background processes */
    fun isAggressiveOem(): Boolean =
        isXiaomi || isRealme || isOppo || isOnePlus || isHuawei || isHonor || isVivo
}
