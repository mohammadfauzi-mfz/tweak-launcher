package com.fauzi.tweaklauncher

import androidx.compose.animation.togetherWith
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(vm: MainVm) {
    val cfg = vm.cfg
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            vm.refreshStats()
            delay(5000)
        }
    }
    val hctx = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(cfg.ecoAlert, cfg.sessAlert) {
        if (cfg.ecoAlert && Mkt.due(hctx).first) Mkt.refreshEco(hctx)
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { Alerts.reschedule(hctx) }
    }
    val scroll = rememberScrollState()
    val canUp = remember { booleanArrayOf(false) }
    val canDown = remember { booleanArrayOf(false) }
    val sections = Layout.parse(cfg.homeSections).filter { it.second }.map { it.first }

    Column(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { vm.runGesture(cfg.gDouble) },
                    onLongPress = { vm.runGesture(cfg.gLong) }
                )
            }
            .swipes(
                onStart = { canUp[0] = scroll.canScrollForward; canDown[0] = scroll.canScrollBackward },
                onEnd = { d, _ ->
                    if (vm.homePage == 1) return@swipes // halaman Pasar punya gulir sendiri
                    if (kotlin.math.abs(d.y) > kotlin.math.abs(d.x) * 1.5f) {
                        if (d.y < -140f && !canUp[0]) vm.runGesture(cfg.gSwipeUp)
                        else if (d.y > 140f && !canDown[0]) vm.runGesture(cfg.gSwipeDown)
                    }
                }
            )
    ) {
        val showMkt = vm.homePage == 1 && cfg.uiMode == "modern" && cfg.mktOn
        androidx.compose.animation.AnimatedContent(
            targetState = showMkt,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                val toMkt = targetState
                val e = androidx.compose.animation.core.FastOutSlowInEasing
                (androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(320, easing = e)) { w -> if (toMkt) -w / 3 else w / 3 } +
                    androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(320))) togetherWith
                    (androidx.compose.animation.slideOutHorizontally(androidx.compose.animation.core.tween(320, easing = e)) { w -> if (toMkt) w / 3 else -w / 3 } +
                        androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(180)))
            },
            label = "homepage"
        ) { mktPage ->
        if (mktPage) Box(Modifier.fillMaxSize()) { MarketPage(vm) { vm.homePage = 0 } } else Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            sections.forEach { s ->
                when (s) {
                    "clock" -> if (vm.hudOn) HudHeader(vm, now) else ClockBlock(vm, now)
                    "profile" -> ProfileCard(vm)
                    "stats" -> if (vm.hudOn) HudStats(vm) else StatsCard(vm)
                    "fx" -> if (cfg.fxOn && cfg.uiMode == "modern") FxWidget(vm)
                    "music" -> if (cfg.musicWidget && cfg.uiMode == "modern") MusicWidget(vm)
                    "apps" -> AppsGrid(vm)
                    "widgets" -> WidgetsBlock(vm)
                }
            }
        }
        }
        if (cfg.dockOn) Dock(vm)
    }
}

@Composable
fun ClockBlock(vm: MainVm, now: Long) {
    val cfg = vm.cfg
    if (cfg.clockStyle == "hidden") return
    val loc = Locale("id", "ID")
    val time = SimpleDateFormat(if (cfg.clock24) "HH:mm" else "h:mm a", loc).format(Date(now))
    val date = SimpleDateFormat("EEEE, d MMMM", loc).format(Date(now))
    val big = cfg.clockStyle == "large"
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
        Column {
            if (Pal.cyber) Text(
                time, color = Pal.accent, fontSize = if (big) 60.sp else 34.sp, fontWeight = FontWeight.Bold,
                style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Pal.accent2, androidx.compose.ui.geometry.Offset(5f, 4f), 0f), letterSpacing = 2.sp)
            ) else Text(time, color = Pal.text, fontSize = if (big) 60.sp else 34.sp, fontWeight = FontWeight.Light)
            if (cfg.showDate) Text(date, color = Pal.sub, fontSize = 14.sp)
        }
        Row(
            Modifier
                .height(32.dp)
                .clip(Pal.pill)
                .background(Pal.card)
                .border(1.dp, if (Pal.cyber) Pal.accent else Pal.line, Pal.pill)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(Modifier.size(8.dp).clip(Pal.pill).background(Pal.accent))
            Text("Mode ${vm.profile.label}", color = Pal.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun ProfileCard(vm: MainVm) {
    val profiles = vm.profiles
    val current = vm.profile
    val many = profiles.size > 3
    val ready = vm.shizuku == ShizukuState.READY
    val needPerm = vm.shizuku == ShizukuState.NEED_PERM
    FoldCard("home_profile", "Profil performa", "Mode ${current.label}") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Status Shizuku", color = Pal.sub, fontSize = 12.sp)
            if (ready) {
                Text("Shizuku aktif", color = Green, fontSize = 12.sp)
            } else if (Sec.canWriteSecure()) {
                Text("Mode mandiri aktif", color = Green, fontSize = 12.sp)
            } else {
                // Ketuk untuk membuka Shizuku (atau meminta izin jika Shizuku sudah jalan).
                Text(
                    if (needPerm) "Beri izin Shizuku" else "Shizuku mati",
                    color = Red,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { if (needPerm) vm.requestPerm() else vm.openShizuku() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(CircleShape)
                .background(Pal.inset)
                .padding(4.dp)
                .then(if (many) Modifier.horizontalScroll(rememberScrollState()) else Modifier),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            profiles.forEach { p ->
                Pill(
                    p.label,
                    p.id == current.id,
                    (if (many) Modifier.widthIn(min = 88.dp) else Modifier.weight(1f)).height(44.dp)
                ) {
                    if (!vm.busy) vm.setProfile(p.id)
                }
            }
        }
        Text(if (vm.busy) "Menerapkan profil..." else current.desc(), color = Pal.soft, fontSize = 13.sp)
    }
}

@Composable
fun StatsCard(vm: MainVm) {
    val st = vm.stats
    FoldCard("home_stats", "Status HP", "RAM ${st.ramText} · Baterai ${st.battery}%") {
        StatsBody(st, vm.cfg.statStyle)
    }
}

@Composable
fun AppsGrid(vm: MainVm, fold: Boolean = true) {
    val cols = vm.cfg.homeCols.coerceIn(3, 6)
    val sl = vm.sleeping
    val (open0, toggle) = rememberFold("home_apps", true)
    val open = open0 || !fold
    // Tekan lama lalu seret untuk mengubah urutan; tekan lama tanpa menggeser membuka menu.
    val rects = remember { HashMap<String, androidx.compose.ui.geometry.Rect>() }
    val dragKey = remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val dragOff = remember { androidx.compose.runtime.mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val target = remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (fold) FoldHeader("Aplikasi", "${vm.homeEntries.size} item", open, toggle)
        if (open) vm.homeEntries.chunked(cols).forEach { row ->
            Row(Modifier.fillMaxWidth()) {
                row.forEach { e ->
                    val key = when (e) {
                        is HomeEntry.A -> "app:" + e.app.pkg
                        is HomeEntry.F -> "folder:" + e.name
                    }
                    val isDrag = dragKey.value == key
                    val isTarget = dragKey.value != null && !isDrag && target.value == key
                    Box(
                        Modifier
                            .weight(1f)
                            .zIndex(if (isDrag) 1f else 0f)
                            .onGloballyPositioned { rects[key] = it.boundsInRoot() }
                            .pointerInput(key) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                    val r = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                        var res: PressEnd? = null
                                        while (res == null) {
                                            val ev = awaitPointerEvent()
                                            val ch = ev.changes.firstOrNull { it.id == down.id }
                                            res = if (ch == null) PressEnd(null)
                                            else if (!ch.pressed) PressEnd(ch)
                                            else if ((ch.position - down.position).getDistance() > viewConfiguration.touchSlop) PressEnd(null)
                                            else null
                                        }
                                        res
                                    }
                                    if (r != null) {
                                        // Dilepas (atau dibatalkan) sebelum tekan lama: ketukan biasa membuka aplikasi/folder.
                                        val up = r.up
                                        if (up != null) {
                                            up.consume()
                                            when (e) {
                                                is HomeEntry.A -> vm.launchApp(e.app.pkg)
                                                is HomeEntry.F -> vm.openFolder = e.name
                                            }
                                        }
                                        return@awaitEachGesture
                                    }
                                    // Tekan lama: mulai seret.
                                    haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                                    dragKey.value = key
                                    dragOff.value = androidx.compose.ui.geometry.Offset.Zero
                                    target.value = null
                                    var moved = 0f
                                    while (true) {
                                        val ev = awaitPointerEvent()
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (!ch.pressed) { ch.consume(); break }
                                        val d = ch.position - ch.previousPosition
                                        ch.consume()
                                        dragOff.value = dragOff.value + d
                                        moved += kotlin.math.abs(d.x) + kotlin.math.abs(d.y)
                                        val c = rects[key]?.center?.plus(dragOff.value)
                                        target.value = if (c == null) null else rects.entries.firstOrNull { it.value.contains(c) }?.key
                                    }
                                    val t = target.value
                                    if (moved < 24f) {
                                        // Tekan lama tanpa menggeser: buka menu.
                                        when (e) {
                                            is HomeEntry.A -> vm.menuApp = e.app
                                            is HomeEntry.F -> vm.openFolder = e.name
                                        }
                                    } else if (t != null && t != key) vm.moveHomeEntry(key, t)
                                    dragKey.value = null
                                    target.value = null
                                    dragOff.value = androidx.compose.ui.geometry.Offset.Zero
                                }
                            }
                            .graphicsLayer {
                                if (isDrag) {
                                    translationX = dragOff.value.x
                                    translationY = dragOff.value.y
                                    scaleX = 1.12f
                                    scaleY = 1.12f
                                    alpha = 0.9f
                                }
                            }
                            .then(if (isTarget) Modifier.border(2.dp, Pal.accent, RoundedCornerShape(14.dp)) else Modifier)
                    ) {
                        when (e) {
                            is HomeEntry.A -> AppTile(e.app, Modifier.fillMaxWidth(), vm, e.app.pkg in sl, plain = true)
                            is HomeEntry.F -> FolderTile(e.name, e.apps, Modifier.fillMaxWidth(), vm, plain = true)
                        }
                    }
                }
                repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
fun WidgetsBlock(vm: MainVm, fold: Boolean = true) {
    val ids = vm.widgetIds
    val (open0, toggle) = rememberFold("home_widgets", true)
    val open = open0 || !fold
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (fold) FoldHeader("Widget", "${ids.size} widget", open, toggle)
        if (open) ids.forEach { id -> WidgetView(id) }
        if (open && ids.isEmpty()) {
            ActionButton("Tambah widget", Modifier.fillMaxWidth()) { vm.showWidgetPicker = true }
        }
    }
}

@Composable
fun Dock(vm: MainVm) {
    val apps = vm.dockApps
    if (apps.isEmpty()) return
    Row(
        Modifier
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .fillMaxWidth()
            .clip(Pal.shape)
            .background(Pal.card)
            .border(1.dp, Pal.line, Pal.shape)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        apps.forEach { a ->
            Box(Modifier.clickable { vm.launchApp(a.pkg) }.padding(4.dp)) {
                AppIcon(a, vm.cfg.iconSize.dp)
            }
        }
    }
}

private class PressEnd(val up: androidx.compose.ui.input.pointer.PointerInputChange?)
