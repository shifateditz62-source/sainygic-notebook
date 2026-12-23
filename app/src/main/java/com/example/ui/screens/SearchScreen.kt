package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.local.FolderWithCount
import com.example.data.local.NoteWithDetails
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FolderPickerDialog
import com.example.ui.components.NoteActionsBottomSheet
import com.example.ui.components.NoteCard
import com.example.ui.components.parseHexColor
import com.example.ui.theme.LocalSainygicColors
import com.example.ui.viewmodel.SearchDateFilter
import com.example.ui.viewmodel.SearchFilterType

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    query: String,
    activeFilter: SearchFilterType,
    dateFilter: SearchDateFilter,
    selectedFolderId: String?,
    folders: List<FolderWithCount>,
    recentSearches: List<String>,
    results: List<NoteWithDetails>,
    onQueryChange: (String) -> Unit,
    onCommitSearch: (String) -> Unit,
    onClearHistory: () -> Unit,
    onFilterChange: (SearchFilterType) -> Unit,
    onDateFilterChange: (SearchDateFilter) -> Unit,
    onFolderFilterChange: (String?) -> Unit,
    onOpenNote: (String) -> Unit,
    onTogglePin: (NoteWithDetails) -> Unit,
    onToggleFavorite: (NoteWithDetails) -> Unit,
    onTogglePrivate: (NoteWithDetails) -> Unit,
    onMoveToFolder: (String, String?) -> Unit,
    onToggleArchive: (NoteWithDetails) -> Unit,
    onMoveToTrash: (String) -> Unit
) {
    val extended = LocalSainygicColors.current
    val keyboard = LocalSoftwareKeyboardController.current
    var showFolderDropdown by remember { mutableStateOf(false) }
    var actionTargetNote by remember { mutableStateOf<NoteWithDetails?>(null) }
    var folderPickerNote by remember { mutableStateOf<NoteWithDetails?>(null) }

    val selectedFolderName = remember(folders, selectedFolderId) {
        folders.firstOrNull { it.folder.id == selectedFolderId }?.folder?.name
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Text(
            text = "Search",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp)
        )

        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search titles, notes, or folders...") },
            singleLine = true,
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
                    }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    onCommitSearch(query)
                    keyboard?.hide()
                }
            ),
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = extended.border
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("search_input")
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Filter Chips row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SearchFilterType.entries) { filter ->
                FilterPill(
                    label = filter.label,
                    selected = activeFilter == filter,
                    onClick = { onFilterChange(filter) }
                )
            }
            item {
                Box {
                    FilterPill(
                        label = selectedFolderName ?: "Folder Filter",
                        selected = selectedFolderId != null,
                        leadingIcon = Icons.Filled.Folder,
                        onClick = { showFolderDropdown = true }
                    )
                    DropdownMenu(
                        expanded = showFolderDropdown,
                        onDismissRequest = { showFolderDropdown = false },
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        DropdownMenuItem(
                            text = { Text("All Folders") },
                            onClick = {
                                showFolderDropdown = false
                                onFolderFilterChange(null)
                            }
                        )
                        folders.forEach { fwc ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        fwc.folder.name,
                                        color = if (fwc.folder.id == selectedFolderId)
                                            parseHexColor(fwc.folder.colorHex)
                                        else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    showFolderDropdown = false
                                    onFolderFilterChange(fwc.folder.id)
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Date Filter row
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(SearchDateFilter.entries) { df ->
                FilterPill(
                    label = df.label,
                    selected = dateFilter == df,
                    onClick = { onDateFilterChange(df) }
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (query.isBlank() && recentSearches.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "RECENT SEARCHES",
                                style = MaterialTheme.typography.labelSmall,
                                color = extended.mutedText
                            )
                            TextButton(
                                onClick = onClearHistory,
                                modifier = Modifier.testTag("clear_search_history_button")
                            ) {
                                Text("Clear History", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            recentSearches.forEach { term ->
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onQueryChange(term) },
                                    color = MaterialTheme.colorScheme.surface,
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(1.dp, extended.border)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.History,
                                            contentDescription = null,
                                            tint = extended.mutedText,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = term,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (results.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No matching notes",
                        subtitle = "Try adjusting your search query or filters.",
                        icon = Icons.Filled.Search
                    )
                }
            } else {
                item {
                    Text(
                        text = "${results.size} ${if (results.size == 1) "RESULT" else "RESULTS"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = extended.mutedText,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(results, key = { it.note.id }) { item ->
                    NoteCard(
                        item = item,
                        onClick = {
                            if (query.isNotBlank()) onCommitSearch(query)
                            onOpenNote(item.note.id)
                        },
                        onLongClick = { actionTargetNote = item }
                    )
                }
            }
        }
    }

    actionTargetNote?.let { target ->
        NoteActionsBottomSheet(
            item = target,
            onDismiss = { actionTargetNote = null },
            onTogglePin = { onTogglePin(target) },
            onToggleFavorite = { onToggleFavorite(target) },
            onTogglePrivate = { onTogglePrivate(target) },
            onMoveToFolder = { folderPickerNote = target },
            onToggleArchive = { onToggleArchive(target) },
            onMoveToTrash = { onMoveToTrash(target.note.id) }
        )
    }

    folderPickerNote?.let { target ->
        FolderPickerDialog(
            folders = folders.map { it.folder },
            currentFolderId = target.note.folderId,
            onSelectFolder = { newFolderId -> onMoveToFolder(target.note.id, newFolderId) },
            onDismiss = { folderPickerNote = null }
        )
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    val extended = LocalSainygicColors.current
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else extended.border
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) Color.White else extended.mutedText,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
