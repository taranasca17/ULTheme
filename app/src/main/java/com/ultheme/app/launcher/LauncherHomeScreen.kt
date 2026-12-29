package com.ultheme.app.launcher

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultheme.app.core.model.InstalledApp
import com.ultheme.app.core.model.LauncherSettings
import com.ultheme.app.core.model.SortOrder
import com.ultheme.app.core.model.ThemePreset
import com.ultheme.app.ui.theme.parseHexColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LauncherHomeScreen(
    apps: List<InstalledApp>,
    settings: LauncherSettings,
    theme: ThemePreset,
    currentTimeMillis: Long,
    isLoading: Boolean,
    isDrawerOpen: Boolean,
    loadIcon: suspend (InstalledApp, Int) -> Bitmap?,
    onToggleDrawer: (Boolean) -> Unit,
    onAppClick: (InstalledApp) -> Unit,
    onAppInfo: (InstalledApp) -> Unit,
    onHideApp: (InstalledApp) -> Unit,
    onOpenStudio: () -> Unit,
    onRefreshApps: () -> Unit
) {
    val bgColor = remember(theme.backgroundHex) { parseHexColor(theme.backgroundHex) }
    val surfaceColor = remember(theme.surfaceHex) { parseHexColor(theme.surfaceHex) }
    val accentColor = remember(theme.accentHex) { parseHexColor(theme.accentHex) }
    val secondaryAccent = remember(theme.secondaryAccentHex) { parseHexColor(theme.secondaryAccentHex) }
    val textPrimary = remember(theme.textPrimaryHex) { parseHexColor(theme.textPrimaryHex) }
    val textSecondary = remember(theme.textSecondaryHex) { parseHexColor(theme.textSecondaryHex) }

    var searchQuery by remember { mutableStateOf("") }
    val visibleApps = remember(apps, settings.hiddenPackages, settings.sortOrder, searchQuery) {
        val base = apps.filterNot { it.packageName in settings.hiddenPackages }
        val filtered = if (searchQuery.isBlank()) base
        else base.filter { it.label.contains(searchQuery.trim(), ignoreCase = true) }
        if (settings.sortOrder == SortOrder.ZA) filtered.sortedByDescending { it.label.lowercase() }
        else filtered
    }
    val dockApps = remember(visibleApps) { visibleApps.take(4) }
    val iconPx = settings.performanceProfile.iconCacheSizePx

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor.copy(alpha = 0.42f))
            .pointerInput(isDrawerOpen, settings.doubleTapOpensStudio) {
                detectTapGestures(
                    onDoubleTap = {
                        if (!isDrawerOpen && settings.doubleTapOpensStudio) onOpenStudio()
                    }
                )
            }
            .pointerInput(isDrawerOpen, searchQuery) {
                detectVerticalDragGestures { _, dragAmount ->
                    if (!isDrawerOpen && dragAmount < -35f) {
                        onToggleDrawer(true)
                    } else if (isDrawerOpen && dragAmount > 50f && searchQuery.isEmpty()) {
                        onToggleDrawer(false)
                    }
                }
            }
    ) {
        // HOME SCREEN
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                ClockDateHeader(
                    timeMillis = currentTimeMillis,
                    clockSizeSp = theme.clockSizeSp,
                    showDate = theme.showDate,
                    showHint = theme.showSearchHint,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    hintColor = secondaryAccent
                )
                Surface(
                    shape = CircleShape,
                    color = surfaceColor.copy(alpha = 0.82f),
                    modifier = Modifier.clickable(onClick = onOpenStudio)
                ) {
                    Text(
                        text = "Studio",
                        color = accentColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (settings.showDock && dockApps.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = surfaceColor.copy(alpha = theme.dockAlpha),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            dockApps.forEach { app ->
                                AppIconTile(
                                    app = app,
                                    iconSizeDp = settings.iconSizeDp.coerceAtMost(48),
                                    iconCachePx = iconPx,
                                    showLabel = false,
                                    textColor = textPrimary,
                                    accentColor = accentColor,
                                    loadIcon = loadIcon,
                                    onClick = { onAppClick(app) },
                                    onAppInfo = { onAppInfo(app) },
                                    onHideApp = { onHideApp(app) }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = surfaceColor.copy(alpha = 0.78f),
                    modifier = Modifier.clickable { onToggleDrawer(true) }
                ) {
                    Text(
                        text = "Aplikasi (${visibleApps.size})",
                        color = textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp)
                    )
                }
            }
        }

        // APP DRAWER — mode LITE langsung render tanpa animasi fade/slide
        if (settings.performanceProfile.enableAnimations) {
            AnimatedVisibility(visible = isDrawerOpen, enter = fadeIn(), exit = fadeOut()) {
                AppDrawerOverlay(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    visibleApps = visibleApps,
                    settings = settings,
                    isLoading = isLoading,
                    bgColor = bgColor,
                    surfaceColor = surfaceColor,
                    accentColor = accentColor,
                    textPrimary = textPrimary,
                    textSecondary = textSecondary,
                    iconPx = iconPx,
                    loadIcon = loadIcon,
                    onAppClick = onAppClick,
                    onAppInfo = onAppInfo,
                    onHideApp = onHideApp,
                    onRefreshApps = onRefreshApps,
                    onClose = {
                        searchQuery = ""
                        onToggleDrawer(false)
                    }
                )
            }
        } else if (isDrawerOpen) {
            AppDrawerOverlay(
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                visibleApps = visibleApps,
                settings = settings,
                isLoading = isLoading,
                bgColor = bgColor,
                surfaceColor = surfaceColor,
                accentColor = accentColor,
                textPrimary = textPrimary,
                textSecondary = textSecondary,
                iconPx = iconPx,
                loadIcon = loadIcon,
                onAppClick = onAppClick,
                onAppInfo = onAppInfo,
                onHideApp = onHideApp,
                onRefreshApps = onRefreshApps,
                onClose = {
                    searchQuery = ""
                    onToggleDrawer(false)
                }
            )
        }
    }
}

@Composable
private fun ClockDateHeader(
    timeMillis: Long,
    clockSizeSp: Int,
    showDate: Boolean,
    showHint: Boolean,
    textPrimary: Color,
    textSecondary: Color,
    hintColor: Color
) {
    val timeText = remember(timeMillis / 60_000L) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timeMillis))
    }
    val dateText = remember(timeMillis / 3_600_000L) {
        SimpleDateFormat("EEEE, d MMMM", Locale.forLanguageTag("id-ID")).format(Date(timeMillis))
    }

    Column {
        Text(
            text = timeText,
            color = textPrimary,
            fontSize = clockSizeSp.sp,
            fontWeight = FontWeight.Light
        )
        if (showDate) {
            Text(text = dateText, color = textSecondary, fontSize = 14.sp)
        }
        if (showHint) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Geser ke atas: App Drawer • Ketuk 2x: Studio",
                color = hintColor.copy(alpha = 0.85f),
                fontSize = 11.sp
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppIconTile(
    app: InstalledApp,
    iconSizeDp: Int,
    iconCachePx: Int,
    showLabel: Boolean,
    textColor: Color,
    accentColor: Color,
    loadIcon: suspend (InstalledApp, Int) -> Bitmap?,
    onClick: () -> Unit,
    onAppInfo: () -> Unit,
    onHideApp: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    val iconBitmap by produceState<Bitmap?>(initialValue = null, app.componentKey, iconCachePx) {
        value = loadIcon(app, iconCachePx)
    }

    Box(contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { showMenu = true }
                )
                .padding(vertical = 4.dp, horizontal = 2.dp)
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap!!.asImageBitmap(),
                    contentDescription = app.label,
                    modifier = Modifier.size(iconSizeDp.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(iconSizeDp.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = app.label.take(1).uppercase(),
                        color = textColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (showLabel) {
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = app.label,
                    color = textColor,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
            DropdownMenuItem(
                text = { Text("Info Aplikasi") },
                onClick = {
                    showMenu = false
                    onAppInfo()
                }
            )
            DropdownMenuItem(
                text = { Text("Sembunyikan dari Drawer") },
                onClick = {
                    showMenu = false
                    onHideApp()
                }
            )
        }
    }
}

@Composable
private fun AppDrawerOverlay(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    visibleApps: List<InstalledApp>,
    settings: LauncherSettings,
    isLoading: Boolean,
    bgColor: Color,
    surfaceColor: Color,
    accentColor: Color,
    textPrimary: Color,
    textSecondary: Color,
    iconPx: Int,
    loadIcon: suspend (InstalledApp, Int) -> Bitmap?,
    onAppClick: (InstalledApp) -> Unit,
    onAppInfo: (InstalledApp) -> Unit,
    onHideApp: (InstalledApp) -> Unit,
    onRefreshApps: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = bgColor.copy(alpha = 0.96f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Cari aplikasi...", color = textSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = surfaceColor,
                        focusedContainerColor = surfaceColor,
                        unfocusedContainerColor = surfaceColor,
                        focusedTextColor = textPrimary,
                        unfocusedTextColor = textPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                TextButton(onClick = onRefreshApps) {
                    Text("Muat", color = accentColor, fontSize = 12.sp)
                }
                TextButton(onClick = onClose) {
                    Text("Tutup", color = textPrimary, fontSize = 12.sp)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            when {
                isLoading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = accentColor, strokeWidth = 2.dp)
                    }
                }

                visibleApps.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Tidak ada aplikasi yang cocok", color = textSecondary)
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(settings.gridColumns),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(
                            items = visibleApps,
                            key = { it.componentKey },
                            contentType = { "app_tile" }
                        ) { app ->
                            AppIconTile(
                                app = app,
                                iconSizeDp = settings.iconSizeDp,
                                iconCachePx = iconPx,
                                showLabel = settings.showAppLabels,
                                textColor = textPrimary,
                                accentColor = accentColor,
                                loadIcon = loadIcon,
                                onClick = { onAppClick(app) },
                                onAppInfo = { onAppInfo(app) },
                                onHideApp = { onHideApp(app) }
                            )
                        }
                    }
                }
            }
        }
    }
}
