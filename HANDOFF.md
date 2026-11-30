# Artefact Lean Fork — Agent Handoff

> Written mid-task. Read this fully before touching anything.
> Do **not** redo Phases 1–3. Do **not** push to upstream.

---

## 0. TL;DR / where we are

- Repo: `Hk-178/Artefact` (fork). Only remote is `origin` → that fork. **Never** touch `Chethan616/Artefact`.
- Branch: `artefact-lean-fork`.
- Goal: a lean PDF / Word / Presentation / Text viewer. Files-style home. Quick Preview primary.
- Done and committed: **Phases 1–3** (`6153bb3`) + a WIP snapshot (`c330096`).
- **Phase 4 is written but UNCOMMITTED right now** (big deletions + manifest trims + home re-route). It has NOT been built. See §3.
- Remaining: **Phases 5–10** (§5).
- **No local Android SDK / JDK build is possible here** (offline, no SDK). Only GitHub CI (`ci.yml` → `debug-apk`) can prove a build. Do not claim a build passes locally.

---

## 1. Environment (Android / Bionic)

Always export these before any `git`/`gh` command:

```bash
export PREFIX="${PREFIX:-/data/user/0/com.oc.ide/files/usr}"
export PATH="$PREFIX/bin:/data/user/0/com.oc.ide/files/runtime/bin:$PATH"
export GODEBUG="netdns=cgo"
export GIT_CONFIG_NOSYSTEM=1
export GIT_EXEC_PATH="$PREFIX/libexec/git-core"
export SSL_CERT_FILE="$PREFIX/etc/tls/cert.pem"
```

- Repo root: `/storage/emulated/0/Documents/OpenCode/Artefact`
- App module: `android/app` (package `com.chethan616.clearpdf`)
- Gradle must be run from `android/`: `./gradlew :app:assembleDebug` (will fail here: no SDK).
- Auth: `~/.netrc` (0600) written by `github-mcp-setup`. **Do not print tokens.**
- CI trigger needs token with **Actions: write**; push needs **Contents: write**. A working PAT was configured earlier.

---

## 2. Git / remote facts

- Remotes: `origin https://github.com/Hk-178/Artefact.git` only. No `upstream`.
- Branch tracking: `artefact-lean-fork` → `origin/artefact-lean-fork`.
- Commits:
  - `6153bb3` **Phase 1–3** (pushed, CI run `46482471308` succeeded, artifact `debug-apk` id `15408473921`, ~72.6 MB, expired 2026-12-07).
  - `c330096` **WIP phase4 snapshot** (local only — partial AppViewModel/ClearApp/etc. cleanup; contains an incomplete state).
- Patch backups in repo root (untracked):
  - `artefact-lean-fork.patch`, `artefact-lean-fork-phase1-3.patch`, `artefact-lean-fork-wip.patch`
  - Regenerate any time: `git format-patch origin/artefact-lean-fork..HEAD --stdout > artefact-lean-fork.patch`
- `ci.yml` triggers only on **`pull_request`**, **`push: main`**, and **`workflow_dispatch`**. A push to this branch alone does NOT run CI. Use manual dispatch on the branch or a PR within the fork.

---

## 3. Phase 4 (written, UNCOMMITTED — commit it first)

### Deleted (whole trees)
- `android/app/src/main/java/com/chethan616/clearpdf/notes/` (AudioExport, Notes, Thoughts)
- `.../ui/notes/` (MindMap, NoteEditor, PhotoEditor, PhotoMarks)
- `.../ui/sheets/` (SheetCharts, SheetViewer)
- `.../ui/mascot/` (Mascot, MascotFace, MascotShapes)
- `.../widget/` (ArtefactWidgets, ComposeSnapshot, WidgetCards, WidgetPickActivity)
- Old desk home files:
  - `.../ui/home/HomeScreen.kt`, `Cards.kt`, `CreateDock.kt`, `DeskDrag.kt`, `DeskPages.kt`, `ScannedWebLink.kt`
- Widget resources:
  - `res/xml/widget_{note,recent,starred,todo}_info.xml`
  - `res/layout/widget_card.xml`
  - `res/drawable/widget_{card_ripple,next,pill_ripple,round_button}.xml`

### Kept
- `.../ui/home/HomeModel.kt` (HomeTab, FileRow, FileTool, whenLabel, dayBucket, displayName).
- `ui/preview/QuickPreview*`, `engine/DocumentTypes.kt` (trimmed), `LocalFiles.kt`, `:backdrop`, glass, viewer, theme, `proguard-rules.pro`, attribution.

### Edited
- `ui/desk/Common.kt`: **moved** `Modifier.chipRowFade()` and `DeskChip(...)` here from the deleted HomeScreen (still used by Tools/Settings/GlassMotion). Added imports.
- `ui/ClearApp.kt`: removed `LocalHomeVm` + `HomeScreen`; `LocalGlassOverlayHost` only; Home route → `FilesScreen(vm, onBrowse)`; removed `deskStill` snapshot effect.
- `ui/AppViewModel.kt`: removed the notes/desk block and `deskOrder*`, `deskShelf`, `deskStill`.
- `ui/desk/FilesScreen.kt`: header shows "Documents" and hides Back when already Home; title string added.
- `ui/desk/ToolsScreen.kt`, `ui/desk/GlassMotionSettings.kt`, `ui/ToolScreens.kt`: `ui.home.chipRowFade`/`DeskChip` → `ui.desk.*`.
- `res/values/strings.xml`: added `home_tab_documents` = "Documents".
- `AndroidManifest.xml`: removed widget activity/receivers; removed OPML intent-filter + opml mime; removed image (jpeg/png) mime; removed spreadsheet (xlsx/xlsb/ods/csv/ms-excel) mime from SEND + VIEW filters.

### Why Home is temporarily FilesScreen
The old Home depended entirely on notes/mascots. Home now reuses the already-Files-style `FilesScreen`. **Phase 8 must replace this with the real Files-style home** (see §5). This is a deliberate temporary bridge so the tree can compile.

### ⚠ Verify before trusting
`grep -rn "clearpdf\.notes\|clearpdf\.ui\.notes\|clearpdf\.ui\.sheets\|clearpdf\.ui\.mascot\|clearpdf\.widget" android/app/src/main/java` should return nothing.
Known intangible: `deskOrderVersion`/`deskStill` were removed; confirm no other readers.
**This has not been compiled.** Commit it as Phase 4 flagged unverified, then push + run CI early to catch compile errors before Phase 5+.

---

## 4. What Phases 1–3 already did (do not redo)
- `engine/DocumentTypes.kt`: openable = PDF + WORD + SLIDES + TEXT; `Kind` = All/Pdf/Word/Slides/Text; removed sheets/images/mind-map constants, extension sets, `isImageName`/`isMindMapName`.
- `preview/QuickPreview*.kt`: removed picture/map/notes/sheets states + mascots; lock/failure icons.
- `engine/LocalFiles.kt`: removed map/picture thumbnails; uses `fileThumbnail`.
- Cleaned dangling refs in `AppViewModel.kt`, `ui/desk/Common.kt`.

---

## 5. Remaining phases (do one phase per commit)

### Phase 5 — kill OCR
- `android/app/build.gradle.kts`: delete `abstract class OcrModels` task (~line 248–262) and the `ocrModels$name` registration + `variant.sources.assets` wiring (~line 384–388). **Do NOT touch `EngineAssets`.**
- `engine/Engine.kt`: remove `prepareOcrModels` (~line 51).
- `ui/AppViewModel.kt`: remove `recognizeText` (~line 1259) and its two `prepareOcrModels` calls (~1263, ~2710), the `FileTool.Ocr` branch (~3106), and the "recognize text" action (~549).
- `ui/home/HomeModel.kt`: drop `Ocr` from `FileTool`.
- `ui/viewer/QuickTools.kt`: remove `QuickTool.Ocr` enum entry (~106) and its dispatch (~256).
- `ui/viewer/PageMenu.kt`: remove the recognize-text row (~106).
- `ui/desk/SettingsScreen.kt`: remove the Ocrs licence credit (~674).
- `android/app/src/main/assets/models/` is empty (fetched at build); no files to delete.
- Leave `DocumentKind.Sheets` in `engine/mobile/src/lib.rs` alone unless compile forces otherwise — **STOP-AND-ASK** before trimming generated enum.

### Phase 6 — kill QR / ZXing
- `build.gradle.kts`: delete `implementation("com.journeyapps:zxing-android-embedded:4.3.0")` (~402).
- `AndroidManifest.xml`: delete the `com.journeyapps.barcodescanner.CaptureActivity` activity (~41–45).
- Remove ZXing credits in `ui/desk/SettingsScreen.kt` (~681–682).
- Search `ScanContract`/`ScanOptions`/`IntentIntegrator`/`Barcode`/`journeyapps` and remove call sites.
- **KEEP camera document scanning** (`ui/ScanSession.kt`, `MainActivity` photo capture, `ToolCatalog.Scan`, create-from-photos). Only QR/barcode/ZXing goes.

### Phase 7 — baseline profiles
- `android/app/build.gradle.kts` ~398: change
  `if (name.contains("ArtProfile") && !name.contains("Fast")) enabled = false`
  to `enabled = true` (and fix the stale comment above it).
- Keep the `:app`/profileinstaller setup if present; do not invent dependencies.

### Phase 8 — rebuild Home as Files-style (replace temporary FilesScreen bridge)
Spec: large "Documents" title; search + `EllipsisVertical`; `LazyColumn` of file rows using existing `FileListItem`/`PaperThumb` (`ui/desk/Common.kt`), `DocumentTypes.title`, `formatSize`, `whenLabel`; sticky section headers **Recents / On this device / Starred**; empty state = `FilePlus` + "No documents yet" + "Open a document" using `DocumentTypes.PICKABLE`; bottom glass `Open` pill; `WindowSizeClass` tablet sidebar (240dp) with Recents/Starred/On this device/folder chips from `LocalFiles.folders`; compact single column; **no mascots / illustrations / modal home**; spacing only 4/8/12/16/24/32/48; menu `scaleIn` from top-start; reuse `GlassMenu`, `GlassPill`, `GlassCircle`, `GlassLayer`, `ClearTheme`, `ClearType`.
- Reuse `vm.recentRows()`, `vm.starredRows()`, `vm.localRows()`, `vm.scanLocal()`, `vm.searchFiles()`.
- Keep tapping a recent → **Quick Preview** (Phase 10), and Open expands to `MainActivity`.
- Decide the dock/navigation: currently no persistent dock after HomeScreen removal. Add a bottom glass pill (Open) and a header overflow (Tools, Settings) so `HomeTab.Tools` + `vm.settingsOpen` stay reachable. `HomeTab.Files` may remain as a sub-screen or be folded into Home — document the choice.

### Phase 9 — rebuild Settings BitChord-style (fallback spec, no external research)
- File: `ui/desk/SettingsScreen.kt`.
- Scaffold + Back; sticky `OutlinedTextField` search; `LazyColumn` grouped sections; section headers `ClearType.Caption` in `inkSoft`; 3–5 `ListItem` rows; `HorizontalDivider` 2dp alpha .08; 40dp icon circle `ink.06`; row title `ClearType.Body`; one-line caption `ClearType.Caption`; trailing `Switch`/chevron.
- Sections: **Browsing / Reading / Fill & Sign / Appearance / About**.
- Preserve persistence keys, especially `quickPreview` and `theme`, and keep SharedPreferences/DataStore (do not switch mechanism).
- Search flattens and filters rows.

### Phase 10 — Quick Preview primary + final wire-up
- Tapping a recent row opens `QuickPreviewActivity` (floating card), not the full viewer directly; `Open`/Expand launches `MainActivity` with the document.
- `QuickPreviewActivity` stays exported with `ACTION_VIEW` + `DocumentTypes.PICKABLE`.
- Do not alter the preview's glass/animations.

---

## 6. Known risks / gotchas

- **Cannot build locally.** Treat every phase as unverified until CI runs. Push + dispatch CI after Phase 4 so compile errors surface early.
- **Do not batch phases**; commit each separately with an "unverified" note.
- `DocumentKind.Sheets` still exists in the Rust engine enum — do **not** trim it casually.
- `WidgetInfo` in the viewer is a **PDF form field** (Fill & Sign), not an Android widget. Keep it.
- `Sheet*` composables in `ui/viewer/ViewerSheets.kt` are UI bottom-sheets, not spreadsheets. Keep them.
- `postNote` / `StyledTool.Note` / `drawNotes` are **PDF annotation notes** (comments), not the deleted notes app. Keep.
- `slideNotes` is presentation speaker notes. Keep.
- `voicePrompt`/`VoiceSheet`/`VoicePlayer` are **PDF voice comments**. Keep (only the notes-app voice memos are gone).
- Resource strings for widgets still exist in `values*/strings.xml`; harmless, optional cleanup later. Do not mass-edit translations.
- Deleted widget drawables/layout are gone; nothing else should reference them.
- `chipRowFade`/`DeskChip` now live in `ui.desk.Common` — update any new import to `com.chethan616.clearpdf.ui.desk.*`.

---

## 7. Build / verify via GitHub CI

1. Push only your fork branch:
   ```bash
   # after exporting the env in §1
   cd /storage/emulated/0/Documents/OpenCode/Artefact
   git push origin artefact-lean-fork
   ```
2. Trigger CI (`ci.yml`) on the branch. Either:
   - GitHub UI: repo `Hk-178/Artefact` → Actions → CI → Run workflow → `artefact-lean-fork`, or
   - API (needs Actions: write): `actions_run_trigger method="run_workflow" workflow_id="ci.yml" ref="artefact-lean-fork"`.
3. Wait for `app` + `engine` jobs; download artifact **`debug-apk`** (`android/app/build/outputs/apk/debug/*.apk`, 7-day retention).
4. Install (Shizuku/ADB): `rish -c "pm install -r /sdcard/…/app-debug.apk"`.

CI needs no secrets for fork builds. `:backdrop` and the existing Gradle/NDK/Rust setup are already configured in `ci.yml`.

---

## 8. STOP-AND-ASK conditions (return findings, do not guess)
- A file listed above is missing.
- Deleting a folder leaves **>10** unresolved references.
- A keep-list file depends on a delete folder.
- Persistence would need to change away from SharedPreferences/DataStore.
- `DocumentKind` (Rust enum) needs trimming.
- Build errors unrelated to the listed removals.

---

## 9. Security
- The PAT used earlier was pasted in chat. **Rotate/revoke it** and re-run `github-mcp-setup --token <NEW_PAT>`; never echo it.
- Push only `origin` (Hk-178/Artefact). Never add/use an upstream remote.

---

## 10. Fast file map
- Type gate: `android/app/src/main/java/com/chethan616/clearpdf/engine/DocumentTypes.kt`
- Quick Preview: `.../preview/QuickPreviewActivity.kt`, `.../preview/QuickPreview.kt`
- Local files/thumbnails: `.../engine/LocalFiles.kt`
- Main activity (pickers/printing/Quick Preview expand): `.../MainActivity.kt`
- App state: `.../ui/AppViewModel.kt`
- Root UI / routing: `.../ui/ClearApp.kt`
- Files list + shared rows: `.../ui/desk/FilesScreen.kt`, `.../ui/desk/Common.kt`, `.../ui/home/HomeModel.kt`
- Tools: `.../ui/desk/ToolsScreen.kt`, `.../ui/ToolScreens.kt`, `.../ui/ToolScreen.kt`
- Settings: `.../ui/desk/SettingsScreen.kt`
- Viewer: `.../ui/viewer/*`
- Build: `android/app/build.gradle.kts`
- Rust engine: `engine/mobile/src/lib.rs`
- CI: `.github/workflows/ci.yml`
