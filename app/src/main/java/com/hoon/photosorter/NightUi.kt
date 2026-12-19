package com.hoon.photosorter

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** "12.11" */
fun LocalDate.dot(): String = "%d.%02d".format(monthValue, dayOfMonth)

/** "목" */
fun LocalDate.dow(): String = dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.KOREAN)

val SheetBg = Color(0xFF161618)
val ChipOff = Color(0x14FFFFFF)

/** 사진 위 반투명 알약 판 */
@Composable
fun GlassBar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier.height(44.dp).clip(RoundedCornerShape(22.dp)).background(Glass).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** 동그란 아이콘 버튼 (뒤로, 되돌리기, 설정 등) */
@Composable
fun CircleButton(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    size: Int = 44,
    bg: Color = Glass,
    fg: Color = TextMain,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier.size(size.dp).clip(CircleShape).background(bg)
            .clickable(enabled = enabled, onClickLabel = label, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size((size * 0.45f).dp))
    }
}

@Composable
fun BackCircle(onBack: () -> Unit) = CircleButton(Icons.AutoMirrored.Filled.ArrowBack, "뒤로", onClick = onBack)

/** 알약 칩: 사진/동영상, 필터 */
@Composable
fun NightChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).background(if (selected) TextMain else ChipOff)
            .clickable(onClick = onClick).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 14.sp, color = if (selected) Bg else Color(0xFFA1A1A6), fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

/** 사진 위아래를 어둡게 깔아 글자가 잘 보이게 */
@Composable
fun BoxScope.PhotoScrim() {
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(
                0f to Color(0x66000000), 0.22f to Color.Transparent,
                0.6f to Color.Transparent, 1f to Color(0x99000000),
            ),
        ),
    )
}

/** 한 장씩 화면 아래쪽 판: 안내 한 줄 + [왼쪽 버튼] [되돌리기] [오른쪽 버튼] */
@Composable
fun ActionPanel(
    hint: @Composable RowScope.() -> Unit,
    left: Pair<String, Pair<Color, Color>>,
    right: Pair<String, Pair<Color, Color>>,
    canUndo: Boolean,
    onLeft: () -> Unit,
    onUndo: () -> Unit,
    onRight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(Glass)
            .border(1.dp, Color(0x1AFFFFFF), RoundedCornerShape(32.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            content = hint,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            BigButton(left.first, left.second.first, left.second.second, Modifier.weight(1f), onClick = onLeft)
            CircleButton(Icons.Filled.Refresh, "되돌리기", size = 60, bg = Color(0x24FFFFFF), enabled = canUndo, onClick = onUndo)
            BigButton(right.first, right.second.first, right.second.second, Modifier.weight(1f), onClick = onRight)
        }
    }
}

/** 날짜 이동 카드에 들어갈 정보 */
data class JumpCard(val date: LocalDate, val thumb: MediaItem?, val status: String)

/**
 * 하루를 다 보면 아래에서 올라오는 창: 이전/다음 날짜 카드로 바로 이동한다.
 * 사진이 있고 아직 덜 본 날짜만 카드로 보여준다.
 */
@Composable
fun DateJumpSheet(
    title: String,
    subtitle: String,
    accent: Color,
    onAccent: Color,
    prev: JumpCard?,
    next: JumpCard?,
    onJump: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)).background(SheetBg)
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.align(Alignment.CenterHorizontally).width(40.dp).height(4.dp).clip(CircleShape).background(Color(0xFF3A3A3C)))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(52.dp).clip(CircleShape).background(accent), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = onAccent, modifier = Modifier.size(28.dp))
            }
            Column {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text(subtitle, fontSize = 14.sp, color = Color(0xFFA1A1A6))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            JumpTile(prev, isNext = false, accent, onAccent, Modifier.weight(1f), onJump)
            JumpTile(next, isNext = true, accent, onAccent, Modifier.weight(1f), onJump)
        }
        Text(
            if (prev == null && next == null) "남은 날짜를 모두 끝냈어요" else "사진이 있고 아직 덜 본 날짜로 건너뛰어요",
            fontSize = 12.sp, color = Muted,
        )
        actions()
    }
}

@Composable
private fun JumpTile(card: JumpCard?, isNext: Boolean, accent: Color, onAccent: Color, modifier: Modifier, onJump: (LocalDate) -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    if (card == null) {
        Box(modifier.height(150.dp).clip(shape).background(Color(0xFF1F1F23)), contentAlignment = Alignment.Center) {
            Text(if (isNext) "다음 날짜 없음" else "이전 날짜 없음", fontSize = 13.sp, color = Muted)
        }
        return
    }
    var m = modifier.height(150.dp).clip(shape)
    if (isNext) m = m.border(2.dp, accent, shape)
    Box(m.clickable { onJump(card.date) }) {
        if (card.thumb != null) MediaView(card.thumb, Modifier.fillMaxSize(), crop = true)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x1A0C0C0E), Color(0xD90C0C0E)))))
        Row(
            Modifier.align(if (isNext) Alignment.TopEnd else Alignment.TopStart).padding(10.dp)
                .clip(CircleShape).background(if (isNext) accent else Color(0x29FFFFFF))
                .padding(start = if (isNext) 10.dp else 4.dp, end = if (isNext) 4.dp else 10.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val fg = if (isNext) onAccent else TextMain
            if (!isNext) Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, null, tint = fg, modifier = Modifier.size(16.dp))
            Text(if (isNext) "다음 날짜" else "이전 날짜", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = fg)
            if (isNext) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = fg, modifier = Modifier.size(16.dp))
        }
        Column(Modifier.align(Alignment.BottomStart).padding(12.dp)) {
            Text(card.date.dot(), fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(card.status, fontSize = 12.sp, color = TextSub)
        }
    }
}
