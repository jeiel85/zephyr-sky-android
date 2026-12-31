package com.jeiel.zephyr_sky.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeiel.zephyr_sky.Sky
import com.jeiel.zephyr_sky.data.Place
import com.jeiel.zephyr_sky.data.Settings
import com.jeiel.zephyr_sky.scene.SceneSpec
import com.jeiel.zephyr_sky.weather.Say as Words

/** 흐려진 풍경 위에 얹는 한 면. */
@Composable
private fun Sheet(title: String, onClose: () -> Unit, content: @Composable ColumnScope.() -> Unit) = Box(Modifier.fillMaxSize().background(Color(0x66101C2C)).clickable(enabled = false) {}, Alignment.TopCenter) {
    Column(Modifier.widthIn(max = 620.dp).fillMaxSize().systemBarsPadding().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Say(title, Modifier.weight(1f).semantics { heading() }, size = 22.sp, bold = true)
            Mark("닫기", onClose) { line(0.14f, 0.14f, 0.86f, 0.86f); line(0.86f, 0.14f, 0.14f, 0.86f) }
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 10.dp, bottom = 40.dp), content = content)
    }
}

@Composable
private fun Rule() = HorizontalDivider(color = Look.Line, thickness = 0.5.dp)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlacesPage(sky: Sky, now: Long, note: String?, onWord: (String) -> Unit, onMore: (String) -> Unit, onChoose: (Place) -> Unit, onHere: () -> Unit, onRemove: (Place) -> Unit, onScene: (Place, String) -> Unit, onClose: () -> Unit) = Sheet("어디 하늘을 볼까요", onClose) {
    var word by rememberSaveable { mutableStateOf("") }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Look.Glass).padding(horizontal = 16.dp).heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        BasicTextField(
            word, { word = it; onWord(it) }, Modifier.weight(1f).padding(vertical = 14.dp).semantics { contentDescription = "시·군·구나 동네 이름" }, singleLine = true,
            textStyle = TextStyle(Look.Ink, 17.sp, fontFamily = Look.Sans), cursorBrush = SolidColor(Look.Ink), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        ) { inner -> Box { if (word.isEmpty()) Say("시·군·구나 동네, 해외 도시", size = 17.sp, color = Look.Faint); inner() } }
        if (word.isNotEmpty()) Mark("지우기", { word = ""; onWord("") }) { line(0.24f, 0.24f, 0.76f, 0.76f); line(0.76f, 0.24f, 0.24f, 0.76f) }
    }
    if (word.isNotBlank()) {
        val found = sky.found
        (found.near + found.far).forEach { p ->
            Column(Modifier.fillMaxWidth().clickable(role = Role.Button) { word = ""; onChoose(p) }.padding(vertical = 13.dp)) {
                Say(p.name, size = 17.sp, bold = true)
                if (p.region.isNotEmpty()) Say(p.region, size = 14.sp, color = Look.Soft)
            }
            Rule()
        }
        val tail = when {
            found.looking -> "더 찾는 중이에요"
            found.offline && found.near.isEmpty() -> "인터넷에 연결되지 않아 시·군·구만 찾을 수 있어요"
            found.wide && found.near.isEmpty() && found.far.isEmpty() -> "찾은 곳이 없어요. 시·군·구 이름으로 찾아 보세요."
            else -> null
        }
        tail?.let { Say(it, Modifier.padding(vertical = 16.dp), size = 15.sp, color = Look.Soft) }
        if (!found.wide && found.near.isNotEmpty() && com.jeiel.zephyr_sky.data.Places.whole(word)) Row(Modifier.padding(vertical = 16.dp)) { Pill("다른 동네와 해외에서도 찾기", { onMore(word) }) }
        return@Sheet
    }
    Row(Modifier.padding(top = 14.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) { Pill("지금 있는 곳으로 보기", onHere) }
    note?.let { Say(it, Modifier.padding(bottom = 10.dp), size = 14.sp, color = Look.Warm) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    sky.settings.places.forEach { p ->
        val f = sky.forecasts[p.id]; val m = f?.at(now.coerceIn(f.from, f.to))
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button) { onChoose(p) }.padding(vertical = 12.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Say(p.name, size = 19.sp, bold = true, lines = 1)
                Say(listOfNotNull(if (p.here) "지금 있는 곳" else p.region.ifEmpty { null }, if (p.id == sky.place.id) "보는 중" else null).joinToString(" · ").ifEmpty { m?.kind?.word.orEmpty() }, size = 14.sp, color = Look.Soft, lines = 1)
            }
            if (f != null && m != null) { val d = f.day(m.at); Glyph(m.kind, m.at !in d.rise..d.set, 32.dp); Say(Words.degree(m.temp, sky.settings.fahrenheit), size = 24.sp, bold = true) }
            Mark("${p.name} 더 보기", { open = if (open == p.id) null else p.id }) { listOf(0.2f, 0.5f, 0.8f).forEach { drawCircle(Look.Ink, 2.dp.toPx(), androidx.compose.ui.geometry.Offset(size.width / 2, size.height * it)) } }
        }
        if (open == p.id) Column(Modifier.padding(bottom = 14.dp), Arrangement.spacedBy(10.dp)) {
            Say("풍경", size = 14.sp, color = Look.Soft)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SceneSpec.NAMES.forEach { s -> Pill(SceneSpec.WORDS.getValue(s), { onScene(p, s) }, strong = s == p.scene) }
            }
            if (sky.settings.places.size > 1) Pill("목록에서 빼기", { open = null; onRemove(p) })
        }
        Rule()
    }
}

class SettingsActions(
    val change: ((Settings) -> Settings) -> Unit = {}, val alert: (Boolean, (Settings) -> Settings) -> Unit = { _, _ -> }, val time: (Int, (Int) -> Unit) -> Unit = { _, _ -> },
    val onWidget: (() -> Unit)? = null, val onPrivacy: () -> Unit = {}, val onLicense: () -> Unit = {}, val onClose: () -> Unit = {},
)

@Composable
fun SettingsPage(s: Settings, version: String, blocked: Boolean, act: SettingsActions) = Sheet("설정", act.onClose) {
    Part("알림")
    if (blocked) Say("휴대폰 설정에서 이 앱의 알림이 꺼져 있어요. 켜야 알림이 와요.", Modifier.padding(bottom = 8.dp), size = 14.sp, color = Look.Warm)
    Choice("아침 날씨", "나가기 전에 오늘 기온과 챙길 것을 알려 줘요", s.morning) { on -> act.alert(on) { it.copy(morning = on) } }
    if (s.morning) Entry("아침 날씨 시각", Words.clock(s.morningAt)) { act.time(s.morningAt) { t -> act.change { it.copy(morningAt = t) } } }
    Choice("비나 눈이 오기 전", "한두 시간 안에 내릴 것 같으면 알려 줘요. 밤 11시부터 아침 6시까지는 조용해요", s.rain) { on -> act.alert(on) { it.copy(rain = on) } }
    Choice("내일 크게 달라질 때", "내일 기온이 뚝 떨어지거나 비·눈이 많이 오면 저녁 8시에 알려 줘요", s.change) { on -> act.alert(on) { it.copy(change = on) } }
    Part("나갈 때와 들어올 때")
    Entry("나갈 때", Words.clock(s.go)) { act.time(s.go) { t -> act.change { it.copy(go = t) } } }
    Entry("들어올 때", Words.clock(s.back)) { act.time(s.back) { t -> act.change { it.copy(back = t) } } }
    Part("보이는 모습")
    Choice("화씨로 보기", null, s.fahrenheit) { on -> act.change { it.copy(fahrenheit = on) } }
    Choice("기울이면 풍경이 따라 움직이기", null, s.parallax) { on -> act.change { it.copy(parallax = on) } }
    act.onWidget?.let { Entry("홈 화면에 위젯 놓기", "", it) }
    Part("앱 정보")
    Entry("개인정보 처리방침", "", act.onPrivacy)
    Entry("글꼴 사용 허락", "", act.onLicense)
    Say("날씨와 해외 지명 자료는 Open-Meteo.com(CC BY 4.0), 시·군·구 좌표는 Wikidata(CC0)에서 왔어요. 버전 $version", Modifier.padding(top = 18.dp), size = 13.sp, color = Look.Faint)
}

@Composable
private fun Part(name: String) = Say(name, Modifier.padding(top = 22.dp, bottom = 6.dp).semantics { heading() }, size = 14.sp, color = Look.Soft, bold = true)

@Composable
private fun Choice(name: String, about: String?, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(role = Role.Switch) { onChange(!on) }.heightIn(min = 60.dp).padding(vertical = 8.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Say(name, size = 17.sp); about?.let { Say(it, size = 14.sp, color = Look.Soft) } }
        Switch(on, onChange, colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF17324F), checkedTrackColor = Color(0xF2FFFFFF), uncheckedThumbColor = Look.Soft, uncheckedTrackColor = Color(0x1FFFFFFF), uncheckedBorderColor = Look.Faint))
    }
    Rule()
}

@Composable
private fun Entry(name: String, value: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).height(56.dp), verticalAlignment = Alignment.CenterVertically) {
        Say(name, Modifier.weight(1f), size = 17.sp); Say(value, size = 17.sp, bold = true)
    }
    Rule()
}

@Composable
fun LicensePage(text: String, onClose: () -> Unit) = Sheet("글꼴 사용 허락", onClose) { Say(text, size = 12.sp, color = Look.Soft) }
