package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.StickyNote2
import androidx.compose.material.icons.automirrored.rounded.TextSnippet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import com.example.data.local.AnnotationKind
import com.example.data.local.PdfAnnotationEntity
import com.example.data.local.VaultEntity
import com.example.pdf.DoodleStroke
import com.example.pdf.FillSignElementKind
import com.example.pdf.FillSignPlacedElement
import com.example.pdf.FormFillUpdates
import com.example.pdf.MonkPdfPrintAdapter
import com.example.pdf.MonkRole
import com.example.pdf.NormalizedTextRun
import com.example.pdf.PdfDocumentDetails
import com.example.pdf.PdfDocumentInspector
import com.example.pdf.PdfFormAndFillEngine
import com.example.pdf.PdfFormWidget
import com.example.pdf.PdfFormWidgetKind
import com.example.pdf.PdfMonkCoreBridge
import com.example.pdf.PdfMonkEngine
import com.example.pdf.PdfOutlineBookmark
import com.example.pdf.PdfSignatureReport
import com.example.pdf.PdfSignatureVerifier
import com.example.pdf.PdfTextOverlayExtractor
import com.example.pdf.PdfToolType
import com.example.pdf.ReaderColorMode
import com.example.pdf.SignaturesStore
import com.example.pdf.UserBookmarksStore
import com.example.ui.components.GlassBentoCard
import com.example.ui.components.MonkPrimaryButton
import com.example.ui.components.MonkSquircleIconButton
import com.example.ui.components.MonkUiIcons
import com.example.ui.components.PlayfulBabyMonkVector
import com.example.ui.components.SaveToAppFolderDialog
import com.example.ui.theme.LocalMonkGlass
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt

private data class DoodleActionRecord(
    val pageIndex: Int,
    val stroke: DoodleStroke,
    val added: Boolean
)

private data class FillSignActionRecord(
    val element: FillSignPlacedElement,
    val added: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
    doc: VaultEntity?,
    folders: List<String>,
    engine: PdfMonkEngine,
    annotations: List<PdfAnnotationEntity> = emptyList(),
    nightInvert: Boolean,
    colorMode: ReaderColorMode = if (nightInvert) ReaderColorMode.SMART_DARK else ReaderColorMode.LIGHT,
    stylusOnlyInk: Boolean = false,
    initialPage: Int = 0,
    initialZoom: Float = 1f,
    initialReflow: Boolean = false,
    embeddedTwoPane: Boolean = false,
    onToggleNightInvert: (Boolean) -> Unit,
    onChangeColorMode: (ReaderColorMode) -> Unit = { onToggleNightInvert(it == ReaderColorMode.SMART_DARK) },
    onToggleStylusOnly: (Boolean) -> Unit = {},
    onSaveReaderState: (Int, Float, ReaderColorMode, Boolean) -> Unit = { _, _, _, _ -> },
    onBack: () -> Unit,
    onExpandFullScreen: (() -> Unit)? = null,
    onShare: (VaultEntity) -> Unit,
    onSaveToDownloads: (VaultEntity) -> Unit,
    onSaveToAppFolder: (VaultEntity, String, Boolean) -> Unit,
    onOpenToolWithDoc: (PdfToolType, Long) -> Unit,
    onSaveDoodles: (VaultEntity, Map<Int, List<DoodleStroke>>, Boolean, (VaultEntity?) -> Unit) -> Unit,
    onAddHighlight: (pageIndex: Int, left: Float, top: Float, right: Float, bottom: Float, text: String, colorArgb: Int) -> Unit = { _, _, _, _, _, _, _ -> },
    onAddStickyNote: (pageIndex: Int, normX: Float, normY: Float, noteText: String, colorArgb: Int) -> Unit = { _, _, _, _, _ -> },
    onUpdateStickyNote: (annotationId: Long, noteText: String, colorArgb: Int) -> Unit = { _, _, _ -> },
    onDeleteAnnotation: (annotationId: Long) -> Unit = {},
    signaturesStore: SignaturesStore? = null,
    onRememberFormSuggestion: (String) -> Unit = {},
    onGetFormSuggestions: (String) -> List<String> = { emptyList() },
    onSaveFormsAndFillSign: (VaultEntity, FormFillUpdates?, List<FillSignPlacedElement>, Boolean, (VaultEntity?) -> Unit) -> Unit = { _, _, _, _, done -> done(null) },
    onRename: ((VaultEntity, String) -> Unit)? = null
) {
    if (doc == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PlayfulBabyMonkVector(role = MonkRole.MEDITATE_READER, size = 90.dp)
                Text("Document not found in Vault")
                MonkPrimaryButton(onClick = onBack) { Text("Return") }
            }
        }
        return
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val glass = LocalMonkGlass.current
    val listState = rememberLazyListState()
    val effectiveSigStore = remember(signaturesStore, context) {
        signaturesStore ?: SignaturesStore(context.filesDir)
    }

    var activeDoc by remember(doc.id) { mutableStateOf(doc) }
    var renameDialogOpen by remember { mutableStateOf(false) }
    LaunchedEffect(doc) { activeDoc = doc }

    var pageCount by remember(activeDoc.id) { mutableIntStateOf(activeDoc.pageCount.coerceAtLeast(1)) }
    var renderRevision by remember(activeDoc.id) { mutableIntStateOf(0) }
    val pageBitmaps = remember(activeDoc.id) { mutableStateMapOf<Int, Bitmap>() }
    val originalFile = remember(activeDoc.filePath, renderRevision) { File(activeDoc.filePath) }
    var resolvedReadableFile by remember(activeDoc.id, renderRevision) { mutableStateOf(originalFile) }
    var requiresPassword by remember(activeDoc.id, renderRevision) { mutableStateOf(false) }
    var checkingLock by remember(activeDoc.id, renderRevision) { mutableStateOf(activeDoc.isEncrypted) }
    val file = resolvedReadableFile

    LaunchedEffect(activeDoc.id, activeDoc.filePath, activeDoc.isEncrypted, renderRevision) {
        if (!activeDoc.isEncrypted) {
            resolvedReadableFile = originalFile
            requiresPassword = false
            checkingLock = false
        } else {
            checkingLock = true
            val readable = engine.prepareReadableFile(originalFile, context.cacheDir)
            if (readable != null) {
                resolvedReadableFile = readable
                requiresPassword = false
                pageCount = engine.getPageCount(readable).coerceAtLeast(1)
            } else {
                requiresPassword = true
            }
            checkingLock = false
        }
    }
    val isViewLocked = checkingLock || requiresPassword

    // Viewer state (hydrated from SHA-256 ReaderState if available)
    var showChrome by remember { mutableStateOf(true) }
    var zoomScale by remember(activeDoc.id) { mutableFloatStateOf(initialZoom.coerceIn(1f, 3.6f)) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    var reflowMode by remember(activeDoc.id) { mutableStateOf(initialReflow) }
    var reflowText by remember(activeDoc.id, renderRevision) { mutableStateOf<String?>(null) }
    var reflowFontSizeSp by remember { mutableFloatStateOf(17f) }

    // Menus & Dialogs
    var overflowOpen by remember { mutableStateOf(false) }
    var extractedTextDialog by remember { mutableStateOf<String?>(null) }
    var jumpToPageDialogOpen by remember { mutableStateOf(false) }
    var pagesGridOpen by remember { mutableStateOf(false) }
    var moreToolsSheetOpen by remember { mutableStateOf(false) }
    var outlineDialogOpen by remember { mutableStateOf(false) }
    var outlineItems by remember(activeDoc.id, renderRevision) { mutableStateOf<List<PdfOutlineBookmark>>(emptyList()) }
    var outlineLoading by remember { mutableStateOf(false) }
    var propertiesSheetOpen by remember { mutableStateOf(false) }
    var docDetails by remember(activeDoc.id, renderRevision) { mutableStateOf<PdfDocumentDetails?>(null) }
    var docDetailsLoading by remember { mutableStateOf(false) }
    var signatureReport by remember(activeDoc.id, renderRevision) { mutableStateOf<PdfSignatureReport?>(null) }
    var signatureSheetOpen by remember { mutableStateOf(false) }
    var viewOptions by remember { mutableStateOf(ReaderViewOptions()) }
    var viewOptionsSheetOpen by remember { mutableStateOf(false) }
    var pageLabels by remember(activeDoc.id, renderRevision) { mutableStateOf<List<String>>(emptyList()) }
    val userBookmarksStore = remember(context) {
        UserBookmarksStore(File(context.filesDir, "pdf_monk_user_bookmarks.json"))
    }
    var readAloudActive by remember(activeDoc.id) { mutableStateOf(false) }
    var discardDoodlePrompt by remember { mutableStateOf(false) }
    var saveToFolderOpen by remember { mutableStateOf(false) }
    var commentListSheetOpen by remember { mutableStateOf(false) }
    var customizeToolbarSheetOpen by remember { mutableStateOf(false) }
    val localConfig = androidx.compose.ui.platform.LocalConfiguration.current
    var zoomButtonsVisible by remember {
        mutableStateOf(
            runCatching {
                val pm = context.packageManager
                val semDex = runCatching {
                    val cls = localConfig.javaClass
                    cls.getField("SEM_DESKTOP_MODE_ENABLED").getInt(cls) ==
                        cls.getField("semDesktopModeEnabled").getInt(localConfig)
                }.getOrDefault(false)
                semDex ||
                    pm.hasSystemFeature(android.content.pm.PackageManager.FEATURE_PC) ||
                    pm.hasSystemFeature("org.chromium.arc.device_management")
            }.getOrDefault(false)
        )
    }
    var enabledQuickTools by remember { mutableStateOf(QuickToolbarTool.defaultOrder) }

    LaunchedEffect(viewOptions.autoHideToolbar, showChrome) {
        if (viewOptions.autoHideToolbar && showChrome) {
            kotlinx.coroutines.delay(5000L)
            showChrome = false
        }
    }

    LaunchedEffect(activeDoc.id, file, pageCount, isViewLocked, renderRevision) {
        if (!isViewLocked) {
            pageLabels = PdfDocumentInspector.readPageLabels(file, pageCount)
        }
    }

    LaunchedEffect(activeDoc.id, file, isViewLocked, renderRevision) {
        if (!isViewLocked) {
            signatureReport = runCatching { PdfSignatureVerifier.verifyPdf(file) }.getOrNull()
        } else {
            signatureReport = null
        }
    }

    // Google Drive-style In-PDF Search (case-insensitive by default + exact hit highlight rects)
    var searchActive by remember { mutableStateOf(false) }
    val searchState = remember(activeDoc.id, renderRevision) { PdfReaderSearchState(scope) }

    // PdfCraft-style Interactive Forms & Fill & Sign state
    var fillSignMode by remember(activeDoc.id) { mutableStateOf(false) }
    var formWidgets by remember(activeDoc.id, renderRevision) { mutableStateOf<List<PdfFormWidget>>(emptyList()) }
    val formTextValues = remember(activeDoc.id, renderRevision) { mutableStateMapOf<String, String>() }
    val formCheckValues = remember(activeDoc.id, renderRevision) { mutableStateMapOf<String, Boolean>() }
    val formRadioValues = remember(activeDoc.id, renderRevision) { mutableStateMapOf<String, String>() }
    val formChoiceValues = remember(activeDoc.id, renderRevision) { mutableStateMapOf<String, String>() }
    val formSignatureImages = remember(activeDoc.id, renderRevision) { mutableStateMapOf<String, Bitmap>() }
    val formResetFields = remember(activeDoc.id, renderRevision) { mutableStateListOf<String>() }
    var activeTextWidget by remember { mutableStateOf<PdfFormWidget?>(null) }
    var activeChoiceWidget by remember { mutableStateOf<PdfFormWidget?>(null) }
    var pendingSigFieldWidget by remember { mutableStateOf<PdfFormWidget?>(null) }

    var fillSignTool by remember { mutableStateOf(FillSignElementKind.TEXT) }
    var fillSignInkColor by remember { mutableStateOf(FillSignInkPalette[0]) }
    val fillSignElements = remember(activeDoc.id, renderRevision) { mutableStateListOf<FillSignPlacedElement>() }
    var selectedFillElementId by remember { mutableStateOf<Long?>(null) }
    var editingFillElement by remember { mutableStateOf<FillSignPlacedElement?>(null) }
    val fillUndoStack = remember(activeDoc.id, renderRevision) { mutableStateListOf<FillSignActionRecord>() }
    val fillRedoStack = remember(activeDoc.id, renderRevision) { mutableStateListOf<FillSignActionRecord>() }
    var pendingFillTextPos by remember { mutableStateOf<Triple<Int, Float, Float>?>(null) }
    var pendingFillDatePos by remember { mutableStateOf<Triple<Int, Float, Float>?>(null) }
    var pendingFillSigPos by remember { mutableStateOf<Triple<Int, Float, Float>?>(null) }
    var signPickerOpen by remember { mutableStateOf(false) }
    var signaturePadInitials by remember { mutableStateOf<Boolean?>(null) }
    var signatureStoreVersion by remember { mutableIntStateOf(0) }
    var savingFormsOrFill by remember { mutableStateOf(false) }
    var nextFillElementId by remember { mutableStateOf(1L) }

    val hasFormChanges by remember {
        derivedStateOf {
            formTextValues.any { (k, v) -> formWidgets.firstOrNull { it.fieldName == k }?.value != v } ||
                formCheckValues.any { (k, v) -> formWidgets.firstOrNull { it.fieldName == k }?.isChecked != v } ||
                formRadioValues.isNotEmpty() ||
                formChoiceValues.any { (k, v) -> formWidgets.firstOrNull { it.fieldName == k }?.value != v } ||
                formSignatureImages.isNotEmpty() ||
                formResetFields.isNotEmpty()
        }
    }
    val hasAnyFillOrFormChanges by remember {
        derivedStateOf { hasFormChanges || fillSignElements.isNotEmpty() }
    }

    // Annotations & Text Selection state
    var interactionMode by remember(activeDoc.id) { mutableStateOf(ReaderInteractionMode.VIEW) }
    val pageTextRuns = remember(activeDoc.id, renderRevision) { mutableStateMapOf<Int, List<NormalizedTextRun>>() }
    var selectedTextRun by remember { mutableStateOf<Pair<Int, NormalizedTextRun>?>(null) }
    var selectedTextRange by remember { mutableStateOf<Triple<Int, Int, Int>?>(null) }
    var isDraggingSelectionHandle by remember { mutableStateOf(false) }
    var activeHighlightInspector by remember { mutableStateOf<PdfAnnotationEntity?>(null) }
    fun clearTextSelection() {
        selectedTextRun = null
        selectedTextRange = null
        isDraggingSelectionHandle = false
    }
    fun updateTextSelectionRange(pageIdx: Int, startIdx: Int, endIdx: Int) {
        val runs = pageTextRuns[pageIdx].orEmpty()
        if (runs.isEmpty()) return
        val s = minOf(startIdx, endIdx).coerceIn(0, runs.lastIndex)
        val e = maxOf(startIdx, endIdx).coerceIn(s, runs.lastIndex)
        selectedTextRange = Triple(pageIdx, s, e)
        buildMergedTextRun(runs, s..e)?.let { merged ->
            selectedTextRun = pageIdx to merged
        }
    }
    var pendingNewNotePos by remember { mutableStateOf<Triple<Int, Float, Float>?>(null) }
    var editingNote by remember { mutableStateOf<PdfAnnotationEntity?>(null) }
    var deletingHighlightPrompt by remember { mutableStateOf<PdfAnnotationEntity?>(null) }
    var sideNotesOpen by remember { mutableStateOf(false) }
    val clipboard = LocalClipboardManager.current

    // Doodle Annotation state
    var doodleMode by remember { mutableStateOf(false) }
    var doodleTool by remember { mutableStateOf(DriveDoodleTool.PEN) }
    var doodleColor by remember { mutableStateOf(DriveDoodlePalette[1].color) } // Monk Saffron
    var doodleWidthFrac by remember { mutableFloatStateOf(0.009f) }
    var shapeSnapEnabled by remember { mutableStateOf(true) }
    var savingDoodles by remember { mutableStateOf(false) }

    val strokesByPage = remember(activeDoc.id) { mutableStateMapOf<Int, List<DoodleStroke>>() }
    val undoStack = remember(activeDoc.id) { mutableStateListOf<DoodleActionRecord>() }
    val redoStack = remember(activeDoc.id) { mutableStateListOf<DoodleActionRecord>() }

    val hasAnyDoodles by remember {
        derivedStateOf { strokesByPage.values.any { it.isNotEmpty() } }
    }

    val currentVisiblePage by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val center = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2
            val centered = layoutInfo.visibleItemsInfo.minByOrNull { item ->
                abs((item.offset + item.size / 2) - center)
            }
            (centered?.index ?: listState.firstVisibleItemIndex).coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        }
    }

    LaunchedEffect(activeDoc.id, file, isViewLocked, renderRevision) {
        if (!isViewLocked) {
            formWidgets = PdfFormAndFillEngine.inspectFormWidgets(file)
        } else {
            formWidgets = emptyList()
        }
    }

    LaunchedEffect(activeDoc.id, initialPage, initialZoom, initialReflow) {
        if (initialZoom > 1f) zoomScale = initialZoom.coerceIn(1f, 3.6f)
        if (initialReflow) reflowMode = true
        if (initialPage > 0) {
            listState.scrollToItem(initialPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)))
        }
    }

    LaunchedEffect(activeDoc.id, file, isViewLocked, reflowMode, renderRevision) {
        if (reflowMode && !isViewLocked && reflowText == null) {
            reflowText = runCatching { engine.extractText(file) }
                .getOrElse { "Could not extract reflowable text. Use Offline Tesseract OCR for scanned PDFs." }
        }
    }

    LaunchedEffect(activeDoc.id, currentVisiblePage, zoomScale, colorMode, reflowMode) {
        onSaveReaderState(currentVisiblePage, zoomScale, colorMode, reflowMode)
    }

    LaunchedEffect(activeDoc.id, file, isViewLocked, renderRevision) {
        if (!isViewLocked) {
            val realCount = engine.getPageCount(file)
            if (realCount > 0) pageCount = realCount
        }
    }

    LaunchedEffect(colorMode, renderRevision) {
        pageBitmaps.clear()
    }

    LaunchedEffect(currentVisiblePage, pageCount) {
        if (pageBitmaps.size > 9) {
            val keepRange = (currentVisiblePage - 4)..(currentVisiblePage + 4)
            val staleKeys = pageBitmaps.keys.filter { it !in keepRange }
            staleKeys.forEach { pageBitmaps.remove(it) }
        }
    }

    DisposableEffect(activeDoc.id) {
        onDispose { pageBitmaps.clear() }
    }

    fun exitDoodleAttempt() {
        if (hasAnyDoodles) {
            discardDoodlePrompt = true
        } else {
            doodleMode = false
        }
    }

    BackHandler(enabled = !embeddedTwoPane && (doodleMode || fillSignMode || activeTextWidget != null || searchActive || readAloudActive || interactionMode != ReaderInteractionMode.VIEW)) {
        when {
            activeTextWidget != null -> activeTextWidget = null
            doodleMode -> exitDoodleAttempt()
            fillSignMode -> {
                selectedFillElementId = null
                fillSignMode = false
            }
            readAloudActive -> readAloudActive = false
            interactionMode != ReaderInteractionMode.VIEW -> {
                interactionMode = ReaderInteractionMode.VIEW
                selectedTextRun = null
            }
            searchActive -> {
                searchActive = false
                searchState.clear()
            }
        }
    }

    fun commitStroke(stroke: DoodleStroke) {
        val finalStroke = if (shapeSnapEnabled && !stroke.isHighlighter) {
            val nativePts = PdfMonkCoreBridge.snapStroke(stroke.points)
            val fallbackPts = if (nativePts == null) {
                val offsets = stroke.points.map { androidx.compose.ui.geometry.Offset(it.first, it.second) }
                com.example.pdf.ShapeSnap.recogniseNormalized(offsets)?.outline()?.map { it.x to it.y }
            } else null
            val snappedPts = nativePts ?: fallbackPts
            if (snappedPts != null) stroke.copy(points = snappedPts) else stroke
        } else {
            stroke
        }
        val current = strokesByPage[finalStroke.pageIndex].orEmpty()
        strokesByPage[finalStroke.pageIndex] = current + finalStroke
        undoStack.add(DoodleActionRecord(finalStroke.pageIndex, finalStroke, added = true))
        redoStack.clear()
    }

    fun eraseNear(pageIdx: Int, nx: Float, ny: Float) {
        val existing = strokesByPage[pageIdx].orEmpty()
        if (existing.isEmpty()) return
        val hitThreshold = 0.045f
        val hit = existing.lastOrNull { stroke ->
            stroke.points.any { pt -> hypot(pt.first - nx, pt.second - ny) <= hitThreshold }
        }
        if (hit != null) {
            strokesByPage[pageIdx] = existing - hit
            undoStack.add(DoodleActionRecord(pageIdx, hit, added = false))
            redoStack.clear()
        }
    }

    fun performUndo() {
        val record = undoStack.removeLastOrNull() ?: return
        val list = strokesByPage[record.pageIndex].orEmpty()
        strokesByPage[record.pageIndex] = if (record.added) {
            list.dropLast(1)
        } else {
            list + record.stroke
        }
        redoStack.add(record)
    }

    fun performRedo() {
        val record = redoStack.removeLastOrNull() ?: return
        val list = strokesByPage[record.pageIndex].orEmpty()
        strokesByPage[record.pageIndex] = if (record.added) {
            list + record.stroke
        } else {
            list.filterNot { it == record.stroke }
        }
        undoStack.add(record)
    }

    fun clearPageDoodles(pageIdx: Int) {
        val existing = strokesByPage[pageIdx].orEmpty()
        existing.asReversed().forEach { s ->
            undoStack.add(DoodleActionRecord(pageIdx, s, added = false))
        }
        strokesByPage[pageIdx] = emptyList()
        redoStack.clear()
    }

    fun triggerSaveDoodles(saveAsCopy: Boolean) {
        if (!hasAnyDoodles || savingDoodles) return
        savingDoodles = true
        val snapshot = strokesByPage.mapValues { it.value.toList() }
        onSaveDoodles(activeDoc, snapshot, saveAsCopy) { updatedDoc ->
            savingDoodles = false
            if (updatedDoc != null) {
                activeDoc = updatedDoc
                strokesByPage.clear()
                undoStack.clear()
                redoStack.clear()
                doodleMode = false
                pageBitmaps.clear()
                renderRevision++
            }
        }
    }

    fun addFillElement(elem: FillSignPlacedElement) {
        fillSignElements.add(elem)
        selectedFillElementId = elem.id
        fillUndoStack.add(FillSignActionRecord(elem, added = true))
        fillRedoStack.clear()
    }

    fun removeFillElement(id: Long) {
        val target = fillSignElements.firstOrNull { it.id == id } ?: return
        fillSignElements.remove(target)
        if (selectedFillElementId == id) selectedFillElementId = null
        fillUndoStack.add(FillSignActionRecord(target, added = false))
        fillRedoStack.clear()
    }

    fun performFillUndo() {
        val rec = fillUndoStack.removeLastOrNull() ?: return
        if (rec.added) {
            fillSignElements.removeAll { it.id == rec.element.id }
            if (selectedFillElementId == rec.element.id) selectedFillElementId = null
        } else {
            fillSignElements.add(rec.element)
        }
        fillRedoStack.add(rec)
    }

    fun performFillRedo() {
        val rec = fillRedoStack.removeLastOrNull() ?: return
        if (rec.added) {
            fillSignElements.add(rec.element)
        } else {
            fillSignElements.removeAll { it.id == rec.element.id }
            if (selectedFillElementId == rec.element.id) selectedFillElementId = null
        }
        fillUndoStack.add(rec)
    }

    fun resetAllFormFields() {
        formTextValues.clear()
        formCheckValues.clear()
        formRadioValues.clear()
        formChoiceValues.clear()
        formSignatureImages.clear()
        formResetFields.clear()
        formWidgets.map { it.fieldName }.distinct().forEach { name ->
            formResetFields.add(name)
        }
        activeTextWidget = null
    }

    fun clearPendingFormEdits() {
        formTextValues.clear()
        formCheckValues.clear()
        formRadioValues.clear()
        formChoiceValues.clear()
        formSignatureImages.clear()
        formResetFields.clear()
        fillSignElements.clear()
        fillUndoStack.clear()
        fillRedoStack.clear()
        selectedFillElementId = null
        activeTextWidget = null
    }

    fun handleTapFormWidget(widget: PdfFormWidget) {
        if (widget.isReadOnly) return
        formResetFields.remove(widget.fieldName)
        when (widget.kind) {
            PdfFormWidgetKind.TEXT -> {
                selectedFillElementId = null
                activeTextWidget = widget
            }
            PdfFormWidgetKind.CHECKBOX -> {
                val cur = formCheckValues[widget.fieldName] ?: widget.isChecked
                formCheckValues[widget.fieldName] = !cur
            }
            PdfFormWidgetKind.RADIO -> {
                if (widget.radioExportValue.isNotBlank()) {
                    formRadioValues[widget.fieldName] = widget.radioExportValue
                }
            }
            PdfFormWidgetKind.COMBO, PdfFormWidgetKind.LIST -> {
                activeChoiceWidget = widget
            }
            PdfFormWidgetKind.SIGNATURE -> {
                pendingSigFieldWidget = widget
                if (effectiveSigStore.hasSaved(false)) {
                    signPickerOpen = true
                } else {
                    signaturePadInitials = false
                }
            }
            PdfFormWidgetKind.BUTTON -> Unit
        }
    }

    fun stepFormField(from: PdfFormWidget, forward: Boolean) {
        val fillable = formWidgets.filter {
            !it.isReadOnly && (it.kind == PdfFormWidgetKind.TEXT || it.kind == PdfFormWidgetKind.COMBO || it.kind == PdfFormWidgetKind.LIST)
        }
        val idx = fillable.indexOfFirst { it.id == from.id }
        val next = fillable.getOrNull(if (forward) idx + 1 else idx - 1) ?: return
        scope.launch { listState.animateScrollToItem(next.pageIndex) }
        if (next.kind == PdfFormWidgetKind.TEXT) {
            activeTextWidget = next
        } else {
            activeTextWidget = null
            activeChoiceWidget = next
        }
    }

    fun triggerSaveFormsOrFill(saveAsCopy: Boolean, flattenForm: Boolean) {
        if (!hasAnyFillOrFormChanges || savingFormsOrFill) return
        savingFormsOrFill = true
        val updates = if (hasFormChanges || flattenForm) {
            FormFillUpdates(
                textValues = formTextValues.toMap(),
                checkValues = formCheckValues.toMap(),
                radioValues = formRadioValues.toMap(),
                choiceValues = formChoiceValues.toMap(),
                signatureImages = formSignatureImages.toMap(),
                resetFieldNames = formResetFields.toSet(),
                flatten = flattenForm
            )
        } else null
        val elementsSnapshot = fillSignElements.toList()
        onSaveFormsAndFillSign(activeDoc, updates, elementsSnapshot, saveAsCopy) { updatedDoc ->
            savingFormsOrFill = false
            if (updatedDoc != null) {
                activeDoc = updatedDoc
                clearPendingFormEdits()
                fillSignMode = false
                pageBitmaps.clear()
                renderRevision++
            }
        }
    }

    fun runSearchNow(q: String, debounceMs: Long = 0L) {
        searchState.run(
            sourceFile = file,
            newQuery = q,
            pageCount = pageCount,
            fromPage = currentVisiblePage,
            debounceMs = debounceMs,
            onFirstHit = { first ->
                scope.launch { listState.animateScrollToItem(first.pageIndex) }
            }
        )
    }

    val canvasBackdrop = if (glass.isDark) Color(0xFF141518) else Color(0xFFECEEF2)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasBackdrop)
            .onPreviewKeyEvent { keyEvent ->
                handlePdfReaderKeyEvent(
                    event = keyEvent,
                    onFind = { if (!isViewLocked) searchActive = true },
                    onPrint = {
                        val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                        pm?.print(
                            activeDoc.fileName,
                            MonkPdfPrintAdapter(file, activeDoc.fileName),
                            PrintAttributes.Builder().build()
                        )
                    },
                    onNextPage = {
                        val next = (currentVisiblePage + 1).coerceAtMost((pageCount - 1).coerceAtLeast(0))
                        scope.launch { listState.animateScrollToItem(next) }
                    },
                    onPrevPage = {
                        val prev = (currentVisiblePage - 1).coerceAtLeast(0)
                        scope.launch { listState.animateScrollToItem(prev) }
                    },
                    onZoomIn = { zoomScale = (zoomScale + 0.25f).coerceIn(1f, 3.6f) },
                    onZoomOut = {
                        zoomScale = (zoomScale - 0.25f).coerceIn(1f, 3.6f)
                        if (zoomScale <= 1.01f) panOffset = Offset.Zero
                    },
                    onResetZoom = {
                        zoomScale = 1f
                        panOffset = Offset.Zero
                    },
                    onEscape = {
                        when {
                            searchActive -> searchActive = false
                            commentListSheetOpen -> commentListSheetOpen = false
                            customizeToolbarSheetOpen -> customizeToolbarSheetOpen = false
                            pagesGridOpen -> pagesGridOpen = false
                            moreToolsSheetOpen -> moreToolsSheetOpen = false
                            readAloudActive -> readAloudActive = false
                            doodleMode -> if (hasAnyDoodles) discardDoodlePrompt = true else doodleMode = false
                            fillSignMode -> fillSignMode = false
                        }
                    }
                )
            }
    ) {
        val isWideTablet = maxWidth >= 720.dp
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
        // Main PDF Reader Canvas (Full-bleed behind Drive-style translucent bars)
        when {
            checkingLock -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.CircularProgressIndicator()
                }
            }

            requiresPassword -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    GlassBentoCard(modifier = Modifier.padding(24.dp)) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PlayfulBabyMonkVector(role = MonkRole.LOCK_GUARDIAN, size = 86.dp)
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Password Protected PDF", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "This PDF requires an open password. Unlock it locally to view or annotate.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            MonkPrimaryButton(onClick = { onOpenToolWithDoc(PdfToolType.UNLOCK, activeDoc.id) }) {
                                Text("Unlock PDF")
                            }
                        }
                    }
                }
            }

            reflowMode && !doodleMode && !fillSignMode -> {
                val reflowBg = when (colorMode) {
                    ReaderColorMode.LIGHT -> Color(0xFFFAF9F7)
                    ReaderColorMode.SEPIA -> Color(0xFFF3E6CE)
                    ReaderColorMode.SMART_DARK -> Color(0xFF151619)
                    ReaderColorMode.E_INK -> Color.White
                }
                val reflowFg = when (colorMode) {
                    ReaderColorMode.LIGHT -> Color(0xFF1E1B18)
                    ReaderColorMode.SEPIA -> Color(0xFF3E2D1E)
                    ReaderColorMode.SMART_DARK -> Color(0xFFECE7DF)
                    ReaderColorMode.E_INK -> Color.Black
                }
                val rawReflow = reflowText?.ifBlank { "No embedded text found on this PDF. Try Tesseract OCR from Tools." }
                    ?: "Extracting clean reading text..."
                val highlightedReflow = remember(rawReflow, searchState.query, searchState.caseSensitive, searchState.wholeWords, searchState.currentHitIndex) {
                    buildHighlightedReflowText(
                        sourceText = rawReflow,
                        query = searchState.query,
                        caseSensitive = searchState.caseSensitive,
                        wholeWords = searchState.wholeWords,
                        activeMatchIndex = searchState.currentHitIndex
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(reflowBg)
                        .clickable { showChrome = !showChrome },
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 720.dp)
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(start = 22.dp, end = 22.dp, top = if (searchActive) 142.dp else 114.dp, bottom = 118.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Smart Text Reflow",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${colorMode.label} Theme • ${reflowFontSizeSp.roundToInt()}sp",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = reflowFg.copy(alpha = 0.65f)
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(glass.glassSurface)
                                    .border(1.dp, glass.glassBorder, RoundedCornerShape(14.dp)),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { reflowFontSizeSp = (reflowFontSizeSp - 2f).coerceIn(13f, 26f) },
                                    modifier = Modifier.testTag("reflow_font_smaller")
                                ) {
                                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease text size", tint = reflowFg, modifier = Modifier.size(18.dp))
                                }
                                Text(
                                    text = "Aa",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = reflowFg,
                                    modifier = Modifier.padding(horizontal = 4.dp)
                                )
                                IconButton(
                                    onClick = { reflowFontSizeSp = (reflowFontSizeSp + 2f).coerceIn(13f, 26f) },
                                    modifier = Modifier.testTag("reflow_font_larger")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = "Increase text size", tint = reflowFg, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                        HorizontalDivider(color = reflowFg.copy(alpha = 0.14f))
                        Text(
                            text = highlightedReflow,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = reflowFontSizeSp.sp,
                                lineHeight = (reflowFontSizeSp * 1.55f).sp
                            ),
                            color = reflowFg
                        )
                    }
                }
            }

            else -> {
                val canScrollAndZoom = (!doodleMode || doodleTool == DriveDoodleTool.PAN) && !isDraggingSelectionHandle
                val topReserve = when {
                    searchActive -> 124.dp
                    showChrome || doodleMode || fillSignMode -> 104.dp
                    else -> 16.dp
                }
                val bottomReserve = when {
                    doodleMode || fillSignMode -> 182.dp
                    showChrome && !searchActive -> 158.dp
                    else -> 96.dp
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .onSizeChanged { viewportSize = it }
                        .then(
                            if (canScrollAndZoom) {
                                Modifier
                                    .pointerInput(doodleMode) {
                                        detectTapGestures(
                                            onTap = {
                                                when {
                                                    selectedTextRun != null -> clearTextSelection()
                                                    activeHighlightInspector != null -> activeHighlightInspector = null
                                                    !doodleMode -> showChrome = !showChrome
                                                }
                                            },
                                            onDoubleTap = { tapOffset ->
                                                if (zoomScale > 1.2f) {
                                                    zoomScale = 1f
                                                    panOffset = Offset.Zero
                                                } else {
                                                    val target = 2.15f
                                                    val cx = viewportSize.width / 2f
                                                    val cy = viewportSize.height / 2f
                                                    zoomScale = target
                                                    panOffset = Offset(
                                                        x = (cx - tapOffset.x) * (target - 1f),
                                                        y = (cy - tapOffset.y) * (target - 1f)
                                                    )
                                                }
                                            }
                                        )
                                    }
                                    .pointerInput(Unit) {
                                        awaitEachGesture {
                                            awaitFirstDown(requireUnconsumed = false)
                                            do {
                                                val event = awaitPointerEvent()
                                                val activePointers = event.changes.count { it.pressed }
                                                if (activePointers >= 2 || zoomScale > 1.03f) {
                                                    val zoomChange = event.calculateZoom()
                                                    val panChange = event.calculatePan()
                                                    val centroid = event.calculateCentroidSize(useCurrent = true)
                                                    if (activePointers >= 2 || (zoomScale > 1.03f && panChange != Offset.Zero)) {
                                                        val newScale = (zoomScale * zoomChange).coerceIn(1f, 3.6f)
                                                        zoomScale = newScale
                                                        if (newScale > 1.03f) {
                                                            val maxPanX = (viewportSize.width * (newScale - 1f)) / 2f
                                                            val maxPanY = (viewportSize.height * (newScale - 1f)) / 2f
                                                            panOffset = Offset(
                                                                x = (panOffset.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                                                                y = (panOffset.y + panChange.y).coerceIn(-maxPanY, maxPanY)
                                                            )
                                                        } else {
                                                            panOffset = Offset.Zero
                                                        }
                                                        if (activePointers >= 2 || centroid > 0f) {
                                                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                                                        }
                                                    }
                                                }
                                            } while (event.changes.any { it.pressed })
                                        }
                                    }
                            } else {
                                Modifier
                            }
                        )
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationX = panOffset.x
                            translationY = panOffset.y
                        }
                ) {
                    LazyColumn(
                        state = listState,
                        userScrollEnabled = canScrollAndZoom,
                        contentPadding = PaddingValues(
                            start = 12.dp,
                            end = 12.dp,
                            top = topReserve,
                            bottom = bottomReserve
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("drive_pdf_page_list")
                    ) {
                        items(count = pageCount, key = { idx -> "${activeDoc.id}_${renderRevision}_$idx" }) { pageIdx ->
                            val bitmap = pageBitmaps[pageIdx]
                            val targetWidthPx = if (zoomScale >= 1.55f) 2200 else 1400
                            LaunchedEffect(activeDoc.id, pageIdx, colorMode, renderRevision, targetWidthPx) {
                                val existing = pageBitmaps[pageIdx]
                                if (existing == null || (targetWidthPx > 1400 && existing.width < 1900)) {
                                    val bmp = engine.renderPageBitmap(
                                        file = file,
                                        pageIndex = pageIdx,
                                        maxWidthPx = targetWidthPx,
                                        colorMode = colorMode
                                    )
                                    if (bmp != null) {
                                        pageBitmaps[pageIdx] = bmp
                                    }
                                }
                            }
                            LaunchedEffect(activeDoc.id, file, pageIdx, isViewLocked, renderRevision) {
                                if (!isViewLocked && pageTextRuns[pageIdx] == null) {
                                    pageTextRuns[pageIdx] = PdfTextOverlayExtractor.extractPageTextRuns(file, pageIdx)
                                }
                            }

                            val aspectRatio = remember(bitmap) {
                                if (bitmap != null && bitmap.height > 0) {
                                    bitmap.width.toFloat() / bitmap.height.toFloat()
                                } else {
                                    1f / 1.414f
                                }
                            }
                            val pageSearchHits = searchState.hitsOnPage(pageIdx)

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(aspectRatio)
                                    .shadow(if (glass.isDark) 2.dp else 5.dp, RoundedCornerShape(4.dp))
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        when (colorMode) {
                                            ReaderColorMode.LIGHT -> Color.White
                                            ReaderColorMode.SEPIA -> Color(0xFFF3E6CE)
                                            ReaderColorMode.SMART_DARK -> Color(0xFF1A1A1D)
                                            ReaderColorMode.E_INK -> Color.White
                                        }
                                    )
                            ) {
                                if (bitmap != null) {
                                    Image(
                                        bitmap = bitmap.asImageBitmap(),
                                        contentDescription = "PDF Page ${pageIdx + 1}",
                                        contentScale = ContentScale.FillBounds,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            CircularProgressIndicator(
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(28.dp)
                                            )
                                            Text(
                                                "Page ${pageIdx + 1}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                // Google Drive / PdfCraft text-level search hit highlights
                                PageSearchHighlightsCanvas(
                                    pageHits = pageSearchHits,
                                    activeHitIndex = searchState.currentHitIndex,
                                    modifier = Modifier.fillMaxSize()
                                )

                                // PdfCraft-style interactive blue AcroForm field overlay (active in View & Fill & Sign)
                                if (!doodleMode && formWidgets.isNotEmpty()) {
                                    PageFormWidgetsOverlay(
                                        pageIndex = pageIdx,
                                        widgets = formWidgets,
                                        textValues = formTextValues,
                                        checkValues = formCheckValues,
                                        radioValues = formRadioValues,
                                        choiceValues = formChoiceValues,
                                        signatureImages = formSignatureImages,
                                        activeWidgetId = activeTextWidget?.id,
                                        interactive = interactionMode == ReaderInteractionMode.VIEW || fillSignMode,
                                        onTapWidget = { w ->
                                            if (!fillSignMode) fillSignMode = true
                                            handleTapFormWidget(w)
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                // Selectable Text Highlights & Anchored Sticky Notes overlay (supports Google Drive-style long-press multi-word selection + drag handles)
                                PageAnnotationsOverlay(
                                    pageIndex = pageIdx,
                                    mode = if (doodleMode || fillSignMode) ReaderInteractionMode.VIEW else interactionMode,
                                    textRuns = pageTextRuns[pageIdx].orEmpty(),
                                    annotations = annotations,
                                    selectedRun = selectedTextRun?.takeIf { it.first == pageIdx }?.second,
                                    selectedRange = selectedTextRange?.takeIf { it.first == pageIdx }?.let { it.second..it.third },
                                    onSelectTextRun = { run ->
                                        val idx = pageTextRuns[pageIdx]?.indexOfFirst { it === run || (it.text == run.text && it.left == run.left && it.top == run.top) } ?: -1
                                        if (idx >= 0) updateTextSelectionRange(pageIdx, idx, idx)
                                        else {
                                            selectedTextRange = null
                                            selectedTextRun = pageIdx to run
                                        }
                                    },
                                    onUpdateSelectedRange = { s, e -> updateTextSelectionRange(pageIdx, s, e) },
                                    onClearSelection = { clearTextSelection() },
                                    onTapAddStickyNote = { nx, ny -> pendingNewNotePos = Triple(pageIdx, nx, ny) },
                                    onTapExistingNote = { note -> editingNote = note },
                                    onTapHighlight = { hl ->
                                        clearTextSelection()
                                        activeHighlightInspector = hl
                                    },
                                    onLongPressSelectText = if (!doodleMode && !fillSignMode && interactionMode == ReaderInteractionMode.VIEW) {
                                        { nx, ny ->
                                            val hitHighlight = annotations.firstOrNull { h ->
                                                h.pageIndex == pageIdx &&
                                                    h.kind == com.example.data.local.AnnotationKind.HIGHLIGHT &&
                                                    nx in (h.normLeft - 0.012f)..(h.normRight + 0.012f) &&
                                                    ny in (h.normTop - 0.010f)..(h.normBottom + 0.010f)
                                            }
                                            if (hitHighlight != null) {
                                                clearTextSelection()
                                                activeHighlightInspector = hitHighlight
                                            } else {
                                                activeHighlightInspector = null
                                                scope.launch {
                                                    val runs = pageTextRuns[pageIdx]
                                                        ?: PdfTextOverlayExtractor.extractPageTextRuns(file, pageIdx).also {
                                                            pageTextRuns[pageIdx] = it
                                                        }
                                                    val hitIdx = findHitTextRunIndex(runs, nx, ny)
                                                        ?: findNearestTextRunIndex(runs, nx, ny)?.takeIf { idx ->
                                                            val r = runs[idx]
                                                            val dx = when {
                                                                nx < r.left -> r.left - nx
                                                                nx > r.right -> nx - r.right
                                                                else -> 0f
                                                            }
                                                            val dy = when {
                                                                ny < r.top -> r.top - ny
                                                                ny > r.bottom -> ny - r.bottom
                                                                else -> 0f
                                                            }
                                                            kotlin.math.hypot(dx.toDouble(), dy.toDouble()) <= 0.075
                                                        }
                                                    if (hitIdx != null) {
                                                        updateTextSelectionRange(pageIdx, hitIdx, hitIdx)
                                                    }
                                                }
                                            }
                                        }
                                    } else null,
                                    onSelectionDragActiveChange = { isDraggingSelectionHandle = it },
                                    modifier = Modifier.fillMaxSize()
                                )

                                // PdfCraft Fill & Sign placed elements (live drag, resize handle, edit, AcroForm hit routing)
                                if (fillSignMode || fillSignElements.isNotEmpty()) {
                                    val pageFormWidgets = remember(formWidgets, pageIdx) {
                                        formWidgets.filter { it.pageIndex == pageIdx }
                                    }
                                    PageFillSignElementsOverlay(
                                        pageIndex = pageIdx,
                                        active = fillSignMode && activeTextWidget == null,
                                        selectedTool = fillSignTool,
                                        elements = fillSignElements,
                                        formWidgetsOnPage = pageFormWidgets,
                                        selectedElementId = if (fillSignMode) selectedFillElementId else null,
                                        onTapFormWidget = { w -> handleTapFormWidget(w) },
                                        onTapPlace = { nx, ny ->
                                            when (fillSignTool) {
                                                FillSignElementKind.TEXT -> pendingFillTextPos = Triple(pageIdx, nx, ny)
                                                FillSignElementKind.DATE -> pendingFillDatePos = Triple(pageIdx, nx, ny)
                                                FillSignElementKind.SIGNATURE, FillSignElementKind.INITIALS -> {
                                                    val isInitials = fillSignTool == FillSignElementKind.INITIALS
                                                    if (effectiveSigStore.hasSaved(isInitials)) {
                                                        addFillElement(
                                                            FillSignPlacedElement(
                                                                id = nextFillElementId++,
                                                                pageIndex = pageIdx,
                                                                kind = fillSignTool,
                                                                normX = nx,
                                                                normY = ny,
                                                                colorArgb = fillSignInkColor.toArgb(),
                                                                imageFilePath = effectiveSigStore.fileFor(isInitials).absolutePath
                                                            )
                                                        )
                                                    } else {
                                                        pendingFillSigPos = Triple(pageIdx, nx, ny)
                                                        signaturePadInitials = isInitials
                                                    }
                                                }
                                                else -> addFillElement(
                                                    FillSignPlacedElement(
                                                        id = nextFillElementId++,
                                                        pageIndex = pageIdx,
                                                        kind = fillSignTool,
                                                        normX = nx,
                                                        normY = ny,
                                                        colorArgb = fillSignInkColor.toArgb()
                                                    )
                                                )
                                            }
                                        },
                                        onSelectElement = { id -> selectedFillElementId = id },
                                        onEditElement = { elem -> editingFillElement = elem },
                                        onMoveElementBy = { id, dx, dy ->
                                            val idx = fillSignElements.indexOfFirst { it.id == id }
                                            if (idx >= 0) {
                                                val cur = fillSignElements[idx]
                                                fillSignElements[idx] = cur.copy(
                                                    normX = (cur.normX + dx).coerceIn(0.03f, 0.97f),
                                                    normY = (cur.normY + dy).coerceIn(0.03f, 0.97f)
                                                )
                                            }
                                        },
                                        onResizeElement = { id, newScale ->
                                            val idx = fillSignElements.indexOfFirst { it.id == id }
                                            if (idx >= 0) {
                                                fillSignElements[idx] = fillSignElements[idx].copy(scale = newScale)
                                            }
                                        },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                // Transparent per-page Doodle Canvas overlay
                                PageDoodleCanvasOverlay(
                                    pageIndex = pageIdx,
                                    doodleActive = doodleMode,
                                    activeTool = doodleTool,
                                    penColor = doodleColor,
                                    strokeWidthFraction = doodleWidthFrac,
                                    committedStrokes = strokesByPage[pageIdx].orEmpty(),
                                    onCommitStroke = ::commitStroke,
                                    onEraseAt = ::eraseNear,
                                    stylusOnlyInk = stylusOnlyInk,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }

        // High-Contrast Floating Page Counter, Prev/Next & Zoom Pill
        if (!isViewLocked && pageCount > 0 && !searchActive && !fillSignMode) {
            androidx.compose.animation.AnimatedVisibility(
                visible = showChrome || doodleMode,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = 10.dp, end = 10.dp, top = 68.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = glass.navIslandSurface.copy(alpha = 0.96f),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .border(1.dp, glass.glassBorder, RoundedCornerShape(16.dp))
                        .testTag("drive_page_counter_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val prev = (currentVisiblePage - 1).coerceAtLeast(0)
                                scope.launch { listState.animateScrollToItem(prev) }
                            },
                            enabled = currentVisiblePage > 0,
                            modifier = Modifier.testTag("reader_prev_page_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = "Previous page",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        val displayPageLabel = pageLabels.getOrNull(currentVisiblePage) ?: "${currentVisiblePage + 1}"
                        Text(
                            text = "$displayPageLabel / $pageCount",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { pagesGridOpen = true }
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                        IconButton(
                            onClick = {
                                val next = (currentVisiblePage + 1).coerceAtMost(pageCount - 1)
                                scope.launch { listState.animateScrollToItem(next) }
                            },
                            enabled = currentVisiblePage < pageCount - 1,
                            modifier = Modifier.testTag("reader_next_page_button")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Next page",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                val nextZoom = (zoomScale - 0.25f).coerceIn(1f, 3.6f)
                                zoomScale = nextZoom
                                if (nextZoom <= 1.03f) panOffset = Offset.Zero
                            },
                            enabled = zoomScale > 1.05f,
                            modifier = Modifier.testTag("reader_zoom_out_button")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Zoom out", modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = "${(zoomScale * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    zoomScale = 1f
                                    panOffset = Offset.Zero
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                        )
                        IconButton(
                            onClick = {
                                zoomScale = (zoomScale + 0.25f).coerceIn(1f, 3.6f)
                            },
                            enabled = zoomScale < 3.55f,
                            modifier = Modifier.testTag("reader_zoom_in_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Zoom in", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        // Google Drive-style Right-Edge Draggable Fast-Scroll Thumb
        if (!isViewLocked && pageCount > 2 && (!doodleMode || doodleTool == DriveDoodleTool.PAN)) {
            DriveFastScrollThumb(
                currentPage = currentVisiblePage,
                pageCount = pageCount,
                onScrubToPage = { targetPage ->
                    scope.launch { listState.scrollToItem(targetPage) }
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight(0.65f)
            )
        }

        // Top Bar (Switches cleanly between Drive Reader Bar, Find-in-PDF Bar, Fill & Sign Bar, and Doodle Bar)
        androidx.compose.animation.AnimatedVisibility(
            visible = showChrome || doodleMode || fillSignMode || searchActive,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            when {
                doodleMode -> {
                    DriveDoodleTopBar(
                        canUndo = undoStack.isNotEmpty(),
                        canRedo = redoStack.isNotEmpty(),
                        hasAnyStrokes = hasAnyDoodles,
                        saving = savingDoodles,
                        onClose = ::exitDoodleAttempt,
                        onUndo = ::performUndo,
                        onRedo = ::performRedo,
                        onClearCurrentPage = { clearPageDoodles(currentVisiblePage) },
                        onSaveCopy = { triggerSaveDoodles(saveAsCopy = true) },
                        onSaveOverwrite = { triggerSaveDoodles(saveAsCopy = false) }
                    )
                }

                fillSignMode -> {
                    FillSignTopBar(
                        hasChanges = hasAnyFillOrFormChanges,
                        hasFormWidgets = formWidgets.isNotEmpty(),
                        saving = savingFormsOrFill,
                        onDone = {
                            selectedFillElementId = null
                            activeTextWidget = null
                            fillSignMode = false
                        },
                        onUndo = ::performFillUndo,
                        onRedo = ::performFillRedo,
                        canUndo = fillUndoStack.isNotEmpty(),
                        canRedo = fillRedoStack.isNotEmpty(),
                        onResetForm = ::resetAllFormFields,
                        onSave = { saveAsCopy, flatten -> triggerSaveFormsOrFill(saveAsCopy, flatten) }
                    )
                }

                searchActive -> {
                    DriveReaderSearchBar(
                        searchState = searchState,
                        onQueryChange = { q -> runSearchNow(q, debounceMs = 180L) },
                        onSubmit = { runSearchNow(searchState.query, debounceMs = 0L) },
                        onToggleCaseSensitive = {
                            searchState.caseSensitive = !searchState.caseSensitive
                            if (searchState.query.isNotBlank()) runSearchNow(searchState.query)
                        },
                        onToggleWholeWords = {
                            searchState.wholeWords = !searchState.wholeWords
                            if (searchState.query.isNotBlank()) runSearchNow(searchState.query)
                        },
                        onPrevHit = {
                            searchState.step(forward = false)?.let { hit ->
                                scope.launch { listState.animateScrollToItem(hit.pageIndex) }
                            }
                        },
                        onNextHit = {
                            searchState.step(forward = true)?.let { hit ->
                                scope.launch { listState.animateScrollToItem(hit.pageIndex) }
                            }
                        },
                        onSelectHit = { hit ->
                            searchState.resultsSheetOpen = false
                            scope.launch { listState.animateScrollToItem(hit.pageIndex) }
                        },
                        onClear = { searchState.clear() },
                        onClose = {
                            searchActive = false
                            searchState.clear()
                        }
                    )
                }

                else -> {
                    PdfCraftReaderTopBar(
                        embeddedTwoPane = embeddedTwoPane,
                        hasExpandFullScreen = onExpandFullScreen != null,
                        isEncrypted = isViewLocked,
                        readAloudActive = readAloudActive,
                        readingProgress = if (pageCount > 0) (currentVisiblePage + 1).toFloat() / pageCount.toFloat() else 0f,
                        documentTitle = activeDoc.fileName.removeSuffix(".pdf"),
                        onRename = if (onRename != null) { { renameDialogOpen = true } } else null,
                        onBack = onBack,
                        onExpandFullScreen = onExpandFullScreen,
                        onToggleReadAloud = { readAloudActive = !readAloudActive },
                        onOpenSearch = { searchActive = true },
                        onShare = { onShare(activeDoc) },
                        onOpenMoreMenu = { overflowOpen = true },
                        moreMenuContent = {
                            DropdownMenu(
                                expanded = overflowOpen,
                                onDismissRequest = { overflowOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Share PDF") },
                                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = { overflowOpen = false; onShare(activeDoc) }
                                )
                                if (!isViewLocked) {
                                    DropdownMenuItem(
                                        text = { Text("Pages Grid") },
                                        leadingIcon = { Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        onClick = { overflowOpen = false; pagesGridOpen = true }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Contents & Bookmarks") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            overflowOpen = false
                                            outlineDialogOpen = true
                                            outlineLoading = true
                                            scope.launch {
                                                outlineItems = PdfFormAndFillEngine.extractOutlineBookmarks(file)
                                                outlineLoading = false
                                            }
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Properties & Attachments") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.TextSnippet, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            overflowOpen = false
                                            propertiesSheetOpen = true
                                            docDetailsLoading = true
                                            scope.launch {
                                                docDetails = PdfDocumentInspector.inspectDetails(file)
                                                docDetailsLoading = false
                                            }
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Notes & Highlights (${annotations.size})") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.StickyNote2, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        onClick = { overflowOpen = false; sideNotesOpen = !sideNotesOpen }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Comment List (${annotations.count { it.kind != AnnotationKind.REPLY }})") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Rounded.StickyNote2, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        onClick = { overflowOpen = false; commentListSheetOpen = true }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Customize Toolbar") },
                                        leadingIcon = { Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        onClick = { overflowOpen = false; customizeToolbarSheetOpen = true }
                                    )
                                    DropdownMenuItem(
                                        text = { Text(if (zoomButtonsVisible) "Hide Zoom Controls" else "Show Zoom Controls") },
                                        leadingIcon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        onClick = { overflowOpen = false; zoomButtonsVisible = !zoomButtonsVisible }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("View Options") },
                                        leadingIcon = { Icon(Icons.Rounded.GridView, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        onClick = { overflowOpen = false; viewOptionsSheetOpen = true }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Theme: ${colorMode.label}") },
                                        leadingIcon = { Icon(Icons.Rounded.Brightness4, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            overflowOpen = false
                                            val nextMode = when (colorMode) {
                                                ReaderColorMode.LIGHT -> ReaderColorMode.SEPIA
                                                ReaderColorMode.SEPIA -> ReaderColorMode.SMART_DARK
                                                ReaderColorMode.SMART_DARK -> ReaderColorMode.E_INK
                                                ReaderColorMode.E_INK -> ReaderColorMode.LIGHT
                                            }
                                            onChangeColorMode(nextMode)
                                        }
                                    )
                                    HorizontalDivider()
                                }
                                DropdownMenuItem(
                                    text = { Text("Save to App Folder") },
                                    leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = { overflowOpen = false; saveToFolderOpen = true }
                                )
                                DropdownMenuItem(
                                    text = { Text("Print Vector PDF") },
                                    leadingIcon = { Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        overflowOpen = false
                                        val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                                        pm?.print(
                                            activeDoc.fileName,
                                            MonkPdfPrintAdapter(file, activeDoc.fileName),
                                            PrintAttributes.Builder().build()
                                        )
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Save to Downloads") },
                                    leadingIcon = { Icon(MonkUiIcons.ScrollDownload, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = { overflowOpen = false; onSaveToDownloads(activeDoc) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Extract text") },
                                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.TextSnippet, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        overflowOpen = false
                                        scope.launch {
                                            val text = runCatching { engine.extractText(file) }
                                                .getOrElse { "Encrypted or scanned PDF. Try Unlock or Offline OCR." }
                                            extractedTextDialog = text.ifBlank { "No embedded text found. Use Offline OCR tool." }
                                        }
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("More Tools…") },
                                    onClick = { overflowOpen = false; moreToolsSheetOpen = true }
                                )
                            }
                        }
                    )
                }
            }
        }

        // Floating Green-Tick / Digital Signature Verification Pill (only when PDF contains signatures)
        val activeSigReport = signatureReport
        if (activeSigReport != null && activeSigReport.hasSignatures && !isViewLocked) {
            androidx.compose.animation.AnimatedVisibility(
                visible = showChrome && !doodleMode && !fillSignMode && !searchActive,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 72.dp)
            ) {
                DigitalSignatureStatusPill(
                    report = activeSigReport,
                    onClick = { signatureSheetOpen = true }
                )
            }
        }

        // PdfCraft-inspired Grouped 7-Slot Bottom Quick Bar (replaces cluttered floating pills & FAB)
        if (!isViewLocked && selectedTextRun == null && activeTextWidget == null && !readAloudActive && !searchActive) {
            androidx.compose.animation.AnimatedVisibility(
                visible = showChrome && !doodleMode && !fillSignMode,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                PdfCraftBottomQuickBar(
                    interactionMode = interactionMode,
                    reflowMode = reflowMode,
                    readAloudActive = readAloudActive,
                    colorMode = colorMode,
                    formFieldCount = formWidgets.size,
                    annotationCount = annotations.size,
                    onOpenPagesGrid = { pagesGridOpen = true },
                    onToggleStickyNote = {
                        selectedTextRun = null
                        interactionMode = if (interactionMode == ReaderInteractionMode.STICKY_NOTE) {
                            ReaderInteractionMode.VIEW
                        } else {
                            ReaderInteractionMode.STICKY_NOTE
                        }
                    },
                    onOpenNotesPane = { sideNotesOpen = !sideNotesOpen },
                    onToggleHighlightSelect = {
                        interactionMode = if (interactionMode == ReaderInteractionMode.SELECT_TEXT) {
                            selectedTextRun = null
                            ReaderInteractionMode.VIEW
                        } else {
                            ReaderInteractionMode.SELECT_TEXT
                        }
                    },
                    onOpenDraw = {
                        doodleMode = true
                        fillSignMode = false
                        interactionMode = ReaderInteractionMode.VIEW
                        doodleTool = DriveDoodleTool.PEN
                        zoomScale = 1f
                        panOffset = Offset.Zero
                    },
                    onOpenFillSign = {
                        selectedTextRun = null
                        doodleMode = false
                        interactionMode = ReaderInteractionMode.VIEW
                        fillSignMode = true
                    },
                    onToggleReflow = { reflowMode = !reflowMode },
                    onToggleReadAloud = { readAloudActive = !readAloudActive },
                    onOpenContents = {
                        outlineDialogOpen = true
                        outlineLoading = true
                        scope.launch {
                            outlineItems = PdfFormAndFillEngine.extractOutlineBookmarks(file)
                            outlineLoading = false
                        }
                    },
                    onCycleColorMode = {
                        val nextMode = when (colorMode) {
                            ReaderColorMode.LIGHT -> ReaderColorMode.SEPIA
                            ReaderColorMode.SEPIA -> ReaderColorMode.SMART_DARK
                            ReaderColorMode.SMART_DARK -> ReaderColorMode.E_INK
                            ReaderColorMode.E_INK -> ReaderColorMode.LIGHT
                        }
                        onChangeColorMode(nextMode)
                    },
                    onOpenCreatePdf = { onOpenToolWithDoc(PdfToolType.CREATE_PDF, activeDoc.id) },
                    onOpenOrganize = { onOpenToolWithDoc(PdfToolType.ORGANIZE, activeDoc.id) },
                    onSaveToFolder = { saveToFolderOpen = true },
                    onSaveToDownloads = { onSaveToDownloads(activeDoc) },
                    onPrint = {
                        val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                        pm?.print(
                            activeDoc.fileName,
                            MonkPdfPrintAdapter(file, activeDoc.fileName),
                            PrintAttributes.Builder().build()
                        )
                    },
                    onExtractText = {
                        scope.launch {
                            val text = runCatching { engine.extractText(file) }
                                .getOrElse { "Encrypted or scanned PDF. Try Unlock or Offline OCR." }
                            extractedTextDialog = text.ifBlank { "No embedded text found. Use Offline OCR tool." }
                        }
                    },
                    onShare = { onShare(activeDoc) },
                    onOpenMoreTools = { moreToolsSheetOpen = true }
                )
            }
        }

        // Floating Action Bar for Selected PDF Text (multi-word with drag handles, Line & All)
        selectedTextRun?.let { (selPageIdx, selRun) ->
            val activeRange = selectedTextRange?.takeIf { it.first == selPageIdx }
            val activeRuns = pageTextRuns[selPageIdx].orEmpty()
            val wordCount = activeRange?.let { (it.third - it.second + 1).coerceAtLeast(1) } ?: 1
            SelectedTextActionBar(
                selectedRun = selRun,
                selectedWordCount = wordCount,
                onSelectLine = if (activeRange != null && activeRuns.isNotEmpty()) {
                    {
                        val lineRange = findLineRange(activeRuns, activeRange.second)
                        updateTextSelectionRange(selPageIdx, lineRange.first, lineRange.last)
                    }
                } else null,
                onSelectAll = if (activeRuns.isNotEmpty()) {
                    { updateTextSelectionRange(selPageIdx, 0, activeRuns.lastIndex) }
                } else null,
                onHighlight = { colorArgb ->
                    val lineRects = if (activeRange != null && activeRuns.isNotEmpty()) {
                        buildLineRects(activeRuns, activeRange.second..activeRange.third)
                    } else emptyList()
                    if (lineRects.isNotEmpty()) {
                        lineRects.forEach { lr ->
                            onAddHighlight(selPageIdx, lr.left, lr.top, lr.right, lr.bottom, lr.text, colorArgb)
                        }
                    } else {
                        onAddHighlight(selPageIdx, selRun.left, selRun.top, selRun.right, selRun.bottom, selRun.text, colorArgb)
                    }
                    clearTextSelection()
                },
                onCopy = {
                    clipboard.setText(AnnotatedString(selRun.text))
                    clearTextSelection()
                },
                onConvertToNote = {
                    onAddStickyNote(selPageIdx, selRun.left, selRun.top, selRun.text, NotePaletteArgb.first())
                    clearTextSelection()
                },
                onDismiss = { clearTextSelection() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = if (showChrome) 96.dp else 12.dp)
            )
        }

        // Sleek Google Drive-style floating capsule for tapping an existing highlight
        activeHighlightInspector?.let { hl ->
            if (selectedTextRun == null) {
                HighlightActionBar(
                    highlight = hl,
                    onRecolor = { newColor ->
                        if (newColor != hl.colorArgb) {
                            onDeleteAnnotation(hl.id)
                            onAddHighlight(hl.pageIndex, hl.normLeft, hl.normTop, hl.normRight, hl.normBottom, hl.selectedText, newColor)
                            activeHighlightInspector = hl.copy(colorArgb = newColor)
                        }
                    },
                    onCopy = {
                        clipboard.setText(AnnotatedString(hl.selectedText))
                        activeHighlightInspector = null
                    },
                    onAddNote = {
                        onAddStickyNote(hl.pageIndex, hl.normLeft, hl.normTop, hl.selectedText, hl.colorArgb)
                        activeHighlightInspector = null
                    },
                    onDelete = {
                        onDeleteAnnotation(hl.id)
                        activeHighlightInspector = null
                    },
                    onDismiss = { activeHighlightInspector = null },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(bottom = if (showChrome) 96.dp else 12.dp)
                )
            }
        }

        // Google Drive Bottom Floating Doodle Toolbar (Pen / Highlight / Eraser / Scroll + Colors + Width)
        DriveDoodleBottomDock(
            visible = doodleMode,
            activeTool = doodleTool,
            penColor = doodleColor,
            strokeWidthFraction = doodleWidthFrac,
            onSelectTool = { doodleTool = it },
            onSelectColor = { doodleColor = it },
            onSelectWidth = { doodleWidthFrac = it },
            stylusOnlyInk = stylusOnlyInk,
            onToggleStylusOnly = onToggleStylusOnly,
            shapeSnapEnabled = shapeSnapEnabled,
            onToggleShapeSnap = { shapeSnapEnabled = it },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // PdfCraft Fill & Sign Bottom Dock
        val selectedElem = selectedFillElementId?.let { id -> fillSignElements.firstOrNull { it.id == id } }
        FillSignBottomDock(
            visible = fillSignMode && activeTextWidget == null,
            selectedTool = fillSignTool,
            selectedInkColor = fillSignInkColor,
            selectedElement = selectedElem,
            formFieldCount = formWidgets.size,
            onSelectTool = { fillSignTool = it },
            onSelectInkColor = { fillSignInkColor = it },
            onOpenSignPanel = {
                pendingSigFieldWidget = null
                signPickerOpen = true
            },
            onEditSelectedElement = {
                selectedElem?.let { editingFillElement = it }
            },
            onDuplicateSelectedElement = {
                selectedElem?.let { src ->
                    addFillElement(
                        src.copy(
                            id = nextFillElementId++,
                            normX = (src.normX + 0.04f).coerceIn(0.05f, 0.95f),
                            normY = (src.normY + 0.04f).coerceIn(0.05f, 0.95f)
                        )
                    )
                }
            },
            onScaleSelectedElement = { factor ->
                val idx = fillSignElements.indexOfFirst { it.id == selectedFillElementId }
                if (idx >= 0) {
                    val cur = fillSignElements[idx]
                    fillSignElements[idx] = cur.copy(scale = (cur.scale * factor).coerceIn(0.45f, 3.2f))
                }
            },
            onRotateSelectedElement = { delta ->
                val idx = fillSignElements.indexOfFirst { it.id == selectedFillElementId }
                if (idx >= 0) {
                    val cur = fillSignElements[idx]
                    val nextAngle = if (delta == 0f) 0f else ((cur.rotationDegrees + delta) % 360f + 360f) % 360f
                    fillSignElements[idx] = cur.copy(rotationDegrees = nextAngle)
                }
            },
            onRecolorSelectedElement = { color ->
                val idx = fillSignElements.indexOfFirst { it.id == selectedFillElementId }
                if (idx >= 0) {
                    fillSignElements[idx] = fillSignElements[idx].copy(colorArgb = color.toArgb())
                }
            },
            onDeleteSelectedElement = {
                selectedFillElementId?.let(::removeFillElement)
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // PdfCraft Inline Form Field Editor Bar (Reset / Prev / Next / Autofill suggestions)
        activeTextWidget?.let { tw ->
            val fillableNav = formWidgets.filter {
                !it.isReadOnly && (it.kind == PdfFormWidgetKind.TEXT || it.kind == PdfFormWidgetKind.COMBO || it.kind == PdfFormWidgetKind.LIST)
            }
            val curIdx = fillableNav.indexOfFirst { it.id == tw.id }
            val curVal = formTextValues[tw.fieldName] ?: tw.value
            val suggestions = remember(tw.id, curVal) { onGetFormSuggestions(curVal) }
            ActiveFormFieldEditorBar(
                widget = tw,
                value = curVal,
                canPrev = curIdx > 0,
                canNext = curIdx in 0 until fillableNav.lastIndex,
                suggestions = suggestions,
                onValueChange = { updated ->
                    formResetFields.remove(tw.fieldName)
                    formTextValues[tw.fieldName] = updated
                },
                onReset = { formTextValues[tw.fieldName] = "" },
                onPrevField = {
                    if (!tw.isPassword && curVal.isNotBlank()) onRememberFormSuggestion(curVal)
                    stepFormField(tw, forward = false)
                },
                onNextField = {
                    if (!tw.isPassword && curVal.isNotBlank()) onRememberFormSuggestion(curVal)
                    stepFormField(tw, forward = true)
                },
                onDone = {
                    if (!tw.isPassword && curVal.isNotBlank()) onRememberFormSuggestion(curVal)
                    activeTextWidget = null
                },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // PdfCraft Offline Read Aloud TTS Mini Player
        if (readAloudActive && !isViewLocked && !doodleMode && !fillSignMode) {
            ReadAloudMiniPlayer(
                file = file,
                pageCount = pageCount,
                startPage = currentVisiblePage,
                onPageChanged = { target ->
                    scope.launch { listState.animateScrollToItem(target.coerceIn(0, (pageCount - 1).coerceAtLeast(0))) }
                },
                onClose = { readAloudActive = false },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        // PdfCraft Floating Zoom Controls (for Tablets, DeX, Chromebooks)
        if (zoomButtonsVisible && !isViewLocked && !reflowMode) {
            PdfReaderZoomButtons(
                zoomScale = zoomScale,
                onZoomIn = { zoomScale = (zoomScale + 0.25f).coerceIn(1f, 3.6f) },
                onZoomOut = {
                    zoomScale = (zoomScale - 0.25f).coerceIn(1f, 3.6f)
                    if (zoomScale <= 1.01f) panOffset = Offset.Zero
                },
                onResetZoom = {
                    zoomScale = 1f
                    panOffset = Offset.Zero
                },
                onDismiss = { zoomButtonsVisible = false },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = if (showChrome || readAloudActive) 118.dp else 28.dp)
            )
        }
            }

            // Canonical Tablet Two-Pane Notes & Highlights Side Pane (wide screens only)
            if (isWideTablet && sideNotesOpen && !isViewLocked && !doodleMode) {
                ReaderAnnotationsSidePane(
                    annotations = annotations,
                    onJumpToPage = { p -> scope.launch { listState.animateScrollToItem(p) } },
                    onEditNote = { note -> editingNote = note },
                    onDeleteAnnotation = onDeleteAnnotation,
                    onClose = { sideNotesOpen = false },
                    modifier = Modifier.width(320.dp)
                )
            }
        }

        // Native Material 3 ModalBottomSheet on phones (never shifts/squishes the PDF viewer)
        if (!isWideTablet && sideNotesOpen && !isViewLocked && !doodleMode) {
            ReaderAnnotationsBottomSheet(
                annotations = annotations,
                onJumpToPage = { p -> scope.launch { listState.animateScrollToItem(p) } },
                onEditNote = { note -> editingNote = note },
                onDeleteAnnotation = onDeleteAnnotation,
                onDismiss = { sideNotesOpen = false }
            )
        }
    }

    if (renameDialogOpen && onRename != null) {
        var newName by remember(activeDoc.id, activeDoc.fileName) {
            mutableStateOf(activeDoc.fileName.removeSuffix(".pdf"))
        }
        AlertDialog(
            onDismissRequest = { renameDialogOpen = false },
            title = { Text("Rename PDF") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it.replace('\n', ' ').replace('\r', ' ') },
                    label = { Text("File name") },
                    singleLine = false,
                    minLines = 2,
                    maxLines = 5,
                    supportingText = {
                        Text(
                            text = if (newName.length > 150) {
                                "${newName.length} chars · scroll to view full name"
                            } else {
                                "${newName.length}/150"
                            },
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    modifier = Modifier.fillMaxWidth().testTag("rename_pdf_input")
                )
            },
            confirmButton = {
                MonkPrimaryButton(
                    onClick = {
                        val trimmed = newName.trim().removeSuffix(".pdf")
                        if (trimmed.isNotEmpty()) {
                            onRename(activeDoc, trimmed)
                            activeDoc = activeDoc.copy(fileName = "$trimmed.pdf")
                        }
                        renameDialogOpen = false
                    },
                    enabled = newName.trim().isNotEmpty()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameDialogOpen = false }) { Text("Cancel") }
            }
        )
    }

    if (jumpToPageDialogOpen) {
        var pageInput by remember { mutableStateOf("${currentVisiblePage + 1}") }
        AlertDialog(
            onDismissRequest = { jumpToPageDialogOpen = false },
            title = { Text("Go to page") },
            text = {
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { s -> pageInput = s.filter { it.isDigit() } },
                    label = { Text("Page (1 - $pageCount)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                MonkPrimaryButton(
                    onClick = {
                        val target = (pageInput.toIntOrNull() ?: 1).coerceIn(1, pageCount) - 1
                        jumpToPageDialogOpen = false
                        scope.launch { listState.scrollToItem(target) }
                    },
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) { Text("Jump") }
            },
            dismissButton = {
                TextButton(onClick = { jumpToPageDialogOpen = false }) { Text("Cancel") }
            }
        )
    }

    if (discardDoodlePrompt) {
        AlertDialog(
            onDismissRequest = { discardDoodlePrompt = false },
            title = { Text("Discard unsaved doodles?") },
            text = { Text("Your handwritten doodles on this PDF haven't been saved yet.") },
            confirmButton = {
                MonkPrimaryButton(
                    onClick = {
                        discardDoodlePrompt = false
                        strokesByPage.clear()
                        undoStack.clear()
                        redoStack.clear()
                        doodleMode = false
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { discardDoodlePrompt = false }) { Text("Keep Editing") }
            }
        )
    }

    if (saveToFolderOpen) {
        SaveToAppFolderDialog(
            title = "Save in App Folder",
            fileNameHint = activeDoc.fileName,
            folders = folders,
            currentFolder = activeDoc.folderName,
            allowCopyVsMove = true,
            onDismiss = { saveToFolderOpen = false },
            onConfirm = { targetFolder, saveAsCopy ->
                saveToFolderOpen = false
                onSaveToAppFolder(activeDoc, targetFolder, saveAsCopy)
            }
        )
    }

    extractedTextDialog?.let { content ->
        AlertDialog(
            onDismissRequest = { extractedTextDialog = null },
            title = { Text("Extracted PDF Text") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(content, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                MonkPrimaryButton(
                    onClick = { extractedTextDialog = null },
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                ) { Text("Close") }
            }
        )
    }

    pendingNewNotePos?.let { (pIdx, nx, ny) ->
        StickyNoteEditorDialog(
            pageOneBased = pIdx + 1,
            onDismiss = { pendingNewNotePos = null },
            onSave = { text, colorArgb ->
                onAddStickyNote(pIdx, nx, ny, text, colorArgb)
                pendingNewNotePos = null
            }
        )
    }

    editingNote?.let { note ->
        StickyNoteEditorDialog(
            pageOneBased = note.pageIndex + 1,
            initialText = note.noteText,
            initialColorArgb = note.colorArgb,
            isEditing = true,
            onDismiss = { editingNote = null },
            onSave = { text, colorArgb ->
                onUpdateStickyNote(note.id, text, colorArgb)
                editingNote = null
            },
            onDelete = {
                onDeleteAnnotation(note.id)
                editingNote = null
            }
        )
    }

    deletingHighlightPrompt?.let { hl ->
        AlertDialog(
            onDismissRequest = { deletingHighlightPrompt = null },
            title = { Text("Highlighted Text") },
            text = { Text("\"${hl.selectedText}\" on page ${hl.pageIndex + 1}") },
            confirmButton = {
                MonkPrimaryButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(hl.selectedText))
                        deletingHighlightPrompt = null
                    },
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) { Text("Copy") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        onDeleteAnnotation(hl.id)
                        deletingHighlightPrompt = null
                    }) {
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                    TextButton(onClick = { deletingHighlightPrompt = null }) { Text("Close") }
                }
            }
        )
    }

    if (pagesGridOpen) {
        PagesThumbnailGridDialog(
            file = file,
            engine = engine,
            pageCount = pageCount,
            currentPage = currentVisiblePage,
            colorMode = colorMode,
            searchHitPages = searchState.hitPageSet,
            onSelectPage = { target -> scope.launch { listState.scrollToItem(target) } },
            onOpenJumpInput = { jumpToPageDialogOpen = true },
            onDismiss = { pagesGridOpen = false }
        )
    }

    if (outlineDialogOpen) {
        val docKey = activeDoc.filePath
        PdfContentsBookmarksSheet(
            outline = outlineItems,
            outlineLoading = outlineLoading,
            bookmarks = userBookmarksStore.listFor(docKey),
            annotations = annotations,
            currentPage = currentVisiblePage,
            pageLabels = pageLabels,
            isCurrentBookmarked = userBookmarksStore.isBookmarked(docKey, currentVisiblePage),
            onToggleCurrentBookmark = { userBookmarksStore.toggle(docKey, currentVisiblePage) },
            onRenameBookmark = { bm, name -> userBookmarksStore.rename(docKey, bm, name) },
            onRemoveBookmark = { bm -> userBookmarksStore.remove(docKey, bm) },
            onJumpToPage = { target -> scope.launch { listState.animateScrollToItem(target) } },
            onEditNote = { note -> editingNote = note },
            onDeleteAnnotation = onDeleteAnnotation,
            onOpenBookmarksTool = { onOpenToolWithDoc(PdfToolType.BOOKMARKS_TOC, activeDoc.id) },
            onDismiss = { outlineDialogOpen = false }
        )
    }

    if (propertiesSheetOpen) {
        PdfPropertiesSheet(
            sourceFile = file,
            details = docDetails,
            loading = docDetailsLoading,
            isNativeRustCore = PdfMonkCoreBridge.isNativeRustAvailable,
            onDismiss = { propertiesSheetOpen = false }
        )
    }

    val sheetSigReport = signatureReport
    if (signatureSheetOpen && sheetSigReport != null && sheetSigReport.hasSignatures) {
        DigitalSignatureVerificationSheet(
            report = sheetSigReport,
            onDismiss = { signatureSheetOpen = false }
        )
    }

    if (viewOptionsSheetOpen) {
        PdfReaderViewOptionsSheet(
            options = viewOptions,
            onUpdate = { viewOptions = it },
            onDismiss = { viewOptionsSheetOpen = false }
        )
    }

    activeChoiceWidget?.let { choiceWidget ->
        val cur = formChoiceValues[choiceWidget.fieldName] ?: choiceWidget.value
        FormChoicePickerDialog(
            widget = choiceWidget,
            currentValue = cur,
            onSelect = { chosen ->
                formResetFields.remove(choiceWidget.fieldName)
                formChoiceValues[choiceWidget.fieldName] = chosen
            },
            onDismiss = { activeChoiceWidget = null }
        )
    }

    pendingFillTextPos?.let { (pIdx, nx, ny) ->
        FillSignTextPromptDialog(
            isDate = false,
            onConfirm = { txt ->
                addFillElement(
                    FillSignPlacedElement(
                        id = nextFillElementId++,
                        pageIndex = pIdx,
                        kind = FillSignElementKind.TEXT,
                        normX = nx,
                        normY = ny,
                        text = txt,
                        colorArgb = fillSignInkColor.toArgb()
                    )
                )
                pendingFillTextPos = null
            },
            onDismiss = { pendingFillTextPos = null }
        )
    }

    pendingFillDatePos?.let { (pIdx, nx, ny) ->
        FillSignTextPromptDialog(
            isDate = true,
            onConfirm = { dt ->
                addFillElement(
                    FillSignPlacedElement(
                        id = nextFillElementId++,
                        pageIndex = pIdx,
                        kind = FillSignElementKind.DATE,
                        normX = nx,
                        normY = ny,
                        text = dt,
                        colorArgb = fillSignInkColor.toArgb()
                    )
                )
                pendingFillDatePos = null
            },
            onDismiss = { pendingFillDatePos = null }
        )
    }

    editingFillElement?.let { elem ->
        FillSignTextPromptDialog(
            isDate = elem.kind == FillSignElementKind.DATE,
            initialText = elem.text,
            isEditing = true,
            onConfirm = { updated ->
                val idx = fillSignElements.indexOfFirst { it.id == elem.id }
                if (idx >= 0) {
                    fillSignElements[idx] = fillSignElements[idx].copy(text = updated)
                }
                editingFillElement = null
            },
            onDismiss = { editingFillElement = null }
        )
    }

    if (moreToolsSheetOpen) {
        PdfCraftMoreToolsSheet(
            onOpenTool = { tool -> onOpenToolWithDoc(tool, activeDoc.id) },
            onOpenPagesGrid = { pagesGridOpen = true },
            onOpenContents = {
                outlineDialogOpen = true
                outlineLoading = true
                scope.launch {
                    outlineItems = PdfFormAndFillEngine.extractOutlineBookmarks(file)
                    outlineLoading = false
                }
            },
            onToggleReflow = { reflowMode = !reflowMode },
            onToggleReadAloud = { readAloudActive = !readAloudActive },
            onOpenFillSign = {
                selectedTextRun = null
                doodleMode = false
                interactionMode = ReaderInteractionMode.VIEW
                fillSignMode = true
            },
            onOpenPrint = {
                val pm = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager
                pm?.print(
                    activeDoc.fileName,
                    MonkPdfPrintAdapter(file, activeDoc.fileName),
                    PrintAttributes.Builder().build()
                )
            },
            onCycleColorMode = {
                val nextMode = when (colorMode) {
                    ReaderColorMode.LIGHT -> ReaderColorMode.SEPIA
                    ReaderColorMode.SEPIA -> ReaderColorMode.SMART_DARK
                    ReaderColorMode.SMART_DARK -> ReaderColorMode.E_INK
                    ReaderColorMode.E_INK -> ReaderColorMode.LIGHT
                }
                onChangeColorMode(nextMode)
            },
            onDismiss = { moreToolsSheetOpen = false }
        )
    }

    if (commentListSheetOpen) {
        PdfCommentListSheet(
            annotations = annotations,
            onJumpToPage = { p ->
                scope.launch { listState.animateScrollToItem(p.coerceIn(0, (pageCount - 1).coerceAtLeast(0))) }
            },
            onAddReply = { parent, replyText ->
                onAddStickyNote(
                    parent.pageIndex,
                    parent.normLeft,
                    parent.normTop,
                    "Reply to p.${parent.pageIndex + 1}: $replyText",
                    parent.colorArgb
                )
            },
            onDeleteAnnotation = onDeleteAnnotation,
            onDismiss = { commentListSheetOpen = false }
        )
    }

    if (customizeToolbarSheetOpen) {
        CustomizeToolbarSheet(
            enabledTools = enabledQuickTools,
            onSave = { updated -> enabledQuickTools = updated },
            onDismiss = { customizeToolbarSheetOpen = false }
        )
    }

    if (signPickerOpen) {
        SignaturePickerDialog(
            store = effectiveSigStore,
            version = signatureStoreVersion,
            onPickSaved = { isInitials ->
                signPickerOpen = false
                val targetField = pendingSigFieldWidget
                if (targetField != null) {
                    effectiveSigStore.load(isInitials)?.let { bmp ->
                        formResetFields.remove(targetField.fieldName)
                        formSignatureImages[targetField.fieldName] = bmp
                    }
                    pendingSigFieldWidget = null
                } else {
                    fillSignTool = if (isInitials) FillSignElementKind.INITIALS else FillSignElementKind.SIGNATURE
                }
            },
            onCreateNew = { isInitials ->
                signPickerOpen = false
                signaturePadInitials = isInitials
            },
            onClearSaved = { isInitials ->
                effectiveSigStore.clear(isInitials)
                signatureStoreVersion++
            },
            onDismiss = {
                signPickerOpen = false
                pendingSigFieldWidget = null
            }
        )
    }

    signaturePadInitials?.let { isInitials ->
        SignaturePadDialog(
            initials = isInitials,
            inkColor = fillSignInkColor,
            onDone = { bmp, saveToDevice ->
                val savedPath = if (saveToDevice) {
                    val savedFile = effectiveSigStore.save(bmp, isInitials)
                    signatureStoreVersion++
                    savedFile.absolutePath
                } else {
                    val tempFile = File(context.cacheDir, "temp_sig_${System.nanoTime()}.png")
                    java.io.FileOutputStream(tempFile).use { fos ->
                        bmp.compress(Bitmap.CompressFormat.PNG, 100, fos)
                    }
                    tempFile.absolutePath
                }

                val targetField = pendingSigFieldWidget
                val targetPos = pendingFillSigPos
                when {
                    targetField != null -> {
                        formResetFields.remove(targetField.fieldName)
                        formSignatureImages[targetField.fieldName] = bmp
                        pendingSigFieldWidget = null
                    }
                    targetPos != null -> {
                        addFillElement(
                            FillSignPlacedElement(
                                id = nextFillElementId++,
                                pageIndex = targetPos.first,
                                kind = if (isInitials) FillSignElementKind.INITIALS else FillSignElementKind.SIGNATURE,
                                normX = targetPos.second,
                                normY = targetPos.third,
                                colorArgb = fillSignInkColor.toArgb(),
                                imageFilePath = savedPath
                            )
                        )
                        pendingFillSigPos = null
                    }
                    else -> {
                        fillSignTool = if (isInitials) FillSignElementKind.INITIALS else FillSignElementKind.SIGNATURE
                    }
                }
                signaturePadInitials = null
            },
            onDismiss = {
                signaturePadInitials = null
                pendingSigFieldWidget = null
                pendingFillSigPos = null
            }
        )
    }
}

@Composable
private fun DriveFastScrollThumb(
    currentPage: Int,
    pageCount: Int,
    onScrubToPage: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragging by remember { mutableStateOf(false) }
    var trackHeightPx by remember { mutableFloatStateOf(1f) }
    val density = LocalDensity.current
    val fraction = if (pageCount > 1) currentPage.toFloat() / (pageCount - 1).toFloat() else 0f
    val glass = LocalMonkGlass.current

    Box(
        modifier = modifier
            .width(48.dp)
            .onSizeChanged { trackHeightPx = it.height.coerceAtLeast(1).toFloat() }
            .pointerInput(pageCount) {
                detectVerticalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.y / trackHeightPx).coerceIn(0f, 1f)
                        val target = (frac * (pageCount - 1)).roundToInt().coerceIn(0, pageCount - 1)
                        onScrubToPage(target)
                    }
                )
            }
    ) {
        val thumbHeightPx = with(density) { 42.dp.toPx() }
        val offsetY = ((trackHeightPx - thumbHeightPx) * fraction).roundToInt().coerceAtLeast(0)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(0, offsetY) }
                .padding(end = 6.dp)
        ) {
            if (dragging) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 6.dp,
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Text(
                        text = "${currentPage + 1} / $pageCount",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Surface(
                shape = CircleShape,
                color = if (dragging) MaterialTheme.colorScheme.primary else glass.navIslandSurface.copy(alpha = 0.92f),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .size(width = 16.dp, height = 42.dp)
                    .border(1.dp, glass.glassBorder, CircleShape)
            ) {}
        }
    }
}
