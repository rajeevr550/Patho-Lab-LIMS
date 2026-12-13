package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AbnormalFlag
import com.example.model.SampleStatus
import com.example.model.TubeType
import com.example.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

fun formatRupee(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale("en", "IN"))
    nf.maximumFractionDigits = 0
    return "₹${nf.format(amount)}"
}

@Composable
fun KpiMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SampleStatusChip(status: SampleStatus, modifier: Modifier = Modifier) {
    val (bg, fg) = when (status) {
        SampleStatus.REGISTERED -> Color(0xFFE2E8F0) to Color(0xFF334155)
        SampleStatus.SAMPLE_COLLECTED -> Color(0xFFDBEAFE) to Color(0xFF1D4ED8)
        SampleStatus.IN_PROCESS -> WarningAmberBg to WarningAmber
        SampleStatus.REPORT_READY -> FlagNormalBg to FlagNormalGreen
        SampleStatus.DELIVERED -> TealPrimaryContainer to TealOnPrimaryContainer
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@Composable
fun TubeTypeBadge(tubeType: TubeType, modifier: Modifier = Modifier) {
    val dotColor = when (tubeType) {
        TubeType.EDTA -> TubeEdtaPurple
        TubeType.SERUM -> TubeSerumRed
        TubeType.FLUORIDE -> TubeFluorideGrey
        TubeType.URINE -> TubeUrineAmber
        TubeType.OTHER -> TubeOtherTeal
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = dotColor.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = tubeType.label,
                style = MaterialTheme.typography.labelSmall,
                color = dotColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
fun AbnormalFlagBadge(flag: AbnormalFlag) {
    if (flag == AbnormalFlag.NORMAL) return
    val (bg, fg, label) = when (flag) {
        AbnormalFlag.HIGH -> Triple(FlagHighBg, FlagHighRed, "HIGH (H)")
        AbnormalFlag.LOW -> Triple(FlagLowBg, FlagLowBlue, "LOW (L)")
        AbnormalFlag.ABNORMAL_TEXT -> Triple(FlagHighBg, FlagHighRed, "ABNORMAL")
        AbnormalFlag.NORMAL -> return
    }
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = bg
    ) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun SampleBarcodeView(sampleId: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .height(34.dp)
        ) {
            val chars = sampleId.toCharArray()
            val totalUnits = chars.sumOf { (it.code % 4) + 3 }.coerceAtLeast(24)
            val unitWidth = size.width / totalUnits
            var x = 0f
            chars.forEachIndexed { idx, ch ->
                val w1 = ((ch.code % 3) + 1) * unitWidth
                val gap = (((ch.code + idx) % 2) + 1) * unitWidth
                drawRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(x, 0f),
                    size = Size(w1, size.height)
                )
                x += w1 + gap
                if (x + unitWidth < size.width) {
                    drawRect(
                        color = Color(0xFF0F172A),
                        topLeft = Offset(x, 0f),
                        size = Size(unitWidth, size.height)
                    )
                    x += unitWidth * 2f
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = sampleId,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            letterSpacing = 2.sp,
            color = Color(0xFF0F172A)
        )
    }
}

@Composable
fun VerificationQrCodeView(
    payload: String,
    sizeDp: Dp = 68.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.size(sizeDp),
        shape = RoundedCornerShape(6.dp),
        color = Color.White,
        border = BorderStroke(1.dp, SlateOutline)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp)
        ) {
            val grid = 15
            val cellW = size.width / grid
            val cellH = size.height / grid
            val seed = payload.hashCode()
            for (r in 0 until grid) {
                for (c in 0 until grid) {
                    val inTopLeft = r < 4 && c < 4
                    val inTopRight = r < 4 && c >= grid - 4
                    val inBottomLeft = r >= grid - 4 && c < 4
                    val filled = when {
                        inTopLeft || inTopRight || inBottomLeft -> {
                            val lr = if (r >= grid - 4) r - (grid - 4) else r
                            val lc = if (c >= grid - 4) c - (grid - 4) else c
                            lr == 0 || lr == 3 || lc == 0 || lc == 3 || (lr in 1..2 && lc in 1..2 && (lr == 1 || lc == 1))
                        }
                        else -> ((seed xor (r * 31 + c * 17)) and 1) == 0
                    }
                    if (filled) {
                        drawRect(
                            color = Color(0xFF0F172A),
                            topLeft = Offset(c * cellW, r * cellH),
                            size = Size(cellW + 0.5f, cellH + 0.5f)
                        )
                    }
                }
            }
        }
    }
}
