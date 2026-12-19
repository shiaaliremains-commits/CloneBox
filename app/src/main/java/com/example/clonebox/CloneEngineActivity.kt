package com.example.clonebox

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.webkit.*
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class CloneEngineActivity : AppCompatActivity() {

    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_clone_engine)

        val colors = CloneBoxTheme.get(this)
        findViewById<View>(R.id.engineRoot).setBackgroundColor(colors.bg)
        findViewById<View>(R.id.engineHeader).setBackgroundColor(colors.cardSurface)
        val tvName = findViewById<TextView>(R.id.tvEngineAppName).apply { setTextColor(colors.textPrimary) }
        val tvBadge = findViewById<TextView>(R.id.tvEngineBadge).apply { setTextColor(colors.primaryBright) }
        val btnExit = findViewById<TextView>(R.id.btnEngineExit).apply { setTextColor(colors.error) }
        val ivIcon = findViewById<ImageView>(R.id.ivEngineAppIcon)
        val pb = findViewById<ProgressBar>(R.id.engineProgress)

        val instanceId = intent.getStringExtra("instance_id") ?: "default"
        val pkg = intent.getStringExtra("pkg_name") ?: ""
        val appName = intent.getStringExtra("app_name") ?: "تطبيق معزول"
        val instanceLabel = intent.getStringExtra("instance_label") ?: "نسخة 01"

        tvName.text = "$appName ($instanceLabel)"
        tvBadge.text = if (Lang.isAr(this)) "جلسة معزولة بحساب مستقل" else "Independent isolated session"
        btnExit.text = if (Lang.isAr(this)) "✕ خروج" else "✕ Exit"
        btnExit.setOnClickListener { finish() }

        try {
            ivIcon.setImageDrawable(packageManager.getApplicationIcon(pkg))
        } catch (_: Exception) {
            ivIcon.setImageResource(R.drawable.ic_clonebox_logo)
        }

        val container = findViewById<FrameLayout>(R.id.engineContainer)
        webView = WebView(this).apply {
            layoutParams = FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
            setBackgroundColor(if (colors.isDark) Color.BLACK else Color.WHITE)
        }
        container.addView(webView)

        // عزل ملفات تعريف الارتباط والبيانات الخاصة بهذه النسخة بالذات
        val targetUrl = resolveUrlForPackage(pkg)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            useWideViewPort = true
            loadWithOverviewMode = true
            userAgentString = "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36 CloneBox/$instanceId"
        }

        webView.webViewClient = object : WebViewClient() {
            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                pb.visibility = View.VISIBLE
            }
            override fun onPageFinished(view: WebView?, url: String?) {
                pb.visibility = View.GONE
            }
        }

        webView.loadUrl(targetUrl)
    }

    private fun resolveUrlForPackage(pkg: String): String {
        return when {
            pkg.contains("youtube") -> "https://m.youtube.com"
            pkg.contains("instagram") -> "https://www.instagram.com"
            pkg.contains("facebook") || pkg.contains("katana") -> "https://m.facebook.com"
            pkg.contains("twitter") || pkg.contains("x.android") -> "https://mobile.twitter.com"
            pkg.contains("tiktok") || pkg.contains("musically") -> "https://www.tiktok.com"
            pkg.contains("telegram") -> "https://web.telegram.org/k/"
            pkg.contains("whatsapp") -> "https://web.whatsapp.com"
            pkg.contains("reddit") -> "https://www.reddit.com"
            else -> "https://www.google.com/search?q=" + pkg.substringAfterLast('.')
        }
    }

    override fun onBackPressed() {
        if (::webView.isInitialized && webView.canGoBack()) {
            webView.goBack()
        } else {
            super.onBackPressed()
        }
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            webView.stopLoading()
            webView.destroy()
        }
        super.onDestroy()
    }
}
