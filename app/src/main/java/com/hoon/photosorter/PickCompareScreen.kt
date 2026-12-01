package com.hoon.photosorter

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.time.LocalDate

/** 고르기에서 비슷한 사진 비교: 누른 사진만 담고 나머지는 넘긴다 (지우지 않음) */
@Composable
fun PickCompareScreen(vm: AppViewModel, groupId: Long, start: LocalDate, end: LocalDate) {
    val back: () -> Unit = { vm.screen = Screen.Pick(start, end) }
    BackHandler(onBack = back)
    val f = vm.activeFolder()
    if (f == null) {
        LaunchedEffect(Unit) { vm.screen = Screen.Home }
        return
    }
    val group = remember(vm.items, groupId, f.photoOnly) {
        vm.groupItems(groupId).filter { !(f.photoOnly && it.kind == Kind.VIDEO) }
    }
    var chosen by remember(groupId, f.id) { mutableStateOf(group.filter { it.id in f.items }.map { it.id }.toSet()) }

    Column(Modifier.fillMaxSize()) {
        TopBar("비슷한 사진 ${group.size}장", "${f.name}에 담을 사진을 누르세요", back)

        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(group, key = { _, it -> it.id }) { i, item ->
                val on = item.id in chosen
                val shape = RoundedCornerShape(16.dp)
                Box(
                    Modifier.fillParentMaxHeight(0.48f).fillMaxWidth().clip(shape)
                        .border(4.dp, if (on) f.fg else Color.Transparent, shape)
                        .clickable { chosen = if (on) chosen - item.id else chosen + item.id },
                ) {
                    MediaView(item, Modifier.fillMaxSize())
                    Row(Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Pill(
                            "${i + 1}" + if (on) " · ${f.name}에 담기" else "",
                            bg = if (on) f.bg else Color(0xE6FFFFFF), fg = if (on) f.fg else TextSub, bold = true,
                        )
                        Pill(timeLabel(item.takenAt, withSeconds = true))
                    }
                }
            }
        }

        val skip = group.size - chosen.size
        BigButton(
            when {
                chosen.isEmpty() -> "모두 넘기기"
                skip == 0 -> "${chosen.size}장 모두 ${f.name}에 담기"
                else -> "${chosen.size}장 ${f.name}에 담고 나머지 넘기기"
            },
            f.bg, f.fg,
            Modifier.fillMaxWidth().padding(16.dp),
        ) {
            vm.pickGroup(f.id, group.map { it.id }, chosen)
            back()
        }
    }
}
