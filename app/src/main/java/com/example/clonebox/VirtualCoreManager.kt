package com.example.clonebox

import android.content.Context
import android.content.Intent
import android.widget.Toast
import java.io.File

object VirtualCoreManager {

    fun getVirtualDataDir(context: Context, instanceId: String): File {
        val dir = File(context.filesDir, "virtual_space/$instanceId")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun launchClonedApp(context: Context, instance: ClonedInstance) {
        val pm = context.packageManager
        try {
            val launchIntent = pm.getLaunchIntentForPackage(instance.packageName)
            if (launchIntent != null) {
                val containerIntent = Intent(context, VirtualAppContainerActivity::class.java).apply {
                    putExtra("EXTRA_TARGET_PKG", instance.packageName)
                    putExtra("EXTRA_INSTANCE_ID", instance.id)
                    putExtra("EXTRA_INSTANCE_LABEL", instance.instanceLabel)
                    putExtra("EXTRA_APP_NAME", instance.appName)
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK
                }
                context.startActivity(containerIntent)
            } else {
                Toast.makeText(context, "هذا التطبيق غير قابل للتشغيل بشكل مستقل", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(context, "تعذر تشغيل النسخة: ${e.localizedMessage}", Toast.LENGTH_LONG).show()
        }
    }
}
