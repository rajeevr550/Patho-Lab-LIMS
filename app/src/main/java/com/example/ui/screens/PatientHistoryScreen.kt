package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.components.SampleStatusChip
import com.example.ui.components.formatRupee
import com.example.ui.theme.*
import com.example.util.PrintAndShareHelper
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PatientHistoryScreen(
    referenceOrder: LabOrder,
    allOrders: List<LabOrder>,
    allTests: List<TestDefinition>,
    allResults: List<TestResultRecord>,
    onBack: () -> Unit,
    onOpenReport: (LabOrder) -> Unit,
    onOpenReceipt: (LabOrder) -> Unit
) {
    BackHandler { onBack() }

    val patientOrders = remember(referenceOrder, allOrders) {
        ClinicalInsightsHelper.findPatientOrders(referenceOrder, allOrders)
    }

    val allParamsMap = remember(allTests) {
        allTests.flatMap { it.parameters }.associateBy { it.id }
    }

    val trendableParams = remember(patientOrders, allResults, allParamsMap) {
        val orderIds = patientOrders.map { it.id }.toSet()
        val paramIds = allResults
            .filter { it.orderId in orderIds }
            .flatMap { rec ->
                rec.parameterValues.entries
                    .filter { it.value.trim().toDoubleOrNull() != null }
                    .map { it.key }
            }
            .distinct()
        paramIds.mapNotNull { pid ->
            val def = allParamsMap[pid] ?: return@mapNotNull null
            val pts = ClinicalInsightsHelper.buildParameterTrend(patientOrders, pid, allResults)
            if (pts.isNotEmpty()) def to pts else null
        }.sortedByDescending { it.second.size }
    }

    var selectedParamId by remember(trendableParams) {
        mutableStateOf(trendableParams.firstOrNull()?.first?.id)
    }
    val activeTrend = remember(trendableParams, selectedParamId) {
        trendableParams.firstOrNull { it.first.id == selectedParamId } ?: trendableParams.firstOrNull()
    }

    val totalSpent = remember(patientOrders) { patientOrders.sumOf { it.netPayable } }
    val totalDue = remember(patientOrders) { patientOrders.sumOf { it.balanceDue } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(referenceOrder.patientName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${referenceOrder.patientAge}Y / ${referenceOrder.patientGender.label} • ${referenceOrder.patientMobile}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("history_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Patient Lifetime Summary Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.Start) {
                            Text("TOTAL VISITS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                "${patientOrders.size}",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("LIFETIME BILLED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                formatRupee(totalSpent),
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                                color = EmeraldTertiary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("PENDING DUE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                formatRupee(totalDue),
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                                color = if (totalDue > 0) FlagHighRed else FlagNormalGreen
                            )
                        }
                    }
                }
            }

            // Clinical Trend Chart Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.ShowChart, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Clinical Parameter Trend (Delta History)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }

                        if (trendableParams.isEmpty()) {
                            Text(
                                text = "No numeric test results entered yet for this patient. Once results are saved across visits, longitudinal trends appear here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                trendableParams.forEach { (param, pts) ->
                                    FilterChip(
                                        selected = activeTrend?.first?.id == param.id,
                                        onClick = { selectedParamId = param.id },
                                        label = { Text("${param.name} (${pts.size})") }
                                    )
                                }
                            }

                            activeTrend?.let { (param, points) ->
                                val (refMin, refMax) = param.resolveMinMax(referenceOrder.patientAge, referenceOrder.patientGender)
                                val latest = points.last()
                                val prev = if (points.size >= 2) points[points.size - 2] else null
                                val deltaText = prev?.let {
                                    val diff = latest.numericValue - it.numericValue
                                    val arrow = when {
                                        diff > 0.001 -> "↑ +"
                                        diff < -0.001 -> "↓ "
                                        else -> "→ "
                                    }
                                    "$arrow${String.format(Locale.US, "%.1f", diff)} vs prev"
                                } ?: "Single visit recorded"

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "${latest.rawValue} ${param.unit}".trim(),
                                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = "Ref: ${param.formatReferenceInterval(referenceOrder.patientAge, referenceOrder.patientGender)} ${param.unit}".trim(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        color = TealPrimaryContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = deltaText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = TealOnPrimaryContainer,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                ClinicalTrendCanvas(
                                    points = points,
                                    refMin = refMin,
                                    refMax = refMax,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(170.dp)
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                        .padding(12.dp)
                                )

                                // Tabular point readout
                                val sdf = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    points.reversed().forEach { pt ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("${sdf.format(Date(pt.timestamp))} • ${pt.sampleId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Text(
                                                "${pt.rawValue} ${param.unit}".trim(),
                                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Visit Timeline Header
            item {
                Text(
                    text = "Visit & Report Timeline (${patientOrders.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            items(patientOrders, key = { it.id }) { visit ->
                val critCount = remember(visit, allTests, allResults) {
                    ClinicalInsightsHelper.findOrderCriticalCount(visit, allTests, allResults)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    visit.sampleId,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMonoFamily, fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "${PrintAndShareHelper.formatDateTime(visit.createdAt)} • ${visit.collectionCenter}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            SampleStatusChip(status = visit.status)
                        }

                        if (critCount > 0) {
                            Surface(color = FlagHighBg, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "CRITICAL ALERT: $critCount panic value(s) detected",
                                    color = FlagHighRed,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Text(
                            text = "Tests: ${visit.selectedTests.joinToString(", ") { it.code }} • Ref: ${visit.doctorName}",
                            style = MaterialTheme.typography.bodySmall
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenReceipt(visit) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Receipt (${formatRupee(visit.netPayable)})", style = MaterialTheme.typography.labelMedium)
                            }
                            Button(
                                onClick = { onOpenReport(visit) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Open Report", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClinicalTrendCanvas(
    points: List<TrendPoint>,
    refMin: Double?,
    refMax: Double?,
    modifier: Modifier = Modifier
) {
    val lineColor = TealPrimary
    val normalBandColor = Color(0x2810B981)
    val gridColor = Color(0x3364748B)
    val highColor = FlagHighRed
    val lowColor = FlagLowBlue

    Canvas(modifier = modifier) {
        if (points.isEmpty()) return@Canvas
        val values = points.map { it.numericValue } + listOfNotNull(refMin, refMax)
        val rawMin = values.minOrNull() ?: 0.0
        val rawMax = values.maxOrNull() ?: 1.0
        val pad = ((rawMax - rawMin) * 0.22).coerceAtLeast(1.0)
        val yMin = rawMin - pad
        val yMax = rawMax + pad
        val yRange = (yMax - yMin).coerceAtLeast(0.001)

        fun mapY(v: Double): Float {
            val norm = ((v - yMin) / yRange).toFloat().coerceIn(0f, 1f)
            return size.height * (1f - norm)
        }

        // Subtle horizontal grid lines
        for (i in 0..3) {
            val y = size.height * (i / 3f)
            drawLine(color = gridColor, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = 1.dp.toPx())
        }

        // Normal reference band
        if (refMin != null && refMax != null) {
            val topY = mapY(refMax)
            val botY = mapY(refMin)
            drawRect(
                color = normalBandColor,
                topLeft = Offset(0f, topY),
                size = Size(size.width, (botY - topY).coerceAtLeast(2f))
            )
        }

        val stepX = if (points.size > 1) size.width / (points.size - 1) else 0f
        val coords = points.mapIndexed { idx, pt ->
            val x = if (points.size == 1) size.width / 2f else idx * stepX
            Offset(x, mapY(pt.numericValue))
        }

        if (coords.size > 1) {
            val path = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    lineTo(coords[i].x, coords[i].y)
                }
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        coords.forEachIndexed { idx, ptOffset ->
            val v = points[idx].numericValue
            val dotColor = when {
                refMax != null && v > refMax -> highColor
                refMin != null && v < refMin -> lowColor
                else -> lineColor
            }
            drawCircle(color = Color.White, radius = 6.dp.toPx(), center = ptOffset)
            drawCircle(color = dotColor, radius = 4.5.dp.toPx(), center = ptOffset)
        }
    }
}
