package com.example.clonebox

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.android.material.materialswitch.MaterialSwitch

data class InstalledAppItem(val name: String, val packageName: String, val icon: Drawable)

class MainActivity : AppCompatActivity() {

    private lateinit var colors: BoxColors
    private lateinit var bottomNav: BottomNavigationView
    private lateinit var fab: ExtendedFloatingActionButton
    private lateinit var pages: List<View>
    private var currentTab = 0

    private val clonedList = mutableListOf<ClonedInstance>()
    private val installedApps = mutableListOf<InstalledAppItem>()
    private val filteredInstalled = mutableListOf<InstalledAppItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bottomNav = findViewById(R.id.bottomNav)
        fab = findViewById(R.id.fabClone)
        pages = listOf(
            findViewById(R.id.pageSpace),
            findViewById(R.id.pageAdd),
            findViewById(R.id.pagePrivacy),
            findViewById(R.id.pageSettings)
        )

        setupNavigation()
        setupTheme()
        setupPrivacy()
        loadClonedInstances()
        loadInstalledAppsAsync()
    }

    private fun setupNavigation() {
        bottomNav.setOnItemSelectedListener { item ->
            val idx = when (item.itemId) {
                R.id.nav_space -> 0
                R.id.nav_add -> 1
                R.id.nav_privacy -> 2
                R.id.nav_settings -> 3
                else -> 0
            }
            if (idx != currentTab) {
                pages[currentTab].visibility = View.GONE
                currentTab = idx
                pages[idx].alpha = 0f
                pages[idx].visibility = View.VISIBLE
                pages[idx].animate().alpha(1f).setDuration(240).start()
                if (idx == 0) fab.show() else fab.hide()
            }
            true
        }

        fab.setOnClickListener { bottomNav.selectedItemId = R.id.nav_add }
        findViewById<TextView>(R.id.btnQuickAddApp).setOnClickListener { bottomNav.selectedItemId = R.id.nav_add }
        findViewById<MaterialButton>(R.id.btnEmptyAdd).setOnClickListener { bottomNav.selectedItemId = R.id.nav_add }

        findViewById<TextView>(R.id.btnQuickFreeze).setOnClickListener {
            clonedList.forEach { it.isIdlePaused = true }
            CloneBoxStorage.saveInstances(this, clonedList)
            renderClonedGrid()
            Toast.makeText(this, "تم تجميد جميع النسخ المعزولة بنجاح", Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupTheme() {
        colors = CloneBoxTheme.get(this)
        findViewById<View>(R.id.rootCoordinator).setBackgroundColor(colors.bg)
        findViewById<TextView>(R.id.tvHeaderTitle).setTextColor(colors.textPrimary)
        findViewById<TextView>(R.id.tvHeaderSub).setTextColor(colors.textSecondary)

        bottomNav.setBackgroundColor(colors.bgSecondary)
        val navStates = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(colors.primaryAccent, colors.textSecondary)
        )
        bottomNav.itemIconTintList = navStates
        bottomNav.itemTextColor = navStates
        bottomNav.itemActiveIndicatorColor = ColorStateList.valueOf(colors.primaryContainer)

        fab.backgroundTintList = ColorStateList.valueOf(colors.primaryAccent)
        fab.setTextColor(colors.onAccent)
        fab.iconTint = ColorStateList.valueOf(colors.onAccent)

        findViewById<View>(R.id.cardStatus).background = CloneBoxTheme.makeCardBg(colors.cardSurface, colors.outline, 24f, this)
        findViewById<TextView>(R.id.tvStatusTitle).setTextColor(colors.textPrimary)
        findViewById<TextView>(R.id.tvStatusSub).setTextColor(colors.textSecondary)
        findViewById<TextView>(R.id.btnQuickFreeze).apply {
            setTextColor(colors.primaryAccent)
            background = CloneBoxTheme.makeCardBg(colors.primaryContainer, Color.TRANSPARENT, 100f, this@MainActivity)
        }

        listOf(R.id.metricCard1, R.id.metricCard2, R.id.metricCard3).forEach {
            findViewById<View>(it).background = CloneBoxTheme.makeCardBg(colors.cardSurface, colors.outline, 18f, this)
        }
        findViewById<TextView>(R.id.tvMetricAppsCount).setTextColor(colors.primaryAccent)
        findViewById<TextView>(R.id.tvMetricProtected).setTextColor(colors.secondaryAccent)
        findViewById<TextView>(R.id.tvMetricStatus).setTextColor(colors.success)
        listOf(R.id.tvMetricAppsLbl, R.id.tvMetricProtectedLbl, R.id.tvMetricStatusLbl, R.id.tvAppsSectionTitle).forEach {
            findViewById<TextView>(it).setTextColor(colors.textSecondary)
        }
        findViewById<TextView>(R.id.btnQuickAddApp).setTextColor(colors.primaryAccent)

        findViewById<View>(R.id.searchContainer).background = CloneBoxTheme.makeCardBg(colors.surface, colors.outline, 16f, this)
        findViewById<EditText>(R.id.etSearchInstalled).apply {
            setTextColor(colors.textPrimary)
            setHintTextColor(colors.textMuted)
        }

        findViewById<View>(R.id.cardPrivacyMaster).background = CloneBoxTheme.makeCardBg(colors.cardSurface, colors.outline, 22f, this)
        findViewById<View>(R.id.cardPrivacyOptions).background = CloneBoxTheme.makeCardBg(colors.cardSurface, colors.outline, 22f, this)
        findViewById<TextView>(R.id.tvPrivacyCardTitle).setTextColor(colors.textPrimary)
        findViewById<TextView>(R.id.tvPrivacyCardSub).setTextColor(colors.textSecondary)
        findViewById<TextView>(R.id.tvLockOnExitLbl).setTextColor(colors.textPrimary)
        findViewById<TextView>(R.id.tvDisguiseLbl).setTextColor(colors.textPrimary)
        findViewById<MaterialButton>(R.id.btnSetPin).apply {
            setBackgroundColor(colors.primaryAccent)
            setTextColor(colors.onAccent)
        }

        findViewById<View>(R.id.cardSetAppear).background = CloneBoxTheme.makeCardBg(colors.cardSurface, colors.outline, 20f, this)
        findViewById<View>(R.id.cardSetAbout).background = CloneBoxTheme.makeCardBg(colors.cardSurface, colors.outline, 20f, this)
        findViewById<TextView>(R.id.tvSetAppearHdr).setTextColor(colors.textSecondary)
        findViewById<TextView>(R.id.tvSetAboutHdr).setTextColor(colors.textSecondary)
        findViewById<TextView>(R.id.tvAmoledLbl).setTextColor(colors.textPrimary)
        findViewById<TextView>(R.id.tvAppNameVer).setTextColor(colors.textPrimary)
        findViewById<TextView>(R.id.tvAppAboutDesc).setTextColor(colors.textSecondary)

        val prefs = getSharedPreferences("CloneBoxPrefs", Context.MODE_PRIVATE)
        findViewById<MaterialSwitch>(R.id.switchAmoled).apply {
            isChecked = prefs.getBoolean("amoled_black", false)
            setOnCheckedChangeListener { _, on ->
                prefs.edit().putBoolean("amoled_black", on).apply()
                setupTheme()
                renderClonedGrid()
            }
        }
        findViewById<ChipGroup>(R.id.chipsTheme).setOnCheckedStateChangeListener { _, ids ->
            val isLight = ids.firstOrNull() == R.id.chipLight
            prefs.edit().putString("theme_mode", if (isLight) "light" else "dark").apply()
            setupTheme()
            renderClonedGrid()
        }
    }

    private fun setupPrivacy() {
        val prefs = getSharedPreferences("CloneBoxPrefs", Context.MODE_PRIVATE)
        findViewById<ImageView>(R.id.btnHeaderLock).setOnClickListener {
            val hasPin = prefs.getString("master_pin", "")?.isNotEmpty() == true
            if (hasPin) promptPinDialog(false)
            else {
                Toast.makeText(this, "عين رمز PIN أولاً من تبويب الخصوصية", Toast.LENGTH_SHORT).show()
                bottomNav.selectedItemId = R.id.nav_privacy
            }
        }
        findViewById<MaterialButton>(R.id.btnSetPin).setOnClickListener { promptPinDialog(true) }
        findViewById<MaterialSwitch>(R.id.switchLockOnExit).apply {
            isChecked = prefs.getBoolean("lock_on_exit", true)
            setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("lock_on_exit", on).apply() }
        }
        findViewById<MaterialSwitch>(R.id.switchDisguise).apply {
            isChecked = prefs.getBoolean("app_disguise", false)
            setOnCheckedChangeListener { _, on -> prefs.edit().putBoolean("app_disguise", on).apply() }
        }
    }

    private fun promptPinDialog(isSettingNew: Boolean) {
        val prefs = getSharedPreferences("CloneBoxPrefs", Context.MODE_PRIVATE)
        val et = EditText(this).apply {
            hint = if (isSettingNew) "أدخل 4 أرقام" else "أدخل رمز PIN الحالي"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            gravity = Gravity.CENTER
            textSize = 20f
        }
        AlertDialog.Builder(this)
            .setTitle(if (isSettingNew) "تعيين رمز PIN" else "تأكيد الرمز")
            .setView(et)
            .setPositiveButton("تأكيد") { _, _ ->
                val entered = et.text.toString().trim()
                if (isSettingNew) {
                    if (entered.length >= 4) {
                        prefs.edit().putString("master_pin", entered).apply()
                        Toast.makeText(this, "تم تعيين رمز PIN بنجاح ✓", Toast.LENGTH_SHORT).show()
                    } else Toast.makeText(this, "يجب أن يكون 4 أرقام على الأقل", Toast.LENGTH_SHORT).show()
                } else {
                    val saved = prefs.getString("master_pin", "")
                    if (entered == saved) Toast.makeText(this, "تم التحقق بنجاح ✓", Toast.LENGTH_SHORT).show()
                    else Toast.makeText(this, "رمز خاطئ!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun loadClonedInstances() {
        clonedList.clear()
        clonedList.addAll(CloneBoxStorage.loadInstances(this))
        renderClonedGrid()
    }

    private fun renderClonedGrid() {
        val grid = findViewById<GridLayout>(R.id.gridApps)
        grid.removeAllViews()

        val empty = findViewById<View>(R.id.emptySpaceState)
        if (clonedList.isEmpty()) {
            empty.visibility = View.VISIBLE
            grid.visibility = View.GONE
        } else {
            empty.visibility = View.GONE
            grid.visibility = View.VISIBLE
            clonedList.forEach { instance -> grid.addView(buildClonedAppTile(instance)) }
        }

        findViewById<TextView>(R.id.tvMetricAppsCount).text = "${clonedList.size}"
        findViewById<TextView>(R.id.tvMetricProtected).text = "${clonedList.count { it.isLocked }}"
    }

    private fun buildClonedAppTile(instance: ClonedInstance): View {
        val v = LayoutInflater.from(this).inflate(R.layout.item_cloned_app_tile, null, false)
        val d = resources.displayMetrics.density
        val size = (resources.displayMetrics.widthPixels - (64 * d)) / 3
        v.layoutParams = ViewGroup.MarginLayoutParams(size.toInt(), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            setMargins((4 * d).toInt(), (4 * d).toInt(), (4 * d).toInt(), (10 * d).toInt())
        }
        v.background = CloneBoxTheme.makeCardBg(colors.cardSurface, colors.outline, 20f, this)

        val ivIcon = v.findViewById<ImageView>(R.id.ivTileAppIcon)
        try {
            ivIcon.setImageDrawable(packageManager.getApplicationIcon(instance.packageName))
        } catch (_: Exception) {
            ivIcon.setImageResource(R.drawable.ic_clonebox_logo)
        }

        v.findViewById<TextView>(R.id.tvTileAppName).apply {
            text = instance.appName
            setTextColor(colors.textPrimary)
        }
        v.findViewById<TextView>(R.id.tvTileInstanceLabel).apply {
            text = instance.instanceLabel
            setTextColor(colors.primaryBright)
        }
        v.findViewById<ImageView>(R.id.ivTileLockBadge).apply {
            visibility = if (instance.isLocked) View.VISIBLE else View.GONE
            setColorFilter(colors.primaryAccent)
        }

        v.setOnClickListener {
            val intent = packageManager.getLaunchIntentForPackage(instance.packageName)
            if (intent != null) {
                instance.lastOpenedAt = System.currentTimeMillis()
                instance.isIdlePaused = false
                CloneBoxStorage.saveInstances(this, clonedList)
                startActivity(intent)
            } else {
                Toast.makeText(this, "تعذر تشغيل الحاوية لهذا التطبيق", Toast.LENGTH_SHORT).show()
            }
        }

        v.setOnLongClickListener {
            showInstanceActionsDialog(instance)
            true
        }
        return v
    }

    private fun showInstanceActionsDialog(item: ClonedInstance) {
        val options = arrayOf("فتح التطبيق", "تغيير اسم النسخة", if (item.isLocked) "إلغاء قفل النسخة" else "قفل النسخة برمز", "حذف هذه النسخة")
        AlertDialog.Builder(this)
            .setTitle("${item.appName} (${item.instanceLabel})")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> packageManager.getLaunchIntentForPackage(item.packageName)?.let { startActivity(it) }
                    1 -> promptRenameDialog(item)
                    2 -> {
                        item.isLocked = !item.isLocked
                        CloneBoxStorage.saveInstances(this, clonedList)
                        renderClonedGrid()
                    }
                    3 -> {
                        clonedList.remove(item)
                        CloneBoxStorage.saveInstances(this, clonedList)
                        renderClonedGrid()
                        Toast.makeText(this, "تم حذف النسخة", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    private fun promptRenameDialog(item: ClonedInstance) {
        val et = EditText(this).apply { setText(item.instanceLabel); setSelectAllOnFocus(true) }
        AlertDialog.Builder(this)
            .setTitle("تسمية النسخة")
            .setView(et)
            .setPositiveButton("حفظ") { _, _ ->
                val newLabel = et.text.toString().trim()
                if (newLabel.isNotEmpty()) {
                    item.instanceLabel = newLabel
                    CloneBoxStorage.saveInstances(this, clonedList)
                    renderClonedGrid()
                }
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun loadInstalledAppsAsync() {
        val pb = findViewById<ProgressBar>(R.id.pbLoadingInstalled)
        val etSearch = findViewById<EditText>(R.id.etSearchInstalled)

        Thread {
            val mainIntent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
            val resolved = packageManager.queryIntentActivities(mainIntent, 0)
                .map {
                    InstalledAppItem(
                        name = it.loadLabel(packageManager).toString(),
                        packageName = it.activityInfo.packageName,
                        icon = it.loadIcon(packageManager)
                    )
                }
                .filter { it.packageName != packageName }
                .distinctBy { it.packageName }
                .sortedBy { it.name.lowercase() }

            runOnUiThread {
                installedApps.clear()
                installedApps.addAll(resolved)
                filteredInstalled.clear()
                filteredInstalled.addAll(resolved)
                pb.visibility = View.GONE
                renderInstalledList()
            }
        }.start()

        etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val q = s?.toString()?.trim()?.lowercase() ?: ""
                filteredInstalled.clear()
                if (q.isEmpty()) filteredInstalled.addAll(installedApps)
                else filteredInstalled.addAll(installedApps.filter { it.name.lowercase().contains(q) || it.packageName.lowercase().contains(q) })
                renderInstalledList()
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun renderInstalledList() {
        val listCont = findViewById<LinearLayout>(R.id.listInstalledAppsContainer)
        listCont.removeAllViews()

        filteredInstalled.forEach { appItem ->
            val row = LayoutInflater.from(this).inflate(R.layout.item_add_app_row, listCont, false)
            row.background = CloneBoxTheme.makeCardBg(colors.cardSurface, colors.outline, 16f, this)

            row.findViewById<ImageView>(R.id.ivRowAppIcon).setImageDrawable(appItem.icon)
            row.findViewById<TextView>(R.id.tvRowAppName).apply { text = appItem.name; setTextColor(colors.textPrimary) }
            row.findViewById<TextView>(R.id.tvRowAppPkg).apply { text = appItem.packageName; setTextColor(colors.textSecondary) }

            val btnClone = row.findViewById<TextView>(R.id.btnRowClone).apply {
                setTextColor(colors.primaryAccent)
                background = CloneBoxTheme.makeCardBg(colors.primaryContainer, Color.TRANSPARENT, 12f, this@MainActivity)
            }

            btnClone.setOnClickListener {
                val nextNum = clonedList.count { it.packageName == appItem.packageName } + 1
                val newInstance = ClonedInstance(
                    packageName = appItem.packageName,
                    appName = appItem.name,
                    instanceLabel = "نسخة ${String.format("%02d", nextNum)}"
                )
                clonedList.add(newInstance)
                CloneBoxStorage.saveInstances(this, clonedList)
                renderClonedGrid()
                Toast.makeText(this, "تم إنشاء ${newInstance.instanceLabel} لـ ${appItem.name} في المساحة الخاصة ✓", Toast.LENGTH_SHORT).show()
                bottomNav.selectedItemId = R.id.nav_space
            }

            listCont.addView(row)
        }
    }
}
