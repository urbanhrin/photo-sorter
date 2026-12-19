package com.hoon.photosorter

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@Composable
fun HomeScreen(vm: AppViewModel) {
    val decisions = vm.decisions
    val kindItems = remember(vm.items, vm.kind) { vm.items.filter { it.kind == vm.kind } }
    val groups = remember(vm.items, vm.kind, vm.filter) {
        vm.visible().groupBy { it.date }.toList().sortedByDescending { it.first }
    }
    val pending = vm.pendingDeletes().size

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // 머리: 이름, 설정
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("swik", fontSize = 26.sp, fontWeight = FontWeight.Black)
                    Text(
                        if (vm.pickMode) "고르기 · 올릴 사진을 골라 모아요"
                        else "정리 · 남은 항목 ${kindItems.count { decisions[it.id] == null }}개",
                        color = Muted, fontSize = 13.sp,
                    )
                }
                // 안드로이드 8~10 에서만 보이는 앱 휴지통 입구
                if (USE_APP_TRASH && vm.trash.isNotEmpty()) {
                    TextButton(onClick = { vm.screen = Screen.Trash }) {
                        Text("휴지통 ${vm.trash.size}", color = TextSub, fontWeight = FontWeight.Bold)
                    }
                }
                CircleButton(Icons.Filled.Settings, "설정", bg = ChipOff) { vm.screen = Screen.Settings }
            }

            // 고르기: 담을 폴더, 기간으로 고르기
            if (vm.pickMode) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val active = vm.activeFolder()
                        vm.folders.forEach { f -> FolderChip(f, selected = f.id == active?.id) { vm.setActive(f.id) } }
                        if (vm.folders.size < MAX_FOLDERS) {
                            val shape = RoundedCornerShape(20.dp)
                            Box(
                                Modifier.height(40.dp).clip(shape).border(1.5.dp, Color(0xFF3A3A3C), shape)
                                    .clickable { vm.newFolder() }.padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) { Text(if (vm.folders.isEmpty()) "+ 담을 폴더 만들기" else "+ 새 폴더", color = TextSub, fontSize = 14.sp) }
                        }
                    }
                    if (vm.folders.isNotEmpty()) {
                        TextButton(onClick = { vm.screen = Screen.Folders }) { Text("관리", color = TextSub, fontWeight = FontWeight.Bold) }
                    }
                }
                if (vm.folders.isNotEmpty()) {
                    Row(
                        Modifier.padding(horizontal = 20.dp, vertical = 6.dp).fillMaxWidth().height(44.dp)
                            .clip(RoundedCornerShape(22.dp)).background(ChipOff).clickable { vm.screen = Screen.Range }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        androidx.compose.material3.Icon(Icons.Filled.DateRange, contentDescription = null, tint = TextSub, modifier = Modifier.size(18.dp))
                        Text("기간으로 고르기 (예: 이번 달 전체)", color = TextMain, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }

            // 사진 / 동영상 + 필터
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Kind.entries.forEach { k ->
                    NightChip("${if (k == Kind.IMAGE) "사진" else "동영상"} ${vm.items.count { it.kind == k }}", vm.kind == k) { vm.selectKind(k) }
                }
                Box(Modifier.width(1.dp).height(20.dp).background(Color(0xFF3A3A3C)))
                val filters = if (vm.kind == Kind.IMAGE) Filter.entries else listOf(Filter.ALL, Filter.SCREENSHOT)
                filters.forEach { f ->
                    val n = when (f) {
                        Filter.ALL -> kindItems.size
                        Filter.SCREENSHOT -> kindItems.count { it.isScreenshot }
                        Filter.BURST -> kindItems.count { it.groupId != -1L }
                    }
                    val name = when (f) {
                        Filter.ALL -> "전체"
                        Filter.SCREENSHOT -> if (vm.kind == Kind.IMAGE) "스크린샷" else "화면 녹화"
                        Filter.BURST -> "연사"
                    }
                    NightChip("$name $n", vm.filter == f) { vm.filter = f }
                }
            }

            when {
                !vm.loaded -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Keep)
                }
                vm.calendarMode -> CalendarView(vm, groups.toMap(), decisions, Modifier.weight(1f).fillMaxWidth().padding(bottom = 96.dp))
                groups.isEmpty() -> Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("표시할 항목이 없어요", color = Muted)
                }
                else -> LazyColumn(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 180.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(groups, key = { it.first.toEpochDay() }) { (date, list) ->
                        if (vm.pickMode) {
                            PickDateCard(date, list, vm.folders) {
                                if (vm.folders.isEmpty()) vm.newFolder() else vm.openDate(date)
                            }
                        } else {
                            DateCard(date, list, decisions, isLast = date == vm.lastDate) { vm.openDate(date) }
                        }
                    }
                }
            }
        }

        // 아래: 할 일 버튼 + 메뉴(정리 / 고르기 / 달력)
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Bg.copy(alpha = 0.92f), Bg)))
                .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (vm.pickMode) {
                val f = vm.activeFolder()
                if (f != null && f.items.isNotEmpty()) {
                    BigButton("${f.name} 바구니 ${f.items.size}장 보기", f.bg, f.fg, Modifier.fillMaxWidth()) {
                        vm.screen = Screen.Basket(f.id)
                    }
                }
            } else if (pending > 0) {
                BigButton("지울 목록 확인 · ${pending}개", Del, OnDel, Modifier.fillMaxWidth()) {
                    vm.screen = Screen.Review
                }
            }
            Dock(vm)
        }
    }
}

/** 아래 메뉴: 정리 / 고르기 / 달력 */
@Composable
private fun Dock(vm: AppViewModel) {
    val current = when {
        vm.calendarMode -> 2
        vm.pickMode -> 1
        else -> 0
    }
    Row(
        Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(32.dp)).background(Color(0xE628282C))
            .border(1.dp, Color(0x14FFFFFF), RoundedCornerShape(32.dp)).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        listOf("정리", "고르기", "달력").forEachIndexed { i, name ->
            val selected = i == current
            Box(
                Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(26.dp))
                    .background(if (selected) Color(0x24FFFFFF) else Color.Transparent)
                    .clickable {
                        when (i) {
                            0 -> { vm.pickMode = false; vm.calendarMode = false }
                            1 -> { vm.pickMode = true; vm.calendarMode = false }
                            else -> vm.calendarMode = true
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(name, fontSize = 15.sp, color = if (selected) TextMain else Muted, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
            }
        }
    }
}

/** 사진을 배경으로 깐 날짜 카드의 공통 틀 */
@Composable
private fun PhotoDateCard(
    date: LocalDate,
    thumb: MediaItem?,
    onOpen: () -> Unit,
    badge: (@Composable () -> Unit)?,
    info: String,
    progress: Float?,
    trailing: @Composable () -> Unit,
) {
    Box(Modifier.fillMaxWidth().height(172.dp).clip(RoundedCornerShape(24.dp)).background(PhotoBg).clickable(onClick = onOpen)) {
        if (thumb != null) MediaView(thumb, Modifier.fillMaxSize(), crop = true)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x1A0C0C0E), Color(0xD90C0C0E)))))
        if (badge != null) Box(Modifier.align(Alignment.TopStart).padding(12.dp)) { badge() }
        Row(
            Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(date.dot(), fontSize = 34.sp, fontWeight = FontWeight.Bold)
                    Text(date.dow(), fontSize = 15.sp, color = TextSub, modifier = Modifier.padding(bottom = 5.dp))
                }
                Text(info, fontSize = 13.sp, color = TextSub)
            }
            trailing()
        }
        if (progress != null) {
            Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color(0x33FFFFFF))) {
                Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(Keep))
            }
        }
    }
}

/** 정리 모드 날짜 카드 */
@Composable
private fun DateCard(
    date: LocalDate,
    list: List<MediaItem>,
    decisions: Map<Long, Decision>,
    isLast: Boolean,
    onOpen: () -> Unit,
) {
    val done = list.count { decisions[it.id] != null }
    val similar = list.mapNotNull { it.groupId.takeIf { g -> g != -1L } }.distinct().size
    val finished = done == list.size
    PhotoDateCard(
        date = date,
        thumb = list.firstOrNull { decisions[it.id] == null } ?: list.firstOrNull(),
        onOpen = onOpen,
        badge = when {
            finished -> { { Pill("정리 완료", bg = Keep, fg = OnKeep, bold = true) } }
            isLast && done > 0 -> { { Pill("이어서 정리", bg = TextMain, fg = Bg, bold = true) } }
            else -> null
        },
        info = "${list.size}개" + (if (similar > 0) " · 비슷한 묶음 $similar" else "") +
            if (finished) "" else if (done == 0) " · 시작 전" else " · ${done * 100 / list.size}%",
        progress = if (finished || done == 0) null else done.toFloat() / list.size,
    ) {}
}

/** 고르기 모드 날짜 카드: 폴더마다 몇 장 담았는지 색 점으로 보여준다 */
@Composable
private fun PickDateCard(date: LocalDate, list: List<MediaItem>, folders: List<PickFolder>, onOpen: () -> Unit) {
    val ids = list.map { it.id }.toSet()
    val picked = folders.map { f -> f to f.items.count { it in ids } }.filter { it.second > 0 }
    val seenAny = folders.any { f -> f.seen.any { it in ids } }
    PhotoDateCard(
        date = date,
        thumb = list.firstOrNull(),
        onOpen = onOpen,
        badge = null,
        info = "${list.size}개 · " + if (picked.isNotEmpty()) "담는 중" else if (seenAny) "담은 사진 없음" else "아직 안 봄",
        progress = null,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            picked.forEach { (f, n) ->
                Row(
                    Modifier.clip(CircleShape).background(Glass).padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(f.bg))
                    Text("$n", color = f.bg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
    }
}
