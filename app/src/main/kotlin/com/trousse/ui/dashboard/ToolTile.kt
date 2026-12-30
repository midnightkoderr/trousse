package com.trousse.ui.dashboard

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.trousse.R
import com.trousse.tools.Tool

/** Opens [tool] on a tap and its menu on a long press. [onPin] is null if the launcher can't pin shortcuts. */
@Composable
fun ToolTile(
    tool: Tool,
    favorite: Boolean,
    onOpen: () -> Unit,
    onFavoriteChange: (Boolean) -> Unit,
    onPin: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var menuOpen by remember { mutableStateOf(false) }
    val favoriteLabel = stringResource(if (favorite) R.string.remove_favorite else R.string.add_favorite)
    val toggleFavorite = {
        haptics.performHapticFeedback(if (favorite) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
        onFavoriteChange(!favorite)
    }

    Box(modifier) {
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .clip(CardDefaults.elevatedShape)
                .combinedClickable(
                    onLongClickLabel = stringResource(R.string.tool_options),
                    // Gives haptic feedback by itself
                    onLongClick = { menuOpen = true },
                    onClick = onOpen,
                ),
            colors = if (favorite) {
                CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            } else {
                CardDefaults.elevatedCardColors()
            },
        ) {
            Column(
                Modifier
                    .heightIn(min = 136.dp)
                    .padding(start = 16.dp, bottom = 16.dp),
            ) {
                Row {
                    Icon(
                        painterResource(tool.icon),
                        contentDescription = null,
                        modifier = Modifier
                            .padding(top = 16.dp)
                            .size(32.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = toggleFavorite) {
                        Icon(
                            painterResource(if (favorite) R.drawable.ic_star_filled else R.drawable.ic_star),
                            contentDescription = favoriteLabel,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Text(
                    stringResource(tool.title),
                    modifier = Modifier.padding(top = 12.dp, end = 16.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    stringResource(tool.description),
                    modifier = Modifier.padding(end = 16.dp),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(favoriteLabel) },
                onClick = {
                    menuOpen = false
                    toggleFavorite()
                },
            )
            if (onPin != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.pin_to_home_screen)) },
                    onClick = {
                        menuOpen = false
                        onPin()
                    },
                )
            }
        }
    }
}
