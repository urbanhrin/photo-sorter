package com.hoon.photosorter

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.material3.TextButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun SortScreen(vm: AppViewModel, date: LocalDate, onPlay: (MediaItem) -> Unit) {
    val list = remember(vm.items, vm.kind, vm.filter, date) { vm.itemsFor(date) }
    val decisions = vm.decisions
    // 아직 안 고른 첫 장 = 정리하던 위치
    val idx = list.indexOfFirst { decisions[it.id] == null }
    val done = list.count { decisions[it.id] != null }
    val goHome: () -> Unit = { vm.screen = Screen.Home }
    BackHandler(onBack = goHome)

    Box(Modifier.fillMaxSize().background(Bg)) {
        if (idx == -1) {
            // 다 정리함: 마지막 사진을 어둡게 깔고 날짜 이동 창을 띄운다
            list.lastOrNull()?.let { MediaView(it, Modifier.fillMaxSize(), crop = true) }
            Box(Modifier.fillMaxSize().background(Color(0xA6080809)))
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BackCircle(goHome)
                GlassBar(Modifier.weight(1f)) {
                    Text(date.dot(), fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("${list.size} / ${list.size}", fontSize = 13.sp, color = Keep, fontWeight = FontWeight.Bold)
                }
            }
            val (prev, next) = remember(vm.items, vm.kind, vm.filter, decisions, date) { vm.sortJumps(date) }
            val deleted = list.count { decisions[it.id] == Decision.DELETE }
            val pending = vm.pendingDeletes().size
            DateJumpSheet(
                title = "${date.monthValue}월 ${date.dayOfMonth}일 정리 끝!",
                subtitle = if (list.isEmpty()) "정리할 사진이 없어요" else "${list.size}장 중 ${list.size - deleted}장 남기고 ${deleted}장 지울 목록에",
                accent = Keep, onAccent = OnKeep,
                prev = prev, next = next,
                onJump = { vm.openDate(it) },
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (pending > 0) {
                        BigButton("지울 목록 ${pending}장 보기", Color(0x29FF6B5B), DelText, Modifier.weight(1f)) { vm.screen = Screen.Review }
                    }
                    BigButton("목록으로", Color(0x1AFFFFFF), TextMain, Modifier.weight(1f), onClick = goHome)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    if (vm.canUndo) TextButton(onClick = { vm.undo() }) { Text("되돌리기", color = TextSub) }
                    if (list.isNotEmpty()) TextButton(onClick = { vm.resetDate(date) }) { Text("처음부터 다시 정리", color = TextSub) }
                }
            }
        } else {
            val item = list[idx]
            val next = list.subList(idx + 1, list.size).firstOrNull { decisions[it.id] == null }

            // 사진이 화면 전체를 채운다. 다음 장을 뒤에 깔아 두어 넘길 때 바로 보이게 한다
            if (next != null) MediaView(next, Modifier.fillMaxSize())
            key(item.id) {
                SwipeCard(
                    item,
                    onKeep = { vm.decide(item.id, Decision.KEEP) },
                    onDelete = { vm.decide(item.id, Decision.DELETE) },
                    corner = 0.dp,
                )
            }
            PhotoScrim()

            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BackCircle(goHome)
                    GlassBar(Modifier.weight(1f)) {
                        Text("${date.dot()} · ${timeLabel(item.takenAt)}", fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text("$done / ${list.size}", fontSize = 13.sp, color = TextSub)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                    if (item.kind == Kind.VIDEO) {
                        Pill("▶ 재생", Modifier.clip(RoundedCornerShape(12.dp)).clickable { onPlay(item) }, bold = true)
                    }
                    if (item.groupId != -1L) {
                        Pill(
                            "비슷한 사진 ${vm.groupItems(item.groupId).size}장 비교",
                            Modifier.clip(RoundedCornerShape(12.dp)).clickable { vm.screen = Screen.Compare(item.groupId, date) },
                            bg = Keep, fg = OnKeep, bold = true,
                        )
                    }
                }
            }

            ActionPanel(
                hint = {
                    Text("← 밀어서 지우기", fontSize = 12.sp, color = TextSub)
                    Text(sizeLabel(item.size), fontSize = 12.sp, color = TextSub)
                    Text("밀어서 남기기 →", fontSize = 12.sp, color = TextSub)
                },
                left = "지우기" to (Del to OnDel),
                right = "남기기" to (Keep to OnKeep),
                canUndo = vm.canUndo,
                onLeft = { vm.decide(item.id, Decision.DELETE) },
                onUndo = { vm.undo() },
                onRight = { vm.decide(item.id, Decision.KEEP) },
                modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp),
            )
        }
    }
}

/** 오른쪽/왼쪽으로 밀어 고르는 카드. 고르기 모드는 글자와 색만 바꿔 같이 쓴다 */
@Composable
fun SwipeCard(
    item: MediaItem,
    onKeep: () -> Unit,
    onDelete: () -> Unit,
    right: Triple<String, Color, Color> = Triple("남기기", Keep, OnKeep),
    left: Triple<String, Color, Color> = Triple("지우기", Del, OnDel),
    corner: androidx.compose.ui.unit.Dp = 18.dp,
) {
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var width by remember { mutableFloatStateOf(1f) }
    val keep by rememberUpdatedState(onKeep)
    val delete by rememberUpdatedState(onDelete)

    Box(
        Modifier.fillMaxSize()
            .onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }
            .graphicsLayer {
                translationX = offset.value
                rotationZ = offset.value / width * 8f
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        scope.launch {
                            val v = offset.value
                            when {
                                v > width * 0.25f -> { offset.animateTo(width * 1.3f, tween(150)); keep() }
                                v < -width * 0.25f -> { offset.animateTo(-width * 1.3f, tween(150)); delete() }
                                else -> offset.animateTo(0f)
                            }
                        }
                    },
                    onDragCancel = { scope.launch { offset.animateTo(0f) } },
                ) { change, dx ->
                    change.consume()
                    scope.launch { offset.snapTo(offset.value + dx) }
                }
            }
            .clip(RoundedCornerShape(corner)),
    ) {
        MediaView(item, Modifier.fillMaxSize())
        val p = (offset.value / (width * 0.25f)).coerceIn(-1f, 1f)
        if (p > 0f) Stamp(right.first, right.second, right.third, Modifier.align(Alignment.CenterStart).padding(20.dp).alpha(p))
        if (p < 0f) Stamp(left.first, left.second, left.third, Modifier.align(Alignment.CenterEnd).padding(20.dp).alpha(-p))
    }
}

@Composable
private fun Stamp(text: String, bg: Color, fg: Color, modifier: Modifier) {
    Text(
        text,
        modifier.background(bg, RoundedCornerShape(10.dp)).padding(horizontal = 16.dp, vertical = 8.dp),
        color = fg, fontSize = 22.sp, fontWeight = FontWeight.Bold,
    )
}
