package com.terminaljul

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast

object TermuxBridge {
    fun isInstalled(context: Context): Boolean = try {
        context.packageManager.getPackageInfo("com.termux", 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    // Opens the Termux app. User runs Ubuntu/Kiro there.
    // This avoids silently executing arbitrary commands in another app.
    fun openTermux(context: Context) {
        val launch = context.packageManager.getLaunchIntentForPackage("com.termux")
        if (launch != null) {
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(launch)
        } else {
            Toast.makeText(
                context,
                "Termux belum terpasang. Instal dari sumber resmi Termux.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
