package com.example.clonebox

import android.app.AlertDialog
import android.content.Context
import android.content.Intent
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
        setupLanguageAndTheme()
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
                pages[idx].animate().alpha(1f).setDuration(220).start()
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
            Toast.makeText(this, Lang.get(this, "frozen_toast"), Toast.LENGTH_SHORT).show()
        }
    }

    private fun setupLanguageAndTheme() {
        colors = CloneBoxTheme.get(this)
        val isAr = Lang.isAr(this)
        findViewById<View>(R.id.rootCoordinator).apply {
            setBackgroundColor(colors.bg)
            layoutDirection = if (isAr) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        }

        findViewById<TextView>(R.id.tvHeaderTitle).apply { text = Lang.get(this@MainActivity, "title"); setTextColor(colors.textPrimary) }
        findViewById<TextView>(R.id.tvHeaderSub).apply { text = Lang.get(this@MainActivity, "sub"); setTextColor(colors.textSecondary) }
        findViewById<TextView>(R.id.btnLangToggle).apply {
            text = if (isAr) "EN" else "عربي"
            setTextColor(colors.primaryBright)
            background = CloneBoxTheme.makeCardBg(colors.primaryContainer, Color.TRANSPARENT, 100f, this@MainActivity)
            setOnClickListener {
                Lang.toggle(this@MainActivity)
                setupLanguageAndTheme()
                renderClonedGrid()
                renderInstalledList()
            }
        }

        findViewById<View>(R.id.cardStatus).background = CloneBoxTheme.makeCardBg(colors.cardSurface, colors.outline, 20f, this)
        findViewById<TextView>(R.id.tvStatusTitle).apply { text = Lang.get(this@MainActivity, "status_ready"); setTextColor(colors.textPrimary) }
        findViewById<TextView>(R.id.tvStatusSub).apply { text = Lang.get(this@MainActivity, "status_active"); setTextColor(colors.textSecondary) }
        findViewById<TextView>(R.id.btnQuickFreeze).apply {
            text = Lang.get(this@MainActivity, "freeze_all")
            setTextColor(colors.primaryBright)
            background = CloneBoxTheme.makeCardBg(colors.primaryContainer, Color.TRANSPARENT, 100f, this@MainActivity)
        }

        findViewById<TextView>(R.id.tvAppsSectionTitle).apply { text = Lang.get(this@MainActivity, "my_apps"); setTextColor(colors.textSecondary) }
        findViewById<TextView>(R.id.btnQuickAddApp).apply { text = Lang.get(this@MainActivity, "add_app"); setTextColor(colors.primaryBright) }
        findViewById<TextView>(R.id.tvEmptyTitle).apply { text = Lang.get(this@MainActivity, "empty_title"); setTextColor(colors.textPrimary) }
        findViewById<TextView>(R.id.tvEmptySub).apply { text = Lang.get(this@MainActivity, "empty_sub"); setTextColor(colors.textSecondary) }
        findViewById<MaterialButton>(R.id.btnEmptyAdd).apply { text = Lang.get(this@MainActivity, "add_app"); setBackgroundColor(colors.primaryAccent); setTextColor(colors.onAccent) }

        findViewById<View>(R.id.searchContainer).background = CloneBoxTheme.makeCardBg(colors.surface, colors.outline, 16f, this)
        findViewById<EditText>(R.id.etSearchInstalled).apply {
            hint = Lang.get(this@MainActivity, "search_hint")
            setTextColor(colors.textPrimary)
            setHintTextColor(colors.textMuted)
        }

        findViewById<View>(R.id.cardPrivacyMaster).background = CloneBoxTheme.makeCardBg(colors.cardSurface, colors.outline, 20f, this)
        findViewById<TextView>(R.id.tvPrivacyCardTitle).apply { text = Lang.get(this@MainActivity, "security"); setTextColor(colors.textPrimary) }
        findViewById<MaterialButton>(R.id.btnSetPin).apply { text = Lang.get(this@MainActivity, "set_pin"); setBackgroundColor(colors.primaryAccent); setTextColor(colors.onAccent) }

        findViewById<View>(R.id.cardSetAppear).background = CloneBoxTheme.makeCardBg(colors.cardSurface, colors.outline, 20f, this)
        findViewById<TextView>(R.id.tvSetAppearHdr).apply { text = Lang.get(this@MainActivity, "theme"); setTextColor(colors.textSecondary) }
        findViewById<TextView>(R.id.tvAmoledLbl).apply { text = Lang.get(this@MainActivity, "amoled"); setTextColor(colors.textPrimary) }

        bottomNav.apply {
            setBackgroundColor(colors.bgSecondary)
            val navStates = ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()), intArrayOf(colors.primaryAccent, colors.textSecondary))
            itemIconTintList = navStates
            itemTextColor = navStates
            itemActiveIndicatorColor = ColorStateList.valueOf(colors.primaryContainer)
            menu.findItem(R.id.nav_space).title = if (isAr) "المساحة" else "Space"
            menu.findItem(R.id.nav_add).title = if (isAr) "إضافة" else "Add"
            menu.findItem(R.id.nav_privacy).title = if (isAr) "الخصوصية" else "Privacy"
            menu.findItem(R.id.nav_settings).title = if (isAr) "الإعدادات" else "Settings"
        }

        fab.apply {
            text = Lang.get(this@MainActivity, "add_app")
            backgroundTintList = ColorStateList.valueOf(colors.primaryAccent)
            setTextColor(colors.onAccent)
            iconTint = ColorStateList.valueOf(colors.onAccent)
        }

        val prefs = getSharedPreferences("CloneBoxPrefs", Context.MODE_PRIVATE)
        findViewById<MaterialSwitch>(R.id.switchAmoled).apply {
            isChecked = prefs.getBoolean("amoled_black", false)
            setOnCheckedChangeListener { _, on ->
                prefs.edit().putBoolean("amoled_black", on).apply()
                setupLanguageAndTheme()
                renderClonedGrid()
            }
        }
        findViewById<ChipGroup>(R.id.chipsTheme).setOnCheckedStateChangeListener { _, ids ->
            val isLight = ids.firstOrNull() == R.id.chipLight
            prefs.edit().putString("theme_mode", if (isLight) "light" else "dark").apply()
            setupLanguageAndTheme()
            renderClonedGrid()
        }
    }

    private fun setupPrivacy() {
        val prefs = getSharedPreferences("CloneBoxPrefs", Context.MODE_PRIVATE)
        findViewById<ImageView>(R.id.btnHeaderLock).setOnClickListener {
            val hasPin = prefs.getString("master_pin", "")?.isNotEmpty() == true
            if (hasPin) promptPinDialog(false)
            else {
                Toast.makeText(this, Lang.get(this, "set_pin"), Toast.LENGTH_SHORT).show()
                bottomNav.selectedItemId = R.id.nav_privacy
            }
        }
        findViewById<MaterialButton>(R.id.btnSetPin).setOnClickListener { promptPinDialog(true) }
    }

    private fun promptPinDialog(isSettingNew: Boolean) {
        val prefs = getSharedPreferences("CloneBoxPrefs", Context.MODE_PRIVATE)
        val et = EditText(this).apply {
            hint = if (isSettingNew) "PIN (4 Digits)" else "Enter PIN"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            gravity = Gravity.CENTER
            textSize = 20f
        }
        AlertDialog.Builder(this)
            .setTitle(if (isSettingNew) "PIN" else "Unlock PIN")
            .setView(et)
            .setPositiveButton("OK") { _, _ ->
                val entered = et.text.toString().trim()
                if (isSettingNew) {
                    if (entered.length >= 4) {
                        prefs.edit().putString("master_pin", entered).apply()
                        Toast.makeText(this, "PIN Saved ✓", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    if (entered == prefs.getString("master_pin", "")) Toast.makeText(this, "Unlocked ✓", Toast.LENGTH_SHORT).show()
                    else Toast.makeText(this, "Wrong PIN!", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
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
    }

    private fun buildClonedAppTile(instance: ClonedInstance): View {
        val v = LayoutInflater.from(this).inflate(R.layout.item_cloned_app_tile, null, false)
        val d = resources.displayMetrics.density
        val size = (resources.displayMetrics.widthPixels - (58 * d)) / 3
        v.layoutParams = ViewGroup.MarginLayoutParams(size.toInt(), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            setMargins((3 * d).toInt(), (4 * d).toInt(), (3 * d).toInt(), (10 * d).toInt())
        }
        v.background = CloneBoxTheme.makeCardBg(colors.cardSurface, colors.outline, 18f, this)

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

        // فتح التطبيق بحاوية معزولة تماماً بحساب مستقل
        v.setOnClickListener {
            val intent = Intent(this, CloneEngineActivity::class.java).apply {
                putExtra("instance_id", instance.id)
                putExtra("pkg_name", instance.packageName)
                putExtra("app_name", instance.appName)
                putExtra("instance_label", instance.instanceLabel)
            }
            startActivity(intent)
        }

        v.setOnLongClickListener {
            showInstanceActionsDialog(instance)
            true
        }
        return v
    }

    private fun showInstanceActionsDialog(item: ClonedInstance) {
        val options = arrayOf(Lang.get(this, "open"), Lang.get(this, "rename"), Lang.get(this, "delete"))
        AlertDialog.Builder(this)
            .setTitle("${item.appName} (${item.instanceLabel})")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> {
                        startActivity(Intent(this, CloneEngineActivity::class.java).apply {
                            putExtra("instance_id", item.id)
                            putExtra("pkg_name", item.packageName)
                            putExtra("app_name", item.appName)
                            putExtra("instance_label", item.instanceLabel)
                        })
                    }
                    1 -> promptRenameDialog(item)
                    2 -> {
                        clonedList.remove(item)
                        CloneBoxStorage.saveInstances(this, clonedList)
                        renderClonedGrid()
                        Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .show()
    }

    private fun promptRenameDialog(item: ClonedInstance) {
        val et = EditText(this).apply { setText(item.instanceLabel); setSelectAllOnFocus(true) }
        AlertDialog.Builder(this)
            .setTitle(Lang.get(this, "rename"))
            .setView(et)
            .setPositiveButton("OK") { _, _ ->
                val newLabel = et.text.toString().trim()
                if (newLabel.isNotEmpty()) {
                    item.instanceLabel = newLabel
                    CloneBoxStorage.saveInstances(this, clonedList)
                    renderClonedGrid()
                }
            }
            .setNegativeButton("Cancel", null)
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
                text = Lang.get(this@MainActivity, "clone_btn")
                setTextColor(colors.primaryBright)
                background = CloneBoxTheme.makeCardBg(colors.primaryContainer, Color.TRANSPARENT, 12f, this@MainActivity)
            }

            btnClone.setOnClickListener {
                val nextNum = clonedList.count { it.packageName == appItem.packageName } + 1
                val labelPrefix = if (Lang.isAr(this)) "حساب" else "Account"
                val newInstance = ClonedInstance(
                    packageName = appItem.packageName,
                    appName = appItem.name,
                    instanceLabel = "$labelPrefix ${String.format("%02d", nextNum)}"
                )
                clonedList.add(newInstance)
                CloneBoxStorage.saveInstances(this, clonedList)
                renderClonedGrid()
                Toast.makeText(this, Lang.get(this, "clone_success"), Toast.LENGTH_SHORT).show()
                bottomNav.selectedItemId = R.id.nav_space
            }

            listCont.addView(row)
        }
    }
}
