package com.akira.island.ui

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.service.quicksettings.TileService
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.akira.island.R
import com.akira.island.core.LangScope
import com.akira.island.core.tr
import com.akira.island.data.NewFeature
import com.akira.island.data.SettingsRepo
import com.akira.island.data.LauncherVisibility
import com.akira.island.ui.screens.AnimScreen
import com.akira.island.ui.screens.SearchScreen
import com.akira.island.ui.screens.AppInfoScreen
import com.akira.island.ui.screens.BannersScreen
import com.akira.island.ui.screens.BanksScreen
import com.akira.island.ui.screens.BehaviorScreen
import com.akira.island.ui.screens.CapsuleScreen
import com.akira.island.ui.screens.CardsScreen
import com.akira.island.ui.screens.ColorsScreen
import com.akira.island.ui.screens.DiagScreen
import com.akira.island.ui.screens.EffectsScreen
import com.akira.island.ui.screens.EventsScreen
import com.akira.island.ui.screens.FeaturesScreen
import com.akira.island.ui.screens.GesturesScreen
import com.akira.island.ui.screens.HomeScreen
import com.akira.island.ui.screens.IdeaScreen
import com.akira.island.ui.screens.InstructionScreen
import com.akira.island.ui.screens.KeepAliveScreen
import com.akira.island.ui.screens.LookScreen
import com.akira.island.ui.screens.LyricsScreen
import com.akira.island.ui.screens.LauncherScreen
import com.akira.island.ui.screens.NotificationsScreen
import com.akira.island.ui.screens.NotifAppsScreen
import com.akira.island.ui.screens.NotifDiagScreen
import com.akira.island.ui.screens.FontScreen
import com.akira.island.ui.screens.PayDiagScreen
import com.akira.island.ui.screens.PlayerAppearanceScreen
import com.akira.island.ui.screens.PermissionsScreen
import com.akira.island.ui.screens.SizeScreen
import com.akira.island.ui.screens.TestsScreen
import com.akira.island.ui.setup.SetupScreen
import com.akira.island.service.KeepAliveService
import com.akira.island.update.UpdateChecker

enum class Screen {
    CARDS, EVENTS, GESTURES, LYRICS, SIZE, COLORS, PLAYER_LOOK, PLAYER_CAPSULE, INSTRUCTION, ABOUT, DIAG, LOOK, ANIM, EFFECTS, BANNERS,
    PERMISSIONS, TESTS, NOTIFICATIONS, BEHAVIOR, PAYDIAG, KEEPALIVE, BANKS, NOTIF_APPS, NOTIF_DIAG, FONT, EXTRAS, SEARCH, LAUNCHER,
}

class MainActivity : ComponentActivity() {
    private var launcherSettingsRequest by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsRepo.init(this)
        openSettingsFrom(intent, navigate = savedInstanceState == null)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            IslandTheme(followSystem = true) {
                AppSystemBars()
                AppRoot(launcherSettingsRequest)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openSettingsFrom(intent)
    }

    private fun openSettingsFrom(intent: Intent, navigate: Boolean = true) {
        LauncherVisibility.onSettingsOpened(this, intent)
        if (!navigate || SettingsRepo.setupPending) return
        if (intent.action == TileService.ACTION_QS_TILE_PREFERENCES ||
            intent.action == Intent.ACTION_APPLICATION_PREFERENCES
        ) launcherSettingsRequest++
    }

    override fun onResume() {
        super.onResume()
        LauncherVisibility.refresh(this)
        // «Не выгружать остров»: из фона Android может не запустить службу — запускаем, пока приложение открыто
        KeepAliveService.sync(this)
    }
}

@Composable
private fun AppRoot(launcherSettingsRequest: Int) {
    var setupPending by remember { mutableStateOf(SettingsRepo.setupPending) }
    val context = LocalContext.current
    if (setupPending) {
        LangScope {
            SetupScreen {
                SettingsRepo.finishSetup(UpdateChecker.currentVersion(context))
                setupPending = false
            }
        }
        return
    }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var stack by rememberSaveable { mutableStateOf(listOf<Screen>()) }
    var forward by remember { mutableStateOf(true) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var bottomBarHeight by remember { mutableStateOf(0.dp) }
    val open: (Screen) -> Unit = {
        forward = true
        stack = stack + it
    }
    val back: () -> Unit = {
        forward = false
        stack = stack.dropLast(1)
    }
    BackHandler(enabled = stack.isNotEmpty(), onBack = back)
    LaunchedEffect(launcherSettingsRequest) {
        if (launcherSettingsRequest > 0) {
            tab = 3
            forward = true
            stack = listOf(Screen.LAUNCHER)
        }
    }

    // Раз в 3 часа спрашиваем GitHub, не вышла ли новая версия; после обновления — «Что нового»
    LaunchedEffect(Unit) { UpdateChecker.check(context.applicationContext, force = false) }
    // Сменили язык — экраны рисуются заново на нём, а открытая вкладка и экран остаются
    LangScope {
        WhatsNewDialog()

        Box(Modifier.fillMaxSize().background(Ui.Bg)) {
            val key = stack.lastOrNull()?.name ?: "tab$tab"
            AnimatedContent(
                targetState = key,
                transitionSpec = {
                    if (targetState.startsWith("tab") && initialState.startsWith("tab")) {
                        fadeIn(tween(220)) togetherWith fadeOut(tween(120))
                    } else if (forward) {
                        (slideInHorizontally { it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { -it / 8 } + fadeOut())
                    } else {
                        (slideInHorizontally { -it / 8 } + fadeIn()) togetherWith (slideOutHorizontally { it / 4 } + fadeOut())
                    }
                },
                label = "nav",
            ) { k ->
                CompositionLocalProvider(LocalBottomBarHeight provides bottomBarHeight) {
                    when (k) {
                        Screen.SEARCH.name -> SearchScreen(searchQuery, { searchQuery = it }, back, open)
                        "tab0" -> HomeScreen(open)
                        "tab1" -> FeaturesScreen(open)
                        "tab2" -> CapsuleScreen(open)
                        "tab3" -> AppInfoScreen(open)
                        Screen.EXTRAS.name -> com.akira.island.ui.screens.ExtrasScreen(back)
                        Screen.CARDS.name -> CardsScreen(back) { open(Screen.INSTRUCTION) }
                        Screen.EVENTS.name -> EventsScreen(back)
                        Screen.GESTURES.name -> GesturesScreen(back)
                        Screen.LYRICS.name -> LyricsScreen(back)
                        Screen.SIZE.name -> SizeScreen(back)
                        Screen.COLORS.name -> ColorsScreen(back)
                        Screen.PLAYER_LOOK.name -> PlayerAppearanceScreen(back)
                        Screen.PLAYER_CAPSULE.name -> PlayerAppearanceScreen(back, initiallyExpanded = false)
                        Screen.INSTRUCTION.name -> InstructionScreen(back)
                        Screen.ABOUT.name -> IdeaScreen(back)
                        Screen.DIAG.name -> DiagScreen(back)
                        Screen.PAYDIAG.name -> PayDiagScreen(back)
                        Screen.KEEPALIVE.name -> KeepAliveScreen(back)
                        Screen.LAUNCHER.name -> LauncherScreen(back)
                        Screen.BANKS.name -> BanksScreen(back)
                        Screen.LOOK.name -> LookScreen(back)
                        Screen.ANIM.name -> AnimScreen(back)
                        Screen.EFFECTS.name -> EffectsScreen(back)
                        Screen.BANNERS.name -> BannersScreen(back)
                        Screen.PERMISSIONS.name -> PermissionsScreen(back, open)
                        Screen.TESTS.name -> TestsScreen(back)
                        Screen.NOTIFICATIONS.name -> NotificationsScreen(back, open)
                        Screen.NOTIF_APPS.name -> NotifAppsScreen(back)
                        Screen.NOTIF_DIAG.name -> NotifDiagScreen(back)
                        Screen.FONT.name -> FontScreen(back)
                        Screen.BEHAVIOR.name -> BehaviorScreen(back)
                    }
                }
            }

            AnimatedVisibility(
                visible = stack.isEmpty(),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                BottomBar(tab, onHeightChange = { bottomBarHeight = it }) { tab = it }
            }
        }
    }
}

/** Вкладки: главная, что показывает остров, как он выглядит, и о приложении — отдельно от настроек. */
private fun tabTitles() = listOf(tr("Главная", "Home"), tr("Функции", "Features"), tr("Оформление", "Appearance"), tr("О приложении", "About"))

@Composable
private fun BottomBar(selected: Int, onHeightChange: (Dp) -> Unit, onSelect: (Int) -> Unit) {
    val icons = listOf(
        ImageVector.vectorResource(R.drawable.ic_tab_island),
        Icons.Rounded.Widgets,
        Icons.Rounded.Palette,
        Icons.Rounded.Info,
    )
    val density = LocalDensity.current
    val titles = tabTitles()
    val labelStyle = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.sp)
    val measurer = rememberTextMeasurer()
    val tabPadding = 3.dp
    val panelShape = RoundedCornerShape(22.dp)
    val (singleLineWidths, wordWidths) = remember(titles, labelStyle, density, measurer) {
        val measureStyle = labelStyle.copy(fontWeight = FontWeight.SemiBold)
        val iconWidth = with(density) { 56.dp.roundToPx() }
        val padding = with(density) { 2 * tabPadding.roundToPx() }
        fun labelWidth(text: String) = measurer.measure(text, measureStyle, softWrap = false, maxLines = 1).size.width
        fun tabWidth(textWidth: Int) = maxOf(iconWidth, textWidth) + padding
        val singleLine = titles.map { tabWidth(labelWidth(it)) }
        val byWord = titles.map { title -> tabWidth(title.split(' ').maxOf { labelWidth(it) }) }
        singleLine to byWord
    }
    BoxWithConstraints(
        Modifier
            .navigationBarsPadding()
            .onSizeChanged { onHeightChange(with(density) { it.height.toDp() }) }
            .padding(start = 14.dp, end = 14.dp, bottom = 12.dp)
            .widthIn(max = 480.dp)
            .fillMaxWidth()
            .shadow(8.dp, panelShape)
            .clip(panelShape)
            .background(Ui.Nav)
            .border(1.dp, Ui.CardBorder, panelShape)
            .selectableGroup()
            .padding(6.dp),
    ) {
        val available = constraints.maxWidth
        val rows = if (wordWidths.sum() <= available) {
            listOf(titles.indices.toList())
        } else {
            titles.indices.chunked(2).flatMap { tabs ->
                if (tabs.sumOf { wordWidths[it] } <= available) listOf(tabs) else tabs.map { listOf(it) }
            }
        }
        // Leave room for the page when Android puts the app in a short window.
        val scroll = if (rows.size > 1 && maxHeight < 400.dp) rememberScrollState() else null
        val stripWidths = singleLineWidths.map { it.coerceAtMost(available) }
        if (scroll != null) {
            LaunchedEffect(selected, available, stripWidths) {
                val start = stripWidths.take(selected).sum()
                val end = start + stripWidths[selected]
                if (start < scroll.value) scroll.scrollTo(start)
                else if (end > scroll.value + available) scroll.scrollTo(end - available)
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val visibleRows = if (scroll == null) rows else listOf(titles.indices.toList())
            visibleRows.forEach { tabs ->
                val widths = when {
                    scroll != null -> stripWidths
                    tabs.sumOf { singleLineWidths[it] } <= available -> singleLineWidths
                    else -> wordWidths
                }
                val spare = (available - tabs.sumOf { widths[it] }).coerceAtLeast(0)
                val extraPerTab = spare / tabs.size
                val extraPixels = spare % tabs.size
                val rowModifier = if (scroll == null) Modifier else Modifier.horizontalScroll(scroll)
                Row(Modifier.fillMaxWidth().then(rowModifier), verticalAlignment = Alignment.Top) {
                    tabs.forEachIndexed { column, index ->
                        val title = titles[index]
                        val on = index == selected
                        val tabWidth = widths[index] + extraPerTab + if (column < extraPixels) 1 else 0
                        val pill by animateColorAsState(if (on) Ui.Primary else Ui.Nav, tween(200), label = "tab")
                        val tabModifier = if (scroll == null) Modifier.weight(tabWidth.toFloat())
                        else Modifier.width(with(density) { tabWidth.toDp() })
                        Column(
                            tabModifier
                                .clip(RoundedCornerShape(24.dp))
                                .selectable(on, role = Role.Tab, onClick = { onSelect(index) })
                                .padding(horizontal = tabPadding, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(Modifier.size(width = 56.dp, height = 34.dp).clip(CircleShape).background(pill),
                                contentAlignment = Alignment.Center) {
                                Icon(icons[index], title, tint = if (on) Ui.OnPrimary else Ui.Text, modifier = Modifier.size(26.dp))
                                val features = when (index) {
                                    1 -> NewFeature.functions
                                    2 -> NewFeature.appearance
                                    else -> emptySet()
                                }
                                NewFeatureDot(features, Modifier.align(Alignment.TopEnd).padding(top = 5.dp, end = 5.dp),
                                    color = if (on) Ui.OnPrimary else Tile.Orange)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(title, color = if (on) Ui.Text else Ui.Sub, style = labelStyle,
                                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}
