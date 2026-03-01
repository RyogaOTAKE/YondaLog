package com.yondalog.ui.screen.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

enum class BottomTab {
    BOOKS,
    MEMOS,
    STATS,
    SETTINGS
}

@Composable
fun BottomNavBar(
    selected: BottomTab,
    onBooks: () -> Unit,
    onMemos: () -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit
) {
    BottomAppBar(
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            BottomNavItem(
                label = "本一覧",
                selected = selected == BottomTab.BOOKS,
                icon = Icons.Default.MenuBook,
                onClick = onBooks
            )
            BottomNavItem(
                label = "メモ一覧",
                selected = selected == BottomTab.MEMOS,
                icon = Icons.Default.Notes,
                onClick = onMemos
            )
            BottomNavItem(
                label = "統計",
                selected = selected == BottomTab.STATS,
                icon = Icons.Default.BarChart,
                onClick = onStats
            )
            BottomNavItem(
                label = "設定",
                selected = selected == BottomTab.SETTINGS,
                icon = Icons.Default.Settings,
                onClick = onSettings
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    icon: ImageVector,
    onClick: () -> Unit
) {
    val color = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    TextButton(onClick = onClick) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = color)
            Text(label, color = color)
        }
    }
}
