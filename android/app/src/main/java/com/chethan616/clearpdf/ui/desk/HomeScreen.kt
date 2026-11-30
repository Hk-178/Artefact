package com.chethan616.clearpdf.ui.desk

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import com.chethan616.clearpdf.ui.glass.GlassPanel
import com.chethan616.clearpdf.ui.glass.GlassPill
import com.chethan616.clearpdf.ui.glass.RoundedRectangle
import com.chethan616.clearpdf.ui.glass.pressable
import com.chethan616.clearpdf.ui.home.FileRow
import com.chethan616.clearpdf.ui.home.HomeTab
import com.chethan616.clearpdf.ui.theme.Candy
import com.chethan616.clearpdf.ui.theme.ClearType
import com.chethan616.clearpdf.ui.theme.clear

/** A tablet (or an unfolded phone) gets the sidebar; a phone keeps one column. */
private const val WideHome = 840

/** At most this many rows share one glass panel, so a long folder isn't one giant item. */
private const val HomePanelRows = 20

/** The home bar's three places. Folders is where a folder the user added always lists. */
private const val TabRecent = 0
private const val TabFolders = 1
private const val TabStarred = 2

/**
 * Documents: the lean fork's home. A large title, the search field, then the file lists — Recent,
 * Folders and Starred — as files, not cards, chosen with the bar at the bottom (or the wide screen's
 * sidebar, which lists the folders themselves). The bottom pill opens the system picker.
 */
@Composable
fun HomeScreen(vm: AppViewModel, onBrowse: () -> Unit) {
    val clean = vm.cleanAppearance
    var query by rememberSaveable { mutableStateOf("") }
    // the bar's three places; a folder added from the picker lists under Folders, never "gone"
    var tab by rememberSaveable { mutableIntStateOf(TabRecent) }
    var folder by rememberSaveable { mutableStateOf<String?>(null) }
    var menuAnchor by remember { mutableStateOf<Rect?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    val wide = LocalConfiguration.current.screenWidthDp >= WideHome
    BackHandler(enabled = query.isNotEmpty()) { query = "" }

    // the old desk's cards used to ask for a list; the home honours the same requests
    LaunchedEffect(vm.filesShowRecent) { if (vm.filesShowRecent) { tab = TabRecent; folder = null; vm.filesShowRecent = false } }
    LaunchedEffect(vm.filesShowStarred) { if (vm.filesShowStarred) { tab = TabStarred; folder = null; vm.filesShowStarred = false } }
    LaunchedEffect(vm.filesShowLocal) {
        if (vm.filesShowLocal) {
            tab = TabFolders; folder = null; vm.filesShowLocal = false
            vm.scanLocal()
        }
    }
    // the Folders place looks at the phone each time it's opened
    LaunchedEffect(tab) { if (tab == TabFolders) vm.scanLocal() }

    val recents = vm.recentRows()
    val starred = vm.starredRows()
    val local = vm.localRows()
    val results = if (query.isBlank()) emptyList() else vm.searchFiles(query)
        .sortedWith(compareBy<FileRow> { !it.name.lowercase().startsWith(query.trim().lowercase()) }.thenByDescending { it.date })
    val allCount = (recents + local).distinctBy { it.key }.size
    // Folders lists the folders the user added, with the files found in them. An added folder stays
    // listed (with a count of 0) while a scan finds nothing, so choosing one never makes it vanish.
    val added = vm.localFolders()
    val byLocation = local.groupBy { it.location }
    val folderSections = added.map { (_, name) -> name to (byLocation[name] ?: emptyList()) }
    val addedNames = added.map { it.second }.toSet()
    val otherGroups = byLocation.filterKeys { it !in addedNames }

    Box(Modifier.fillMaxSize()) {
        if (wide) {
            Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))) {
                HomeSidebar(
                    recents = recents.size, starred = starred.size, folders = folderSections, others = otherGroups,
                    tab = tab, folder = folder,
                    onSelect = { s, f -> if (s < 0) vm.requestFileAccess() else { tab = s; folder = f; query = "" } },
                )
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    Column(Modifier.fillMaxSize().screenColumn()) {
                        HomeHeader(vm, allCount, clean) { at -> menuAnchor = at; menuOpen = true }
                        FilesSearchField(query, { query = it }, clean, onSearch = {})
                        HomeList(
                            vm = vm, query = query, results = results, recents = recents, starred = starred,
                            folders = folderSections, others = otherGroups,
                            tab = tab, folder = folder, wide = true, onAddFolder = { vm.requestFileAccess() }, onFolder = { folder = it },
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
                    vm = vm, query = query, results = results, recents = recents, starred = starred,
                    folders = folderSections, others = otherGroups,
                    tab = tab, folder = folder, wide = false, onAddFolder = { vm.requestFileAccess() }, onFolder = { folder = it },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        // the bar the home is browsed with: Recent, Folders, Starred — and the picker floating above it
        if (!wide) {
            HomeNavBar(tab, clean, { tab = it; folder = null }, Modifier.align(Alignment.BottomCenter))
        }
        OpenPill(onBrowse, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = if (wide) 24.dp else 104.dp))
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
    folders: List<Pair<String, List<FileRow>>>,
    others: Map<String, List<FileRow>>,
    tab: Int,
    folder: String?,
    wide: Boolean,
    onAddFolder: () -> Unit,
    onFolder: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    // a LazyColumn's builder is not a composable, so the words its sections need are read first
    val resultsTitle = pluralStringResource(R.plurals.home_search_results, results.size, results.size)
    val recentTitle = stringResource(R.string.home_list_recent)
    val starredTitle = stringResource(R.string.home_list_starred)
    val onDeviceTitle = stringResource(R.string.home_on_this_device)
    val noDocuments = stringResource(R.string.home_no_documents)
    val noDocumentsBody = stringResource(R.string.home_no_documents_body)
    val noStarred = stringResource(R.string.files_starred_empty_title)
    val noStarredBody = stringResource(R.string.files_starred_empty_body)
    val noFiles = stringResource(R.string.home_no_pdfs_title)
    val noFilesBody = stringResource(R.string.home_no_pdfs_body)
    val addFolder = stringResource(R.string.home_add_folder)
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = if (wide) 112.dp else 208.dp),
        ) {
            if (query.isNotBlank()) {
                if (results.isEmpty()) item(key = "noresults") {
                    NoMatches()
                } else fileSection(vm, "results", resultsTitle, results, recent = false)
            } else when (tab) {
                TabRecent -> if (recents.isEmpty()) item(key = "emptyrecent") {
                    EmptyNote(noDocuments, noDocumentsBody, addFolder, onAddFolder)
                } else fileSection(vm, "recent", recentTitle, recents, recent = true)

                TabStarred -> if (starred.isEmpty()) item(key = "emptystarred") {
                    EmptyNote(noStarred, noStarredBody, null, null)
                } else fileSection(vm, "starred", starredTitle, starred, recent = true)

                else -> {
                    item(key = "addfolder") { AddFolderRow(onAddFolder) }
                    if (folder != null) item(key = "foldchips") {
                        LazyRow(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            item { DeskChip(stringResource(R.string.home_all_folders), false) { onFolder(null) } }
                            item { DeskChip(folder, true) {} }
                        }
                    }
                    when {
                        folder != null -> fileSection(
                            vm, "folder-$folder", folder,
                            folders.firstOrNull { it.first == folder }?.second ?: emptyList(),
                            recent = false, always = true,
                        )
                        folders.isEmpty() && others.isEmpty() -> {
                            if (!vm.hasFileAccess) item(key = "noaccess") { NoAccess(vm) }
                            else item(key = "nofiles") { EmptyNote(noFiles, noFilesBody, addFolder, onAddFolder) }
                        }
                        else -> {
                            for ((name, list) in folders) fileSection(vm, "folder-$name", name, list, recent = false, always = true)
                            for ((location, list) in others) {
                                fileSection(vm, "device-$location", location.ifEmpty { onDeviceTitle }, list, recent = false)
                            }
                        }
                    }
                }
            }
            item(key = "nav") { Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
        }
    }
}

/** The bar at the bottom of the home: the three places, glass on the liquid theme and paper on clean. */
@Composable
private fun HomeNavBar(tab: Int, clean: Boolean, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = clear
    val recent = stringResource(R.string.home_list_recent)
    val folders = stringResource(R.string.home_folders)
    val starred = stringResource(R.string.home_list_starred)
    val bar: @Composable ColumnScope.() -> Unit = {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            NavItem(LucideIcons.RotateCcw, recent, tab == TabRecent, clean, Modifier.weight(1f)) { onSelect(TabRecent) }
            NavItem(LucideIcons.FolderOpen, folders, tab == TabFolders, clean, Modifier.weight(1f)) { onSelect(TabFolders) }
            NavItem(LucideIcons.Star, starred, tab == TabStarred, clean, Modifier.weight(1f)) { onSelect(TabStarred) }
        }
    }
    Box(modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        if (clean) {
            Column(Modifier.fillMaxWidth().clip(RoundedRectangle(26.dp)).background(c.glass), content = bar)
        } else {
            GlassPanel(Modifier.fillMaxWidth(), shape = RoundedRectangle(26.dp), content = bar)
        }
    }
}

/** One place on the home bar: its glyph in a small pill when it's the one shown, its name under it. */
@Composable
private fun NavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    clean: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val c = clear
    val ink = if (selected) c.ink else c.inkSoft
    val wash = when {
        !selected -> Color.Transparent
        clean -> c.ink.copy(alpha = 0.10f)
        else -> Candy.Sky.copy(alpha = 0.30f)
    }
    Column(
        modifier.clip(RoundedRectangle(18.dp)).pressable(onClick).padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(width = 44.dp, height = 26.dp).clip(RoundedRectangle(13.dp)).background(wash),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = ink, modifier = Modifier.size(20.dp)) }
        Spacer(Modifier.height(2.dp))
        Text(label, style = ClearType.Caption, color = ink, maxLines = 1)
    }
}

/** The row Folders leads with: choosing a folder on the phone (the one action a fresh home needs). */
@Composable
private fun AddFolderRow(onAdd: () -> Unit) {
    val c = clear
    GlassListPanel(Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().pressable(onAdd).padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Icon(LucideIcons.FolderPlus, null, tint = c.ink, modifier = Modifier.size(22.dp))
            Text(stringResource(R.string.home_add_folder), style = ClearType.BodyStrong, color = c.ink, modifier = Modifier.weight(1f))
            Icon(LucideIcons.ChevronRight, null, tint = c.inkSoft, modifier = Modifier.size(18.dp))
        }
    }
}

/** A titled run of files, in panels of at most [HomePanelRows], with a hairline between rows. */
private fun LazyListScope.fileSection(
    vm: AppViewModel,
    key: String,
    title: String,
    rows: List<FileRow>,
    recent: Boolean,
    always: Boolean = false,
) {
    if (rows.isEmpty() && !always) return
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

/** The wide screen's places and folders, on the left. */@Composable
private fun HomeSidebar(
    recents: Int,
    starred: Int,
    folders: List<Pair<String, List<FileRow>>>,
    others: Map<String, List<FileRow>>,
    tab: Int,
    folder: String?,
    onSelect: (Int, String?) -> Unit,
) {
    val c = clear
    val onDevice = folders.sumOf { it.second.size } + others.values.sumOf { it.size }
    Column(Modifier.width(240.dp).fillMaxHeight().padding(horizontal = 12.dp, vertical = 16.dp)) {
        Spacer(Modifier.height(8.dp))
        SidebarItem(LucideIcons.RotateCcw, stringResource(R.string.home_list_recent), recents, tab == TabRecent && folder == null, Candy.Tomato) { onSelect(TabRecent, null) }
        SidebarItem(LucideIcons.FolderOpen, stringResource(R.string.home_folders), onDevice, tab == TabFolders && folder == null, Candy.Mint) { onSelect(TabFolders, null) }
        SidebarItem(LucideIcons.Star, stringResource(R.string.home_list_starred), starred, tab == TabStarred && folder == null, Candy.Tangerine) { onSelect(TabStarred, null) }
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.home_folders), style = ClearType.Eyebrow, color = c.inkSoft, modifier = Modifier.padding(start = 12.dp, bottom = 8.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(folders, key = { it.first }) { (name, list) ->
                SidebarItem(
                    LucideIcons.FolderOpen, name, list.size, tab == TabFolders && folder == name, Candy.Mint,
                ) { onSelect(TabFolders, name) }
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
