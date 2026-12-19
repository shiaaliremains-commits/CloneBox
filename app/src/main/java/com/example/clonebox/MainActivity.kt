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
        setupLanguageAndTheme()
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
    }

    private fun setupLanguageAndTheme() {
        colors = CloneBoxTheme.get(this)
        val isAr = Lang.isAr(this)
        findViewById<View>(R.id.rootCoordinator).apply {
            setBackgroundColor(colors.bg)
            layoutDirection = if (isAr) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        }

        findViewById<TextView>(R.id.tvHeaderTitle).apply { text = "InfiniteClone"; setTextColor(colors.textPrimary) }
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
        findViewById<TextView>(R.id.btnQuickFreeze).visibility = View.GONE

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

        bottomNav.apply {
            setBackgroundColor(colors.bgSecondary)
            val navStates = ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()), intArrayOf(colors.primaryAccent, colors.textSecondary))
            itemIconTintList = navStates
            itemTextColor = navStates
            itemActiveIndicatorColor = ColorStateList.valueOf(colors.primaryContainer)
            menu.findItem(R.id.nav_space).title = if (isAr) "الرئيسية" else "Space"
            menu.findItem(R.id.nav_add).title = if (isAr) "إضافة" else "Add"
            menu.findItem(R.id.nav_privacy).title = if (isAr) "الأمان" else "Security"
            menu.findItem(R.id.nav_settings).title = if (isAr) "الإعدادات" else "Settings"
        }

        fab.apply {
            text = Lang.get(this@MainActivity, "add_app")
            backgroundTintList = ColorStateList.valueOf(colors.primaryAccent)
            setTextColor(colors.onAccent)
            iconTint = ColorStateList.valueOf(colors.onAccent)
        }
    }

    private fun loadClonedInstances() {
        clonedList.clear()
        clonedList.addAll(CloneBoxStorage.loadInstances(this))
        renderClonedGrid()
    }

    private fun renderClonedGrid() {
        val grid = findViewById<GridLayout>(R.id.gridApps)
        grid.removeAllViews()
        grid.columnCount = 4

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
        val totalWidth = resources.displayMetrics.widthPixels - (36 * d)
        val tileSize = totalWidth / 4

        v.layoutParams = ViewGroup.MarginLayoutParams(tileSize.toInt(), ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            setMargins(0, (4 * d).toInt(), 0, (8 * d).toInt())
        }

        val ivIcon = v.findViewById<ImageView>(R.id.ivTileAppIcon)
        try {
            ivIcon.setImageDrawable(packageManager.getApplicationIcon(instance.packageName))
        } catch (_: Exception) {
            ivIcon.setImageResource(R.drawable.ic_infinite_logo)
        }

        v.findViewById<TextView>(R.id.tvTileAppName).text = instance.appName
        v.findViewById<TextView>(R.id.tvTileInstanceLabel).text = instance.instanceLabel

        val badge = v.findViewById<TextView>(R.id.tvInstanceNumberBadge)
        val numStr = instance.instanceLabel.filter { it.isDigit() }
        badge.text = if (numStr.isNotEmpty()) numStr else "1"

        // إطلاق النسخة المستقلة الحقيقية عبر الحاوية الافتراضية
        v.setOnClickListener {
            VirtualCoreManager.launchClonedApp(this, instance)
        }

        v.setOnLongClickListener {
            showInstanceActionsDialog(instance)
            true
        }
        return v
    }

    private fun showInstanceActionsDialog(item: ClonedInstance) {
        val options = arrayOf(
            Lang.get(this, "open"),
            Lang.get(this, "rename"),
            Lang.get(this, "delete")
        )
        AlertDialog.Builder(this)
            .setTitle("${item.appName} (${item.instanceLabel})")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> VirtualCoreManager.launchClonedApp(this, item)
                    1 -> promptRenameDialog(item)
                    2 -> {
                        clonedList.remove(item)
                        CloneBoxStorage.saveInstances(this, clonedList)
                        renderClonedGrid()
                        Toast.makeText(this, "تم الحذف", Toast.LENGTH_SHORT).show()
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
                text = Lang.get(this@MainActivity, "clone_btn")
                setTextColor(colors.primaryBright)
                background = CloneBoxTheme.makeCardBg(colors.primaryContainer, Color.TRANSPARENT, 12f, this@MainActivity)
            }

            btnClone.setOnClickListener {
                val nextNum = clonedList.count { it.packageName == appItem.packageName } + 1
                val labelPrefix = if (Lang.isAr(this)) "نسخة" else "Clone"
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
