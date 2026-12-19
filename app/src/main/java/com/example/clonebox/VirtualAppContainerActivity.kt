package com.example.clonebox

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class VirtualAppContainerActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val targetPkg = intent.getStringExtra("EXTRA_TARGET_PKG") ?: ""
        val instanceId = intent.getStringExtra("EXTRA_INSTANCE_ID") ?: "default"

        if (targetPkg.isEmpty()) {
            finish()
            return
        }

        try {
            val instanceDataDir = VirtualCoreManager.getVirtualDataDir(this, instanceId)
            val pm = packageManager
            val launchIntent = pm.getLaunchIntentForPackage(targetPkg)

            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_MULTIPLE_TASK)
                launchIntent.putExtra("INFINITE_CLONE_ID", instanceId)
                launchIntent.putExtra("CLONEBOX_DATA_DIR", instanceDataDir.absolutePath)
                startActivity(launchIntent)
            } else {
                Toast.makeText(this, "تعذر فتح نقطة الدخول للتطبيق المستهدف", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "فشل التشغيل: ${e.message}", Toast.LENGTH_LONG).show()
        } finally {
            finish()
        }
    }
}
