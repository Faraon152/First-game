package com.example.ui.sanctuary

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timelapse
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.GameSoundEngine
import com.example.audio.SoundEvent
import com.example.data.SKILL_TREE_NODES
import com.example.data.SkillBranch
import com.example.data.SkillNodeDef
import com.example.data.SkillTreeCodec
import com.example.data.WardenProfile
import com.example.ui.theme.AshSlate
import com.example.ui.theme.BorderRune
import com.example.ui.theme.CharcoalStone
import com.example.ui.theme.ChronoViolet
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.JadeSoul
import com.example.ui.theme.MistGray
import com.example.ui.theme.MoltenAmber
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.ParchmentIvory
import com.example.ui.theme.SpectralCyan
import kotlin.math.roundToInt

private fun branchColor(branch: SkillBranch): Color = when (branch) {
    SkillBranch.CORE -> MoltenAmber
    SkillBranch.BLADE -> CrimsonEmber
    SkillBranch.CHRONO -> SpectralCyan
    SkillBranch.WARD -> MoltenAmber
    SkillBranch.BASTION -> JadeSoul
}

private fun nodeIcon(node: SkillNodeDef): ImageVector = when {
    node.id == "core_awakening" -> Icons.Filled.CenterFocusStrong
    node.id == "blade_crit" || node.id == "blade_keystone" -> Icons.Filled.LocalFireDepartment
    node.id.startsWith("blade") -> Icons.Filled.FlashOn
    node.id == "chrono_dash" -> Icons.Filled.FastForward
    node.id == "chrono_nova" || node.id == "chrono_keystone" -> Icons.Filled.AutoAwesome
    node.id.startsWith("chrono") -> Icons.Filled.Timelapse
    node.id == "ward_magnet" -> Icons.Filled.AcUnit
    node.id.startsWith("ward") -> Icons.Filled.Bolt
    node.id == "vit_armor" || node.id == "vit_keystone" -> Icons.Filled.Shield
    node.id == "vit_respawn" -> Icons.Filled.Favorite
    else -> Icons.Filled.Security
}

@Composable
internal fun SkillTreeTabContent(
    profile: WardenProfile,
    skillRanks: Map<String, Int>,
    onUpgradeNode: (SkillNodeDef) -> Unit
) {
    var selectedNodeId by remember { mutableStateOf("core_awakening") }
    var activeFocusBranch by remember { mutableStateOf(SkillBranch.CORE) }
    val selectedNode = SkillTreeCodec.nodeById(selectedNodeId) ?: SKILL_TREE_NODES.first()

    val investedTotal = SkillTreeCodec.totalInvestedRanks(skillRanks)
    val maxTotal = SkillTreeCodec.totalMaxRanks()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Header + Invested Summary + Branch Focus Chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Древо Прокачки",
                    style = MaterialTheme.typography.titleLarge,
                    color = ParchmentIvory
                )
                Text(
                    text = "Перетаскивайте карту и нажимайте на узлы рун",
                    style = MaterialTheme.typography.labelSmall,
                    color = MistGray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                color = CharcoalStone,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, MoltenAmber.copy(alpha = 0.55f))
            ) {
                Text(
                    text = "РАНГОВ: $investedTotal/$maxTotal",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MoltenAmber,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        // Branch Quick-Jump Pills
        var panTargetX by remember { mutableFloatStateOf(0.50f) }
        var panTargetY by remember { mutableFloatStateOf(0.50f) }
        var panTriggerSeq by remember { mutableStateOf(0) }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SkillBranch.entries.forEach { branch ->
                val accent = branchColor(branch)
                val selected = activeFocusBranch == branch
                Surface(
                    color = if (selected) accent.copy(alpha = 0.22f) else CharcoalStone,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (selected) accent else BorderRune),
                    modifier = Modifier
                        .clickable {
                            GameSoundEngine.play(SoundEvent.UI_CLICK)
                            activeFocusBranch = branch
                            when (branch) {
                                SkillBranch.CORE -> {
                                    panTargetX = 0.50f; panTargetY = 0.50f
                                    selectedNodeId = "core_awakening"
                                }
                                SkillBranch.BLADE -> {
                                    panTargetX = 0.25f; panTargetY = 0.26f
                                    selectedNodeId = "blade_edge"
                                }
                                SkillBranch.CHRONO -> {
                                    panTargetX = 0.75f; panTargetY = 0.26f
                                    selectedNodeId = "chrono_pool"
                                }
                                SkillBranch.WARD -> {
                                    panTargetX = 0.75f; panTargetY = 0.74f
                                    selectedNodeId = "ward_blueprint"
                                }
                                SkillBranch.BASTION -> {
                                    panTargetX = 0.25f; panTargetY = 0.74f
                                    selectedNodeId = "vit_gate"
                                }
                            }
                            panTriggerSeq++
                        }
                        .testTag("branch_focus_${branch.name.lowercase()}")
                ) {
                    Text(
                        text = branch.titleRu,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) ParchmentIvory else MistGray,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // 2. Interactive 2D Pannable Skill Tree Constellation
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ObsidianSurface)
                .border(1.dp, BorderRune, RoundedCornerShape(16.dp))
                .clipToBounds()
        ) {
            val density = LocalDensity.current
            val viewWPx = with(density) { maxWidth.toPx() }
            val viewHPx = with(density) { maxHeight.toPx() }
            val boardW = 920.dp
            val boardH = 780.dp
            val boardWPx = with(density) { boardW.toPx() }
            val boardHPx = with(density) { boardH.toPx() }

            val minPanX = (viewWPx - boardWPx).coerceAtMost(0f)
            val minPanY = (viewHPx - boardHPx).coerceAtMost(0f)

            var rawPanX by remember(viewWPx, panTriggerSeq) {
                mutableFloatStateOf((viewWPx * 0.5f - boardWPx * panTargetX).coerceIn(minPanX, 0f))
            }
            var rawPanY by remember(viewHPx, panTriggerSeq) {
                mutableFloatStateOf((viewHPx * 0.5f - boardHPx * panTargetY).coerceIn(minPanY, 0f))
            }

            val animPanX by animateFloatAsState(
                targetValue = rawPanX,
                animationSpec = tween(durationMillis = 120),
                label = "treePanX"
            )
            val animPanY by animateFloatAsState(
                targetValue = rawPanY,
                animationSpec = tween(durationMillis = 120),
                label = "treePanY"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(minPanX, minPanY) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            rawPanX = (rawPanX + dragAmount.x).coerceIn(minPanX, 0f)
                            rawPanY = (rawPanY + dragAmount.y).coerceIn(minPanY, 0f)
                        }
                    }
            ) {
                Box(
                    modifier = Modifier
                        .offset { IntOffset(animPanX.roundToInt(), animPanY.roundToInt()) }
                        .size(width = boardW, height = boardH)
                ) {
                    // Background Glows, Concentric Rings & Branch Lines
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cw = size.width
                        val ch = size.height
                        val center = Offset(cw * 0.50f, ch * 0.50f)

                        // Subtle quadrant aura glows
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(CrimsonEmber.copy(alpha = 0.10f), Color.Transparent),
                                center = Offset(cw * 0.22f, ch * 0.24f),
                                radius = cw * 0.28f
                            ),
                            center = Offset(cw * 0.22f, ch * 0.24f),
                            radius = cw * 0.28f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(SpectralCyan.copy(alpha = 0.10f), Color.Transparent),
                                center = Offset(cw * 0.78f, ch * 0.24f),
                                radius = cw * 0.28f
                            ),
                            center = Offset(cw * 0.78f, ch * 0.24f),
                            radius = cw * 0.28f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(MoltenAmber.copy(alpha = 0.10f), Color.Transparent),
                                center = Offset(cw * 0.78f, ch * 0.76f),
                                radius = cw * 0.28f
                            ),
                            center = Offset(cw * 0.78f, ch * 0.76f),
                            radius = cw * 0.28f
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(JadeSoul.copy(alpha = 0.10f), Color.Transparent),
                                center = Offset(cw * 0.22f, ch * 0.76f),
                                radius = cw * 0.28f
                            ),
                            center = Offset(cw * 0.22f, ch * 0.76f),
                            radius = cw * 0.28f
                        )

                        // Concentric rune circles
                        listOf(0.18f, 0.34f, 0.50f).forEach { rFrac ->
                            drawCircle(
                                color = BorderRune.copy(alpha = 0.28f),
                                radius = minOf(cw, ch) * rFrac,
                                center = center,
                                style = Stroke(
                                    width = 1.5f,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f))
                                )
                            )
                        }

                        // Connection conduits between parent & child nodes
                        SKILL_TREE_NODES.forEach { node ->
                            val end = Offset(node.gridX * cw, node.gridY * ch)
                            val childRank = skillRanks[node.id] ?: 0
                            val childUnlocked = SkillTreeCodec.isNodeUnlocked(node, skillRanks)
                            val accent = branchColor(node.branch)

                            node.parentIds.forEach { parentId ->
                                val parent = SkillTreeCodec.nodeById(parentId) ?: return@forEach
                                val start = Offset(parent.gridX * cw, parent.gridY * ch)
                                val parentRank = skillRanks[parent.id] ?: 0
                                when {
                                    childRank > 0 && parentRank > 0 -> {
                                        drawLine(
                                            color = accent.copy(alpha = 0.25f),
                                            start = start,
                                            end = end,
                                            strokeWidth = 12f
                                        )
                                        drawLine(
                                            color = accent,
                                            start = start,
                                            end = end,
                                            strokeWidth = 4.5f
                                        )
                                    }
                                    childUnlocked && parentRank > 0 -> {
                                        drawLine(
                                            color = accent.copy(alpha = 0.55f),
                                            start = start,
                                            end = end,
                                            strokeWidth = 3f,
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                                        )
                                    }
                                    else -> {
                                        drawLine(
                                            color = BorderRune.copy(alpha = 0.45f),
                                            start = start,
                                            end = end,
                                            strokeWidth = 2.5f
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Render the 21 interactive Skill Nodes
                    SKILL_TREE_NODES.forEach { node ->
                        val rank = skillRanks[node.id] ?: 0
                        val unlocked = SkillTreeCodec.isNodeUnlocked(node, skillRanks)
                        val isMax = rank >= node.maxRank
                        val canAfford = unlocked && !isMax && profile.ashShards >= node.costForNextRank(rank)
                        val isSelected = selectedNode.id == node.id
                        val accent = branchColor(node.branch)

                        val boxW = 104.dp
                        val boxH = 92.dp
                        val xPx = (node.gridX * boardWPx - with(density) { boxW.toPx() } / 2f).roundToInt()
                        val yPx = (node.gridY * boardHPx - with(density) { (if (node.isKeystone) 70.dp else 58.dp).toPx() } / 2f).roundToInt()

                        Column(
                            modifier = Modifier
                                .offset { IntOffset(xPx, yPx) }
                                .width(boxW)
                                .clickable {
                                    GameSoundEngine.play(SoundEvent.UI_CLICK)
                                    selectedNodeId = node.id
                                }
                                .testTag("skill_node_${node.id}"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val circleSize = if (node.isKeystone) 66.dp else 56.dp
                            Box(
                                modifier = Modifier
                                    .size(circleSize)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            rank > 0 -> accent.copy(alpha = 0.26f)
                                            unlocked -> CharcoalStone
                                            else -> ObsidianVoid.copy(alpha = 0.90f)
                                        }
                                    )
                                    .border(
                                        width = when {
                                            isSelected -> 2.8.dp
                                            rank > 0 -> 2.dp
                                            canAfford -> 1.8.dp
                                            else -> 1.2.dp
                                        },
                                        color = when {
                                            isSelected -> ParchmentIvory
                                            rank > 0 -> accent
                                            canAfford -> accent.copy(alpha = 0.85f)
                                            unlocked -> BorderRune
                                            else -> BorderRune.copy(alpha = 0.45f)
                                        },
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (unlocked) nodeIcon(node) else Icons.Filled.Lock,
                                    contentDescription = node.titleRu,
                                    tint = when {
                                        rank > 0 -> accent
                                        unlocked -> ParchmentIvory.copy(alpha = 0.82f)
                                        else -> MistGray.copy(alpha = 0.40f)
                                    },
                                    modifier = Modifier.size(if (node.isKeystone) 26.dp else 22.dp)
                                )
                            }

                            Spacer(Modifier.height(2.dp))
                            Surface(
                                color = ObsidianVoid.copy(alpha = 0.88f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (rank > 0) accent.copy(alpha = 0.7f) else BorderRune.copy(alpha = 0.6f)
                                )
                            ) {
                                Text(
                                    text = "$rank/${node.maxRank}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isMax -> accent
                                        rank > 0 -> ParchmentIvory
                                        canAfford -> MoltenAmber
                                        else -> MistGray
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                            Text(
                                text = node.titleRu,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.5.sp,
                                color = if (unlocked) ParchmentIvory else MistGray.copy(alpha = 0.55f),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 3. Bottom Selected Node Inspector + Upgrade CTA
        val selRank = skillRanks[selectedNode.id] ?: 0
        val selUnlocked = SkillTreeCodec.isNodeUnlocked(selectedNode, skillRanks)
        val selMax = selRank >= selectedNode.maxRank
        val selCost = selectedNode.costForNextRank(selRank)
        val selCanAfford = selUnlocked && !selMax && profile.ashShards >= selCost
        val selAccent = branchColor(selectedNode.branch)

        Surface(
            color = CharcoalStone,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.2.dp, selAccent.copy(alpha = 0.75f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("skill_node_inspector")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Surface(
                            color = selAccent.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(1.dp, selAccent.copy(alpha = 0.6f))
                        ) {
                            Text(
                                text = selectedNode.branch.titleRu.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = selAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = selectedNode.titleRu,
                            style = MaterialTheme.typography.titleMedium,
                            color = ParchmentIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "РАНГ $selRank/${selectedNode.maxRank}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = selAccent
                    )
                }

                Text(
                    text = "${selectedNode.descriptionRu} (${selectedNode.perRankBonusRu})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MistGray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val lockHint = if (!selUnlocked) {
                    val reqTitles = selectedNode.parentIds.mapNotNull { SkillTreeCodec.nodeById(it)?.titleRu }
                    "Требуется (1+ ранг): ${reqTitles.joinToString(" или ")}"
                } else null

                if (lockHint != null) {
                    Text(
                        text = lockHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonEmber
                    )
                }

                Button(
                    onClick = { onUpgradeNode(selectedNode) },
                    enabled = selCanAfford,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = selAccent,
                        contentColor = ObsidianVoid,
                        disabledContainerColor = AshSlate,
                        disabledContentColor = MistGray
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("upgrade_skill_node_button")
                ) {
                    Icon(
                        imageVector = if (selUnlocked) Icons.Filled.Upgrade else Icons.Filled.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            !selUnlocked -> "УЗЕЛ ЗАБЛОКИРОВАН"
                            selMax -> "МАКСИМАЛЬНЫЙ РАНГ"
                            selRank == 0 -> "ИЗУЧИТЬ • $selCost ОСКОЛКОВ"
                            else -> "УЛУЧШИТЬ • $selCost ОСКОЛКОВ"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
