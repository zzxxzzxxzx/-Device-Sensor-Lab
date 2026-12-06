package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Monitor
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LabTool
import com.example.ui.theme.LabMonoTypography
import com.example.ui.theme.LocalLabColors

private data class LabToolCardSpec(
    val tool: LabTool,
    val titleRes: Int,
    val descRes: Int,
    val badge: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun LabScreen(
    onLaunchTool: (LabTool) -> Unit,
    modifier: Modifier = Modifier
) {
    val labColors = LocalLabColors.current
    val tools = listOf(
        LabToolCardSpec(
            tool = LabTool.MULTI_TOUCH,
            titleRes = R.string.lab_tool_multitouch,
            descRes = R.string.lab_tool_multitouch_desc,
            badge = "TOUCH",
            icon = Icons.Filled.TouchApp,
            testTag = "lab_card_multitouch"
        ),
        LabToolCardSpec(
            tool = LabTool.DISPLAY_TEST,
            titleRes = R.string.lab_tool_display,
            descRes = R.string.lab_tool_display_desc,
            badge = "RGB + GRAY",
            icon = Icons.Filled.Monitor,
            testTag = "lab_card_display"
        ),
        LabToolCardSpec(
            tool = LabTool.HAPTICS,
            titleRes = R.string.lab_tool_haptics,
            descRes = R.string.lab_tool_haptics_desc,
            badge = "ACTUATOR",
            icon = Icons.Filled.Vibration,
            testTag = "lab_card_haptics"
        ),
        LabToolCardSpec(
            tool = LabTool.AUDIO_STEREO,
            titleRes = R.string.lab_tool_audio,
            descRes = R.string.lab_tool_audio_desc,
            badge = "440 Hz PCM",
            icon = Icons.Filled.GraphicEq,
            testTag = "lab_card_audio"
        )
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("lab_tools_grid"),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(span = { GridItemSpan(2) }, key = "lab_intro_header") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, labColors.cardBorder)
                ) {
                    Text(
                        text = stringResource(R.string.lab_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            items(tools, key = { it.tool.name }) { spec ->
                val accent = when (spec.tool) {
                    LabTool.MULTI_TOUCH -> MaterialTheme.colorScheme.primary
                    LabTool.DISPLAY_TEST -> MaterialTheme.colorScheme.secondary
                    LabTool.HAPTICS -> labColors.warning
                    LabTool.AUDIO_STEREO -> labColors.good
                }
                LabDiagnosticCard(
                    title = stringResource(spec.titleRes),
                    description = stringResource(spec.descRes),
                    badge = spec.badge,
                    icon = spec.icon,
                    accentColor = accent,
                    testTag = spec.testTag,
                    onClick = { onLaunchTool(spec.tool) }
                )
            }
        }
    }
}

@Composable
private fun LabDiagnosticCard(
    title: String,
    description: String,
    badge: String,
    icon: ImageVector,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit
) {
    val labColors = LocalLabColors.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(192.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, labColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3
                )
            }

            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, labColors.cardBorder)
            ) {
                Text(
                    text = badge,
                    style = LabMonoTypography.badge,
                    color = accentColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
