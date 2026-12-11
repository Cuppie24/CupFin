package com.cuppie.cupfin.ui.shell

import com.cuppie.cupfin.ui.accounts.AccountDelete
import com.cuppie.cupfin.ui.accounts.DeleteAccountSheet
import com.cuppie.cupfin.ui.accounts.TransferDraft
import com.cuppie.cupfin.ui.accounts.TransferSheet
import com.cuppie.cupfin.ui.accounts.operationsText
import com.cuppie.cupfin.domain.operationCount
import kotlinx.coroutines.delay
import com.cuppie.cupfin.ui.accounts.AccountsScreen
import com.cuppie.cupfin.ui.accounts.AccountSheet
import com.cuppie.cupfin.ui.accounts.AccountDraft
import com.cuppie.cupfin.ui.settings.NewLimit
import com.cuppie.cupfin.ui.settings.NewLimitSheet
import com.cuppie.cupfin.domain.plural
import com.cuppie.cupfin.data.Categories
import com.cuppie.cupfin.ui.settings.SettingsChoice
import com.cuppie.cupfin.ui.settings.ChoiceSheet
import com.cuppie.cupfin.ui.theme.LocalThemeReveal
import com.cuppie.cupfin.ui.theme.paletteDark
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.fillMaxWidth
import com.cuppie.cupfin.ui.layer.DropdownOverlay
import com.cuppie.cupfin.ui.layer.SheetMotion
import com.cuppie.cupfin.ui.home.PeriodPanel
import kotlinx.coroutines.launch
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.zIndex
import com.cuppie.cupfin.ui.add.AddFormHost
import com.cuppie.cupfin.ui.add.DeleteConfirm
import com.cuppie.cupfin.ui.add.FormMotion
import com.cuppie.cupfin.ui.add.rememberFormMotion
import com.cuppie.cupfin.ui.theme.PathIcons
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cuppie.cupfin.domain.periodLabel
import com.cuppie.cupfin.ui.AppViewModel
import com.cuppie.cupfin.ui.Tab
import com.cuppie.cupfin.ui.history.FilterDraft
import com.cuppie.cupfin.ui.history.HistoryFilterSheet
import com.cuppie.cupfin.ui.layer.ToastHost
import com.cuppie.cupfin.ui.layer.BottomBarCover
import com.cuppie.cupfin.ui.layer.LocalBottomBarCover
import com.cuppie.cupfin.ui.layer.ToastKind
import com.cuppie.cupfin.ui.history.TransactionSheet
import com.cuppie.cupfin.ui.history.TransferDetailsSheet
import com.cuppie.cupfin.data.DELETED_ACCOUNT
import com.cuppie.cupfin.ui.layer.ConfirmDialog
import com.cuppie.cupfin.ui.history.HistoryScreen
import com.cuppie.cupfin.ui.home.HomeScreen
import com.cuppie.cupfin.ui.subscriptions.SubscriptionsScreen
import com.cuppie.cupfin.ui.templates.FanPick
import com.cuppie.cupfin.ui.settings.DriveSheet
import com.cuppie.cupfin.ui.settings.WipeAllSheet
import com.cuppie.cupfin.ui.settings.driveTime
import androidx.activity.compose.LocalActivity
import com.cuppie.cupfin.ui.templates.TemplateFan
import com.cuppie.cupfin.ui.templates.TemplatesScreen
import com.cuppie.cupfin.ui.templates.TemplatesSheet
import androidx.compose.animation.core.animateFloatAsState
import android.os.SystemClock
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import android.util.Log
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.isOutOfBounds
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.graphics.vector.VectorPainter
import com.cuppie.cupfin.ui.settings.LimitsScreen
import com.cuppie.cupfin.ui.settings.SettingsScreen
import com.cuppie.cupfin.ui.layer.SlidePage
import com.cuppie.cupfin.ui.layer.PageMotion
import com.cuppie.cupfin.ui.settings.CategoriesScreen
import com.cuppie.cupfin.ui.settings.CategoryEditor
import com.cuppie.cupfin.ui.settings.CategoryEditorSheet
import com.cuppie.cupfin.ui.layer.castShadow
import com.cuppie.cupfin.ui.theme.CupFinColors
import com.cuppie.cupfin.ui.theme.Glyphs
import com.cuppie.cupfin.ui.theme.Springs

/** Where Back from a page opened by a shortcut returns to. */
private enum class ReturnTo { CategorySheet, TemplatesSheet }

/** Padding every page uses: status bar on top, room for the floating bottom bar below. */
@Composable
fun pagePadding(): PaddingValues {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    return PaddingValues(start = 16.dp, end = 16.dp, top = top, bottom = bottom + 120.dp)
}

/** How far the first item (the 48 dp header slot) has scrolled; enough to push the header off screen. */
private fun LazyListState.headerScroll(): Float =
    if (firstVisibleItemIndex == 0) firstVisibleItemScrollOffset.toFloat() else 10_000f

@Composable
fun AppShell(vm: AppViewModel) {
    val tab by vm.tab.collectAsStateWithLifecycle()
    val period by vm.period.collectAsStateWithLifecycle()
    val lists = Tab.entries.map { rememberLazyListState() }

    // The header follows the active page's scroll; on a tab switch it glides to the new page's offset.
    val headerY = remember { Animatable(lists[tab.ordinal].headerScroll()) }
    val glide = Springs.effectsSlow<Float>()
    LaunchedEffect(tab) {
        val state = lists[tab.ordinal]
        headerY.animateTo(state.headerScroll().coerceAtMost(400f), glide)
        snapshotFlow { state.headerScroll() }.collect { headerY.snapTo(it) }
    }

    // Keeps each tab's remembered state (e.g. the last counted total) while it is off screen.
    val pages = rememberSaveableStateHolder()
    val scope = rememberCoroutineScope()
    var periodOpen by rememberSaveable { mutableStateOf(false) }
    val filter = remember { FilterDraft() }
    // However the filter sheet closes, what it shows is what the list filters by.
    val closeFilter = {
        if (filter.open) vm.applyHistoryFilter(filter.dir, filter.cats)
        filter.close()
    }
    val detailsMotion = remember { SheetMotion() }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var limitsOpen by rememberSaveable { mutableStateOf(false) }
    val form = vm.form
    val formMotion = rememberFormMotion(form)
    val formActive by remember { derivedStateOf { form.open || formMotion.active } }
    // While the form or a settings page covers the whole screen, the tabs and header under it are not
    // drawn at all (they stay composed and laid out).
    var settingsCover by remember { mutableStateOf(false) }
    var limitsCover by remember { mutableStateOf(false) }
    var categoriesCover by remember { mutableStateOf(false) }
    var subsCover by remember { mutableStateOf(false) }
    var templatesCover by remember { mutableStateOf(false) }
    val tabsCovered by remember { derivedStateOf { formMotion.covers || settingsCover || limitsCover || categoriesCover || subsCover || templatesCover } }

    var categoriesOpen by rememberSaveable { mutableStateOf(false) }
    var templatesOpen by rememberSaveable { mutableStateOf(false) }
    val templatesMotion = remember { PageMotion() }
    // The hold-"+" fan and the "Все шаблоны" sheet.
    var fanOpen by remember { mutableStateOf(false) }
    var driveOpen by remember { mutableStateOf(false) }
    var confirmRestore by remember { mutableStateOf(false) }
    val activity = LocalActivity.current
    var allTemplatesOpen by remember { mutableStateOf(false) }
    val fanTurn = animateFloatAsState(if (fanOpen) 1f else 0f, Springs.spatialFast(), label = "fanTurn")
    // A page opened by a shortcut slides in over its source, which stays open under it, so
    // Back simply uncovers it. Without Настройки under the page. Reset when a page opens from Настройки.
    var returnTo by rememberSaveable { mutableStateOf<ReturnTo?>(null) }
    fun closeCategories() {
        categoriesOpen = false
    }
    fun closeTemplates() {
        templatesOpen = false
    }
    var subsOpen by rememberSaveable { mutableStateOf(false) }
    val subsMotion = remember { PageMotion() }
    val accountDraft = remember { AccountDraft() }
    val accountDelete = remember { AccountDelete() }
    val transferDraft = remember { TransferDraft() }
    val settingsMotion = remember { PageMotion() }
    val limitsMotion = remember { PageMotion() }
    val categoriesMotion = remember { PageMotion() }
    val settingsList = rememberLazyListState()
    val editor = remember { CategoryEditor() }
    val choice = remember { SettingsChoice() }
    val newLimit = remember { NewLimit() }
    val reveal = LocalThemeReveal.current
    val systemDark = isSystemInDarkTheme()
    val settingsShown by remember { derivedStateOf { settingsMotion.slide.value > 0.003f } }
    val density = LocalDensity.current
    // The tab bar and "+" slide down out of view with the settings page.
    val barDrop = Modifier.graphicsLayer { translationY = with(density) { 140.dp.toPx() } * settingsMotion.slide.value.coerceAtLeast(0f) }

    val barCover = remember { BottomBarCover() }
    CompositionLocalProvider(LocalContentColor provides CupFinColors.Accent, LocalBottomBarCover provides barCover) {
    // No background here: the window theme already paints the page colour.
    Box(Modifier.fillMaxSize()) {
      Box(Modifier.fillMaxSize().drawWithContent { if (!tabsCovered) drawContent() }) {
        // Composed first, so every layer above (pages, panels, the form) takes back before the tabs do.
        TabPages(
            tab = tab,
            backTarget = vm.backTab(),
            onBack = vm::goBackTab,
            busy = { lists.any { it.isScrollInProgress } },
            onSwipe = vm::selectTab,
        ) { t ->
            val list = lists[t.ordinal]
            pages.SaveableStateProvider(t.name) {
                when (t) {
                    Tab.Home -> HomeScreen(vm, list)
                    Tab.History -> HistoryScreen(vm, list, onOpenFilter = {
                        filter.show(vm.historyDir.value, vm.historyCategories.value)
                    })
                    Tab.Accounts -> AccountsScreen(
                        vm, list,
                        onOpen = { a ->
                            if (a == null) {
                                accountDraft.showNew()
                            } else {
                                accountDraft.showEdit(a, vm.balances.value[a.id] ?: a.start, vm.store.accounts.value.size)
                            }
                        },
                        onTransfer = { transferDraft.show(vm.store.accounts.value) },
                    )
                }
            }
        }

        SharedHeader(
            periodLabel = periodLabel(period, vm.today),
            showPeriod = tab != Tab.Accounts,
            periodOpen = periodOpen,
            gearHidden = { settingsMotion.slide.value > 0.003f },
            badge = vm.updater.available != null,
            onPeriodClick = {
                // The panel is anchored to the top of the screen, so bring the page back to its start first.
                scope.launch { lists[tab.ordinal].scrollToItem(0) }
                periodOpen = true
            },
            onSettingsClick = {
                periodOpen = false
                settingsOpen = true
            },
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 16.dp)
                .graphicsLayer { translationY = -headerY.value },
        )
      }

        // Настройки and its sub-screens cover the tabs; the bottom bar slides away under them.
        SlidePage(
            open = settingsOpen,
            onClose = { settingsOpen = false },
            motion = settingsMotion,
            swipeEnabled = !limitsOpen && !subsOpen && !categoriesOpen && !templatesOpen && !choice.open && !vm.confirmWipe && !driveOpen && !confirmRestore && vm.files.pending == null,
            onCovering = { settingsCover = it },
        ) {
            SettingsScreen(
                vm, settingsList,
                onLimits = { limitsOpen = true },
                onSubscriptions = { subsOpen = true },
                onCategories = {
                    returnTo = null
                    categoriesOpen = true
                },
                onTemplates = {
                    returnTo = null
                    templatesOpen = true
                },
                onDrive = { driveOpen = true },
                onChoice = choice::show,
            )
        }
        if (settingsShown) {
            GearMorph(
                progress = { settingsMotion.slide.value },
                fromY = { -headerY.value },
                toY = { -settingsList.headerScroll() },
                onClick = { settingsOpen = false },
                modifier = Modifier.statusBarsPadding(),
            )
        }
        SlidePage(
            open = limitsOpen,
            onClose = { limitsOpen = false },
            motion = limitsMotion,
            swipeEnabled = !newLimit.open && vm.confirmLimitDelete == null,
            onCovering = { limitsCover = it },
        ) {
            LimitsScreen(vm, onBack = { limitsOpen = false }, onNew = {
                newLimit.show(Categories.expense.filter { c -> vm.store.limits.value.none { it.categoryId == c.id } })
            })
        }
        // Подписки is a settings page; its form opens over it.
        SlidePage(
            open = subsOpen,
            onClose = { subsOpen = false },
            motion = subsMotion,
            swipeEnabled = !formActive,
            onCovering = { subsCover = it },
        ) {
            SubscriptionsScreen(vm, onBack = { subsOpen = false })
        }
        SlidePage(
            open = templatesOpen,
            onClose = { closeTemplates() },
            motion = templatesMotion,
            // Over the "Все шаблоны" sheet it came from; the template form still opens over it.
            modifier = Modifier.zIndex(if (returnTo == ReturnTo.TemplatesSheet) 1f else 0f),
            swipeEnabled = !formActive,
            onCovering = { templatesCover = it },
        ) {
            TemplatesScreen(vm, onBack = { closeTemplates() })
        }
        val limitList by vm.store.limits.collectAsStateWithLifecycle()
        NewLimitSheet(newLimit, limitList, onAdd = {
            vm.store.addLimit(it)
            vm.toasts.show("Лимит добавлен")
            newLimit.close()
        })
        ConfirmDialog(
            open = vm.confirmLimitDelete != null,
            title = "Удалить лимит «${vm.confirmLimitDelete?.let { Categories[it].name }.orEmpty()}»?",
            pane = "Удаление лимита",
            message = "Расходы по категории останутся, просто без лимита. Общий бюджет месяца уменьшится.",
            onCancel = { vm.confirmLimitDelete = null },
            onConfirm = vm::deleteLimit,
            modifier = Modifier.zIndex(4f),
        )
        // Over the form it came from, and over the form's X, so nothing of the form reacts under it.
        val categoriesZ = if (returnTo == ReturnTo.CategorySheet) 3.5f else 0f
        SlidePage(
            open = categoriesOpen,
            onClose = { closeCategories() },
            motion = categoriesMotion,
            modifier = Modifier.zIndex(categoriesZ),
            swipeEnabled = !editor.open && vm.confirmCategoryDelete == null && vm.relinkOffer == null,
            onCovering = { categoriesCover = it },
        ) {
            CategoriesScreen(editor, onBack = { closeCategories() })
        }
        CategoryEditorSheet(
            editor,
            onSave = {
                editor.close()
                vm.saveCategory(it)
            },
            onDelete = { id -> vm.confirmCategoryDelete = Categories[id] },
            modifier = Modifier.zIndex(categoriesZ),
        )
        ConfirmDialog(
            open = vm.confirmCategoryDelete != null,
            title = "Удалить «${vm.confirmCategoryDelete?.name.orEmpty()}»?",
            pane = "Удаление категории",
            message = "Операции не удалятся: в истории они останутся «Без категории».",
            onCancel = { vm.confirmCategoryDelete = null },
            onConfirm = {
                editor.close()
                vm.deleteCategory()
            },
            modifier = Modifier.zIndex(4f),
        )
        val relink = vm.relinkOffer
        ConfirmDialog(
            open = relink != null,
            title = "Найдены операции «${relink?.first?.name.orEmpty()}»",
            pane = "Привязать операции",
            message = relink?.second?.let { m ->
                val parts = listOfNotNull(
                    m.operations.takeIf { it > 0 }?.let { "$it ${plural(it, "операция", "операции", "операций")}" },
                    m.subscriptions.takeIf { it > 0 }?.let { "$it ${plural(it, "подписка", "подписки", "подписок")}" },
                )
                "От удалённой категории с этим именем остались ${parts.joinToString(" и ")}. Привязать к новой?"
            }.orEmpty(),
            confirm = "Привязать",
            cancel = "Не надо",
            confirmColor = CupFinColors.Accent,
            onCancel = { vm.answerRelink(false) },
            onConfirm = { vm.answerRelink(true) },
            modifier = Modifier.zIndex(4f),
        )
        ChoiceSheet(
            choice,
            vm.settings,
            onCurrency = vm.settings::changeCurrency,
            onWeekStart = vm::changeWeekStart,
            onTheme = { mode, at ->
                // The circle only runs when light and dark actually swap; otherwise there is nothing to reveal.
                if (paletteDark(mode, systemDark) != CupFinColors.palette.isDark) reveal.tapOrigin = at
                vm.settings.changeTheme(mode)
            },
        )
        DriveSheet(driveOpen, vm.drive, vm.today, onDismiss = { driveOpen = false }, onRestore = { confirmRestore = true })
        ConfirmDialog(
            open = confirmRestore,
            title = "Восстановить из копии?",
            pane = "Восстановление из копии",
            message = "Данные на телефоне заменятся копией от ${if (vm.drive.remoteTime > 0) driveTime(vm.drive.remoteTime, vm.today) else "—"}. Приложение перезапустится.",
            confirm = "Восстановить",
            confirmColor = CupFinColors.Accent,
            onCancel = { confirmRestore = false },
            onConfirm = {
                confirmRestore = false
                activity?.let { a -> scope.launch { vm.drive.restore(a) } }
            },
            modifier = Modifier.zIndex(4f),
        )
        // Импорт из файла: the picked file is checked first; this asks before it replaces anything.
        ConfirmDialog(
            open = vm.files.pending != null,
            title = "Загрузить данные из файла?",
            pane = "Импорт из файла",
            message = "Данные на телефоне заменятся данными из «${vm.files.pendingName}». Приложение перезапустится.",
            confirm = "Загрузить",
            confirmColor = CupFinColors.Accent,
            onCancel = vm.files::cancelImport,
            onConfirm = { activity?.let { a -> scope.launch { vm.files.confirmImport(a) } } },
            modifier = Modifier.zIndex(4f),
        )
        WipeAllSheet(
            open = vm.confirmWipe,
            counts = vm.wipeCounts,
            drive = vm.drive,
            today = vm.today,
            onDismiss = { vm.confirmWipe = false },
            onWipe = vm::wipeAll,
        )

        TabPill(
            selected = tab,
            onSelect = {
                periodOpen = false
                closeFilter()
                settingsOpen = false
                limitsOpen = false
                subsOpen = false
                categoriesOpen = false
                templatesOpen = false
                returnTo = null
                vm.selectTab(it)
            },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .then(barDrop)
                .navigationBarsPadding()
                .padding(start = 16.dp, bottom = 24.dp),
        )
        val templateList by vm.store.templates.collectAsStateWithLifecycle()
        TemplateFan(fanOpen, templateList, onDismiss = { fanOpen = false }, onPick = { pick, from ->
            fanOpen = false
            when (pick) {
                is FanPick.Use -> vm.useTemplate(pick.template, from)
                FanPick.All -> allTemplatesOpen = true
                FanPick.New -> form.showTemplate(null, from)
            }
        })
        AddButton(
            motion = formMotion,
            label = when {
                fanOpen -> "Закрыть шаблоны"
                !form.open -> "Добавить операцию"
                form.dateOpen -> "Закрыть календарь"
                form.sheetOpen -> "Закрыть список категорий"
                else -> "Закрыть"
            },
            onClick = {
                if (fanOpen) {
                    fanOpen = false
                } else if (form.open) {
                    form.back()
                } else {
                    periodOpen = false
                    closeFilter()
                    // "+" always adds a transaction.
                    form.showTransaction()
                }
            },
            onLongClick = if (form.open || fanOpen) null else {
                {
                    periodOpen = false
                    closeFilter()
                    fanOpen = true
                }
            },
            turn = { fanTurn.value },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                // Over a settings page the bar is gone, but the form's X stays in place and fades with the form.
                .graphicsLayer {
                    if (!formActive) translationY = with(density) { 140.dp.toPx() } * settingsMotion.slide.value.coerceAtLeast(0f)
                }
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 24.dp)
                // Above the form while it is up; otherwise under the overlays' scrim.
                .zIndex(if (formActive) 3f else 0f),
            // Over the details sheet the X belongs to the form: it fades with the form, so dropping under
            // the sheet when the form is gone changes nothing on screen.
            alpha = {
                if (formActive && settingsMotion.slide.value > 0.003f) {
                    formMotion.fade.value.coerceIn(0f, 1f)
                } else if (formActive) {
                    // Hidden while "Все категории" or quick-tile edit mode is up; it fades
                    // as the sheet rises and as the editor's scrim darkens.
                    (1f - detailsMotion.progress * (1f - formMotion.fade.value.coerceIn(0f, 1f))) *
                        (1f - form.sheetMotion.progress) * (1f - form.tileMotion.fade.value.coerceIn(0f, 1f))
                } else {
                    1f
                }
            },
        )

        DropdownOverlay(
            open = periodOpen,
            onDismiss = { periodOpen = false },
            panelModifier = Modifier
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 58.dp)
                .fillMaxWidth(),
        ) {
            val totals = remember(periodOpen) { if (periodOpen) vm.shortcutTotals() else emptyList() }
            PeriodPanel(
                open = periodOpen,
                current = period,
                today = vm.today,
                totals = totals,
                onPick = {
                    vm.selectPeriod(it)
                    periodOpen = false
                },
            )
        }

        AccountSheet(
            accountDraft,
            onSave = {
                accountDraft.close()
                val before = vm.store.accounts.value.firstOrNull { a -> a.id == it.id }
                vm.store.saveAccount(it)
                // An edit that changed nothing saves quietly.
                if (it.id == 0L) vm.toasts.show("Счёт добавлен") else if (it != before) vm.toasts.show("Счёт сохранён")
            },
            onDelete = { a ->
                // The account sheet goes first, then the delete sheet rises.
                accountDraft.close()
                scope.launch {
                    delay(160)
                    accountDelete.show(a, vm.store.accounts.value)
                }
            },
        )
        val accountList by vm.store.accounts.collectAsStateWithLifecycle()
        val balanceMap by vm.balances.collectAsStateWithLifecycle()
        val deleting = accountDelete.account
        DeleteAccountSheet(
            accountDelete, accountList, balanceMap,
            operations = remember(deleting, accountDelete.open) { deleting?.let { operationCount(it.id, vm.store.transactionsNow) } ?: 0 },
            onDeleteForever = {
                accountDelete.close()
                vm.store.deleteAccountForever(it)
                vm.toasts.show("Счёт удалён", ToastKind.Deleted)
            },
        )
        ConfirmDialog(
            open = accountDelete.confirmMerge,
            title = "Перенести «${deleting?.name.orEmpty()}»?",
            pane = "Перенос счёта",
            message = deleting?.let { a ->
                val n = operationCount(a.id, vm.store.transactionsNow)
                val target = accountDelete.target?.name.orEmpty()
                (if (n > 0) "${operationsText(n)} и баланс перейдут" else "Баланс перейдёт") + " в «$target». Счёт «${a.name}» исчезнет из списка."
            }.orEmpty(),
            confirm = "Перенести",
            confirmColor = CupFinColors.Accent,
            onCancel = { accountDelete.confirmMerge = false },
            onConfirm = {
                accountDelete.confirmMerge = false
                val a = accountDelete.account
                val t = accountDelete.target
                accountDelete.close()
                if (a != null && t != null) {
                    vm.store.mergeAccount(a, t)
                    vm.toasts.show("Счёт перенесён в «${t.name}»")
                }
            },
            modifier = Modifier.zIndex(4f),
        )
        TransferSheet(transferDraft, accountList, balanceMap, onTransfer = { from, to, amount ->
            transferDraft.close()
            vm.addTransfer(from, to, amount)
        })
        ConfirmDialog(
            open = accountDraft.confirmFix,
            title = "Исправить баланс?",
            pane = "Исправление баланса",
            message = "Лучше добавить пропущенные операции. Исправляйте, только если не помните, куда ушли деньги.",
            confirm = "Исправить",
            confirmColor = CupFinColors.Accent,
            onCancel = { accountDraft.confirmFix = false },
            onConfirm = accountDraft::startFix,
            modifier = Modifier.zIndex(4f),
        )
        val filterIds by vm.historyCategoryIds.collectAsStateWithLifecycle()
        TemplatesSheet(
            allTemplatesOpen, templateList, accountList,
            onDismiss = { allTemplatesOpen = false },
            onPick = { t, from ->
                allTemplatesOpen = false
                vm.useTemplate(t, from)
            },
            onManage = {
                returnTo = ReturnTo.TemplatesSheet
                templatesOpen = true
            },
            // Not drawn while the templates page covers it.
            modifier = Modifier.drawWithContent { if (!(templatesCover && returnTo == ReturnTo.TemplatesSheet)) drawContent() },
        )
        HistoryFilterSheet(filter, filterIds, onClose = closeFilter)

        // Under the form: the pencil and "Повторить" grow the form over it, and it is still there when the form closes.
        TransactionSheet(
            open = vm.detailsId != null,
            t = vm.detailsShown,
            today = vm.today,
            onDismiss = vm::closeDetails,
            onDelete = { vm.confirmTxDelete = true },
            onEdit = form::showEditTransaction,
            onRepeat = form::showRepeat,
            motion = detailsMotion,
            account = vm.detailsShown?.takeIf { accountList.size > 1 }?.let { d ->
                (accountList.firstOrNull { it.id == d.accountId } ?: accountList.firstOrNull { it.main })?.name
            },
        )
        val tr = vm.transferShown
        TransferDetailsSheet(
            open = vm.transferOpen,
            t = tr,
            from = accountList.firstOrNull { it.id == tr?.from }?.name ?: DELETED_ACCOUNT,
            to = accountList.firstOrNull { it.id == tr?.to }?.name ?: DELETED_ACCOUNT,
            today = vm.today,
            onDismiss = vm::closeTransfer,
            onDelete = { vm.confirmTransferDelete = true },
        )
        ConfirmDialog(
            open = vm.confirmTransferDelete,
            title = "Удалить перевод?",
            pane = "Удаление перевода",
            onCancel = { vm.confirmTransferDelete = false },
            onConfirm = vm::deleteTransfer,
            modifier = Modifier.zIndex(4f),
        )

        AddFormHost(form, formMotion, vm.today, accountList, balanceMap, onSave = vm::saveForm,
            onManageCategories = {
                returnTo = ReturnTo.CategorySheet
                categoriesOpen = true
            },
            modifier = Modifier
                .zIndex(2f)
                // Not drawn while the categories page covers it.
                .drawWithContent { if (!(categoriesCover && returnTo == ReturnTo.CategorySheet)) drawContent() },
        )
        DeleteConfirm(form, onConfirm = vm::deleteEdited, modifier = Modifier.zIndex(4f))
        ConfirmDialog(
            open = vm.confirmTxDelete,
            title = "Удалить операцию?",
            pane = "Удаление операции",
            onCancel = { vm.confirmTxDelete = false },
            onConfirm = vm::deleteDetails,
            modifier = Modifier.zIndex(4f),
        )
        // Above every layer: a toast confirms what a sheet or dialog just did as it closes.
        ToastHost(vm.toasts, Modifier.align(Alignment.BottomCenter).zIndex(5f))
    }
    }
}

/**
 * The 72 dp rounded-square "+". While the form opens it stays in place, turns grey
 * and rotates 45° into the form's X; all of that is drawn from the form's motion.
 */
@Composable
fun AddButton(
    motion: FormMotion,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    turn: () -> Float = { 0f },
    alpha: () -> Float = { 1f },
) {
    val shape = RoundedCornerShape(24.dp)
    val painter = rememberVectorPainter(PathIcons.vector(Glyphs.Plus, 2.6f))
    AddButtonBox(motion, label, onClick, modifier, onLongClick, turn, alpha, shape, painter)
}

/** How long "+" is held to open the templates fan, counted from the touch itself. */
private const val TEMPLATE_HOLD_MS = 180L
private const val HOLD_TAG = "CupFinHold"

/** The release of pointer [id], or null (with [why] told the reason) if the touch was taken over or left the area. */
private suspend fun AwaitPointerEventScope.awaitRelease(id: PointerId, why: (String) -> Unit): PointerInputChange? {
    while (true) {
        val e = awaitPointerEvent()
        val c = e.changes.firstOrNull { it.id == id } ?: continue
        if (!c.pressed) {
            if (!c.isConsumed) return c
            why("release taken by another handler")
            return null
        }
        if (c.isConsumed) {
            why("taken by another handler at ${c.position}")
            return null
        }
        if (c.isOutOfBounds(size, extendedTouchPadding)) {
            why("finger left the area at ${c.position}")
            return null
        }
    }
}

@Composable
private fun AddButtonBox(
    motion: FormMotion,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier,
    onLongClick: (() -> Unit)?,
    turn: () -> Float,
    alpha: () -> Float,
    shape: RoundedCornerShape,
    painter: VectorPainter,
) {
    val source = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val click by rememberUpdatedState(onClick)
    val hold by rememberUpdatedState(onLongClick)
    Box(modifier.size(72.dp)) {
        // The touch area: the whole square (the rounded corners too, the clip below is only drawn) and
        // TOUCH_EXTRA beyond each edge, so a hold anywhere on or near the button starts the same timer
        // and a finger that rolls slightly over the edge doesn't cancel it. Laid out larger than the
        // 72 dp box without moving it; Compose hit-tests a child outside its parent's bounds.
        Box(
            Modifier
                .layout { measurable, _ ->
                    val side = (72.dp + TOUCH_EXTRA * 2).roundToPx()
                    val p = measurable.measure(Constraints.fixed(side, side))
                    val inner = 72.dp.roundToPx()
                    layout(inner, inner) { p.place((inner - side) / 2, (inner - side) / 2) }
                }
                // The button sits near the right edge: keep the system back swipe from taking the hold.
                .systemGestureExclusion()
                // A hold opens the templates fan (haptic on); the release that ends it does nothing.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        val press = PressInteraction.Press(down.position)
                        source.tryEmit(press)
                        // The hold counts from when the finger touched the glass (the event's own time),
                        // not from when the event reached the app: near the screen edge the system can
                        // hand a touch over late, and that delay used to be added to the hold.
                        val lag = SystemClock.uptimeMillis() - down.uptimeMillis
                        val left = (TEMPLATE_HOLD_MS - lag).coerceAtLeast(0L)
                        // One line per press in logcat (tag CupFinHold), to measure the hold on the phone.
                        var why = ""
                        Log.i(HOLD_TAG, "down at ${down.position} in $size, reached the app ${lag} ms after the touch")
                        var up: PointerInputChange? = null
                        val held = if (hold == null) {
                            up = awaitRelease(down.id) { why = it }
                            false
                        } else {
                            withTimeoutOrNull(left) { up = awaitRelease(down.id) { why = it } } == null
                        }
                        val tap = up
                        val since = SystemClock.uptimeMillis() - down.uptimeMillis
                        Log.i(HOLD_TAG, when {
                            held -> "hold fired ${since} ms after the touch"
                            tap != null -> "tap after ${since} ms"
                            else -> "cancelled after ${since} ms: $why"
                        })
                        when {
                            held -> {
                                source.tryEmit(PressInteraction.Release(press))
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                hold?.invoke()
                                do {
                                    val e = awaitPointerEvent()
                                    e.changes.forEach { it.consume() }
                                } while (e.changes.any { it.pressed })
                            }
                            tap != null -> {
                                tap.consume()
                                source.tryEmit(PressInteraction.Release(press))
                                click()
                            }
                            else -> source.tryEmit(PressInteraction.Cancel(press))
                        }
                    }
                }
                .semantics {
                    role = Role.Button
                    contentDescription = label
                    this.onClick(null) { click(); true }
                    if (onLongClick != null) this.onLongClick(null) { hold?.invoke(); true }
                },
        )
        Box(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    this.alpha = alpha()
                    castShadow(12.dp, shape)
                }
                .clip(shape)
                .indication(source, LocalIndication.current)
                .drawBehind {
                    val ff = motion.fade.value.coerceIn(0f, 1f)
                    drawRect(lerp(CupFinColors.Accent, CupFinColors.Tonal, ff))
                    val icon = 30.dp.toPx()
                    rotate(45f * maxOf(motion.grow.value, turn())) {
                        translate((size.width - icon) / 2f, (size.height - icon) / 2f) {
                            with(painter) { draw(Size(icon, icon), colorFilter = ColorFilter.tint(lerp(CupFinColors.OnAccent, CupFinColors.Accent, ff))) }
                        }
                    }
                },
        )
    }
}

/** How far the "+"'s touch area reaches past its drawn edge on every side. */
private val TOUCH_EXTRA = 8.dp
