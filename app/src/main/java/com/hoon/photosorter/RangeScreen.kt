package com.hoon.photosorter

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private val RangeFill = Color(0x33F7D774)
private val RangeEdge = Color(0xFFF7D774)
private val SundayRed = Color(0xFFFF8F82)

/** 기간으로 고르기: 오늘/이번 주/이번 달/지난달, 또는 달력에서 시작일과 끝날을 차례로 누른다 */
@Composable
fun RangeScreen(vm: AppViewModel) {
    val back: () -> Unit = { vm.screen = Screen.Home }
    BackHandler(onBack = back)
    val today = LocalDate.now()
    var start by remember { mutableStateOf(today.withDayOfMonth(1)) }
    var end by remember { mutableStateOf<LocalDate?>(today) }
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    val f = vm.activeFolder()
    val counts = remember(vm.items, vm.kind, vm.filter, f?.photoOnly) {
        vm.visible().filter { !(f?.photoOnly == true && it.kind == Kind.VIDEO) }.groupingBy { it.date }.eachCount()
    }
    val last = end ?: start
    val total = counts.filterKeys { it >= start && it <= last }.values.sum()
    val days = counts.keys.count { it >= start && it <= last }

    fun preset(s: LocalDate, e: LocalDate) {
        start = s
        end = e
        month = YearMonth.from(s)
    }

    Column(Modifier.fillMaxSize()) {
        TopBar("기간으로 고르기", f?.let { "‘${it.name}’에 담아요" }, back)

        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val weekStart = today.minusDays((today.dayOfWeek.value % 7).toLong()) // 일요일 시작
                val lastMonth = YearMonth.from(today).minusMonths(1)
                listOf(
                    "오늘" to (today to today),
                    "이번 주" to (weekStart to today),
                    "이번 달" to (today.withDayOfMonth(1) to today),
                    "지난달" to (lastMonth.atDay(1) to lastMonth.atEndOfMonth()),
                ).forEach { (label, r) ->
                    val on = start == r.first && end == r.second
                    val shape = RoundedCornerShape(18.dp)
                    var m = Modifier.height(40.dp).clip(shape).background(if (on) TextMain else Surface)
                    if (!on) m = m.border(1.dp, Track, shape)
                    Box(m.clickable { preset(r.first, r.second) }.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(label, fontSize = 14.sp, color = if (on) Bg else TextMain, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium)
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = { month = month.minusMonths(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "이전 달", tint = TextMain)
                }
                Text("${month.year}년 ${month.monthValue}월", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                IconButton(onClick = { month = month.plusMonths(1) }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "다음 달", tint = TextMain)
                }
            }

            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp)) {
                listOf("일", "월", "화", "수", "목", "금", "토").forEachIndexed { i, n ->
                    Text(n, Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 12.sp, color = if (i == 0) SundayRed else Muted)
                }
            }

            val offset = month.atDay(1).dayOfWeek.value % 7
            val rows = (offset + month.lengthOfMonth() + 6) / 7
            Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in 0 until rows) {
                    Row {
                        for (c in 0 until 7) {
                            val n = r * 7 + c - offset + 1
                            if (n < 1 || n > month.lengthOfMonth()) {
                                Spacer(Modifier.weight(1f).height(52.dp))
                                continue
                            }
                            val d = month.atDay(n)
                            val inRange = d >= start && d <= last
                            val isEdge = d == start || d == last
                            // 기간은 한 줄로 이어 보이게, 양 끝과 줄 끝만 둥글게
                            val left = d == start || c == 0
                            val right = d == last || c == 6
                            val shape = RoundedCornerShape(
                                topStart = if (left) 12.dp else 0.dp, bottomStart = if (left) 12.dp else 0.dp,
                                topEnd = if (right) 12.dp else 0.dp, bottomEnd = if (right) 12.dp else 0.dp,
                            )
                            Column(
                                Modifier.weight(1f).height(52.dp).clip(shape)
                                    .background(if (inRange) RangeFill else Color.Transparent)
                                    .clickable {
                                        // 첫 번째 누름 = 시작일, 두 번째 누름 = 끝날 (앞 날짜를 누르면 다시 시작)
                                        if (end == null && d >= start) end = d else { start = d; end = null }
                                    }
                                    .padding(top = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Box(
                                    Modifier.size(26.dp).clip(CircleShape).background(if (isEdge && inRange) RangeEdge else Color.Transparent),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "$n", fontSize = 14.sp,
                                        fontWeight = if (isEdge) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isEdge && inRange) Color(0xFF4A3A05) else if (d.dayOfWeek == DayOfWeek.SUNDAY) SundayRed else TextMain,
                                    )
                                }
                                counts[d]?.let { Text("${it}장", fontSize = 11.sp, color = TextSub) }
                            }
                        }
                    }
                }
            }
            Text(
                if (end == null) "끝 날짜를 눌러 주세요" else "시작 날짜와 끝 날짜를 차례로 누르면 기간을 직접 정할 수 있어요.",
                fontSize = 13.sp, color = if (end == null) TextMain else Muted,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }

        Row(
            Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Surface).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(rangeLabel(start, last), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("${if (vm.kind == Kind.IMAGE) "사진" else "동영상"} ${total}장 · 찍은 날 ${days}일", fontSize = 13.sp, color = Muted)
            }
            if (f?.photoOnly == true) Text("사진만", fontSize = 13.sp, color = Muted)
        }
        BigButton(
            if (total == 0) "고를 사진이 없어요" else "${total}장 이어서 고르기",
            f?.bg ?: TextMain, f?.fg ?: Bg,
            Modifier.fillMaxWidth().padding(16.dp),
            enabled = total > 0 && f != null,
        ) { vm.openRange(start, last) }
    }
}
