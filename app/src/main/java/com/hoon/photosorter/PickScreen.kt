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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

fun rangeLabel(start: LocalDate, end: LocalDate) =
    if (start == end) start.label() else "${start.monthValue}월 ${start.dayOfMonth}일 ~ ${end.monthValue}월 ${end.dayOfMonth}일"

/** "폴더이름|2026-11-14" → "지난번 인스타에 올림 · 11/14" */
fun historyLabel(tag: String): String {
    val name = tag.substringBefore('|')
    val date = runCatching { LocalDate.parse(tag.substringAfter('|')) }.getOrNull()
    return "지난번 ${name}에 올림" + (date?.let { " · ${it.monthValue}/${it.dayOfMonth}" } ?: "")
}

/** 고르기: 한 장씩 크게 보면서 오른쪽은 담기, 왼쪽은 넘기기. 넘겨도 지워지지 않는다 */
@Composable
fun PickScreen(vm: AppViewModel, start: LocalDate, end: LocalDate, onPlay: (MediaItem) -> Unit) {
    val goHome: () -> Unit = { vm.screen = Screen.Home }
    BackHandler(onBack = goHome)
    val f = vm.activeFolder()
    if (f == null) {
        LaunchedEffect(Unit) { goHome() }
        return
    }
    val list = remember(vm.items, vm.kind, vm.filter, start, end, f.photoOnly) { vm.pickList(start, end, f) }
    val idx = list.indexOfFirst { it.id !in f.seen }
    val seenCount = list.count { it.id in f.seen }
    val ranged = start != end
    val title = if (ranged) "${start.dot()} – ${end.dot()}" else start.dot()

    Box(Modifier.fillMaxSize().background(Bg)) {
        if (idx == -1) {
            list.lastOrNull()?.let { MediaView(it, Modifier.fillMaxSize(), crop = true) }
            Box(Modifier.fillMaxSize().background(Color(0xA6080809)))
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BackCircle(goHome)
                GlassBar(Modifier.weight(1f)) {
                    Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("${list.size} / ${list.size}", fontSize = 13.sp, color = f.bg, fontWeight = FontWeight.Bold)
                }
            }
            val emptyMsg = if (f.photoOnly && vm.kind == Kind.VIDEO) "‘${f.name}’은 사진만 담는 폴더예요" else "고를 사진이 없어요"
            val picked = list.count { it.id in f.items }
            val subtitle = if (list.isEmpty()) emptyMsg else "${list.size}장 중 ${picked}장 ‘${f.name}’에 담음 · 지금 ${f.items.size}장째"
            // 하루씩 볼 때만 이전/다음 날짜로 건너뛴다
            val (prev, next) = if (ranged) null to null else remember(vm.items, vm.kind, vm.filter, f, start) { vm.pickJumps(start, f) }
            DateJumpSheet(
                title = if (ranged) "이 기간 다 봤어요" else "${start.monthValue}월 ${start.dayOfMonth}일 다 봤어요",
                subtitle = subtitle,
                accent = f.bg, onAccent = f.fg,
                prev = prev, next = next,
                onJump = { vm.openDate(it) },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (f.items.isNotEmpty()) {
                        BigButton("${f.name} 바구니 ${f.items.size}장", f.bg, f.fg, Modifier.weight(1f)) { vm.screen = Screen.Basket(f.id) }
                    }
                    BigButton("목록으로", Color(0x1AFFFFFF), TextMain, Modifier.weight(1f), onClick = goHome)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    if (vm.canUndoPick) TextButton(onClick = { vm.undoPick() }) { Text("되돌리기", color = TextSub) }
                    if (list.isNotEmpty()) TextButton(onClick = { vm.resetSeen(start, end, f.id) }) { Text("처음부터 다시 보기", color = TextSub) }
                }
            }
        } else {
            val item = list[idx]
            val next = list.subList(idx + 1, list.size).firstOrNull { it.id !in f.seen }

            if (next != null) MediaView(next, Modifier.fillMaxSize())
            key(item.id, f.id) {
                SwipeCard(
                    item,
                    onKeep = { vm.pick(f.id, item.id, add = true) },
                    onDelete = { vm.pick(f.id, item.id, add = false) },
                    right = Triple("${f.name}에 담기", f.bg, f.fg),
                    left = Triple("넘기기", Color(0xFF3A3A3C), TextMain),
                    corner = 0.dp,
                )
            }
            PhotoScrim()

            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BackCircle(goHome)
                    GlassBar(Modifier.weight(1f)) {
                        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("$seenCount / ${list.size}", fontSize = 13.sp, color = TextSub)
                    }
                }
                // 몇 장째 담는 중 + 담을 폴더 바꾸기
                Row(
                    Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(28.dp)).background(Glass)
                        .padding(start = 18.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("${f.items.size}", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = f.bg)
                        Text("장째 담는 중", fontSize = 14.sp, color = TextSub, modifier = Modifier.padding(bottom = 3.dp))
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        vm.folders.forEach { other ->
                            FolderChip(other, selected = other.id == f.id, showCount = false) { vm.setActive(other.id) }
                        }
                    }
                }
                // 이미 담김 · 다른 폴더에 담김 · 지난번에 올림
                val inOthers = vm.folders.filter { it.id != f.id && item.id in it.items }
                val uploaded = vm.history[item.id]
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (item.id in f.items) Pill("이미 담김", bg = f.bg, fg = f.fg, bold = true)
                    inOthers.forEach { Pill("${it.name}에 담김", bg = it.bg, fg = it.fg, bold = true) }
                    if (uploaded != null) Pill(historyLabel(uploaded))
                    if (item.kind == Kind.VIDEO) {
                        Pill("▶ 재생", Modifier.clip(RoundedCornerShape(12.dp)).clickable { onPlay(item) }, bold = true)
                    }
                }
            }

            ActionPanel(
                hint = {
                    Text("${if (ranged) "${item.date.monthValue}월 ${item.date.dayOfMonth}일 · " else ""}${timeLabel(item.takenAt)}", fontSize = 12.sp, color = TextSub)
                    if (item.groupId != -1L) {
                        Text(
                            "비슷한 사진 ${vm.groupItems(item.groupId).size}장 비교",
                            fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextMain,
                            modifier = Modifier.clip(RoundedCornerShape(15.dp)).background(Color(0x1FFFFFFF))
                                .clickable { vm.screen = Screen.PickCompare(item.groupId, start, end) }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    } else {
                        Text(sizeLabel(item.size), fontSize = 12.sp, color = TextSub)
                    }
                },
                left = "넘기기" to (Color(0x24FFFFFF) to TextMain),
                right = "담기" to (f.bg to f.fg),
                canUndo = vm.canUndoPick,
                onLeft = { vm.pick(f.id, item.id, add = false) },
                onUndo = { vm.undoPick() },
                onRight = { vm.pick(f.id, item.id, add = true) },
                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
            )
        }
    }
}

/** 폴더 칩: 선택된 폴더는 테두리로 표시 */
@Composable
fun FolderChip(f: PickFolder, selected: Boolean, showCount: Boolean = true, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    var m = Modifier.height(40.dp).clip(shape).background(f.bg)
    if (selected) m = m.border(2.dp, f.fg, shape)
    Box(m.clickable(onClick = onClick).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
        Text(
            if (showCount) "${f.name} ${f.items.size}" else f.name,
            color = f.fg, fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}
