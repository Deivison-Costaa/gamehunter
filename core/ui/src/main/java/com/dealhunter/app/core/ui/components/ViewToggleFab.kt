package com.dealhunter.app.core.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

@Composable
fun ViewToggleFab(
    currentMode: ViewMode,
    onClick: () -> Unit,
) {
    FloatingActionButton(
        onClick = onClick,
        containerColor = MaterialTheme.colorScheme.primary,
    ) {
        Icon(
            imageVector = if (currentMode == ViewMode.GRID) Icons.Default.ViewList else Icons.Default.GridView,
            contentDescription = if (currentMode == ViewMode.GRID) "Modo lista" else "Modo grade",
            tint = MaterialTheme.colorScheme.onPrimary,
        )
    }
}
