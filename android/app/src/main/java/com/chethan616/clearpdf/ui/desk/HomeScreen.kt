package com.chethan616.clearpdf.ui.desk

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.chethan616.clearpdf.R
import com.chethan616.clearpdf.ui.AppViewModel
import com.chethan616.clearpdf.ui.LucideIcons
import com.chethan616.clearpdf.ui.screenColumn
import com.chethan616.clearpdf.ui.glass.GlassCircle
import com.chethan616.clearpdf.ui.glass.GlassDialog
import com.chethan616.clearpdf.ui.glass.GlassIcon
import com.chethan616.clearpdf.ui.glass.GlassListPanel
import com.chethan616.clearpdf.ui.glass.GlassMenu
import com.chethan616.clearpdf.ui.glass.GlassMenuItem
import com.chethan616.clearpdf.ui.glass.GlassPill
import com.chethan616.clearpdf.ui.glass.RoundedRectangle
import com.chethan616.clearpdf.ui.glass.pressable
import com.chethan616.clearpdf.ui.home.FileRow
import com.chethan616.clearpdf.ui.home.HomeTab
import com.chethan616.clearpdf.ui.theme.Candy
import com.chethan616.clearpdf.ui.theme.ClearType
import com.chethan616.clearpdf.ui.theme.clear
import androidx.compose.ui.unit.sp

/** A tablet (or an unfolded phone) gets the sidebar; a phone keeps one column. */
private const val WideHome = 840

/** At most this many rows share one glass panel, so a long folder isn't one giant item. */
private const val HomePanelRows = 20

/**
 * Documents: the lean fork's home. A large title, the search field, then the file lists — Recent,
 * Starred and everything on this device — as files, not cards. Wide screens get a sidebar of the
 * same places and folders. The bottom pill opens the system picker.
 */
@Composable
fun HomeScreen(vm: AppViewModel, onBrowse: () -> Unit) {
    val clean = vm.cleanAppearance
    var query by rememberSaveable { mutableStateOf("") }
    // 0 Recent, 1 Starred, 2 On this device (the sidebar's places)
    var section by rememberSaveable { mutableIntStateOf(0) }
    var folder by rememberSaveable { mutableStateOf<String?>(null) }
    var menuAnchor by remember { mutableStateOf<Rect?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val wide = LocalConfiguration.current.screenWidthDp >= WideHome
    BackHandler(enabled = query.isNotEmpty()) { query = "" }

    // the old desk's cards used to ask for a list; the home honours the same requests
    LaunchedEffect(vm.filesShowRecent) { if (vm.filesShowRecent) { section = 0; folder = null; vm.filesShowRecent = false } }
    LaunchedEffect(vm.filesShowStarred) { if (vm.filesShowStarred) { section = 1; folder = null; vm.filesShowStarred = false } }
    LaunchedEffect(vm.filesShowLocal) {
        if (vm.filesShowLocal) {
            section = 2; folder = null; vm.filesShowLocal = false
            vm.scanLocal()
        }
    }

    val recents = vm.recentRows()
    val starred = vm.starredRows()
    val local = vm.localRows()
    val results = if (query.isBlank()) emptyList() else vm.searchFiles(query)
        .sortedWith(compareBy<FileRow> { !it.name.lowercase().startsWith(query.trim().lowercase()) }.thenByDescending { it.date })
    val allCount = (recents + local).distinctBy { it.key }.size

    Box(Modifier.fillMaxSize()) {
        if (wide) {
            Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))) {
                HomeSidebar(
                    recents = recents.size, starred = starred.size, local = local,
                    section = section, folder = folder,
                    onSelect = { s, f -> if (s < 0) vm.requestFileAccess() else { section = s; folder = f; query = "" } },
                )
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    Column(Modifier.fillMaxSize().screenColumn()) {
                        HomeHeader(vm, allCount, clean) { at -> menuAnchor = at; menuOpen = true }
                        FilesSearchField(query, { query = it }, clean, onSearch = {})
                        HomeList(
                            vm = vm, query = query, results = results, recents = recents, starred = starred, local = local,
                            section = section, folder = folder, wide = true, onBrowse = onBrowse, onFolder = { folder = it },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))) {
                HomeHeader(vm, allCount, clean) { at -> menuAnchor = at; menuOpen = true }
                FilesSearchField(query, { query = it }, clean, onSearch = {})
                HomeList(
                    vm = vm, query = query, results = results, recents = recents, starred = starred, local = local,
                    section = section, folder = folder, wide = false, onBrowse = onBrowse, onFolder = { folder = it },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        OpenPill(onBrowse, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 24.dp))
    }

    if (menuOpen) {
        val anchor = menuAnchor ?: Rect.Zero
        val items = buildList {
            add(GlassMenuItem(stringResource(R.string.home_refresh), LucideIcons.RotateCw, onClick = { vm.scanLocal(force = true) }))
            add(GlassMenuItem(stringResource(R.string.home_add_folder), LucideIcons.FolderPlus, onClick = { vm.requestFileAccess() }))
            if (recents.isNotEmpty()) add(GlassMenuItem(stringResource(R.string.home_clear_recent), LucideIcons.BrushCleaning, onClick = { confirmClear = true }))
        }
        GlassMenu(anchor = anchor, onDismiss = { menuOpen = false }, items = items)
    }
    if (confirmClear) {
        GlassDialog(
            onDismiss = { confirmClear = false }, title = stringResource(R.string.home_clear_recent_title), icon = LucideIcons.BrushCleaning, destructive = true,
            confirm = stringResource(R.string.common_clear), onConfirm = { confirmClear = false; vm.clearRecents() }, dismiss = stringResource(R.string.common_cancel),
        ) { Text(stringResource(R.string.home_clear_recent_body), style = ClearType.Body, color = clear.inkSoft) }
    }
}

@Composable
private fun HomeHeader(vm: AppViewModel, count: Int, clean: Boolean, onMenu: (Rect) -> Unit) {
    var at by remember { mutableStateOf(Rect.Zero) }
    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        ScreenHeader(
            eyebrow = pluralStringResource(R.plurals.files_count, count, count),
            title = stringResource(R.string.home_tab_documents),
            onWallpaper = !clean,
        ) {
            GlassCircle(onClick = { vm.homeTab = HomeTab.Tools }, label = stringResource(R.string.home_tab_tools)) {
                GlassIcon(LucideIcons.Wrench, null, Modifier.size(20.dp))
            }
            SettingsButton(vm)
            GlassCircle(
                onClick = { onMenu(at) }, label = stringResource(R.string.common_more_options),
                modifier = Modifier.onGloballyPositioned { at = it.boundsInWindow() },
            ) { GlassIcon(LucideIcons.Ellipsis, null, Modifier.size(20.dp)) }
        }
    }
}

/** The bottom glass pill: the system picker, for the supported documents only. */
@Composable
private fun OpenPill(onBrowse: () -> Unit, modifier: Modifier = Modifier) {
    GlassPill(onClick = onBrowse, modifier = modifier, tint = Candy.Tomato, height = 56.dp, label = stringResource(R.string.home_open_document)) {
        Icon(LucideIcons.FilePlus, null, tint = Color.White, modifier = Modifier.size(20.dp))
        Text(stringResource(R.string.home_open_document), style = ClearType.BodyStrong, color = Color.White)
    }
}

@Composable
private fun HomeList(
    vm: AppViewModel,
    query: String,
    results: List<FileRow>,
    recents: List<FileRow>,
    starred: List<FileRow>,
    local: List<FileRow>,
    section: Int,
    folder: String?,
    wide: Boolean,
    onBrowse: () -> Unit,
    onFolder: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val nothing = query.isBlank() && recents.isEmpty() && starred.isEmpty() && local.isEmpty() && vm.hasFileAccess
    // a LazyColumn's builder is not a composable, so the words its sections need are read first
    val resultsTitle = pluralStringResource(R.plurals.home_search_results, results.size, results.size)
    val recentTitle = stringResource(R.string.home_list_recent)
    val starredTitle = stringResource(R.string.home_list_starred)
    val onDeviceTitle = stringResource(R.string.home_on_this_device)
    Box(modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 112.dp)) {
        when {
            query.isNotBlank() -> {
                if (results.isEmpty()) item(key = "noresults") {
                    NoMatches()
                } else fileSection(vm, "results", resultsTitle, results, recent = false)
            }
            !wide || section == 0 -> {
                fileSection(vm, "recent", recentTitle, recents, recent = true)
            }
            else -> Unit
        }
        if (query.isBlank() && (!wide || section == 1)) {
            fileSection(vm, "starred", starredTitle, starred, recent = true)
        }
        if (query.isBlank() && (!wide || section == 2)) {
            if (folder != null) item(key = "foldchips") {
                LazyRow(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item { DeskChip(stringResource(R.string.home_all_folders), false) { onFolder(null) } }
                    item { DeskChip(folder, true) {} }
                }
            }
            if (!vm.hasFileAccess && local.isEmpty()) {
                item(key = "noaccess") { NoAccess(vm) }
            } else if (local.isEmpty()) {
                // when nothing exists anywhere, EmptyDocuments below speaks for the whole screen
                if (!nothing) item(key = "nofiles") {
                    EmptyNote(
                        stringResource(R.string.home_no_pdfs_title), stringResource(R.string.home_no_pdfs_body),
                        stringResource(R.string.home_add_folder),
                    ) { vm.requestFileAccess() }
                }
            } else if (folder != null) {
                val list = local.filter { it.location == folder }
                fileSection(vm, "device-$folder", folder, list, recent = false)
            } else {
                val groups = local.groupBy { it.location }
                for ((location, list) in groups) {
                    fileSection(vm, "device-$location", location.ifEmpty { onDeviceTitle }, list, recent = false)
                }
            }
        }
        item(key = "nav") { Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
    }
    if (nothing) EmptyDocuments(onBrowse)
    }
}

/** A titled run of files, in panels of at most [HomePanelRows], with a hairline between rows. */
private fun LazyListScope.fileSection(vm: AppViewModel, key: String, title: String, rows: List<FileRow>, recent: Boolean) {
    if (rows.isEmpty()) return
    item(key = "t-$key") { SectionTitle(title, rows.size) }
    rows.chunked(HomePanelRows).forEachIndexed { i, chunk ->
        item(key = "p-$key-$i") {
            GlassListPanel(Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth()) {
                Spacer(Modifier.height(4.dp))
                chunk.forEachIndexed { index, r ->
                    if (index > 0) HorizontalDivider(Modifier.padding(start = if (vm.cleanAppearance) 14.dp else 68.dp, end = 14.dp), color = clear.line)
                    FileListItem(vm, r, recent)
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, count: Int) {
    Row(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(title, style = ClearType.Title, color = clear.ink, modifier = Modifier.weight(1f))
        Text(count.toString(), style = ClearType.Number, color = clear.ink)
    }
}

@Composable
private fun NoMatches() {
    EmptyNote(
        stringResource(R.string.home_no_results), stringResource(R.string.home_no_results_body),
        action = null, onAction = null,
    )
}

/** An empty list, plainly: one line, no illustration. */
@Composable
private fun EmptyNote(title: String, body: String, action: String? = null, onAction: (() -> Unit)? = null) {
    val c = clear
    Column(Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = ClearType.Headline, color = c.ink, textAlign = TextAlign.Center)
        if (body.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(body, style = ClearType.Body, color = c.inkSoft, textAlign = TextAlign.Center)
        }
        if (action != null && onAction != null) {
            Spacer(Modifier.height(24.dp))
            GlassPill(onClick = onAction, tint = Candy.Tomato) { Text(action, style = ClearType.BodyStrong, color = Color.White) }
        }
    }
}

@Composable
private fun NoAccess(vm: AppViewModel) {
    EmptyNote(
        stringResource(R.string.home_device_files_title), stringResource(R.string.home_device_files_body_long),
        stringResource(R.string.home_add_folder),
    ) { vm.requestFileAccess() }
}

/** Nothing at all: a glass circle with a plus, and the way in. */
@Composable
private fun EmptyDocuments(onBrowse: () -> Unit) {
    val c = clear
    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp).padding(bottom = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(c.ink.copy(alpha = 0.06f)), contentAlignment = Alignment.Center) {
            Icon(LucideIcons.FilePlus, null, tint = c.inkSoft, modifier = Modifier.size(32.dp))
        }
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.home_no_documents), style = ClearType.Headline, color = c.ink, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.home_no_documents_body), style = ClearType.Body, color = c.inkSoft, textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        GlassPill(onClick = onBrowse, tint = Candy.Tomato, height = 52.dp) {
            Text(stringResource(R.string.home_open_document), style = ClearType.BodyStrong, color = Color.White, fontSize = 16.sp)
        }
    }
}

/** The wide screen's places and folders, on the left. */
@Composable
private fun HomeSidebar(recents: Int, starred: Int, local: List<FileRow>, section: Int, folder: String?, onSelect: (Int, String?) -> Unit) {
    val c = clear
    val folders = local.groupBy { it.location }
    Column(Modifier.width(240.dp).fillMaxHeight().padding(horizontal = 12.dp, vertical = 16.dp)) {
        Spacer(Modifier.height(8.dp))
        SidebarItem(LucideIcons.RotateCcw, stringResource(R.string.home_list_recent), recents, section == 0 && folder == null, Candy.Tomato) { onSelect(0, null) }
        SidebarItem(LucideIcons.Star, stringResource(R.string.home_list_starred), starred, section == 1 && folder == null, Candy.Tangerine) { onSelect(1, null) }
        SidebarItem(LucideIcons.Smartphone, stringResource(R.string.home_list_on_device), local.size, section == 2 && folder == null, Candy.Sky) { onSelect(2, null) }
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.home_folders), style = ClearType.Eyebrow, color = c.inkSoft, modifier = Modifier.padding(start = 12.dp, bottom = 8.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(folders.keys.toList().sorted(), key = { it }) { location ->
                SidebarItem(
                    LucideIcons.FolderOpen, location.ifEmpty { stringResource(R.string.home_on_this_device) },
                    folders[location]?.size ?: 0, section == 2 && folder == location, Candy.Mint,
                ) { onSelect(2, location) }
            }
            item(key = "add") {
                SidebarItem(LucideIcons.FolderPlus, stringResource(R.string.home_add_folder), null, false, Candy.Lemon) { onSelect(-1, null) }
            }
        }
    }
}

@Composable
private fun SidebarItem(icon: ImageVector, label: String, count: Int?, selected: Boolean, accent: Color, onClick: () -> Unit) {
    val c = clear
    Row(
        Modifier.fillMaxWidth().padding(vertical = 2.dp)
            .clip(RoundedRectangle(14.dp))
            .background(if (selected) Candy.Sky.copy(alpha = if (c.clean) 0.16f else 0.26f) else Color.Transparent)
            .pressable(onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, null, tint = if (selected) c.ink else accent, modifier = Modifier.size(20.dp))
        Text(label, style = ClearType.BodyStrong, color = c.ink, modifier = Modifier.weight(1f), maxLines = 1)
        if (count != null && count > 0) Text(count.toString(), style = ClearType.Label, color = c.inkSoft)
    }
}
