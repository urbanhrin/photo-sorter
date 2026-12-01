package com.hoon.photosorter

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val back: () -> Unit = { vm.screen = Screen.Home }
    BackHandler(onBack = back)

    Column(Modifier.fillMaxSize()) {
        TopBar("설정", null, back)
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("고르기", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Muted)

            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Surface).padding(vertical = 6.dp)) {
                Text("바구니 비우기", fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 4.dp))
                Choice(
                    "자동으로 비우기",
                    "폴더를 비울 때 그 폴더의 바구니도 함께 비워요. 다음에 올릴 사진은 처음부터 골라요.",
                    selected = vm.basketAutoClear,
                ) { vm.changeBasketAutoClear(true) }
                Box(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(1.dp).background(Track))
                Choice(
                    "원할 때 비우기",
                    "폴더를 비워도 바구니는 남아요. 같은 사진을 다시 모을 수 있고, 바구니 화면의 ‘바구니 비우기’로 직접 비워요.",
                    selected = !vm.basketAutoClear,
                ) { vm.changeBasketAutoClear(false) }
            }

            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Surface).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                    Text("새 폴더의 자동 비우기 시간", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("폴더마다 바꿀 수 있어요", fontSize = 13.sp, color = Muted)
                }
                ClearOptionRow(vm.defaultClearHours) { vm.changeDefaultClearHours(it) }
            }
        }
    }
}

@Composable
private fun Choice(title: String, desc: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        RadioButton(selected = selected, onClick = null, colors = RadioButtonDefaults.colors(selectedColor = TextMain), modifier = Modifier.padding(12.dp))
        Column(Modifier.weight(1f).padding(top = 10.dp, end = 8.dp)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text(desc, fontSize = 13.sp, color = Muted, lineHeight = 19.sp)
        }
    }
}
