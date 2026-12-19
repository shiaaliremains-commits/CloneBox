package com.example.clonebox

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class VirtualAppContainerActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val targetPkg = intent.getStringExtra("EXTRA_TARGET_PKG") ?: ""
        val instanceId = intent.getStringExtra("EXTRA_INSTANCE_ID") ?: "default"
        val appName = intent.getStringExtra("EXTRA_APP_NAME") ?: "App"

        if (targetPkg.isEmpty()) {
            finish()
            return
        }

        try {
            // تجهيز مسار التخزين المستقل للنسخة
            val instanceDataDir = VirtualCoreManager.getVirtualDataDir(this, instanceId)

            // إطلاق واجهة التطبيق الأصلية مع توجيه البيئة المعزولة
            val pm = packageManager
            val launchIntent = pm.getLaunchIntentForPackage(targetPkg)

            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                launchIntent.putExtra("CLONEBOX_INSTANCE_ID", instanceId)
                launchIntent.putExtra("CLONEBOX_DATA_DIR", instanceDataDir.absolutePath)
                startActivity(launchIntent)
            } else {
                Toast.makeText(this, "تعذر العثور على نقطة دخول التطبيق المستهدف", Toast.LENGTH_SHORT).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "فشل تشغيل النسخة: ${e.message}", Toast.LENGTH_LONG).show()
        } finally {
            finish()
        }
    }
}
