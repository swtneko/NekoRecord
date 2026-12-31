@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package tcuongdz.neko.record.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.provider.Settings as SystemSettings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.List
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import tcuongdz.neko.record.i18n.Translator
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt
import tcuongdz.neko.record.R
import tcuongdz.neko.record.data.AppTheme
import tcuongdz.neko.record.data.AudioSource
import tcuongdz.neko.record.data.CuteColorTheme
import tcuongdz.neko.record.data.CutePattern
import tcuongdz.neko.record.data.DisplayMode
import tcuongdz.neko.record.data.EndDetectMode
import tcuongdz.neko.record.data.Orientation
import tcuongdz.neko.record.data.QualitySettings
import tcuongdz.neko.record.data.RebootMethod
import tcuongdz.neko.record.data.Settings
import tcuongdz.neko.record.power.NekoAdb
import tcuongdz.neko.record.data.StreamMode
import tcuongdz.neko.record.data.fittedTo
import tcuongdz.neko.record.service.MonitorBus
import tcuongdz.neko.record.service.MonitorState
import tcuongdz.neko.record.service.Phase
import tcuongdz.neko.record.update.AppUpdater
import tcuongdz.neko.record.update.UpdateInfo
import tcuongdz.neko.record.util.DisplayInfoReader
import tcuongdz.neko.record.util.ScreenOrientation

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
// [wire-glass-anime-nav]
fun NekoRecordApp(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onSignInYouTube: () -> Unit,
    onPickTokenFile: () -> Unit,
    onPickRecordingLocation: () -> Unit,
    onOverlayPermission: () -> Unit,
    onBatteryPermission: () -> Unit,
    onAdbPairWireless: (Int, String) -> Unit,
    onAdbPairAuto: () -> Unit = {},
    onAdbConnect: (String, Int) -> Unit,
    onAdbTest: () -> Unit,
    onGrantCapture: () -> Unit,
    onTestCapture: () -> Unit,
    onNotificationSettings: () -> Unit,
    requestedTab: Int? = null,
    onTabRequestHandled: () -> Unit = {},
    autoStart: Boolean = false,
    onAutoStartHandled: () -> Unit = {}
) {
    val state by MonitorBus.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    // Sub-screen open inside Settings. Its title and back arrow live in the app
    // bar, so the state stays here with the rest of the navigation.
    var settingsSection by rememberSaveable { mutableStateOf<String?>(null) }
    val scrollStates = remember { List(5) { ScrollState(0) } }
    val context = LocalContext.current

    // Tutorial (coach marks) state.
    var tutorialActive by remember { mutableStateOf(false) }
    var tutorialStep by remember { mutableIntStateOf(0) }
    val targetRects = remember { mutableStateMapOf<String, Rect>() }
    var showTutorialPrompt by remember { mutableStateOf(!settings.tutorialSeen) }
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val permissions = remember(resumeTick) { readPermissions(context) }

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            tab = requestedTab
            onTabRequestHandled()
        }
    }
    LaunchedEffect(tab) {
        if (tab != 4) settingsSection = null
    }
    LaunchedEffect(autoStart, resumeTick) {
        if (autoStart && lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            onAutoStartHandled()
            onStart()
        }
    }
    val tutorialSteps = remember {
        listOf(
            TutorialStep("home.status", "Trang chủ", "Đây là trạng thái hiện tại và nút Bắt đầu/Dừng. Bấm nút để bắt đầu theo dõi.", 0),
            TutorialStep("nav", "Thanh điều hướng", "5 tab: Trang chủ, Phát, Kết thúc, Log, Cài đặt. Chạm để chuyển tab.", 0),
            TutorialStep("home.permissions", "Quyền cần thiết", "Cấp các quyền này để app chạy ổn định.", 0),
            TutorialStep("home.source", "Nguồn", "Nhập tài khoản TikTok cần theo dõi và chu kỳ kiểm tra.", 0),
            TutorialStep("output.mode", "Phát", "Chọn nơi gửi hình và tiếng: quay màn hình, RTMP riêng, YouTube.", 1),
            TutorialStep("end.mode", "Kết thúc", "Chọn cách biết live đã hết và restart máy sau khi dừng.", 2),
            TutorialStep("log", "Log", "Xem log hoạt động của app ở đây.", 3),
            TutorialStep("settings.list", "Cài đặt", "Mở các mục: giao diện, quay video, livestream, YouTube, cập nhật, bóng nổi.", 4),
            TutorialStep("settings.tutorial", "Hướng dẫn", "Bạn có thể xem lại hướng dẫn bất cứ lúc nào ở đây.", 4)
        )
    }

    LaunchedEffect(tutorialActive, tutorialStep) {
        if (tutorialActive && tutorialStep in tutorialSteps.indices) {
            tutorialSteps[tutorialStep].tab?.let { tab = it }
        }
    }

    val navItems = listOf(
        Triple(0, Icons.Rounded.Home, "Trang chủ"),
        Triple(1, Icons.Rounded.Videocam, "Phát"),
        Triple(2, Icons.Rounded.StopCircle, "Kết thúc"),
        Triple(3, Icons.Rounded.Article, "Log"),
        Triple(4, Icons.Rounded.Settings, "Cài đặt")
    )

    val reducedMotion = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            !android.animation.ValueAnimator.areAnimatorsEnabled()
        else false
    }

    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        rememberTopAppBarState()
    )

    // Dock items of the Cute theme use the hand-drawn icons of the web page.
    val cuteNavItems = listOf(
        CuteNavItem(R.drawable.cute_ic_dash, "Điều khiển"),
        CuteNavItem(R.drawable.cute_ic_tv, "Phát"),
        CuteNavItem(R.drawable.cute_ic_live, "Kết thúc"),
        CuteNavItem(R.drawable.cute_ic_book_out, "Nhật ký"),
        CuteNavItem(R.drawable.cute_ic_sun_out, "Cài đặt")
    )

    val cute = LocalCuteTheme.current
    val activeTheme = LocalAppTheme.current
    val glassTheme = activeTheme == AppTheme.LIQUID_GLASS
    val animeTheme = activeTheme == AppTheme.ANIME
    val bentoTheme = activeTheme == AppTheme.BENTO
    val cuteFx = rememberCuteFxController()
    val glassBackdrops = rememberGlassBackdrops()
    val cuteScrolled = scrollStates.getOrNull(tab)?.value?.let { it > 16 } == true
    val glassScrolled = scrollStates.getOrNull(tab)?.value?.let { it > 16 } == true
    val cuteTopTitle = if (tab == 4 && settingsSection != null) {
        settingsSectionTitle(settingsSection)
    } else when (tab) {
        0 -> "Điều khiển"
        1 -> "Phát"
        2 -> "Kết thúc"
        3 -> "Nhật ký"
        else -> "Cài đặt"
    }

    CompositionLocalProvider(
        LocalTutorialTargets provides targetRects,
        LocalCuteFx provides cuteFx,
        LocalGlass provides glassBackdrops
    ) {
    Box(Modifier.fillMaxSize()) {
    if (cute) CuteBackground()
    if (animeTheme) AnimeBackdrop()
    if (bentoTheme) BentoBackdrop()
    Scaffold(
        containerColor = if (cute || glassTheme || animeTheme || bentoTheme) Color.Transparent else MaterialTheme.colorScheme.surface,
        // The Cute theme has a fixed header and no collapsing app bar. Keep the
        // app-bar scroll link off there: with no top bar to measure it, it eats
        // every drag and the page cannot scroll.
        modifier = if (cute || glassTheme || animeTheme || bentoTheme) Modifier
        else Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            if (cute) {
                CuteTopBar(
                    title = cuteTopTitle,
                    phase = state.phase,
                    scrolled = cuteScrolled,
                    showBack = tab == 4 && settingsSection != null,
                    backLabel = "Cài đặt",
                    onBack = { settingsSection = null },
                    pageKey = tab to settingsSection,
                    onCycleTheme = {
                        val all = CuteColorTheme.entries
                        val idx = all.indexOf(settings.cuteColorTheme)
                        val next = all[(idx + 1) % all.size]
                        onUpdate {
                            it.copy(
                                cuteColorTheme = next,
                                displayMode = if (next == CuteColorTheme.COCOA) DisplayMode.DARK else DisplayMode.LIGHT
                            )
                        }
                        cuteFx.toast("Màu chủ đề: ${next.label} 🎨", 1500L)
                    },
                    modifier = Modifier.onGloballyPositioned { targetRects["appbar"] = it.boundsInRoot() }
                )
            } else if (tab == 4 && settingsSection != null) {
                // Sub screen of Settings: small app bar with a back arrow.
                TopAppBar(
                    title = {
                        Text(
                            settingsSectionTitle(settingsSection),
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { settingsSection = null }) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = "Quay lại")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    modifier = Modifier.onGloballyPositioned { targetRects["appbar"] = it.boundsInRoot() }
                )
            } else if (glassTheme) {
                GlassLargeTitle(
                    title = "NekoRecord",
                    scrolled = glassScrolled,
                    modifier = Modifier.onGloballyPositioned { targetRects["appbar"] = it.boundsInRoot() },
                    trailing = {
                        StatusBadge(state.phase)
                        Spacer(Modifier.width(12.dp))
                    }
                )
            } else if (bentoTheme) {
                BentoTopBar(
                    title = NekoNavLabels[tab],
                    tab = tab,
                    onSelect = { tab = it },
                    modifier = Modifier.onGloballyPositioned { targetRects["appbar"] = it.boundsInRoot() },
                    trailing = { StatusBadge(state.phase) }
                )
            } else if (animeTheme) {
                AnimeHeader(
                    title = "NekoRecord",
                    modifier = Modifier.onGloballyPositioned { targetRects["appbar"] = it.boundsInRoot() },
                    trailing = {
                        StatusBadge(state.phase)
                        Spacer(Modifier.width(12.dp))
                    }
                )
            } else {
                LargeTopAppBar(
                    title = {
                        Text(
                            "NekoRecord",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    },
                    modifier = Modifier.onGloballyPositioned { targetRects["appbar"] = it.boundsInRoot() },
                    actions = {
                        StatusBadge(state.phase)
                        Spacer(Modifier.width(12.dp))
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    scrollBehavior = scrollBehavior
                )
            }
        },
        floatingActionButton = {
            if (!cute && !animeTheme && !bentoTheme && tab == 0) {
                val fabBg by animateColorAsState(
                    targetValue = if (state.running)
                        MaterialTheme.colorScheme.errorContainer
                    else MaterialTheme.colorScheme.primaryContainer,
                    animationSpec = M3Motion.effectsDefault(),
                    label = "fabBg"
                )
                val fabFg by animateColorAsState(
                    targetValue = if (state.running)
                        MaterialTheme.colorScheme.onErrorContainer
                    else MaterialTheme.colorScheme.onPrimaryContainer,
                    animationSpec = M3Motion.effectsDefault(),
                    label = "fabFg"
                )
                ExtendedFloatingActionButton(
                    onClick = if (state.running) onStop else onStart,
                    shape = RoundedCornerShape(20.dp),
                    icon = {
                        AnimatedContent(
                            targetState = state.running,
                            transitionSpec = {
                                (scaleIn(M3Motion.spatialFast(), 0.5f) + fadeIn(M3Motion.effectsFast()))
                                    .togetherWith(
                                        scaleOut(M3Motion.spatialFast(), 0.5f) + fadeOut(M3Motion.effectsFast())
                                    )
                            },
                            label = "fabIcon"
                        ) { running ->
                            Icon(
                                if (running) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                        }
                    },
                    text = {
                        AnimatedContent(
                            targetState = if (state.running) "Dừng" else "Bắt đầu",
                            transitionSpec = {
                                (slideInVertically(M3Motion.spatialFast()) { it / 2 } + fadeIn(M3Motion.effectsFast()))
                                    .togetherWith(
                                        slideOutVertically(M3Motion.spatialFast()) { -it / 2 } + fadeOut(M3Motion.effectsFast())
                                    )
                            },
                            label = "fabText"
                        ) { label ->
                            Text(label, style = MaterialTheme.typography.labelLarge)
                        }
                    },
                    containerColor = fabBg,
                    contentColor = fabFg
                )
            }
        },
        bottomBar = {
            if (cute) {
                CuteDock(
                    items = cuteNavItems,
                    selected = tab,
                    onSelect = { tab = it },
                    modifier = Modifier.onGloballyPositioned { targetRects["nav"] = it.boundsInRoot() }
                )
            }
            else if (bentoTheme) {
                // The tabs live in the top bar.
            } else if (glassTheme) {
                GlassTabBar(
                    items = GlassNavItems,
                    selected = tab,
                    onSelect = { tab = it }
                )
            }             else if (animeTheme) {
                AnimeDock(
                    items = AnimeNavItems,
                    selected = tab,
                    onSelect = { tab = it }
                )
            } else {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 0.dp,
                    modifier = Modifier.onGloballyPositioned { targetRects["nav"] = it.boundsInRoot() }
                ) {
                    navItems.forEach { (index, icon, label) ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Icon(icon, contentDescription = null) },
                            label = {
                                // Five tabs on a narrow phone leave little room:
                                // measure the label whole so "Trang chủ" keeps
                                // its last word instead of turning into "Trang".
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.wrapContentWidth(
                                        Alignment.CenterHorizontally,
                                        unbounded = true
                                    )
                                )
                            },
                            alwaysShowLabel = true,
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        GlassSceneIf(glassTheme, glassBackdrops) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(120)).togetherWith(fadeOut(tween(90)))
                } else if (cute) {
                    // Exact web viewTransition("tab"): translateY(14px) scale(.96) -> none, 400ms PLUSH
                    (slideInVertically(
                        animationSpec = tween(400, easing = CutePlushEase),
                        initialOffsetY = { (it * 0.03f).toInt().coerceAtLeast(14) }
                    ) + scaleIn(
                        initialScale = 0.96f,
                        animationSpec = tween(400, easing = CutePlushEase)
                    ) + fadeIn(tween(160, easing = CuteSilkEase))).togetherWith(
                        fadeOut(tween(50))
                    )
                } else {
                    val forward = targetState > initialState
                    (
                        slideInHorizontally(M3Motion.spatialDefault()) { width ->
                            if (forward) width / 8 else -width / 8
                        } + scaleIn(M3Motion.spatialDefault(), 0.97f) + fadeIn(M3Motion.effectsDefault())
                        ).togetherWith(
                        slideOutHorizontally(M3Motion.spatialFast()) { width ->
                            if (forward) -width / 10 else width / 10
                        } + fadeOut(M3Motion.effectsFast())
                    )
                }
            },
            modifier = if (glassTheme) Modifier.fillMaxSize() else Modifier
                .fillMaxSize()
                .padding(padding),
            label = "tab"
        ) { current ->
            CompositionLocalProvider(
                LocalGlassInsets provides (if (glassTheme) padding else PaddingValues(0.dp))
            ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                // One column, readable line length on tablets and wide windows.
                Box(modifier = Modifier.widthIn(max = 720.dp).fillMaxWidth()) {
                    when (current) {
                        0 -> MonitorTab(
                            settings, onUpdate, onStart, onStop, permissions,
                            onOverlayPermission, onBatteryPermission,
                            onAdbPairWireless, onAdbConnect, onAdbTest,
                            onGrantCapture, onTestCapture, onNotificationSettings,
                            scrollState = scrollStates[0]
                        )
                        1 -> OutputTab(settings, onUpdate, scrollState = scrollStates[1])
                        2 -> EndTab(settings, onUpdate, scrollState = scrollStates[2])
                        3 -> CompositionLocalProvider(LocalNoTranslate provides true) { LogTab() }
                        else -> SettingsTab(
                            settings, onUpdate, onSignInYouTube, onPickTokenFile,
                            onPickRecordingLocation,
                            onAdbPairWireless = onAdbPairWireless,
                            onAdbPairAuto = onAdbPairAuto,
                            onAdbConnect = onAdbConnect,
                            onAdbTest = onAdbTest,
                            scrollState = scrollStates[4],
                            section = settingsSection,
                            onSectionChange = { settingsSection = it },
                            onStartTutorial = {
                                tutorialStep = 0
                                tutorialActive = true
                            }
                        )
                    }
                }
            }
            }
        }
        }
    }

        // Tutorial prompt on first launch.
        if (showTutorialPrompt) {
            AlertDialog(
                onDismissRequest = { },
                title = { Text("Xem hướng dẫn sử dụng?") },
                text = { Text("Bạn có muốn xem hướng dẫn nhanh về cách dùng NekoRecord không?") },
                confirmButton = {
                    Button(onClick = {
                        showTutorialPrompt = false
                        tutorialStep = 0
                        tutorialActive = true
                    }) { Text("Có") }
                },
                dismissButton = {
                    OutlinedButton(onClick = {
                        showTutorialPrompt = false
                        onUpdate { it.copy(tutorialSeen = true) }
                    }) { Text("Không") }
                }
            )
        }

        // Coach-mark overlay.
        if (tutorialActive && tutorialSteps.isNotEmpty()) {
            val step = tutorialSteps.getOrElse(tutorialStep) { tutorialSteps.last() }
            val density = LocalDensity.current
            val margin = with(density) { 16.dp.toPx() }
            val gap = with(density) { 12.dp.toPx() }
            val pad = with(density) { 6.dp.toPx() }
            val cardSlide = with(density) { 12.dp.toPx() }
            val highlightColor = MaterialTheme.colorScheme.primary

            var overlayOrigin by remember { mutableStateOf(Offset.Zero) }
            var overlaySize by remember { mutableStateOf(IntSize.Zero) }
            var cardHeightPx by remember { mutableIntStateOf(0) }
            var cardAtTop by remember(tutorialStep) { mutableStateOf(step.targetKey == "nav") }

            fun toOverlay(r: Rect): Rect = r.translate(-overlayOrigin.x, -overlayOrigin.y)
            fun overlayRect(key: String): Rect? = targetRects[key]?.let { toOverlay(it) }

            val barBottom = (overlayRect("appbar")?.bottom ?: 0f).coerceAtLeast(0f)
            val navTop = overlayRect("nav")?.top ?: overlaySize.height.toFloat()
            val screenBottom = if (overlaySize.height > 0) overlaySize.height.toFloat() else navTop

            // The band a highlight may use, for the current card side.
            fun bandTop(h: Float): Float = barBottom + margin + if (cardAtTop) h + gap else 0f
            fun bandBottom(h: Float): Float = navTop - margin - if (cardAtTop) 0f else h + gap

            val targetRect = animatedRect(overlayRect(step.targetKey), tutorialStep)

            // Dim layer fades in, and the note card pops in on each step.
            val scrim = remember { Animatable(0f) }
            LaunchedEffect(Unit) { scrim.animateTo(0.6f, tween(220)) }
            val pop = remember { Animatable(1f) }
            LaunchedEffect(tutorialActive, tutorialStep) {
                if (tutorialActive) {
                    pop.snapTo(0f)
                    pop.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
                }
            }

            // Teleport straight to the highlight (instant, no scrolling animation).
            LaunchedEffect(tutorialStep, overlaySize.height) {
                if (!tutorialActive) return@LaunchedEffect
                val key = step.targetKey
                if (key == "nav" || key == "appbar") {
                    cardAtTop = key == "nav"
                    return@LaunchedEffect
                }
                val scroll = scrollStates.getOrNull(step.tab ?: 0) ?: return@LaunchedEffect
                // Poll until the target has been laid out (tab change may still be settling).
                var waited = 0
                while (overlayRect(key) == null && waited < 3000) { delay(50); waited += 50 }
                if (overlayRect(key) == null) return@LaunchedEffect
                delay(120)
                var lastGoal = -1
                repeat(10) { pass ->
                    androidx.compose.runtime.withFrameNanos { }
                    androidx.compose.runtime.withFrameNanos { }
                    val h = cardHeightPx.toFloat().takeIf { it > 0f } ?: with(density) { 260.dp.toPx() }
                    val r = overlayRect(key) ?: return@LaunchedEffect
                    val top = bandTop(h)
                    val bottom = bandBottom(h)
                    val fits = r.top - pad >= top - 1f && r.bottom + pad <= bottom + 1f
                    if (fits) return@LaunchedEffect
                    val free = bottom - top
                    val wantTop = if (r.height + 2 * pad >= free) top + pad
                    else top + (free - r.height) / 2f
                    val goal = (scroll.value + (r.top - wantTop)).roundToInt().coerceIn(0, scroll.maxValue)
                    if (goal == scroll.value || goal == lastGoal) {
                        // Cannot scroll further: put the card on the side away from the target.
                        val side = r.center.y > overlaySize.height / 2f
                        if (side != cardAtTop) { cardAtTop = side; lastGoal = -1; return@repeat }
                        return@LaunchedEffect
                    }
                    lastGoal = goal
                    scroll.scrollTo(goal)
                    delay(60)
                }
            }

            Box(
                Modifier
                    .fillMaxSize()
                    .onGloballyPositioned {
                        overlayOrigin = it.positionInRoot()
                        overlaySize = it.size
                    }
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val radius = CornerRadius(18.dp.toPx())
                    val hole = targetRect?.let { r ->
                        Rect(r.left - pad, r.top - pad, r.right + pad, r.bottom + pad)
                            .intersect(Rect(0f, 0f, size.width, size.height))
                    }
                    val path = Path().apply {
                        addRect(Rect(0f, 0f, size.width, size.height))
                        hole?.let { addRoundRect(RoundRect(it, radius)) }
                        fillType = PathFillType.EvenOdd
                    }
                    drawPath(path, Color.Black.copy(alpha = scrim.value))
                    hole?.let { h ->
                        drawRoundRect(
                            color = highlightColor,
                            topLeft = h.topLeft,
                            size = h.size,
                            cornerRadius = radius,
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                val cardProgress = pop.value
                val noteCard: @Composable () -> Unit = {
                    CoachMarkCard(
                        step = step,
                        index = tutorialStep,
                        total = tutorialSteps.size,
                        onBack = { if (tutorialStep > 0) tutorialStep-- },
                        onSkip = {
                            tutorialActive = false
                            onUpdate { it.copy(tutorialSeen = true) }
                        },
                        onNext = {
                            if (tutorialStep >= tutorialSteps.lastIndex) {
                                tutorialActive = false
                                onUpdate { it.copy(tutorialSeen = true) }
                            } else {
                                tutorialStep++
                            }
                        },
                        modifier = Modifier
                            .graphicsLayer {
                                alpha = 0.2f + 0.8f * cardProgress
                                translationY = (1f - cardProgress) * cardSlide
                                scaleX = 0.97f + 0.03f * cardProgress
                                scaleY = 0.97f + 0.03f * cardProgress
                            }
                            .onSizeChanged { cardHeightPx = it.height }
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.height(with(density) { (barBottom + margin).toDp() }))
                    if (cardAtTop) {
                        noteCard()
                        Spacer(Modifier.weight(1f))
                    } else {
                        Spacer(Modifier.weight(1f))
                        noteCard()
                        Spacer(
                            Modifier.height(
                                with(density) {
                                    (screenBottom - (navTop - margin)).coerceAtLeast(0f).toDp()
                                }
                            )
                        )
                    }
                }
            }
        }
        if (cute) {
            CuteFxOverlay(cuteFx)
        }
        androidx.compose.runtime.DisposableEffect(cute, cuteFx) {
            CuteFxHost.controller = if (cute) cuteFx else null
            onDispose { CuteFxHost.controller = null }
        }
    } // Box
    } // CompositionLocalProvider
}

// ------------------------------------------------------------ layout pieces

// A tab body: one column, 16dp side margins, 24dp between sections.
@Composable
private fun TabContent(
    scrollState: ScrollState = rememberScrollState(),
    content: @Composable ColumnScope.() -> Unit
) {
    val stagger = remember { CuteStagger() }
    CompositionLocalProvider(LocalCuteStagger provides stagger) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(
                    start = NekoSpacing.lg,
                    end = NekoSpacing.lg,
                    top = NekoSpacing.sm + LocalGlassInsets.current.calculateTopPadding(),
                    bottom = NekoSpacing.xxl + LocalGlassInsets.current.calculateBottomPadding()
                ),
            verticalArrangement = Arrangement.spacedBy(NekoSpacing.xl),
            content = content
        )
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(NekoSpacing.xs)) {
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        subtitle?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// Group of rows on the page surface. No card: Material puts a headline and
// dividers around related settings instead of a box around every group.
@Composable
private fun Section(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val appTheme = LocalAppTheme.current
    val glass = appTheme == AppTheme.LIQUID_GLASS
    val anime = appTheme == AppTheme.ANIME
    if (LocalCuteTheme.current) {
        val stagger = LocalCuteStagger.current
        val order = remember { stagger.next++ }
        CuteSectionCard(title, subtitle, modifier.cuteStaggerIn(order)) { content() }
        return
    }
    if (appTheme == AppTheme.BENTO) {
        BentoTile(title = title, subtitle = subtitle, modifier = modifier) { content() }
        return
    }
    if (glass) {
        GlassGroup(
            header = title.uppercase(),
            footer = subtitle,
            modifier = modifier
        ) { content() }
        return
    }
    if (anime) {
        Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AnimeSectionLabel(title)
            if (subtitle != null) {
                Text(
                    subtitle,
                    color = AnimeTokens.inkMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                )
            }
            AnimePanel { content() }
        }
        return
    }
    M3SectionCard(
        title = title,
        subtitle = subtitle,
        modifier = modifier,
        content = content
    )
}

@Composable
private fun RowDivider(inset: Dp = 56.dp) {
    val appTheme = LocalAppTheme.current
    if (LocalCuteTheme.current) {
        CuteDashedDivider()
        return
    }
    if (appTheme == AppTheme.BENTO) {
        Spacer(Modifier.height(2.dp))
        return
    }
    if (appTheme == AppTheme.LIQUID_GLASS) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(start = inset)
                .height(0.5.dp)
                .background(GlassTokens.hairline())
        )
        return
    }
    if (appTheme == AppTheme.ANIME) {
        Box(
            Modifier
                .fillMaxWidth()
                .padding(start = inset)
                .height(1.dp)
                .background(AnimeTokens.neonViolet.copy(alpha = 0.22f))
        )
        return
    }
    HorizontalDivider(
        modifier = Modifier.padding(start = inset),
        thickness = 1.dp,
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

// One Material list item: optional leading icon, label, supporting text and a
// trailing control. The whole row is the touch target, at least 56dp high.
@Composable
private fun ListRow(
    title: String,
    supporting: String? = null,
    leadingIcon: ImageVector? = null,
    leadingTint: Color? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val appTheme = LocalAppTheme.current
    if (LocalCuteTheme.current) {
        CuteListRow(title, supporting, leadingIcon, onClick, trailing, modifier)
        return
    }
    if (appTheme == AppTheme.BENTO) {
        BentoRow(
            title = title,
            subtitle = supporting,
            icon = leadingIcon,
            iconTint = leadingTint,
            trailing = trailing,
            onClick = onClick,
            modifier = modifier
        )
        return
    }
    if (appTheme == AppTheme.LIQUID_GLASS) {
        GlassRow(
            title = title,
            subtitle = supporting,
            leading = if (leadingIcon != null) {
                {
                    Icon(
                        leadingIcon,
                        contentDescription = null,
                        tint = leadingTint ?: MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            } else null,
            trailing = trailing,
            showDivider = false,
            onClick = onClick,
            modifier = modifier
        )
        return
    }
    if (appTheme == AppTheme.ANIME) {
        AnimeRow(
            title = title,
            subtitle = supporting,
            leading = if (leadingIcon != null) {
                {
                    Box(
                        Modifier
                            .size(30.dp)
                            .background(
                                (leadingTint ?: AnimeTokens.neonPink).copy(alpha = 0.18f),
                                RoundedCornerShape(8.dp)
                            )
                            .border(
                                1.dp,
                                (leadingTint ?: AnimeTokens.neonPink).copy(alpha = 0.6f),
                                RoundedCornerShape(8.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            leadingIcon,
                            contentDescription = null,
                            tint = leadingTint ?: AnimeTokens.neonPink,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else null,
            trailing = trailing,
            onClick = onClick,
            modifier = modifier
        )
        return
    }
    ListItem(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        headlineContent = { Text(title, style = MaterialTheme.typography.bodyLarge) },
        supportingContent = if (supporting != null) {
            {
                Text(
                    supporting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else null,
        leadingContent = if (leadingIcon != null) {
            {
                Surface(
                    shape = CircleShape,
                    color = (leadingTint ?: MaterialTheme.colorScheme.primary).copy(alpha = 0.12f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            leadingIcon,
                            contentDescription = null,
                            tint = leadingTint ?: MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        } else null,
        trailingContent = trailing,
        colors = ListItemDefaults.colors(containerColor = Color.Transparent)
    )
}

@Composable
internal fun InfoText(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
internal fun FieldLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

// Status shows as a small surface in the app bar: a fixed semantic dot and a
// neutral label, so the text always keeps its contrast.
@Composable
private fun StatusBadge(phase: Phase) {
    when (LocalAppTheme.current) {
        AppTheme.LIQUID_GLASS -> { GlassPill(statusText(phase), statusColor(phase)); return }
        AppTheme.ANIME -> { AnimePill(statusText(phase), statusColor(phase)); return }
        AppTheme.BENTO -> { BentoStatusChip(statusText(phase), statusColor(phase)); return }
        else -> Unit
    }
    M3StatusBadge(phase = phase, label = statusText(phase))
}

internal data class Permissions(
    val overlay: Boolean,
    val battery: Boolean,
    val notifications: Boolean,
    val adb: Boolean,
    val captureReady: Boolean,
    val allFilesAccess: Boolean,
    val accessibility: Boolean
)

private fun readPermissions(context: Context): Permissions {
    val overlay = SystemSettings.canDrawOverlays(context)
    val pm = context.getSystemService(PowerManager::class.java)
    val battery = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false
    val notifications = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    } else true
    val adbConnected = tcuongdz.neko.record.power.NekoAdb.isConnected()
    val allFilesAccess = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else true
    val accessibilityEnabled = runCatching {
        val enabled = SystemSettings.Secure.getString(context.contentResolver, SystemSettings.Secure.ENABLED_ACCESSIBILITY_SERVICES).orEmpty()
        enabled.contains(context.packageName, ignoreCase = true) && enabled.contains("DimToggleAccessibilityService", ignoreCase = true)
    }.getOrDefault(false)
    return Permissions(
        overlay = overlay,
        battery = battery,
        notifications = notifications,
        adb = adbConnected,
        captureReady = MonitorBus.state.value.hasProjection,
        allFilesAccess = allFilesAccess,
        accessibility = accessibilityEnabled
    )
}

internal fun statusText(phase: Phase): String = when (phase) {
    Phase.IDLE -> "Chưa chạy"
    Phase.WAITING -> "Đang chờ"
    Phase.OPENING -> "Đang mở"
    Phase.LIVE -> "Đang live"
    Phase.ENDING -> "Đang dừng"
    Phase.REBOOT -> "Đang restart"
}

// Fixed status colors. They stay readable with every theme, in light and dark.
internal val StatusLiveColor = Color(0xFF1B873B)
internal val StatusWarnColor = Color(0xFFB25300)
private val StatusInfoColor = Color(0xFF0A6FEB)

@Composable
internal fun statusColor(phase: Phase): Color = when (phase) {
    Phase.LIVE -> StatusLiveColor
    Phase.REBOOT, Phase.ENDING -> StatusWarnColor
    Phase.OPENING -> StatusInfoColor
    else -> MaterialTheme.colorScheme.primary
}

// ---------------------------------------------------------------- tab: run

@Composable
private fun MonitorTab(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    permissions: Permissions,
    onOverlayPermission: () -> Unit,
    onBatteryPermission: () -> Unit,
    onAdbPairWireless: (Int, String) -> Unit,
    onAdbConnect: (String, Int) -> Unit,
    onAdbTest: () -> Unit,
    onGrantCapture: () -> Unit,
    onTestCapture: () -> Unit,
    onNotificationSettings: () -> Unit,
    scrollState: ScrollState = rememberScrollState()
) {
    val state by MonitorBus.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val targets = LocalTutorialTargets.current

    if (LocalAppTheme.current == AppTheme.BENTO) {
        BentoHomeScreen(
            settings, onUpdate, state, permissions, onStart, onStop,
            onOverlayPermission, onBatteryPermission, onNotificationSettings, scrollState,
            onGrantCapture
        )
        return
    }
    if (LocalAppTheme.current == AppTheme.ANIME) {
        AnimeHomeScreen(
            settings, onUpdate, state, permissions, onStart, onStop,
            onOverlayPermission, onBatteryPermission, onNotificationSettings, scrollState,
            onGrantCapture
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp + LocalGlassInsets.current.calculateTopPadding(),
                bottom = 16.dp + LocalGlassInsets.current.calculateBottomPadding()
            ),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        val cute = LocalCuteTheme.current
        if (cute) {
            CutePageHeader(
                title = "Điều khiển",
                iconRes = R.drawable.cute_ic_tv,
                tone = CuteTone.BUTTER
            )
            CuteStatusCard(
                phase = state.phase,
                details = state.details,
                bitrateKbps = state.currentBitrateKbps,
                running = state.running,
                onStart = onStart,
                onStop = onStop,
                modifier = Modifier.onGloballyPositioned {
                    targets["home.status"] = it.boundsInRoot()
                }
            )
        }
        val glassTheme = LocalAppTheme.current == AppTheme.LIQUID_GLASS
        val animeTheme = LocalAppTheme.current == AppTheme.ANIME
        if (!cute) {
        val statusModifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { targets["home.status"] = it.boundsInRoot() }
        val statusBody: @Composable ColumnScope.() -> Unit = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NekoSpacing.sm)
                ) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor(state.phase))
                    )
                    Text(
                        "Trạng thái",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    statusText(state.phase),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (state.details.isNotBlank()) {
                    Text(
                        state.details,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AnimatedVisibility(
                    visible = state.currentBitrateKbps > 0,
                    enter = fadeIn(tween(220)) + expandVertically(tween(220)),
                    exit = fadeOut(tween(150)) + shrinkVertically(tween(150))
                ) {
                    Text(
                        "Bitrate thật: ${state.currentBitrateKbps} kbps",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    if (state.running) "Đang theo dõi. Bấm nút bên dưới để dừng."
                    else                 "Bấm nút bên dưới để bắt đầu theo dõi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        if (glassTheme) {
            GlassCard(modifier = statusModifier) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { statusBody() }
            }
        } else if (animeTheme) {
            AnimeCard(title = "Trạng thái", rarity = AnimeRarity.SSR, modifier = statusModifier) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) { statusBody() }
            }
        } else {
            M3HeroStatusCard(
                phase = state.phase,
                statusLabel = statusText(state.phase),
                running = state.running,
                details = state.details,
                bitrateKbps = state.currentBitrateKbps,
                modifier = statusModifier
            )
        }
        }

        Section("Quyền quay màn hình") {
            CaptureGrantBar(state, settings, onUpdate, onGrantCapture)
        }

        Section(
            "Quyền cần thiết",
            "App cần các quyền này để chạy ổn định.",
            modifier = Modifier.onGloballyPositioned { targets["home.permissions"] = it.boundsInRoot() }
        ) {
            PermissionRow(
                "Hiển thị trên ứng dụng khác",
                permissions.overlay,
                "Cấp",
                onOverlayPermission
            )
            RowDivider()
            PermissionRow(
                "Bỏ tối ưu pin",
                permissions.battery,
                "Mở",
                onBatteryPermission
            )
            RowDivider()
            PermissionRow(
                "Thông báo",
                permissions.notifications,
                "Bật",
                onNotificationSettings
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                RowDivider()
                PermissionRow(
                    "Truy cập tất cả file",
                    permissions.allFilesAccess,
                    "Cấp",
                    {
                        runCatching {
                            context.startActivity(
                                Intent(SystemSettings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                            )
                        }.onFailure {
                            runCatching {
                                context.startActivity(
                                    Intent(SystemSettings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                                )
                            }
                        }
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            InfoText(
                "Quyền quay màn hình do Android cấp. App giữ phiên quay cho tới khi bạn bấm Dừng."
            )
        }

        Section(
            "Nguồn",
            "Tài khoản TikTok cần theo dõi.",
            modifier = Modifier.onGloballyPositioned { targets["home.source"] = it.boundsInRoot() }
        ) {
            TextFieldRow(
                "Tài khoản TikTok",
                settings.tiktokUser,
                { v -> onUpdate { it.copy(tiktokUser = v.trim().removePrefix("@")) } },
                "ví dụ: tiktok hoặc @tiktok"
            )
            Spacer(Modifier.height(12.dp))
            NumberRow("Chu kỳ kiểm tra (giây)", settings.pollSeconds) { v ->
                onUpdate { it.copy(pollSeconds = v.coerceIn(5, 3600)) }
            }
            Spacer(Modifier.height(4.dp))
            SwitchRow(
                "Mở bằng app TikTok",
                "Tắt: mở bằng trình duyệt",
                settings.openInTikTokApp
            ) { v -> onUpdate { it.copy(openInTikTokApp = v) } }
        }

        Section("Cập nhật ứng dụng") {
            UpdateSectionContent(settings, onUpdate)
        }
    } // outer column
}

@Composable
private fun PermissionRow(
    title: String,
    granted: Boolean,
    action: String,
    onClick: () -> Unit
) {
    if (!LocalCuteTheme.current) {
        M3PermissionRow(
            title = title,
            granted = granted,
            action = action,
            onClick = onClick
        )
        return
    }
    val trailingAction: (@Composable () -> Unit)? = if (granted) null else {
        { TextButton(onClick = onClick) { Text(action) } }
    }
    ListRow(
        title = title,
        supporting = if (granted) "Đã cấp" else "Chưa cấp",
        leadingIcon = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
        leadingTint = if (granted) StatusLiveColor else StatusWarnColor,
        trailing = trailingAction
    )
}

@Composable
internal fun UpdateSectionContent(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val current = "Phiên bản: ${AppUpdater.currentVersionName()}"
    var status by remember { mutableStateOf("Đang kiểm tra bản mới…") }
    var update by remember { mutableStateOf<UpdateInfo?>(null) }
    var apkFile by remember { mutableStateOf<java.io.File?>(null) }
    var busy by remember { mutableStateOf(false) }
    var checked by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0f) }

    val intervalDays = settings.updateCheckIntervalDays.coerceIn(3, 21)
    val lastCheck = settings.lastUpdateCheckMillis

    // Kiem tra xem da tai APK ma chua cai chua, va tu dong kiem tra ban moi khi den han.
    LaunchedEffect(Unit) {
        val downloaded = AppUpdater.downloadedUpdate(context)
        if (downloaded != null) {
            update = downloaded.info
            apkFile = downloaded.file
            status = "Đã tải xong bản ${downloaded.info.versionName}. Bấm Cài đặt."
        }
        val due = System.currentTimeMillis() - lastCheck >= intervalDays * 24L * 60 * 60 * 1000
        if (!due && downloaded == null) {
            status = "Đã kiểm tra gần đây. $current"
            checked = true
            return@LaunchedEffect
        }
        if (!due) {
            checked = true
            return@LaunchedEffect
        }
        busy = true
        status = "Đang kiểm tra bản mới…"
        AppUpdater.check()
            .onSuccess { found ->
                onUpdate { it.copy(lastUpdateCheckMillis = System.currentTimeMillis()) }
                if (found == null) {
                    if (downloaded != null) AppUpdater.clearDownloaded(context)
                    update = null
                    apkFile = null
                    status = "Bạn đang dùng bản mới nhất"
                } else {
                    update = found
                    val d = AppUpdater.downloadedUpdate(context)
                    if (d != null && d.info.versionCode == found.versionCode) {
                        apkFile = d.file
                        status = "Đã tải xong bản ${found.versionName}. Bấm Cài đặt."
                    } else {
                        if (d != null) AppUpdater.clearDownloaded(context)
                        apkFile = null
                        status = "Có bản mới ${found.versionName}"
                    }
                }
                checked = true
            }
            .onFailure { e ->
                onUpdate { it.copy(lastUpdateCheckMillis = System.currentTimeMillis()) }
                status = if (downloaded != null)
                    "Đã tải xong bản ${downloaded.info.versionName}. Bấm Cài đặt."
                else "Không kiểm tra được: ${e.message}"
                checked = true
            }
        busy = false
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                status,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            if (checked && !busy && update == null) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = StatusLiveColor,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        if (busy && apkFile == null && update != null) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
            )
            Text(
                "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        val info = update
        if (info == null) {
            OutlinedButton(
                enabled = !busy,
                onClick = {
                    busy = true
                    status = "Đang kiểm tra bản mới…"
                    scope.launch {
                        AppUpdater.check()
                            .onSuccess { found ->
                                onUpdate { it.copy(lastUpdateCheckMillis = System.currentTimeMillis()) }
                                if (found == null) {
                                    AppUpdater.clearDownloaded(context)
                                    update = null
                                    apkFile = null
                                    status = "Bạn đang dùng bản mới nhất"
                                } else {
                                    update = found
                                    val d = AppUpdater.downloadedUpdate(context)
                                    if (d != null && d.info.versionCode == found.versionCode) {
                                        apkFile = d.file
                                        status = "Đã tải xong bản ${found.versionName}. Bấm Cài đặt."
                                    } else {
                                        if (d != null) AppUpdater.clearDownloaded(context)
                                        apkFile = null
                                        status = "Có bản mới ${found.versionName}"
                                    }
                                }
                            }
                            .onFailure { e ->
                                onUpdate { it.copy(lastUpdateCheckMillis = System.currentTimeMillis()) }
                                status = "Không kiểm tra được: ${e.message}"
                            }
                        busy = false
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (busy) "Đang kiểm tra…" else "Kiểm tra lại") }
        } else if (apkFile == null) Button(
            enabled = !busy,
            onClick = {
                busy = true
                progress = 0f
                status = "Đang tải bản ${info.versionName}…"
                scope.launch {
                    AppUpdater.download(context, info) { p ->
                        scope.launch { progress = p }
                    }
                        .onSuccess { file ->
                            apkFile = file
                            status = "Đã tải xong bản ${info.versionName}. Bấm Cài đặt."
                        }
                        .onFailure { status = "Tải lỗi: ${it.message}" }
                    busy = false
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (busy) "Đang tải…" else "Tải bản ${info.versionName}") }
        else {
            Button(
                onClick = {
                    val file = apkFile
                    if (file == null) {
                        status = current
                    } else if (!AppUpdater.canInstall(context)) {
                        status = "Bật 'Cài đặt ứng dụng không rõ nguồn gốc' cho NekoRecord, rồi bấm Cài đặt lại"
                        AppUpdater.openInstallPermission(context)
                    } else {
                        runCatching { AppUpdater.install(context, file) }
                            .onFailure { status = "Không mở được bộ cài: ${it.message}" }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Cài đặt bản ${info.versionName}") }
            OutlinedButton(
                onClick = {
                    AppUpdater.clearDownloaded(context)
                    update = null
                    apkFile = null
                    status = current
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Để sau") }
        }
    }
}

// ------------------------------------------------------------- tab: output

@Composable
private fun OutputTab(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    scrollState: ScrollState = rememberScrollState()
) {
    val targets = LocalTutorialTargets.current
    if (LocalAppTheme.current == AppTheme.ANIME) {
        AnimeOutputScreen(settings, onUpdate, scrollState)
        return
    }
    TabContent(scrollState = scrollState) {
        if (LocalCuteTheme.current) {
            CutePageHeader(
                title = "Phát",
                iconRes = R.drawable.cute_ic_tv,
                tone = CuteTone.TARO,
                subtitle = "Chọn nơi gửi hình và tiếng xinh xắn 🌷"
            )
        }
        Section(
            "Cách phát",
            "Chọn nơi gửi hình và tiếng.",
            modifier = Modifier.onGloballyPositioned { targets["output.mode"] = it.boundsInRoot() }
        ) {
            ChipRow(
                options = listOf(
                    StreamMode.SCREEN_RECORD to "Quay màn hình",
                    StreamMode.CUSTOM_RTMP to "RTMP riêng",
                    StreamMode.YOUTUBE to "YouTube"
                ),
                selected = settings.streamMode,
                onSelect = { mode -> onUpdate { it.copy(streamMode = mode) } }
            )
            Spacer(Modifier.height(4.dp))
            SwitchRow(
                "Lưu file MP4 trên máy",
                if (settings.recordingLocationUri.isBlank())
                    "Mặc định: /storage/emulated/0/Movies/NekoRecord"
                else "Lưu vào thư mục đã chọn",
                settings.saveRecording
            ) { v -> onUpdate { it.copy(saveRecording = v) } }
            Spacer(Modifier.height(8.dp))
            InfoText("Chất lượng và vị trí lưu video nằm trong tab Cài đặt.")
        }

        AnimatedVisibility(
            visible = settings.streamMode == StreamMode.CUSTOM_RTMP,
            enter = fadeIn(M3Motion.effectsDefault()) + expandVertically(M3Motion.spatialDefault()),
            exit = fadeOut(M3Motion.effectsFast()) + shrinkVertically(M3Motion.spatialFast())
        ) {
            Section("RTMP") {
                TextFieldRow(
                    "RTMP URL",
                    settings.rtmpUrl,
                    { v -> onUpdate { it.copy(rtmpUrl = v) } },
                    "rtmp://a.rtmp.youtube.com/live2"
                )
                Spacer(Modifier.height(12.dp))
                TextFieldRow(
                    "Stream key",
                    settings.rtmpKey,
                    { v -> onUpdate { it.copy(rtmpKey = v) } },
                    "dán key vào đây",
                    password = true
                )
            }
        }

        AnimatedVisibility(
            visible = settings.streamMode == StreamMode.YOUTUBE,
            enter = fadeIn(M3Motion.effectsDefault()) + expandVertically(M3Motion.spatialDefault()),
            exit = fadeOut(M3Motion.effectsFast()) + shrinkVertically(M3Motion.spatialFast())
        ) {
            Section(
                "YouTube",
                "Kết nối Google và nội dung buổi live nằm trong tab Cài đặt."
            ) {
                ListRow(
                    title = if (settings.ytRefreshToken.isBlank())
                        "Chưa kết nối YouTube" else "Đã kết nối YouTube",
                    leadingIcon = if (settings.ytRefreshToken.isBlank())
                        Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                    leadingTint = if (settings.ytRefreshToken.isBlank())
                        StatusWarnColor else StatusLiveColor
                )
            }
        }
    }
}

@Composable
private fun EndTab(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    scrollState: ScrollState = rememberScrollState()
) {
    val targets = LocalTutorialTargets.current
    if (LocalAppTheme.current == AppTheme.ANIME) {
        AnimeEndScreen(settings, onUpdate, scrollState)
        return
    }
    TabContent(scrollState = scrollState) {
        if (LocalCuteTheme.current) {
            CutePageHeader(
                title = "Kết thúc",
                iconRes = R.drawable.cute_ic_live,
                tone = CuteTone.PINK,
                subtitle = "Cách biết live đã hết & tự khởi động lại 🔎"
            )
        }
        Section(
            "Cách biết live đã hết",
            modifier = Modifier.onGloballyPositioned { targets["end.mode"] = it.boundsInRoot() }
        ) {
            ChipRow(
                options = listOf(
                    EndDetectMode.OFFLINE_POLL to "Hỏi TikTok",
                    EndDetectMode.SCREEN_TEXT to "Đọc chữ trên màn hình"
                ),
                selected = settings.endMode,
                onSelect = { mode -> onUpdate { it.copy(endMode = mode) } }
            )
            Spacer(Modifier.height(12.dp))
            NumberRow("Số lần kiểm tra liên tiếp", settings.endChecks) { v ->
                onUpdate { it.copy(endChecks = v.coerceIn(1, 50)) }
            }

            if (settings.endMode == EndDetectMode.SCREEN_TEXT) {
                Spacer(Modifier.height(12.dp))
                TextFieldRow(
                    "Chữ báo hết live (mỗi dòng một cụm)",
                    settings.endMarkers,
                    { v -> onUpdate { it.copy(endMarkers = v) } },
                    "live has ended",
                    singleLine = false
                )
                Spacer(Modifier.height(12.dp))
                NumberRow("Chu kỳ đọc màn hình (giây)", settings.endCheckIntervalSeconds) { v ->
                    onUpdate { it.copy(endCheckIntervalSeconds = v.coerceIn(1, 60)) }
                }
                Spacer(Modifier.height(8.dp))
                InfoText(
                    "App dùng nhận dạng chữ của Google (ML Kit) trên ảnh màn hình. " +
                        "Nếu máy không cho tạo thêm màn hình ảo, app tự chuyển sang cách hỏi TikTok."
                )
            }
        }

        Section("Sau khi live kết thúc") {
            SwitchRow(
                "Khởi động lại điện thoại",
                "Restart máy sau khi dừng mọi thứ",
                settings.rebootAfterEnd
            ) { v -> onUpdate { it.copy(rebootAfterEnd = v) } }
            if (settings.rebootAfterEnd) {
                Spacer(Modifier.height(12.dp))
                ChipRow(
                    options = listOf(
                        RebootMethod.ROOT to "Root",
                        RebootMethod.ADB to "ADB",
                        RebootMethod.DEVICE_OWNER to "Device Owner"
                    ),
                    selected = settings.rebootMethod,
                    onSelect = { m -> onUpdate { it.copy(rebootMethod = m) } }
                )
                Spacer(Modifier.height(12.dp))
                NumberRow("Chờ trước khi restart (giây)", settings.rebootDelaySeconds) { v ->
                    onUpdate { it.copy(rebootDelaySeconds = v.coerceIn(0, 600)) }
                }
                Spacer(Modifier.height(8.dp))
                InfoText(
                    "Root: cần su. ADB: ghép đôi Wireless debugging hoặc kết nối ADB trong Nâng cao. " +
                        "Device Owner: cài bằng ADB (xem README)."
                )
            }
        }

        Section("Điều khiển từ xa") {
            RemoteControlContent(settings, onUpdate)
        }
    }
}

/** Button that asks for the screen capture permission and says what its state is. */
@Composable
internal fun CaptureGrantBar(
    state: MonitorState,
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onGrant: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = onGrant, enabled = !state.capturing, modifier = Modifier.fillMaxWidth()) {
            Text(if (state.hasProjection) "Tắt quyền quay màn hình" else "Xin quyền quay màn hình")
        }
        InfoText(
            if (state.hasProjection) {
                "Đã có quyền quay màn hình. Quyền được giữ mãi: bắt đầu, dừng theo dõi hay đổi tài khoản đều không mất. Chỉ mất khi bạn tắt quyền."
            } else {
                "Chưa có quyền quay màn hình. Bấm nút để cấp, xong app tự chờ live và không tự bỏ quyền."
            }
        )
        SwitchRow(
            "Giữ màn hình luôn sáng",
            "Màn hình không tự tắt khi app đang chạy",
            settings.keepScreenOn
        ) { v -> onUpdate { it.copy(keepScreenOn = v) } }
    }
}

/** Switch, port and secret token of the remote control server. */
@Composable
internal fun RemoteControlContent(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit
) {
    SwitchRow(
        "Cho điện thoại khác điều khiển",
        "Mở trang web để xem trạng thái và đổi tài khoản, kênh, cài đặt",
        settings.remoteEnabled
    ) { v ->
        onUpdate {
            it.copy(
                remoteEnabled = v,
                remoteToken = if (v && it.remoteToken.length < 8)
                    tcuongdz.neko.record.remote.RemoteServer.newToken() else it.remoteToken
            )
        }
    }
    if (settings.remoteEnabled) {
        Spacer(Modifier.height(12.dp))
        NumberRow("Cổng", settings.remotePort) { v ->
            onUpdate { it.copy(remotePort = v.coerceIn(1024, 65535)) }
        }
        Spacer(Modifier.height(12.dp))
        TextFieldRow(
            "Mã truy cập",
            settings.remoteToken,
            { v -> onUpdate { it.copy(remoteToken = v.trim()) } }
        )
        TextButton(onClick = {
            onUpdate { it.copy(remoteToken = tcuongdz.neko.record.remote.RemoteServer.newToken()) }
        }) { Text("Tạo mã mới") }
        val addresses = remember(settings.remoteEnabled) {
            tcuongdz.neko.record.remote.RemoteServer.localAddresses()
        }
        Spacer(Modifier.height(4.dp))
        InfoText(
            "Trên điện thoại kia mở trình duyệt, vào: " +
                (addresses.joinToString("  hoặc  ") { "http://$it:${settings.remotePort}" }
                    .ifBlank { "(chưa có mạng)" }) +
                ", rồi nhập mã truy cập. Cùng Wi-Fi thì dùng được ngay. " +
                "Khi ở xa nhà: cài Tailscale (miễn phí) trên cả hai máy và dùng địa chỉ Tailscale của máy này. " +
                "Đừng mở cổng này thẳng ra Internet. Bắt đầu quay lại sau khi mất quyền màn hình " +
                "vẫn phải chạm xác nhận trên máy quay, Android không cho làm từ xa."
        )
    }
}

// ---------------------------------------------------------------- tab: log

@Composable
private fun LogTab() {
    val state by MonitorBus.state.collectAsStateWithLifecycle()
    val targets = LocalTutorialTargets.current
    val cute = LocalCuteTheme.current
    val lines = state.log
    if (LocalAppTheme.current == AppTheme.ANIME) {
        AnimeLogScreen()
        return
    }
    if (cute) {
        val p = LocalCutePalette.current
        val logStagger = remember { CuteStagger() }
        val rowOrder = remember { 1 }
        CompositionLocalProvider(LocalCuteStagger provides logStagger) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .onGloballyPositioned { targets["log"] = it.boundsInRoot() }
                .padding(horizontal = NekoSpacing.lg, vertical = NekoSpacing.md),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CutePageHeader(
                title = "Nhật ký",
                iconRes = R.drawable.cute_ic_book_out,
                tone = CuteTone.MINT,
                subtitle = "Bé ghi lại hết ở đây nè 📒"
            )
            Row(
                modifier = Modifier.fillMaxWidth().cuteStaggerIn(rowOrder),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    if (lines.isEmpty()) "Chưa có hoạt động" else "${lines.size} dòng hoạt động",
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.tx2
                )
                CuteTopIconButton(onClick = { MonitorBus.clearLog() }) {
                    Text(
                        "Xoá",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (lines.isNotEmpty()) p.pkInk else p.tx3
                    )
                }
            }
            CuteNotebookContainer(modifier = Modifier.heightIn(min = 180.dp).cuteStaggerIn(2)) {
                if (lines.isEmpty()) {
                    Text(
                        "Log hiện ở đây khi app chạy… 🐾",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = p.tx2,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    lines.forEach { line ->
                        CuteLogLine(line)
                    }
                }
            }
            Spacer(Modifier.height(NekoSpacing.xxl))
        }
        }
        return
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { targets["log"] = it.boundsInRoot() },
        contentPadding = PaddingValues(
            start = NekoSpacing.lg,
            end = NekoSpacing.lg,
            top = NekoSpacing.md + LocalGlassInsets.current.calculateTopPadding(),
            bottom = NekoSpacing.xxl + LocalGlassInsets.current.calculateBottomPadding()
        ),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item(key = "header") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = NekoSpacing.sm)
                    .m3Enter(0)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NekoSpacing.md)
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "Log hoạt động",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            if (lines.isEmpty()) "Chưa có hoạt động"
                            else "${lines.size} dòng đã ghi",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFeatureSettings = "tnum"
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    androidx.compose.material3.FilledTonalButton(
                        onClick = { MonitorBus.clearLog() },
                        enabled = lines.isNotEmpty(),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = 36.dp)
                    ) {
                        Text("Xoá", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        if (lines.isEmpty()) {
            item(key = "empty") {
                val glass = LocalAppTheme.current == AppTheme.LIQUID_GLASS
                val anime = LocalAppTheme.current == AppTheme.ANIME
                val emptyBody: @Composable () -> Unit = {
                    Column(
                        modifier = Modifier.padding(
                            vertical = 40.dp,
                            horizontal = NekoSpacing.xl
                        ),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(NekoSpacing.md)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Article,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        Text(
                            "Log hiện ở đây khi app chạy.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (glass) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) { emptyBody() }
                } else if (anime) {
                    AnimeCard(rarity = AnimeRarity.R, modifier = Modifier.fillMaxWidth()) { emptyBody() }
                } else {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) { emptyBody() }
                }
            }
        }
        items(lines) { line ->
            M3LogLine(line)
        }
    }
}

// ------------------------------------------------------------- small parts

@Composable
internal fun TextFieldRow(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    placeholder: String? = null,
    password: Boolean = false,
    singleLine: Boolean = true
) {
    val cute = LocalCuteTheme.current
    val p = LocalCutePalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = singleLine,
        minLines = if (singleLine) 1 else 4,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        shape = if (cute) RoundedCornerShape(16.dp) else RoundedCornerShape(16.dp),
        colors = if (cute) OutlinedTextFieldDefaults.colors(
            focusedContainerColor = p.field,
            unfocusedContainerColor = p.field,
            focusedBorderColor = p.ac,
            unfocusedBorderColor = p.line,
            focusedTextColor = p.tx,
            unfocusedTextColor = p.tx
        ) else OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
internal fun NumberRow(label: String, value: Int, onChange: (Int) -> Unit) {
    var text by remember { mutableStateOf(value.toString()) }
    var focused by remember { mutableStateOf(false) }
    val latestValue by androidx.compose.runtime.rememberUpdatedState(value)
    val latestOnChange by androidx.compose.runtime.rememberUpdatedState(onChange)
    LaunchedEffect(value) {
        if (!focused) text = value.toString()
    }
    DisposableEffect(Unit) {
        onDispose {
            val fixed = text.toIntOrNull() ?: latestValue
            if (fixed != latestValue) latestOnChange(fixed)
        }
    }
    val cute = LocalCuteTheme.current
    val p = LocalCutePalette.current
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            text = raw.filter { it.isDigit() }
            val parsed = text.toIntOrNull()
            if (parsed != null && parsed != latestValue) latestOnChange(parsed)
        },
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        colors = if (cute) OutlinedTextFieldDefaults.colors(
            focusedContainerColor = p.field,
            unfocusedContainerColor = p.field,
            focusedBorderColor = p.ac,
            unfocusedBorderColor = p.line,
            focusedTextColor = p.tx,
            unfocusedTextColor = p.tx
        ) else OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        ),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { state ->
                focused = state.isFocused
                if (!state.isFocused) {
                    val fixed = text.toIntOrNull() ?: value
                    text = fixed.toString()
                    onChange(fixed)
                }
            }
    )
}

@Composable
internal fun SwitchRow(
    label: String,
    description: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    val cute = LocalCuteTheme.current
    val appTheme = LocalAppTheme.current
    ListRow(
        title = label,
        supporting = description,
        trailing = {
            if (cute) {
                CuteSwitch(checked = checked, onChange = onChange)
            } else if (appTheme == AppTheme.BENTO) {
                BentoSwitch(checked = checked)
            } else if (appTheme == AppTheme.LIQUID_GLASS) {
                GlassSwitch(checked = checked, onChange = onChange)
            } else if (appTheme == AppTheme.ANIME) {
                AnimeSwitch(checked = checked)
            } else {
                M3ExpressiveSwitch(checked = checked, onCheckedChange = null)
            }
        },
        onClick = { onChange(!checked) }
    )
}

@Composable
internal fun <T> ChipRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    if (LocalCuteTheme.current) {
        CutePillRow(options, selected, onSelect)
        return
    }
    if (LocalAppTheme.current == AppTheme.LIQUID_GLASS) {
        GlassChipRow(options, selected, onSelect)
        return
    }
    if (LocalAppTheme.current == AppTheme.BENTO) {
        BentoChipRow(options, selected, onSelect)
        return
    }
    if (LocalAppTheme.current == AppTheme.ANIME) {
        AnimeChipRow(options, selected, onSelect)
        return
    }
    M3SegmentedChipRow(
        options = options,
        selected = selected,
        onSelect = onSelect
    )
}

// ------------------------------------------------------------- tab: settings

/**
 * Settings page. In the Cute theme, opening a section slides the new page in from
 * the right (translateX 36 + scale .97, 440ms) and going back slides it in from
 * the left, like viewTransition("push"/"pop") on the NekoAutolive web UI.
 */
@Composable
private fun SettingsTab(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onSignInYouTube: () -> Unit,
    onPickTokenFile: () -> Unit,
    onPickRecordingLocation: () -> Unit,
    onAdbPairWireless: (Int, String) -> Unit = { _, _ -> },
    onAdbPairAuto: () -> Unit = {},
    onAdbConnect: (String, Int) -> Unit = { _, _ -> },
    onAdbTest: () -> Unit = {},
    scrollState: ScrollState = rememberScrollState(),
    section: String? = null,
    onSectionChange: (String?) -> Unit = {},
    onStartTutorial: () -> Unit = {}
) {
    if (!LocalCuteTheme.current) {
        SettingsTabBody(
            settings, onUpdate, onSignInYouTube, onPickTokenFile, onPickRecordingLocation,
            onAdbPairWireless, onAdbPairAuto, onAdbConnect, onAdbTest, scrollState,
            section, onSectionChange, onStartTutorial
        )
        return
    }
    LaunchedEffect(section) { scrollState.scrollTo(0) }
    val push = with(LocalDensity.current) { 36.dp.roundToPx() }
    val pop = with(LocalDensity.current) { 30.dp.roundToPx() }
    AnimatedContent(
        targetState = section,
        transitionSpec = {
            val forward = targetState != null
            (slideInHorizontally(tween(440, easing = CutePlushEase)) { if (forward) push else -pop } +
                scaleIn(initialScale = 0.97f, animationSpec = tween(440, easing = CutePlushEase)) +
                fadeIn(tween(260, easing = CuteSilkEase)))
                .togetherWith(fadeOut(tween(90)))
        },
        label = "settingsSection"
    ) { current ->
        SettingsTabBody(
            settings, onUpdate, onSignInYouTube, onPickTokenFile, onPickRecordingLocation,
            onAdbPairWireless, onAdbPairAuto, onAdbConnect, onAdbTest, scrollState,
            current, onSectionChange, onStartTutorial
        )
    }
}

@Composable
private fun SettingsTabBody(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit,
    onSignInYouTube: () -> Unit,
    onPickTokenFile: () -> Unit,
    onPickRecordingLocation: () -> Unit,
    onAdbPairWireless: (Int, String) -> Unit = { _, _ -> },
    onAdbPairAuto: () -> Unit = {},
    onAdbConnect: (String, Int) -> Unit = { _, _ -> },
    onAdbTest: () -> Unit = {},
    scrollState: ScrollState = rememberScrollState(),
    section: String? = null,
    onSectionChange: (String?) -> Unit = {},
    onStartTutorial: () -> Unit = {}
) {
    val targets = LocalTutorialTargets.current

    BackHandler(enabled = section != null) { onSectionChange(null) }

    val cute = LocalCuteTheme.current
    AnimatedContent(
        targetState = section,
        transitionSpec = {
            if (cute) {
                fadeIn(tween(150)).togetherWith(fadeOut(tween(100)))
            } else {
                val forward = targetState != null
                (slideInHorizontally(M3Motion.spatialDefault()) { width ->
                    if (forward) width / 5 else -width / 5
                } + fadeIn(M3Motion.effectsDefault())).togetherWith(
                    slideOutHorizontally(M3Motion.spatialFast()) { width ->
                        if (forward) -width / 8 else width / 8
                    } + fadeOut(M3Motion.effectsFast())
                )
            }
        },
        label = "settingsSection"
    ) { activeSection ->
    TabContent(scrollState = if (activeSection == null) scrollState else rememberScrollState()) {
        if (activeSection == null && LocalAppTheme.current == AppTheme.BENTO) {
            BentoSettingsMenu(onSectionChange, onStartTutorial)
        } else if (activeSection == null && LocalAppTheme.current == AppTheme.ANIME) {
            AnimeSettingsMenu(onSectionChange, onStartTutorial)
        } else if (activeSection == null) {
            if (cute) {
                CutePageHeader(
                    title = "Cài đặt",
                    iconRes = R.drawable.cute_ic_pal,
                    tone = CuteTone.PINK,
                    subtitle = "Chỉnh cho vừa ý bạn nhé ⚙️"
                )
            }
            val tutorialRow: @Composable () -> Unit = {
                ListRow(
                    title = "Hướng dẫn sử dụng",
                    supporting = "Xem lại cách dùng NekoRecord",
                    leadingIcon = Icons.Rounded.Info,
                    trailing = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) },
                    onClick = { onStartTutorial() },
                    modifier = Modifier.onGloballyPositioned {
                        targets["settings.tutorial"] = it.boundsInRoot()
                    }
                )
            }
            Section("Hướng dẫn", "Xem lại cách dùng NekoRecord") { tutorialRow() }

            Section(
                "Chức năng",
                modifier = Modifier.onGloballyPositioned { targets["settings.list"] = it.boundsInRoot() }
            ) {
                ListRow(
                    "Giao diện",
                    "Chế độ sáng/tối và theme",
                    Icons.Rounded.Palette,
                    onClick = { onSectionChange("appearance") },
                    trailing = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) }
                )
                RowDivider()
                ListRow(
                    "Chức năng quay video",
                    "Chất lượng quay, vị trí lưu video",
                    Icons.Rounded.Videocam,
                    onClick = { onSectionChange("recording") },
                    trailing = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) }
                )
                RowDivider()
                ListRow(
                    "Cài đặt livestream",
                    "Chất lượng livestream",
                    Icons.Rounded.Visibility,
                    onClick = { onSectionChange("streaming") },
                    trailing = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) }
                )
                RowDivider()
                ListRow(
                    "YouTube",
                    "Đăng nhập Google hoặc nhập file token",
                    Icons.Rounded.PlayArrow,
                    onClick = { onSectionChange("youtube") },
                    trailing = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) }
                )
                RowDivider()
                ListRow(
                    "Cập nhật ứng dụng",
                    "Tự kiểm tra bản mới",
                    Icons.Rounded.Refresh,
                    onClick = { onSectionChange("update") },
                    trailing = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) }
                )
                RowDivider()
                ListRow(
                    "Bóng nổi",
                    "Bóng NekoRecord trên màn hình",
                    Icons.Rounded.Star,
                    onClick = { onSectionChange("floating") },
                    trailing = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) }
                )
                RowDivider()
                ListRow(
                    "Màn hình",
                    "Ảnh che màn hình, giảm sáng",
                    Icons.Rounded.Visibility,
                    onClick = { onSectionChange("screen") },
                    trailing = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) }
                )
                RowDivider()
                ListRow(
                    "Nâng cao",
                    "Kết nối ADB để restart máy",
                    Icons.Rounded.Settings,
                    onClick = { onSectionChange("advanced") },
                    trailing = { Icon(Icons.Rounded.ChevronRight, contentDescription = null) }
                )
            }
            DeveloperInfo()
        } else {
            when (activeSection) {
                "appearance" -> {
                    LanguageSection(settings, onUpdate)
                    Section("Chế độ hiển thị", "Sáng, tối hoặc theo hệ thống.") {
                        ChipRow(
                            options = listOf(
                                DisplayMode.SYSTEM to "Theo hệ thống",
                                DisplayMode.LIGHT to "Sáng",
                                DisplayMode.DARK to "Tối"
                            ),
                            selected = settings.displayMode,
                            onSelect = { mode -> onUpdate { it.copy(displayMode = mode) } }
                        )
                        Spacer(Modifier.height(8.dp))
                        InfoText(
                            when (settings.displayMode) {
                                DisplayMode.SYSTEM -> "App theo cài đặt sáng/tối của máy."
                                DisplayMode.LIGHT -> "App luôn dùng nền sáng."
                                DisplayMode.DARK -> "App luôn dùng nền tối."
                            }
                        )
                    }
                    Section("Theme", "Đổi là thấy ngay, không cần khởi động lại.") {
                        ChipRow(
                            options = listOf(
                                AppTheme.CUTE to "Cute",
                                AppTheme.MATERIAL to "Material 3",
                                AppTheme.BENTO to "Bento",
                                AppTheme.ANIME to "Anime Game",
                                AppTheme.LIQUID_GLASS to "Liquid Glass"
                            ),
                            selected = settings.appTheme,
                            onSelect = { theme ->
                                onUpdate { it.copy(appTheme = theme) }
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        InfoText(
                            when (settings.appTheme) {
                                AppTheme.CUTE -> "Cute: nền kem chấm bi, thẻ pastel, chữ tròn, thanh tab nổi."
                                AppTheme.LIQUID_GLASS -> "Liquid Glass: kiểu iOS Settings — group list, tab bar trong mờ, large title, spring."
                                AppTheme.ANIME -> "Anime Gacha: card nổi, badge rarity, dock game, glow neon (không dùng Material nav)."
                                AppTheme.BENTO -> "Bento: nền giấy ấm, ô màu pastel to nhỏ, tab dạng viên thuốc phía trên."
                                AppTheme.MATERIAL -> "Material 3: kiểu Pixel, màu theo hệ thống."
                            }
                        )
                    }
                    if (settings.appTheme == AppTheme.CUTE) {
                        Section("Giao diện Cute") {
                            CuteColorPalettePicker(
                                selectedTheme = settings.cuteColorTheme,
                                onSelectTheme = { next ->
                                    onUpdate {
                                        it.copy(
                                            cuteColorTheme = next,
                                            displayMode = if (next == CuteColorTheme.COCOA) DisplayMode.DARK else DisplayMode.LIGHT
                                        )
                                    }
                                },
                                selectedPattern = settings.cutePattern,
                                onSelectPattern = { pat ->
                                    onUpdate { it.copy(cutePattern = pat) }
                                },
                                onReset = {
                                    onUpdate {
                                        it.copy(
                                            cuteColorTheme = CuteColorTheme.CREAM,
                                            cutePattern = CutePattern.DOTS,
                                            displayMode = DisplayMode.LIGHT
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
                "recording" -> {
                    Section("Chất lượng quay video (lưu máy)") {
                        QualitySettingsEditor(
                            quality = settings.recordQuality,
                            onChange = { q -> onUpdate { it.copy(recordQuality = q) } },
                            showKeyframe = false,
                            showAdaptive = false
                        )
                    }
                    Section("Vị trí lưu video") {
                        Text(
                            if (settings.recordingLocationUri.isBlank())
                                "Mặc định: /storage/emulated/0/Movies/NekoRecord"
                            else settings.recordingLocationUri,
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onPickRecordingLocation,
                                modifier = Modifier.weight(1f)
                            ) { Text("Chọn thư mục") }
                            if (settings.recordingLocationUri.isNotBlank()) {
                                OutlinedButton(
                                    onClick = { onUpdate { it.copy(recordingLocationUri = "") } },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Dùng mặc định") }
                            }
                        }
                    }
                }
                "streaming" -> {
                    Section("Cài đặt livestream") {
                        QualitySettingsEditor(
                            quality = settings.streamQuality,
                            onChange = { q -> onUpdate { it.copy(streamQuality = q) } },
                            showKeyframe = true,
                            showAdaptive = true
                        )
                    }
                }
                "youtube" -> {
                    Section(
                        "1. Đăng nhập Google",
                        "Mở trình duyệt để đăng nhập. App nhận kết quả qua localhost."
                    ) {
                        ListRow(
                            title = if (settings.ytRefreshToken.isBlank())
                                "Chưa kết nối" else "Đã kết nối Google",
                            leadingIcon = if (settings.ytRefreshToken.isBlank())
                                Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                            leadingTint = if (settings.ytRefreshToken.isBlank())
                                StatusWarnColor else StatusLiveColor
                        )
                        Button(
                            onClick = onSignInYouTube,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (settings.ytRefreshToken.isBlank()) "Đăng nhập Google"
                                else "Đăng nhập lại Google"
                            )
                        }
                    }

                    Section(
                        "2. Tự nhập file token",
                        "Chọn file token.json có refresh_token. File client_secret.json cũng được."
                    ) {
                        OutlinedButton(
                            onClick = onPickTokenFile,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Chọn file token") }
                        Spacer(Modifier.height(8.dp))
                        InfoText(
                            "Cách lấy: dùng Google OAuth Playground hoặc đăng nhập trên máy tính, " +
                                "tải file token JSON, rồi chọn ở đây."
                        )
                    }

                    Section("Nội dung buổi live") {
                        TextFieldRow("Tiêu đề", settings.ytTitle, { v ->
                            onUpdate { it.copy(ytTitle = v) }
                        })
                        Spacer(Modifier.height(12.dp))
                        TextFieldRow("Mô tả", settings.ytDescription, { v ->
                            onUpdate { it.copy(ytDescription = v) }
                        })
                        Spacer(Modifier.height(12.dp))
                        TextFieldRow(
                            "Tên stream key",
                            settings.ytStreamName,
                            { v -> onUpdate { it.copy(ytStreamName = v.trim()) } },
                            "NekoRecord tìm stream theo tên này"
                        )
                        Spacer(Modifier.height(16.dp))
                        FieldLabel("Quyền riêng tư")
                        Spacer(Modifier.height(8.dp))
                        ChipRow(
                            options = listOf(
                                "public" to "Công khai",
                                "unlisted" to "Không công khai",
                                "private" to "Riêng tư"
                            ),
                            selected = settings.ytPrivacy,
                            onSelect = { v -> onUpdate { it.copy(ytPrivacy = v) } }
                        )
                        Spacer(Modifier.height(16.dp))
                        FieldLabel("Độ phân giải & FPS")
                        Spacer(Modifier.height(8.dp))
                        InfoText(
                            "${settings.streamQuality.videoWidth} x ${settings.streamQuality.videoHeight} px, " +
                                "${settings.streamQuality.fps} fps. Sửa ở Cài đặt livestream."
                        )
                        Spacer(Modifier.height(8.dp))
                        SwitchRow(
                            "Auto-start",
                            "YouTube tự phát khi có dữ liệu",
                            settings.ytAutoStart
                        ) { v -> onUpdate { it.copy(ytAutoStart = v) } }
                        SwitchRow(
                            "Auto-stop",
                            "YouTube tự kết thúc khi hết dữ liệu",
                            settings.ytAutoStop
                        ) { v -> onUpdate { it.copy(ytAutoStop = v) } }
                    }
                }
                "update" -> {
                    Section("Tự động kiểm tra bản mới mỗi") {
                        ChipRow(
                            options = listOf(
                                3 to "3 ngày",
                                7 to "1 tuần",
                                14 to "2 tuần",
                                21 to "3 tuần"
                            ),
                            selected = settings.updateCheckIntervalDays,
                            onSelect = { d -> onUpdate { it.copy(updateCheckIntervalDays = d) } }
                        )
                    }
                    Section("Cập nhật ứng dụng") {
                        UpdateSectionContent(settings, onUpdate)
                    }
                }
                "floating" -> {
                    Section("Bóng nổi", "Bóng NekoRecord nổi trên màn hình.") {
                        SwitchRow(
                            "Bật bóng nổi",
                            "Menu gồm NekoRecord, Cài đặt, Bắt đầu; khi quay có Dừng, Tạm dừng, Che màn",
                            settings.floatingBallEnabled
                        ) { v -> onUpdate { it.copy(floatingBallEnabled = v) } }
                        Spacer(Modifier.height(8.dp))
                        FieldLabel("Kích thước bóng: ${settings.floatingBallSizePercent}%")
                        NekoSlider(
                            value = settings.floatingBallSizePercent.toFloat(),
                            onValueChange = { v ->
                                val p = (v / 5f).roundToInt() * 5
                                if (p != settings.floatingBallSizePercent) {
                                    onUpdate { it.copy(floatingBallSizePercent = p) }
                                }
                            },
                            valueRange = 50f..180f
                        )
                        Spacer(Modifier.height(8.dp))
                        InfoText(
                            "Chạm bóng để mở menu. Giữ và kéo để đổi vị trí. " +
                                "Bấm ✕ để thu menu lại. Bóng tự bật lại khi khởi động máy."
                        )
                    }
                }
                "screen" -> {
                    Section(
                        "Ảnh che màn hình",
                        "Khi bấm Che màn hoặc Tạm dừng trên bóng nổi, người xem chỉ thấy ảnh này."
                    ) {
                        CoverImagePicker()
                    }
                    val context = LocalContext.current
                    var dimmed by remember { mutableStateOf(tcuongdz.neko.record.power.ScreenDimmer.isDimmed) }
                    Section("Giảm sáng màn hình (dim)", "Bật/tắt và chỉnh mức giảm sáng. Hoạt động cả khi chưa live và đang live.") {
                        LaunchedEffect(settings.dimLevelPercent, settings.dimColor) {
                            tcuongdz.neko.record.power.ScreenDimmer.setLevel(settings.dimLevelPercent / 100f)
                            tcuongdz.neko.record.power.ScreenDimmer.setColor(settings.dimColor.color.toInt())
                        }
                        SwitchRow(
                            "Giảm sáng khi chuẩn bị live",
                            "Bật dim trong quá trình mở TikTok và chuẩn bị stream.",
                            settings.dimWhenPreparingLive
                        ) { v -> onUpdate { it.copy(dimWhenPreparingLive = v) } }
                        Spacer(Modifier.height(8.dp))
                        SwitchRow(
                            "Giảm sáng khi đang live",
                            "Giữ dim trong suốt thời gian live để tiết kiệm pin.",
                            settings.dimWhileLive
                        ) { v -> onUpdate { it.copy(dimWhileLive = v) } }
                        Spacer(Modifier.height(8.dp))
                        FieldLabel("Màu dim")
                        ChipRow(
                            options = tcuongdz.neko.record.data.DimColor.values().map { it to it.label },
                            selected = settings.dimColor,
                            onSelect = { c -> onUpdate { it.copy(dimColor = c) } }
                        )
                        Spacer(Modifier.height(8.dp))
                        NumberRow("Mức giảm sáng (%)", settings.dimLevelPercent) { v ->
                            val p = v.coerceIn(50, 98)
                            onUpdate { it.copy(dimLevelPercent = p) }
                            tcuongdz.neko.record.power.ScreenDimmer.setLevel(p / 100f)
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                dimmed = tcuongdz.neko.record.power.ScreenDimmer.toggle(context)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text(if (dimmed) "Tắt giảm sáng" else "Bật giảm sáng ngay") }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val i = Intent(SystemSettings.ACTION_ACCESSIBILITY_SETTINGS)
                                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(i)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Mở cài đặt Trợ năng (phím tắt giảm sáng)") }
                        Spacer(Modifier.height(8.dp))
                        InfoText(
                            "Giảm sáng giúp tiết kiệm pin và hạn chế ánh sáng màn hình. Khi đã giảm sáng, chỉnh mức/màu ở trên áp dụng ngay. Dùng phím Giảm âm lượng 3 lần nhanh để bật/tắt (cần bật NekoRecord trong Trợ năng)."
                        )
                    }
                }
                "advanced" -> {
                    val context = LocalContext.current
                    val coroutineScope = rememberCoroutineScope()
                    Section(
                        "ADB (dùng để restart máy)",
                        "NekoRecord kết nối tới adb của chính máy này. Sau khi ghép đôi, chỉ cần bấm Bắt đầu. ADB dùng cho restart máy sau live."
                    ) {
                        var adbTick by remember { mutableStateOf(0) }
                        val connected = remember(adbTick) { NekoAdb.isConnected() }
                        InfoText(
                            if (connected) "Đã kết nối ADB."
                            else "Chưa kết nối ADB. Ghép đôi xong thì bấm Bắt đầu kết nối ADB."
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                coroutineScope.launch {
                                    val ok = NekoAdb.autoConnect(context, 8_000)
                                    adbTick++
                                    android.widget.Toast.makeText(
                                        context,
                                        if (ok) "Đã kết nối ADB" else "Chưa kết nối được. Bật Gỡ lỗi qua mạng không dây và ghép đôi trước",
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Bắt đầu kết nối ADB") }
                        if (connected) {
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { NekoAdb.disconnect(); adbTick++ },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Ngắt kết nối ADB") }
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                val intent = Intent("com.android.settings.APPLICATION_DEVELOPMENT_SETTINGS")
                                runCatching { context.startActivity(intent) }
                                    .onFailure {
                                        runCatching {
                                            context.startActivity(Intent(SystemSettings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                                        }.onFailure {
                                            runCatching { context.startActivity(Intent(SystemSettings.ACTION_SETTINGS)) }
                                        }
                                    }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Mở Tùy chọn nhà phát triển") }
                    }
                    Section(
                        "1. Wireless debugging (khuyên dùng)",
                        "NekoRecord tự tìm cổng ghép đôi. Bạn chỉ nhập mã 6 số."
                    ) {
                        Button(
                            onClick = onAdbPairAuto,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Ghép đôi tự động") }
                        Spacer(Modifier.height(8.dp))
                        InfoText(
                            "Bấm nút trên, rồi mở Tùy chọn nhà phát triển > Gỡ lỗi qua mạng không dây > " +
                                "Ghép đôi thiết bị bằng mã ghép đôi. NekoRecord hiện thông báo, bạn bấm Trả lời " +
                                "và nhập mã 6 số đang hiện trên màn hình. Không cần nhập cổng."
                        )
                        Spacer(Modifier.height(12.dp))
                        var manual by rememberSaveable { mutableStateOf(false) }
                        TextButton(onClick = { manual = !manual }) {
                            Text(if (manual) "Ẩn nhập tay" else "Nhập tay (nếu tự động không thấy cổng)")
                        }
                        if (manual) {
                            var port by rememberSaveable { mutableStateOf("") }
                            var code by rememberSaveable { mutableStateOf("") }
                            OutlinedTextField(
                                value = port,
                                onValueChange = { port = it.filter(Char::isDigit) },
                                label = { Text("Cổng ghép đôi") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = code,
                                onValueChange = { code = it.filter(Char::isDigit) },
                                label = { Text("Mã ghép đôi 6 số") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    val p = port.toIntOrNull()
                                    if (p == null || code.isBlank()) {
                                        android.widget.Toast.makeText(context, "Nhập đủ cổng và mã", android.widget.Toast.LENGTH_SHORT).show()
                                    } else {
                                        onAdbPairWireless(p, code)
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Ghép đôi") }
                        }
                        Spacer(Modifier.height(8.dp))
                        InfoText(
                            "Chỉ cần ghép đôi một lần. Sau đó NekoRecord tự tìm lại kết nối mỗi khi cần, miễn là Gỡ lỗi qua mạng không dây vẫn bật."
                        )
                    }
                    Section(
                        "2. ADB cổ điển (qua máy tính, một lần)",
                        "Nối điện thoại với máy tính bằng cáp, bật USB debugging, rồi chạy `adb tcpip 5555` trên máy tính. Sau đó rút cáp, điện thoại vẫn giữ kết nối qua mạng."
                    ) {
                        TextFieldRow("Host", settings.adbHost, { v -> onUpdate { it.copy(adbHost = v) } })
                        Spacer(Modifier.height(12.dp))
                        TextFieldRow(
                            "Port",
                            settings.adbPort.toString(),
                            { v -> onUpdate { it.copy(adbPort = v.toIntOrNull() ?: it.adbPort) } }
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { onAdbConnect(settings.adbHost, settings.adbPort) },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Kết nối") }
                    }
                    Section("Kiểm tra kết nối") {
                        OutlinedButton(
                            onClick = onAdbTest,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Thử lệnh ADB") }
                    }
                }
            }
        }
    }
    }

}

@Composable
private fun QualitySettingsEditor(
    quality: QualitySettings,
    onChange: (QualitySettings) -> Unit,
    showKeyframe: Boolean,
    showAdaptive: Boolean
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    // Read the real window size and ratio, and again after a rotation.
    val display = remember(context, configuration) { DisplayInfoReader.read(context) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FieldLabel("Chế độ quay")
        ChipRow(
            options = listOf(
                Orientation.PORTRAIT to "Quay dọc",
                Orientation.LANDSCAPE to "Quay ngang"
            ),
            selected = quality.orientation,
            // Keep a preset in the same place and only turn the frame.
            onSelect = { o ->
                if (quality.orientation != o) {
                    onChange(quality.copy(orientation = o).fittedTo(display.aspectRatio))
                }
            }
        )
        Spacer(Modifier.height(6.dp))
        FieldLabel("Độ phân giải có sẵn")
        // Each level keeps its short side and takes the long side from the phone ratio.
        val levels = listOf(
            "360p" to 360,
            "480p" to 480,
            "720p" to 720,
            "1080p" to 1080,
            "1440p" to 1440,
            "2160p" to 2160
        )
        val presets = levels.map { (label, short) ->
            label to quality.copy(videoWidth = short, videoHeight = short).fittedTo(display.aspectRatio)
        }
        val currentPreset = presets.firstOrNull { (_, q) ->
            q.videoWidth == quality.videoWidth && q.videoHeight == quality.videoHeight
        }?.first ?: "custom"
        ChipRow(
            options = presets.map { it.first to it.first } + ("custom" to "Tự nhập"),
            selected = currentPreset,
            onSelect = { key ->
                presets.firstOrNull { it.first == key }?.let { (_, q) -> onChange(q) }
            }
        )
        InfoText(
            "Mức có sẵn theo tỉ lệ màn hình máy: mỗi mức giữ cạnh ngắn " +
                "(360p = 360 px) và kéo cạnh dài cho vừa tỉ lệ."
        )
        val ratioLabel = display.aspectRatioStandard ?: display.aspectRatioExact
        val orientationLabel = when (display.orientation) {
            ScreenOrientation.PORTRAIT -> "dọc"
            ScreenOrientation.LANDSCAPE -> "ngang"
            else -> "không rõ"
        }
        InfoText(
            "Màn hình máy: ${display.widthPx} x ${display.heightPx} px · $ratioLabel · " +
                "${display.refreshRateHz.roundToInt()} Hz · $orientationLabel"
        )
        OutlinedButton(
            onClick = { onChange(quality.fittedTo(display.aspectRatio)) },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Dùng tỉ lệ máy (giữ mức chất lượng)") }
        NumberRow("Độ rộng (px)", quality.videoWidth) { v ->
            onChange(quality.copy(videoWidth = v.coerceIn(160, 4096)))
        }
        NumberRow("Độ cao (px)", quality.videoHeight) { v ->
            onChange(quality.copy(videoHeight = v.coerceIn(160, 4096)))
        }
        InfoText("Tổng: ${quality.videoWidth} x ${quality.videoHeight} px.")
        NumberRow("FPS", quality.fps) { v -> onChange(quality.copy(fps = v.coerceIn(10, 60))) }
        NumberRow("Bitrate (kbps)", quality.bitrateKbps) { v ->
            onChange(quality.copy(bitrateKbps = v.coerceIn(300, 20000)))
        }
        if (showKeyframe) {
            NumberRow("Keyframe (giây)", quality.keyframeSeconds) { v ->
                onChange(quality.copy(keyframeSeconds = v.coerceIn(1, 10)))
            }
        }
        Spacer(Modifier.height(10.dp))
        SectionHeader("Âm thanh")
        ChipRow(
            options = listOf(
                AudioSource.SYSTEM_AND_MIC to "Hệ thống + Micro",
                AudioSource.INTERNAL to "Hệ thống",
                AudioSource.MIC to "Micro",
                AudioSource.NONE to "Không có"
            ),
            selected = quality.audioSource,
            onSelect = { src -> onChange(quality.copy(audioSource = src)) }
        )
        if (showAdaptive) {
            SwitchRow(
                "Auto bitrate",
                "Tự giảm/tăng bitrate theo mạng",
                quality.adaptiveBitrate
            ) { v -> onChange(quality.copy(adaptiveBitrate = v)) }
            if (quality.adaptiveBitrate) {
                NumberRow("Bitrate nhỏ nhất", quality.minBitrateKbps) { v ->
                    onChange(quality.copy(minBitrateKbps = v.coerceIn(200, 20000)))
                }
                NumberRow("Bitrate lớn nhất", quality.maxBitrateKbps) { v ->
                    onChange(quality.copy(maxBitrateKbps = v.coerceIn(500, 40000)))
                }
            }
        }
    }
}

private fun settingsSectionTitle(section: String?): String = when (section) {
    "appearance" -> "Giao diện"
    "recording" -> "Chức năng quay video"
    "streaming" -> "Cài đặt livestream"
    "youtube" -> "YouTube"
    "update" -> "Cập nhật ứng dụng"
    "floating" -> "Bóng nổi"
    "screen" -> "Màn hình"
    "advanced" -> "Nâng cao"
    else -> "Cài đặt"
}

val LocalTutorialTargets = compositionLocalOf<MutableMap<String, Rect>> { mutableMapOf() }

// Glide the highlight from the previous target to the next one.
@Composable
private fun animatedRect(target: Rect?, key: Any?): Rect? {
    val progress = remember { Animatable(1f) }
    var previous by remember { mutableStateOf<Rect?>(null) }
    var start by remember { mutableStateOf<Rect?>(null) }
    val latest by rememberUpdatedState(target)

    LaunchedEffect(key, target != null) {
        val next = latest ?: return@LaunchedEffect
        start = previous
        previous = next
        if (start != null && start != next) {
            progress.snapTo(0f)
            progress.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        }
    }

    val to = target ?: return null
    val from = start
    val p = progress.value
    return if (from == null || p >= 1f) to else Rect(
        from.left + (to.left - from.left) * p,
        from.top + (to.top - from.top) * p,
        from.right + (to.right - from.right) * p,
        from.bottom + (to.bottom - from.bottom) * p
    )
}

private data class TutorialStep(
    val targetKey: String,
    val title: String,
    val text: String,
    val tab: Int? = null
)

@Composable
private fun CoachMarkCard(
    step: TutorialStep,
    index: Int,
    total: Int,
    onBack: () -> Unit,
    onSkip: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.widthIn(max = 300.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "Bước ${index + 1}/$total",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(step.title, style = MaterialTheme.typography.titleSmall)
            Text(step.text, style = MaterialTheme.typography.bodySmall)
            val bar by animateFloatAsState(
                targetValue = (index + 1f) / total,
                animationSpec = tween(280, easing = FastOutSlowInEasing),
                label = "tutorialProgress"
            )
            LinearProgressIndicator(
                progress = { bar },
                modifier = Modifier.fillMaxWidth().height(3.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)
            ) {
                TextButton(onClick = onSkip, contentPadding = PaddingValues(horizontal = 8.dp)) {
                    Text("Bỏ qua", style = MaterialTheme.typography.labelMedium)
                }
                if (index > 0) {
                    OutlinedButton(
                        onClick = onBack,
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Text("Quay lại", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Button(
                    onClick = onNext,
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Text(
                        if (index >= total - 1) "Xong" else "Tiếp",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun TutorialDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hướng dẫn sử dụng NekoRecord") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("1. Theo dõi: nhập tài khoản TikTok, chu kỳ kiểm tra, quyền cần thiết.")
                Text("2. Phát: chọn cách phát (quay màn hình, RTMP riêng, YouTube).")
                Text("3. Kết thúc: cách biết live đã hết và restart máy.")
                Text("4. Log: xem log hoạt động.")
                Text("5. Cài đặt: chất lượng, YouTube, vị trí lưu video, bóng nổi.")
                Text("YouTube: đăng nhập Google hoặc chọn file token có refresh_token.")
                Text("Bắt đầu theo dõi: cấp quyền quay màn hình, app sẽ tự mở TikTok khi live.")
                Text("Khi live kết thúc, video được copy vào thư mục đã chọn (mặc định Movies/NekoRecord).")
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Đã hiểu") }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Bỏ qua") }
        }
    )
}

@Composable
private fun CoverImagePicker() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var version by remember { mutableStateOf(0) }
    val preview = remember(version) {
        tcuongdz.neko.record.capture.CoverImage.render(context, 270, 480).asImageBitmap()
    }
    val hasCustom = remember(version) { tcuongdz.neko.record.capture.CoverImage.exists(context) }
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                tcuongdz.neko.record.capture.CoverImage.save(context, uri)
            }
            if (ok) version++
            else android.widget.Toast.makeText(context, "Không đọc được ảnh", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    androidx.compose.foundation.Image(
        bitmap = preview,
        contentDescription = "Ảnh che màn hình hiện tại",
        modifier = Modifier.fillMaxWidth().height(200.dp)
    )
    Spacer(Modifier.height(8.dp))
    Button(onClick = { picker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
        Text("Chọn ảnh")
    }
    if (hasCustom) {
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                tcuongdz.neko.record.capture.CoverImage.delete(context)
                version++
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Dùng ảnh mặc định") }
    }
}


@Composable
private fun GlassSceneIf(
    enabled: Boolean,
    backdrops: GlassBackdrops,
    content: @Composable () -> Unit
) {
    if (enabled) GlassScene(backdrops, content = content) else content()
}


/** Language choice: follow the phone, or pick one of the 130+ world languages. */
@Composable
internal fun LanguageSection(
    settings: Settings,
    onUpdate: ((Settings) -> Settings) -> Unit
) {
    val languages = remember { tcuongdz.neko.record.i18n.Translator.languages() }
    val current = remember(settings.language) {
        if (settings.language == "system") null
        else tcuongdz.neko.record.i18n.Translator.language(settings.language)
    }
    var open by remember { mutableStateOf(false) }
    Section("Ngôn ngữ", "130+ ngôn ngữ: chọn ngôn ngữ, app tự dịch khi có mạng.") {
        val shape = RoundedCornerShape(14.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
                .clickable { open = true }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                current?.flag ?: "🌐",
                fontSize = 22.sp,
                modifier = Modifier.width(34.dp)
            )
            Column(Modifier.weight(1f)) {
                Text(
                    current?.native ?: Translator.tr("Theo hệ thống"),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    current?.let { it.english + if (it.vietnamese.isNotBlank()) " · " + it.vietnamese else "" }
                        ?: "English · Tiếng Việt",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                Translator.tr("Đổi ngôn ngữ"),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge
            )
        }
        InfoText("Chữ đã viết sẵn bản dịch thì dùng ngay, không cần mạng. Chữ còn thiếu sẽ dịch tự động khi có mạng và lưu lại. Thông báo và nhật ký giữ nguyên tiếng gốc.")
    }
    if (open) {
        LanguagePickerDialog(
            current = settings.language,
            languages = languages,
            onPick = { code ->
                onUpdate { it.copy(language = code) }
                open = false
            },
            onClose = { open = false }
        )
    }
}

/** Search and pick a language, like the picker on the Neko Archive website. */
@Composable
private fun LanguagePickerDialog(
    current: String,
    languages: List<tcuongdz.neko.record.i18n.WorldLanguage>,
    onPick: (String) -> Unit,
    onClose: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = remember(query, languages) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) languages
        else languages.filter {
            it.native.lowercase().contains(q) ||
                it.english.lowercase().contains(q) ||
                it.vietnamese.lowercase().contains(q) ||
                it.code.lowercase().contains(q)
        }
    }
    Dialog(onDismissRequest = onClose) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            tonalElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 600.dp)
        ) {
            Column(Modifier.padding(14.dp)) {
                Text(
                    Translator.tr("Đổi ngôn ngữ"),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(Translator.tr("Tìm ngôn ngữ")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                if (shown.isEmpty()) {
                    Text(
                        Translator.tr("Không tìm thấy ngôn ngữ"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                } else {
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 450.dp)) {
                        item(key = "system") {
                            LanguageRow(
                                flag = "🌐",
                                title = Translator.tr("Theo hệ thống"),
                                subtitle = "English · Tiếng Việt",
                                selected = current == "system",
                                onClick = { onPick("system") }
                            )
                        }
                        items(shown, key = { it.code }) { lang ->
                            LanguageRow(
                                flag = lang.flag,
                                title = lang.native,
                                subtitle = lang.english +
                                    if (lang.vietnamese.isNotBlank()) " · " + lang.vietnamese else "",
                                selected = current == lang.code,
                                onClick = { onPick(lang.code) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageRow(
    flag: String,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(flag, fontSize = 20.sp, modifier = Modifier.width(34.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
