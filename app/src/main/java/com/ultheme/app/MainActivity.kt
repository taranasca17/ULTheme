package com.ultheme.app

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultheme.app.ai.ThemeGeneratorEngine
import com.ultheme.app.core.model.LauncherSettings
import com.ultheme.app.core.model.PerformanceProfile
import com.ultheme.app.core.model.SortOrder
import com.ultheme.app.core.model.ThemePreset
import com.ultheme.app.core.perf.MemoryMonitor
import com.ultheme.app.core.perf.MemorySnapshot
import com.ultheme.app.launcher.DefaultLauncherHelper
import com.ultheme.app.launcher.LauncherActivity
import com.ultheme.app.ui.theme.AccentOrange
import com.ultheme.app.ui.theme.AccentPurple
import com.ultheme.app.ui.theme.BgBlack
import com.ultheme.app.ui.theme.SurfaceDark
import com.ultheme.app.ui.theme.TextSecondary
import com.ultheme.app.ui.theme.ULThemeTheme
import com.ultheme.app.ui.theme.parseHexColor
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val app get() = application as ULThemeApp
    private var isDefaultHome by mutableStateOf(false)
    private val themes = mutableStateListOf<ThemePreset>().apply {
        addAll(ThemePreset.BUILT_IN_THEMES)
    }

    private val roleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        isDefaultHome = DefaultLauncherHelper.isDefaultLauncher(this)
    }

    override fun onResume() {
        super.onResume()
        isDefaultHome = DefaultLauncherHelper.isDefaultLauncher(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        isDefaultHome = DefaultLauncherHelper.isDefaultLauncher(this)

        setContent {
            ULThemeTheme {
                val settings by app.settingsDataStore.settingsFlow
                    .collectAsState(initial = LauncherSettings())
                val scope = rememberCoroutineScope()
                var selectedTab by remember { mutableIntStateOf(0) }
                var memSnapshot by remember { mutableStateOf(MemoryMonitor.capture(app.iconCache)) }

                LaunchedEffect(Unit) {
                    val all = app.themeRepository.loadAllThemes()
                    themes.clear()
                    themes.addAll(all)
                }

                LaunchedEffect(settings.performanceProfile) {
                    app.iconCache.resizeLimit(settings.performanceProfile.maxCacheKb)
                    memSnapshot = MemoryMonitor.capture(app.iconCache)
                }

                val activeTheme = themes.firstOrNull { it.id == settings.activeThemeId }
                    ?: ThemePreset.BUILT_IN_THEMES.first()

                val tabLabels = listOf("Home", "Create", "Editor", "Themes", "Settings")

                Scaffold(
                    containerColor = BgBlack,
                    bottomBar = {
                        NavigationBar(containerColor = SurfaceDark) {
                            tabLabels.forEachIndexed { index, label ->
                                NavigationBarItem(
                                    selected = selectedTab == index,
                                    onClick = {
                                        selectedTab = index
                                        if (index == 0 || index == 4) {
                                            memSnapshot = MemoryMonitor.capture(app.iconCache)
                                        }
                                    },
                                    icon = {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (selectedTab == index) AccentPurple
                                                    else Color(0xFF2B2B3A)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = label.take(1),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    },
                                    label = { Text(label, fontSize = 10.sp) }
                                )
                            }
                        }
                    }
                ) { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .verticalScroll(rememberScrollState())
                            .padding(18.dp)
                    ) {
                        when (selectedTab) {
                            0 -> DashboardHomeTab(
                                isDefaultHome = isDefaultHome,
                                settings = settings,
                                activeTheme = activeTheme,
                                mem = memSnapshot,
                                onOpenLauncher = {
                                    startActivity(Intent(this@MainActivity, LauncherActivity::class.java))
                                },
                                onSetDefaultLauncher = {
                                    roleLauncher.launch(
                                        DefaultLauncherHelper.createSetDefaultLauncherIntent(this@MainActivity)
                                    )
                                },
                                onQuickClearCache = {
                                    app.iconCache.clear()
                                    memSnapshot = MemoryMonitor.capture(app.iconCache)
                                    toast("Cache ikon dibersihkan")
                                }
                            )

                            1 -> CreateThemeTab(
                                apiKey = settings.geminiApiKey,
                                onSaveAndApply = { preset ->
                                    scope.launch {
                                        val updated = app.themeRepository.saveCustomTheme(preset)
                                        themes.clear()
                                        themes.addAll(updated)
                                        app.settingsDataStore.updateActiveThemeId(preset.id)
                                        toast("Tema ${preset.name} diterapkan!")
                                    }
                                }
                            )

                            2 -> EditorTab(
                                activeTheme = activeTheme,
                                onSaveTheme = { edited ->
                                    scope.launch {
                                        val target = if (edited.isBuiltIn) {
                                            edited.copy(
                                                id = "edit_${System.currentTimeMillis()}",
                                                name = "${edited.name} Custom".take(40),
                                                isBuiltIn = false
                                            )
                                        } else edited
                                        val updated = app.themeRepository.saveCustomTheme(target)
                                        themes.clear()
                                        themes.addAll(updated)
                                        app.settingsDataStore.updateActiveThemeId(target.id)
                                        toast("Perubahan disimpan & diterapkan")
                                    }
                                }
                            )

                            3 -> ThemesLibraryTab(
                                themes = themes,
                                activeThemeId = settings.activeThemeId,
                                onApply = { id ->
                                    scope.launch {
                                        app.settingsDataStore.updateActiveThemeId(id)
                                        toast("Tema diaktifkan")
                                    }
                                },
                                onDuplicate = { source ->
                                    scope.launch {
                                        app.themeRepository.duplicateTheme(source)
                                        val updated = app.themeRepository.loadAllThemes()
                                        themes.clear()
                                        themes.addAll(updated)
                                        toast("Tema digandakan")
                                    }
                                },
                                onDelete = { id ->
                                    scope.launch {
                                        val updated = app.themeRepository.deleteCustomTheme(id)
                                        themes.clear()
                                        themes.addAll(updated)
                                        if (settings.activeThemeId == id) {
                                            app.settingsDataStore.updateActiveThemeId("obsidian")
                                        }
                                        toast("Tema dihapus")
                                    }
                                },
                                onExport = { preset ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, preset.toJson().toString(2))
                                    }
                                    startActivity(Intent.createChooser(shareIntent, "Ekspor JSON Tema"))
                                },
                                onImportJson = { raw ->
                                    scope.launch {
                                        val res = app.themeRepository.importThemeJson(raw)
                                        res.onSuccess { imported ->
                                            val updated = app.themeRepository.loadAllThemes()
                                            themes.clear()
                                            themes.addAll(updated)
                                            app.settingsDataStore.updateActiveThemeId(imported.id)
                                            toast("Impor berhasil: ${imported.name}")
                                        }.onFailure {
                                            toast("Format JSON tidak valid")
                                        }
                                    }
                                }
                            )

                            4 -> SettingsTab(
                                settings = settings,
                                mem = memSnapshot,
                                onGridColumnsChange = { scope.launch { app.settingsDataStore.updateGridColumns(it) } },
                                onIconSizeChange = { scope.launch { app.settingsDataStore.updateIconSizeDp(it) } },
                                onShowLabelsChange = { scope.launch { app.settingsDataStore.updateShowAppLabels(it) } },
                                onShowDockChange = { scope.launch { app.settingsDataStore.updateShowDock(it) } },
                                onSortChange = { scope.launch { app.settingsDataStore.updateSortOrder(it) } },
                                onDoubleTapChange = { scope.launch { app.settingsDataStore.updateDoubleTapOpensStudio(it) } },
                                onProfileChange = { scope.launch { app.settingsDataStore.updatePerformanceProfile(it) } },
                                onSaveApiKey = { key ->
                                    scope.launch {
                                        app.settingsDataStore.updateGeminiApiKey(key)
                                        toast("API key tersimpan lokal")
                                    }
                                },
                                onRestoreHidden = { pkg ->
                                    scope.launch { app.settingsDataStore.toggleHiddenPackage(pkg) }
                                },
                                onClearCache = {
                                    app.iconCache.clear()
                                    memSnapshot = MemoryMonitor.capture(app.iconCache)
                                    toast("Cache ikon dibersihkan")
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun DashboardHomeTab(
    isDefaultHome: Boolean,
    settings: LauncherSettings,
    activeTheme: ThemePreset,
    mem: MemorySnapshot,
    onOpenLauncher: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onQuickClearCache: () -> Unit
) {
    Text("ULTheme", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
    Text(
        "v0.3.0 • Mode ${settings.performanceProfile.label} • Tema: ${activeTheme.name}",
        color = TextSecondary,
        fontSize = 12.sp
    )
    Spacer(modifier = Modifier.height(16.dp))

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                if (isDefaultHome) "Default Launcher: Aktif" else "Default Launcher: Belum Aktif",
                color = if (isDefaultHome) AccentOrange else Color.White,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                if (isDefaultHome) "Tekan tombol Home kapan saja untuk kembali ke ULTheme Home."
                else "Aktifkan sebagai launcher utama agar berjalan penuh tanpa root.",
                color = TextSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpenLauncher,
                    colors = ButtonDefaults.buttonColors(containerColor = AccentPurple)
                ) { Text("Buka Home") }
                if (!isDefaultHome) {
                    OutlinedButton(onClick = onSetDefaultLauncher) {
                        Text("Jadikan Default", color = Color.White)
                    }
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("Monitor Memori & Cache", fontWeight = FontWeight.SemiBold, color = Color.White)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                "Heap Java: %.1f / %.1f MB • Native: %.1f MB".format(
                    mem.javaHeapUsedMb, mem.javaHeapMaxMb, mem.nativeHeapMb
                ),
                color = TextSecondary,
                fontSize = 12.sp
            )
            Text(
                "Cache Ikon: ${mem.iconCacheCount} ikon (${mem.iconCacheUsedKb} / ${mem.iconCacheLimitKb} KB)",
                color = TextSecondary,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(onClick = onQuickClearCache) {
                Text("Bersihkan Cache", color = AccentOrange, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun CreateThemeTab(
    apiKey: String,
    onSaveAndApply: (ThemePreset) -> Unit
) {
    val scope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf("") }
    var isGenerating by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<ThemePreset?>(null) }
    var statusNote by remember { mutableStateOf("") }

    Text("Buat Tema dengan AI", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
    Text(
        "Berjalan instan & Rp0 secara lokal; opsional Gemini API jika key diisi di Settings.",
        color = TextSecondary,
        fontSize = 12.sp
    )
    Spacer(modifier = Modifier.height(14.dp))

    OutlinedTextField(
        value = prompt,
        onValueChange = { prompt = it },
        label = { Text("Deskripsikan tema impianmu") },
        placeholder = { Text("Contoh: dark fantasy hitam merah emas minimalis") },
        minLines = 3,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(modifier = Modifier.height(10.dp))

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            enabled = !isGenerating,
            onClick = {
                scope.launch {
                    isGenerating = true
                    val res = ThemeGeneratorEngine.generate(prompt, apiKey)
                    preview = res.preset
                    statusNote = "${res.source} — ${res.note}"
                    isGenerating = false
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = AccentPurple)
        ) {
            if (isGenerating) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text("Generate Tema")
        }
    }

    if (statusNote.isNotBlank()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(statusNote, color = AccentOrange, fontSize = 12.sp)
    }

    preview?.let { preset ->
        Spacer(modifier = Modifier.height(14.dp))
        ThemeMiniPreview(preset = preset)
        Spacer(modifier = Modifier.height(10.dp))
        Button(
            onClick = { onSaveAndApply(preset) },
            colors = ButtonDefaults.buttonColors(containerColor = AccentOrange),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Simpan & Terapkan Tema") }
    }
}

@Composable
private fun EditorTab(
    activeTheme: ThemePreset,
    onSaveTheme: (ThemePreset) -> Unit
) {
    var name by remember(activeTheme.id) { mutableStateOf(activeTheme.name) }
    var bgHex by remember(activeTheme.id) { mutableStateOf(activeTheme.backgroundHex) }
    var accentHex by remember(activeTheme.id) { mutableStateOf(activeTheme.accentHex) }
    var dockAlpha by remember(activeTheme.id) { mutableStateOf(activeTheme.dockAlpha) }
    var clockSize by remember(activeTheme.id) { mutableStateOf(activeTheme.clockSizeSp.toFloat()) }
    var showDate by remember(activeTheme.id) { mutableStateOf(activeTheme.showDate) }
    var showHint by remember(activeTheme.id) { mutableStateOf(activeTheme.showSearchHint) }

    val draft = activeTheme.copy(
        name = name.ifBlank { activeTheme.name },
        backgroundHex = ThemePreset.sanitizeHex(bgHex, activeTheme.backgroundHex),
        accentHex = ThemePreset.sanitizeHex(accentHex, activeTheme.accentHex),
        dockAlpha = dockAlpha,
        clockSizeSp = clockSize.toInt(),
        showDate = showDate,
        showSearchHint = showHint
    )

    Text("Editor Tema & Layout", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
    Spacer(modifier = Modifier.height(12.dp))

    ThemeMiniPreview(preset = draft)
    Spacer(modifier = Modifier.height(14.dp))

    OutlinedTextField(
        value = name,
        onValueChange = { name = it },
        label = { Text("Nama Tema") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(modifier = Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = bgHex,
            onValueChange = { bgHex = it },
            label = { Text("Latar (#RRGGBB)") },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = accentHex,
            onValueChange = { accentHex = it },
            label = { Text("Aksen (#RRGGBB)") },
            singleLine = true,
            modifier = Modifier.weight(1f)
        )
    }

    Spacer(modifier = Modifier.height(10.dp))
    Text("Ukuran Jam: ${clockSize.toInt()} sp", color = Color.White, fontSize = 13.sp)
    Slider(value = clockSize, onValueChange = { clockSize = it }, valueRange = 36f..68f)

    Text("Transparansi Dock: ${(dockAlpha * 100).toInt()}%", color = Color.White, fontSize = 13.sp)
    Slider(value = dockAlpha, onValueChange = { dockAlpha = it }, valueRange = 0.2f..1.0f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Tampilkan Tanggal", color = Color.White)
        Switch(checked = showDate, onCheckedChange = { showDate = it })
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Tampilkan Petunjuk Gestur", color = Color.White)
        Switch(checked = showHint, onCheckedChange = { showHint = it })
    }

    Spacer(modifier = Modifier.height(12.dp))
    Button(
        onClick = { onSaveTheme(draft) },
        colors = ButtonDefaults.buttonColors(containerColor = AccentPurple),
        modifier = Modifier.fillMaxWidth()
    ) { Text("Simpan & Terapkan ke Launcher") }
}

@Composable
private fun ThemesLibraryTab(
    themes: List<ThemePreset>,
    activeThemeId: String,
    onApply: (String) -> Unit,
    onDuplicate: (ThemePreset) -> Unit,
    onDelete: (String) -> Unit,
    onExport: (ThemePreset) -> Unit,
    onImportJson: (String) -> Unit
) {
    var importText by remember { mutableStateOf("") }
    var showImport by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("Koleksi Tema (${themes.size})", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
        TextButton(onClick = { showImport = !showImport }) {
            Text(if (showImport) "Tutup" else "Impor JSON", color = AccentOrange)
        }
    }

    if (showImport) {
        OutlinedTextField(
            value = importText,
            onValueChange = { importText = it },
            label = { Text("Tempel JSON tema") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))
        Button(onClick = {
            onImportJson(importText)
            importText = ""
            showImport = false
        }) { Text("Validasi & Impor") }
        Spacer(modifier = Modifier.height(12.dp))
    }

    themes.forEach { preset ->
        val isActive = preset.id == activeThemeId
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceDark),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp)
                .border(
                    width = if (isActive) 1.dp else 0.dp,
                    color = if (isActive) AccentPurple else Color.Transparent,
                    shape = RoundedCornerShape(16.dp)
                )
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(preset.name, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(
                            preset.description,
                            color = TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ColorDot(preset.backgroundHex)
                        ColorDot(preset.accentHex)
                        ColorDot(preset.secondaryAccentHex)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { onApply(preset.id) }) {
                        Text(if (isActive) "Aktif" else "Pakai", color = if (isActive) AccentOrange else AccentPurple)
                    }
                    TextButton(onClick = { onDuplicate(preset) }) {
                        Text("Salin", color = Color.White)
                    }
                    TextButton(onClick = { onExport(preset) }) {
                        Text("Ekspor", color = Color.White)
                    }
                    if (!preset.isBuiltIn) {
                        TextButton(onClick = { onDelete(preset.id) }) {
                            Text("Hapus", color = Color(0xFFFF6B6B))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsTab(
    settings: LauncherSettings,
    mem: MemorySnapshot,
    onGridColumnsChange: (Int) -> Unit,
    onIconSizeChange: (Int) -> Unit,
    onShowLabelsChange: (Boolean) -> Unit,
    onShowDockChange: (Boolean) -> Unit,
    onSortChange: (SortOrder) -> Unit,
    onDoubleTapChange: (Boolean) -> Unit,
    onProfileChange: (PerformanceProfile) -> Unit,
    onSaveApiKey: (String) -> Unit,
    onRestoreHidden: (String) -> Unit,
    onClearCache: () -> Unit
) {
    var apiKeyInput by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }

    Text("Pengaturan & Performa", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Color.White)
    Spacer(modifier = Modifier.height(12.dp))

    Text("Profil Performa", color = Color.White, fontWeight = FontWeight.SemiBold)
    Spacer(modifier = Modifier.height(6.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PerformanceProfile.entries.forEach { profile ->
            FilterChip(
                selected = settings.performanceProfile == profile,
                onClick = { onProfileChange(profile) },
                label = { Text(profile.label) }
            )
        }
    }
    Text(settings.performanceProfile.description, color = TextSecondary, fontSize = 12.sp)
    Spacer(modifier = Modifier.height(14.dp))

    Text("Kolom Grid App Drawer: ${settings.gridColumns}", color = Color.White)
    Slider(
        value = settings.gridColumns.toFloat(),
        onValueChange = { onGridColumnsChange(it.toInt()) },
        valueRange = 3f..6f,
        steps = 2
    )

    Text("Ukuran Ikon: ${settings.iconSizeDp} dp", color = Color.White)
    Slider(
        value = settings.iconSizeDp.toFloat(),
        onValueChange = { onIconSizeChange(it.toInt()) },
        valueRange = 40f..68f
    )

    Text("Urutan App Drawer", color = Color.White, fontSize = 13.sp)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SortOrder.entries.forEach { order ->
            FilterChip(
                selected = settings.sortOrder == order,
                onClick = { onSortChange(order) },
                label = { Text(order.label) }
            )
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Tampilkan Label Aplikasi", color = Color.White)
        Switch(checked = settings.showAppLabels, onCheckedChange = onShowLabelsChange)
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Tampilkan Dock Bawah", color = Color.White)
        Switch(checked = settings.showDock, onCheckedChange = onShowDockChange)
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text("Ketuk 2x Home Buka Studio", color = Color.White)
        Switch(checked = settings.doubleTapOpensStudio, onCheckedChange = onDoubleTapChange)
    }

    Spacer(modifier = Modifier.height(14.dp))
    Text("Gemini API Key (Opsional — Pribadi)", color = Color.White, fontWeight = FontWeight.SemiBold)
    Text(
        "Disimpan lokal di perangkat. Jangan bagikan APK jika menyimpan API key pribadi.",
        color = TextSecondary,
        fontSize = 11.sp
    )
    OutlinedTextField(
        value = apiKeyInput,
        onValueChange = { apiKeyInput = it },
        placeholder = { Text("AIza...") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    TextButton(onClick = { onSaveApiKey(apiKeyInput) }) {
        Text("Simpan API Key", color = AccentPurple)
    }

    if (settings.hiddenPackages.isNotEmpty()) {
        Spacer(modifier = Modifier.height(12.dp))
        Text("Aplikasi Tersembunyi (${settings.hiddenPackages.size})", color = Color.White, fontWeight = FontWeight.SemiBold)
        settings.hiddenPackages.forEach { pkg ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(pkg, color = TextSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                TextButton(onClick = { onRestoreHidden(pkg) }) {
                    Text("Tampilkan", color = AccentOrange, fontSize = 12.sp)
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(12.dp))
    OutlinedButton(onClick = onClearCache, modifier = Modifier.fillMaxWidth()) {
        Text(
            "Bersihkan Cache Ikon (${mem.iconCacheUsedKb} KB)",
            color = AccentOrange
        )
    }
}

@Composable
private fun ThemeMiniPreview(preset: ThemePreset) {
    val bg = parseHexColor(preset.backgroundHex)
    val surface = parseHexColor(preset.surfaceHex)
    val accent = parseHexColor(preset.accentHex)
    val textPrimary = parseHexColor(preset.textPrimaryHex)
    val textSecondary = parseHexColor(preset.textSecondaryHex)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("09:41", color = textPrimary, fontSize = (preset.clockSizeSp * 0.6f).sp, fontWeight = FontWeight.Light)
            if (preset.showDate) {
                Text("Senin, 29 Desember", color = textSecondary, fontSize = 11.sp)
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(surface.copy(alpha = preset.dockAlpha))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                repeat(4) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (it == 0) accent else textSecondary.copy(alpha = 0.45f))
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorDot(hex: String) {
    Box(
        modifier = Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(parseHexColor(hex))
            .border(1.dp, Color(0x44FFFFFF), CircleShape)
    )
}
