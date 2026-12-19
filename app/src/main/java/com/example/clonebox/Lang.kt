package com.example.clonebox

import android.content.Context

object Lang {
    fun isAr(ctx: Context): Boolean {
        return ctx.getSharedPreferences("CloneBoxPrefs", Context.MODE_PRIVATE).getString("app_lang", "ar") == "ar"
    }

    fun toggle(ctx: Context) {
        val next = if (isAr(ctx)) "en" else "ar"
        ctx.getSharedPreferences("CloneBoxPrefs", Context.MODE_PRIVATE).edit().putString("app_lang", next).apply()
    }

    fun get(ctx: Context, key: String): String {
        val ar = isAr(ctx)
        return when (key) {
            "title" -> if (ar) "CloneBox" else "CloneBox"
            "sub" -> if (ar) "المساحة الافتراضية المعزولة" else "Isolated Virtual Space"
            "status_ready" -> if (ar) "المساحة جاهزة وتعمل باستقلالية" else "Private space is active & ready"
            "status_active" -> if (ar) "الجلسات معزولة بالكامل" else "Sessions are fully isolated"
            "instances" -> if (ar) "النسخ النشطة" else "Active Clones"
            "isolated" -> if (ar) "عزل الحسابات" else "Isolated"
            "privacy" -> if (ar) "خصوصية كاملة" else "Privacy 100%"
            "my_apps" -> if (ar) "تطبيقاتك المعزولة" else "Your Isolated Apps"
            "add_app" -> if (ar) "+ إضافة تطبيق" else "+ Add App"
            "empty_title" -> if (ar) "لا توجد نسخ بعد" else "No Clones Yet"
            "empty_sub" -> if (ar) "أضف تطبيقك الأول لفتح حساب مستقل ومعزول" else "Add your first app to run an independent account"
            "search_hint" -> if (ar) "ابحث عن تطبيق لتكراره..." else "Search apps to clone..."
            "clone_btn" -> if (ar) "+ استنساخ بحساب جديد" else "+ Clone New Account"
            "settings" -> if (ar) "الإعدادات" else "Settings"
            "theme" -> if (ar) "المظهر الداكن / الفاتح" else "Dark / Light Theme"
            "amoled" -> if (ar) "أسود AMOLED خالص" else "Pure AMOLED Black"
            "security" -> if (ar) "الأمان والرمز السري" else "PIN & Security"
            "set_pin" -> if (ar) "تعيين رمز قفل" else "Set Security PIN"
            "open" -> if (ar) "فتح النسخة" else "Open Instance"
            "rename" -> if (ar) "تسمية النسخة" else "Rename Instance"
            "delete" -> if (ar) "حذف النسخة" else "Delete Instance"
            "del_confirm" -> if (ar) "هل تريد حذف هذه النسخة وبياناتها؟" else "Delete this clone and its data?"
            "freeze_all" -> if (ar) "تجميد الحسابات" else "Freeze All"
            "frozen_toast" -> if (ar) "تم تجميد الجلسات لتوفير الرام" else "Sessions frozen to save RAM"
            "clone_success" -> if (ar) "تم إنشاء نسخة معزولة بحساب جديد بنجاح ✓" else "Isolated clone created successfully ✓"
            else -> key
        }
    }
}
