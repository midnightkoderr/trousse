package com.trousse.ui.dashboard

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.trousse.R
import com.trousse.data.UserPreferences
import com.trousse.tools.Tool
import com.trousse.tools.ToolCategory
import com.trousse.tools.ToolSections
import com.trousse.tools.ToolShortcuts
import com.trousse.tools.filterTools

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onOpen: (Tool) -> Unit,
    viewModel: DashboardViewModel = viewModel(factory = DashboardViewModel.Factory),
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = { preferences?.let { OptionsMenu(it, viewModel::setWallpaperColors) } },
            )
        },
        contentWindowInsets = WindowInsets.safeDrawing,
    ) { padding ->
        Column(
            Modifier
                .padding(top = padding.calculateTopPadding())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        ) {
            SearchField(
                query = viewModel.query,
                onQueryChange = { viewModel.query = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
            CategoryChips(selected = viewModel.category, onSelect = { viewModel.category = it })
            // The grid waits for the favorites, so that tiles don't jump to the top after the first frame
            preferences?.let {
                ToolGrid(
                    query = viewModel.query,
                    category = viewModel.category,
                    favorites = it.favorites,
                    onOpen = onOpen,
                    onFavoriteChange = viewModel::setFavorite,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = padding.calculateBottomPadding() + 16.dp,
                    ),
                )
            }
        }
    }
}

@Composable
private fun OptionsMenu(preferences: UserPreferences, onWallpaperColorsChange: (Boolean) -> Unit) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) {
        Icon(painterResource(R.drawable.ic_more), contentDescription = stringResource(R.string.more_options))
    }
    DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.wallpaper_colors)) },
            onClick = { onWallpaperColorsChange(!preferences.wallpaperColors) },
            trailingIcon = { Checkbox(checked = preferences.wallpaperColors, onCheckedChange = null) },
        )
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier,
        placeholder = { Text(stringResource(R.string.search_tools)) },
        leadingIcon = { Icon(painterResource(R.drawable.ic_search), contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.clear_search),
                    )
                }
            }
        },
        singleLine = true,
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
    )
}

@Composable
private fun CategoryChips(selected: ToolCategory?, onSelect: (ToolCategory?) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ToolCategory.entries.forEach { category ->
            FilterChip(
                selected = category == selected,
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    // A second tap shows all categories again
                    onSelect(category.takeIf { it != selected })
                },
                label = { Text(stringResource(category.title)) },
            )
        }
    }
}

@Composable
private fun ToolGrid(
    query: String,
    category: ToolCategory?,
    favorites: Set<Tool>,
    onOpen: (Tool) -> Unit,
    onFavoriteChange: (Tool, Boolean) -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val canPin = remember(context) { ToolShortcuts.isSupported(context) }
    val searchTexts = Tool.entries.associateWith { tool ->
        listOf(tool.title, tool.description, tool.keywords, tool.category.title)
            .map { stringResource(it) }
            .joinToString(" ")
    }
    val sections: ToolSections = remember(query, category, favorites, searchTexts) {
        filterTools(query, category, favorites, searchTexts::getValue)
    }

    fun LazyGridScope.tiles(tools: List<Tool>) {
        items(tools, key = { it.id }) { tool ->
            ToolTile(
                tool = tool,
                favorite = tool in favorites,
                onOpen = { onOpen(tool) },
                onFavoriteChange = { onFavoriteChange(tool, it) },
                onPin = if (canPin) ({ ToolShortcuts.requestPin(context, tool) }) else null,
                modifier = Modifier.animateItem(),
            )
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 156.dp),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (sections.favorites.isNotEmpty()) {
            header(R.string.favorites)
            tiles(sections.favorites)
            if (sections.others.isNotEmpty()) header(R.string.all_tools)
        }
        tiles(sections.others)
        if (sections.isEmpty) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(stringResource(R.string.no_tools_found), Modifier.padding(vertical = 24.dp))
            }
        }
    }
}

private fun LazyGridScope.header(title: Int) {
    item(key = title, span = { GridItemSpan(maxLineSpan) }) {
        Text(
            stringResource(title),
            modifier = Modifier
                .padding(top = 8.dp)
                .semantics { heading() },
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}
