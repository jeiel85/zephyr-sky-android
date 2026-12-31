package com.jeiel.zephyr_sky.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeiel.zephyr_sky.Sky
import com.jeiel.zephyr_sky.weather.Forecast
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import com.jeiel.zephyr_sky.weather.Say as Words

class HomeActions(
    val onPlaces: () -> Unit = {}, val onSettings: () -> Unit = {}, val onRefresh: () -> Unit = {}, val onShare: () -> Unit = {},
    val onVeil: (Float) -> Unit = {}, val onGo: () -> Unit = {}, val onBack: () -> Unit = {},
)

/** 첫 화면. 풍경은 뒤에 따로 깔려 있고 여기서는 글씨와 손짓만 다룬다. */
@Composable
fun HomeScreen(sky: Sky, dial: Dial, act: HomeActions, hidden: Boolean = false) {
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var away by remember { mutableFloatStateOf(0f) }
    var width by remember { mutableIntStateOf(1) }
    var height by remember { mutableIntStateOf(1) }
    val shown by animateFloatAsState(if (hidden) 0f else 1f, tween(220), label = "글씨")
    val f = sky.forecast
    if (f != null) SideEffect { dial.range = f.from..f.to }
    LaunchedEffect(list) {
        snapshotFlow { if (list.firstVisibleItemIndex > 0) 1f else (list.firstVisibleItemScrollOffset / (height * 0.45f)).coerceIn(0f, 1f) }.collect { away = it; act.onVeil(it) }
    }
    var holding by remember { mutableStateOf<Job?>(null) }
    val turn = rememberDraggableState { dx -> dial.move((-dx / width * SPAN * Forecast.HOUR).toLong()) }
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(); val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // 글씨가 서도록 위아래를 살짝 누른다. 풍경이 물러나면 함께 사라진다.
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - away }.background(Brush.verticalGradient(0f to Color(0x47203350), 0.42f to Color(0x00203350), 0.62f to Color(0x000B1624), 1f to Color(0x8A0B1624))))
    // 장소·설정이 올라와 있으면 글씨가 겹치지 않게 숨긴다.
    LazyColumn(Modifier.fillMaxSize().graphicsLayer { alpha = shown }.onSizeChanged { width = it.width; height = it.height }, list, horizontalAlignment = Alignment.CenterHorizontally) {
        item("sky") {
            Column(
                Modifier.fillParentMaxSize()
                    .draggable(
                        turn, Orientation.Horizontal, enabled = f != null,
                        onDragStarted = { holding = scope.launch { dial.hold { awaitCancellation() } } },
                        // 잡고 있던 것을 먼저 놓아야 미끄러질 수 있다.
                        onDragStopped = { v -> scope.launch { holding?.cancelAndJoin(); dial.fling(-v / width * SPAN * Forecast.HOUR) } },
                    )
                    .padding(top = top, bottom = bottom),
            ) {
                Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClickLabel = "장소 바꾸기", onClick = act.onPlaces).padding(horizontal = 12.dp, vertical = 10.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                        Say(sky.place.name, size = 20.sp, bold = true, lift = true, lines = 1, modifier = Modifier.widthIn(max = 220.dp))
                        androidx.compose.foundation.Canvas(Modifier.padding(top = 3.dp).height(7.dp).widthIn(12.dp, 12.dp)) { line(0f, 0f, 0.5f, 1f, 1f, 0f) }
                    }
                    Spacer(Modifier.weight(1f))
                    if (f != null) Mark("이 하늘 보내기", act.onShare) { line(0.5f, 0.66f, 0.5f, 0.06f); line(0.26f, 0.28f, 0.5f, 0.05f, 0.74f, 0.28f); line(0.14f, 0.5f, 0.14f, 0.92f, 0.86f, 0.92f, 0.86f, 0.5f) }
                    Mark("설정", act.onSettings) { line(0.08f, 0.22f, 0.92f, 0.22f); line(0.08f, 0.5f, 0.92f, 0.5f); line(0.08f, 0.78f, 0.92f, 0.78f); listOf(0.68f to 0.22f, 0.32f to 0.5f, 0.62f to 0.78f).forEach { (x, y) -> drawCircle(Look.Ink, 3.dp.toPx(), androidx.compose.ui.geometry.Offset(x * size.width, y * size.height)) } }
                }
                if (f == null) Waiting(sky, act) else {
                    Now(sky, f, dial)
                    Spacer(Modifier.weight(1f))
                    Bar(dial, f, onHome = { scope.launch { dial.home() } }, onPlay = { scope.launch { if (dial.playing) dial.home() else dial.play() } })
                    Ribbon(f, dial, sky.settings.fahrenheit)
                    Box(Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "자세히 보기") { scope.launch { list.animateScrollToItem(1) } }.padding(top = 2.dp, bottom = 10.dp).height(30.dp), Alignment.Center) {
                        androidx.compose.foundation.Canvas(Modifier.height(7.dp).widthIn(22.dp, 22.dp).semantics { contentDescription = "자세히 보기" }) { line(0f, 1f, 0.5f, 0f, 1f, 1f, color = Look.Soft) }
                    }
                }
            }
        }
        if (f != null) details(sky, f, dial, act, bottom) { at -> scope.launch { launch { list.animateScrollToItem(0) }; dial.go(at, 1600) } }
    }
}

@Composable
private fun Waiting(sky: Sky, act: HomeActions) = Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp), Arrangement.spacedBy(14.dp)) {
    Say(sky.problem ?: "${sky.place.name}의 하늘을 받고 있어요", size = 18.sp, lift = true)
    if (sky.problem != null) Pill("다시 받기", act.onRefresh)
}

@Composable
fun Pill(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, strong: Boolean = false) = Box(
    modifier.clip(RoundedCornerShape(24.dp)).background(if (strong) Color(0xF2FFFFFF) else Look.Glass).clickable(role = Role.Button, onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp), Alignment.Center,
) { Say(text, size = 14.sp, bold = true, color = if (strong) Color(0xFF17273B) else Look.Ink) }

@Composable
private fun Now(sky: Sky, f: Forecast, dial: Dial) {
    val at = dial.at; val m = f.at(at); val day = f.day(at); val far = sky.settings.fahrenheit
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
        Text(
            Words.degree(m.temp, far), Modifier.semantics { contentDescription = "기온 ${Words.degree(m.temp, far)}" },
            style = TextStyle(Look.Ink, 112.sp, FontWeight.Light, fontFamily = Look.Digits, letterSpacing = (-4).sp, lineHeight = 118.sp, shadow = Look.Lift),
        )
        // 시간을 돌리는 동안에는 문장이 깜빡이지 않게 날씨 이름만 바꾼다.
        val word = if (dial.turning) m.kind.word else Words.headline(f, at, far)
        AnimatedContent(word, transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(160)) }, label = "문장") { Say(it, size = 21.sp, bold = true, lift = true) }
        Spacer(Modifier.height(6.dp))
        Say("체감 ${Words.degree(m.feels, far)}   최고 ${Words.degree(day.high, far)}   최저 ${Words.degree(day.low, far)}", size = 15.sp, color = Look.Soft, lift = true)
        if (sky.problem != null) Say(sky.problem, Modifier.padding(top = 8.dp), size = 13.sp, color = Look.Warm, lift = true)
    }
}

@Composable
private fun Bar(dial: Dial, f: Forecast, onHome: () -> Unit, onPlay: () -> Unit) = Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp).height(48.dp)) {
    AnimatedVisibility(!dial.live && !dial.playing, Modifier.align(Alignment.CenterStart), enter = fadeIn(), exit = fadeOut()) { Pill("지금으로", onHome) }
    Say(if (dial.live) "지금" else label(dial.at, dial.now, f), Modifier.align(Alignment.Center), size = 16.sp, bold = true, lift = true)
    Mark(if (dial.playing) "멈추기" else "하루 돌려 보기", onPlay, Modifier.align(Alignment.CenterEnd)) {
        if (dial.playing) { line(0.3f, 0.18f, 0.3f, 0.82f, width = 3.4f); line(0.7f, 0.18f, 0.7f, 0.82f, width = 3.4f) }
        else drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(size.width * 0.24f, size.height * 0.12f); lineTo(size.width * 0.88f, size.height * 0.5f); lineTo(size.width * 0.24f, size.height * 0.88f); close() }, Look.Ink)
    }
}

/** 바늘이 가리키는 때. 10분 단위로 보인다. */
fun label(at: Long, now: Long, f: Forecast): String {
    val t = java.time.Instant.ofEpochMilli(at).atZone(f.zone)
    return "${Words.day(t.toLocalDate(), f.date(now))} ${Words.clock(t.hour * 60 + t.minute / 10 * 10)}"
}
