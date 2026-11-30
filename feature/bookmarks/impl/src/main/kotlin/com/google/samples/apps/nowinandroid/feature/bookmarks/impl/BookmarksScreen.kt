/*
 * Copyright 2022 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.google.samples.apps.nowinandroid.feature.bookmarks.impl

import androidx.annotation.VisibleForTesting
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.samples.apps.nowinandroid.core.designsystem.component.NiaButton
import com.google.samples.apps.nowinandroid.core.designsystem.component.NiaLoadingWheel
import com.google.samples.apps.nowinandroid.core.designsystem.component.scrollbar.DraggableScrollbar
import com.google.samples.apps.nowinandroid.core.designsystem.component.scrollbar.rememberDraggableScroller
import com.google.samples.apps.nowinandroid.core.designsystem.component.scrollbar.scrollbarState
import com.google.samples.apps.nowinandroid.core.designsystem.icon.NiaIcons
import com.google.samples.apps.nowinandroid.core.designsystem.theme.LocalTintTheme
import com.google.samples.apps.nowinandroid.core.designsystem.theme.NiaTheme
import com.google.samples.apps.nowinandroid.core.model.data.UserNewsResource
import com.google.samples.apps.nowinandroid.core.model.data.mapToSelectionUserNewsResources
import com.google.samples.apps.nowinandroid.core.ui.NewsFeedUiState
import com.google.samples.apps.nowinandroid.core.ui.NewsFeedUiState.Loading
import com.google.samples.apps.nowinandroid.core.ui.NewsFeedUiState.Success
import com.google.samples.apps.nowinandroid.core.ui.TrackScreenViewEvent
import com.google.samples.apps.nowinandroid.core.ui.TrackScrollJank
import com.google.samples.apps.nowinandroid.core.ui.UserNewsResourcePreviewParameterProvider
import com.google.samples.apps.nowinandroid.core.ui.newsFeed
import com.google.samples.apps.nowinandroid.feature.bookmarks.api.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BookmarksScreen(
    onTopicClick: (String) -> Unit,
    onShowSnackbar: suspend (String, String?) -> Boolean,
    modifier: Modifier = Modifier,
    viewModel: BookmarksViewModel = hiltViewModel(),
) {
    val feedState by viewModel.feedUiState.collectAsStateWithLifecycle()
    val selectedResources by viewModel.selectedResources.collectAsStateWithLifecycle()

    Box(modifier) {
        BookmarksScreen(
            feedState = feedState,
            onShowSnackbar = onShowSnackbar,
            removeFromBookmarks = viewModel::removeFromSavedResources,
            isMultiSelectOn = viewModel.isMultiSelectOn,
            numSelected = selectedResources.size,
            onNewsResourceViewed = { viewModel.setNewsResourceViewed(it, true) },
            onTopicClick = onTopicClick,
            shouldDisplayUndoBookmark = viewModel.shouldDisplayUndoBookmark,
            undoBookmarkRemoval = viewModel::undoBookmarkRemoval,
            clearUndoState = viewModel::clearUndoState,
            onUpdateNote = viewModel::shouldShowNoteBottomSheet,
            onToggleSelection = viewModel::onToggleSelection,
            onInitMultiSelect = viewModel::onInitMultiSelection,
            onClearAllSelection = viewModel::onClearAllSelection,
            onSubmitMultiSelection = viewModel::onSubmitMultiSelection,
        )

        val activeUserNewsResource = viewModel.activeUserNewsResource
        if (viewModel.showNoteBottomSheet && activeUserNewsResource != null) {
            ModalBottomSheet(
                onDismissRequest = viewModel::dismissNoteBottomSheet,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            ) {
                NoteBottomSheetView(
                    modifier = Modifier.fillMaxWidth(),
                    userNewsResource = activeUserNewsResource,
                    onNoteUpdated = { updatedResource ->
                        viewModel.updateUserNewsResource(updatedResource)
                        viewModel.dismissNoteBottomSheet()
                    },
                )
            }
        }
    }
}

/**
 * Displays the user's bookmarked articles. Includes support for loading and empty states.
 */
@VisibleForTesting(otherwise = VisibleForTesting.PRIVATE)
@Composable
internal fun BookmarksScreen(
    feedState: NewsFeedUiState,
    onShowSnackbar: suspend (String, String?) -> Boolean,
    removeFromBookmarks: (String) -> Unit,
    onNewsResourceViewed: (String) -> Unit,
    onTopicClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    shouldDisplayUndoBookmark: Boolean = false,
    isMultiSelectOn: Boolean = false,
    numSelected: Int = 0,
    undoBookmarkRemoval: () -> Unit = {},
    clearUndoState: () -> Unit = {},
    onUpdateNote: (UserNewsResource) -> Unit = {},
    onToggleSelection: (String) -> Unit = {},
    onInitMultiSelect: (String) -> Unit = {},
    onClearAllSelection: () -> Unit = {},
    onSubmitMultiSelection: () -> Unit = {},
) {
    val bookmarkRemovedMessage = stringResource(id = R.string.feature_bookmarks_api_removed)
    val undoText = stringResource(id = R.string.feature_bookmarks_api_undo)

    LaunchedEffect(shouldDisplayUndoBookmark) {
        if (shouldDisplayUndoBookmark) {
            val snackBarResult = onShowSnackbar(bookmarkRemovedMessage, undoText)
            if (snackBarResult) {
                undoBookmarkRemoval()
            } else {
                clearUndoState()
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        clearUndoState()
    }

    when (feedState) {
        Loading -> LoadingState(modifier)
        is Success -> if (feedState.feed.isNotEmpty()) {
            BookmarksGrid(
                feedState = feedState,
                removeFromBookmarks = removeFromBookmarks,
                onNewsResourceViewed = onNewsResourceViewed,
                onTopicClick = onTopicClick,
                modifier = modifier,
                isMultiSelectOn = isMultiSelectOn,
                numSelected = numSelected,
                onUpdateNote = onUpdateNote,
                onToggleSelection = onToggleSelection,
                onInitMultiSelect = onInitMultiSelect,
                onClearAllSelection = onClearAllSelection,
                onSubmitMultiSelection = onSubmitMultiSelection,
            )
        } else {
            EmptyState(modifier)
        }
    }

    TrackScreenViewEvent(screenName = "Saved")
}

@Composable
private fun LoadingState(modifier: Modifier = Modifier) {
    NiaLoadingWheel(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentSize()
            .testTag("bookmarks:loading"),
        contentDesc = stringResource(id = R.string.feature_bookmarks_api_loading),
    )
}

@Composable
private fun BookmarksGrid(
    feedState: NewsFeedUiState,
    removeFromBookmarks: (String) -> Unit,
    onNewsResourceViewed: (String) -> Unit,
    onTopicClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    isMultiSelectOn: Boolean = false,
    numSelected: Int = 0,
    onUpdateNote: (UserNewsResource) -> Unit = {},
    onToggleSelection: (String) -> Unit = {},
    onInitMultiSelect: (String) -> Unit = {},
    onClearAllSelection: () -> Unit = {},
    onSubmitMultiSelection: () -> Unit = {}
) {
    val scrollableState = rememberLazyStaggeredGridState()
    TrackScrollJank(scrollableState = scrollableState, stateName = "bookmarks:grid")

    Column(
        modifier = modifier.fillMaxSize(),
    ) {
        if (isMultiSelectOn) {
            MultiSelectionIndicator(
                numSelected = numSelected,
                onClearAllSelection = onClearAllSelection,
                onSubmitMultiSelection = onSubmitMultiSelection,
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Adaptive(300.dp),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalItemSpacing = 24.dp,
                state = scrollableState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("bookmarks:feed"),
            ) {
                newsFeed(
                    feedState = feedState,
                    isFromBookMarkScreen = true,
                    isMultiSelectOn = isMultiSelectOn,
                    numSelected = numSelected,
                    onNewsResourcesCheckedChanged = { id, _ -> removeFromBookmarks(id) },
                    onNewsResourceViewed = onNewsResourceViewed,
                    onTopicClick = onTopicClick,
                    onUpdateNote = onUpdateNote,
                    onToggleSelection = onToggleSelection,
                    onInitMultiSelect = onInitMultiSelect,
                )
                item(span = StaggeredGridItemSpan.FullLine) {
                    Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
                }
            }
            val itemsAvailable = when (feedState) {
                Loading -> 1
                is Success -> feedState.feed.size
            }
            val scrollbarState = scrollableState.scrollbarState(
                itemsAvailable = itemsAvailable,
            )
            scrollableState.DraggableScrollbar(
                modifier = Modifier
                    .fillMaxHeight()
                    .windowInsetsPadding(WindowInsets.systemBars)
                    .padding(horizontal = 2.dp)
                    .align(Alignment.CenterEnd),
                state = scrollbarState,
                orientation = Orientation.Vertical,
                onThumbMoved = scrollableState.rememberDraggableScroller(
                    itemsAvailable = itemsAvailable,
                ),
            )
        }


    }


}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .padding(16.dp)
            .fillMaxSize()
            .testTag("bookmarks:empty"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val iconTint = LocalTintTheme.current.iconTint
        Image(
            modifier = Modifier.fillMaxWidth(),
            painter = painterResource(id = R.drawable.feature_bookmarks_api_mg_empty_bookmarks),
            colorFilter = if (iconTint != Color.Unspecified) ColorFilter.tint(iconTint) else null,
            contentDescription = null,
        )

        Spacer(modifier = Modifier.height(48.dp))

        Text(
            text = stringResource(id = R.string.feature_bookmarks_api_empty_error),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(id = R.string.feature_bookmarks_api_empty_description),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun MultiSelectionIndicator(
    numSelected: Int,
    onClearAllSelection: () -> Unit,
    onSubmitMultiSelection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("bookmarks:multiSelectIndicator"),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onClearAllSelection,
                modifier = Modifier.testTag("bookmarks:clearSelection"),
            ) {
                Icon(
                    imageVector = NiaIcons.Close,
                    contentDescription = "Clear selection",
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "$numSelected selected",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            NiaButton(
                onClick = onSubmitMultiSelection,
                enabled = numSelected > 0,
                modifier = Modifier.testTag("bookmarks:submitMultiSelection"),
                text = { Text("Unbookmark") },
                leadingIcon = {
                    Icon(
                        imageVector = NiaIcons.BookmarkBorder,
                        contentDescription = null,
                    )
                },
            )
        }
    }
}

@Preview
@Composable
private fun MultiSelectionIndicatorPreview() {
    NiaTheme {
        MultiSelectionIndicator(
            numSelected = 3,
            onClearAllSelection = {},
            onSubmitMultiSelection = {},
        )
    }
}

@Preview
@Composable
private fun LoadingStatePreview() {
    NiaTheme {
        LoadingState()
    }
}

@Preview
@Composable
private fun BookmarksGridPreview(
    @PreviewParameter(UserNewsResourcePreviewParameterProvider::class)
    userNewsResources: List<UserNewsResource>,
) {
    NiaTheme {
        BookmarksGrid(
            feedState = Success(userNewsResources.mapToSelectionUserNewsResources()),
            removeFromBookmarks = {},
            onNewsResourceViewed = {},
            onTopicClick = {},
        )
    }
}

@Preview
@Composable
private fun EmptyStatePreview() {
    NiaTheme {
        EmptyState()
    }
}
