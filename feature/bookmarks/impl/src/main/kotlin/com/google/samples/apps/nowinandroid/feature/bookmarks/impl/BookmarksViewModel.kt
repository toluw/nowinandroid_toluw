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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.samples.apps.nowinandroid.core.data.repository.UserDataRepository
import com.google.samples.apps.nowinandroid.core.data.repository.UserNewsResourceRepository
import com.google.samples.apps.nowinandroid.core.model.data.SelectionUserNewsResource
import com.google.samples.apps.nowinandroid.core.model.data.UserNewsResource
import com.google.samples.apps.nowinandroid.core.ui.NewsFeedUiState
import com.google.samples.apps.nowinandroid.core.ui.NewsFeedUiState.Loading
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BookmarksViewModel @Inject constructor(
    private val userDataRepository: UserDataRepository,
    private val userNewsResourceRepository: UserNewsResourceRepository,
) : ViewModel() {

    var shouldDisplayUndoBookmark by mutableStateOf(false)
    private var lastRemovedBookmarkId: String? = null
    var activeUserNewsResource by mutableStateOf<UserNewsResource?>(null)
    var showNoteBottomSheet by mutableStateOf(false)

    val _selectedResources = MutableStateFlow<Set<String>>(setOf())
    val selectedResources = _selectedResources.asStateFlow()

    var isMultiSelectOn by mutableStateOf(false)



    val feedUiState: StateFlow<NewsFeedUiState>
    = combine(userNewsResourceRepository.observeAllBookmarked(), _selectedResources){bookMarkResources, selections ->
      bookMarkResources.map {
          SelectionUserNewsResource(isSelected = selections.contains(it.id), userNewsResource = it)
      }
    }.map<List<SelectionUserNewsResource>, NewsFeedUiState>(NewsFeedUiState::Success)
        .onStart { emit(Loading) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = Loading,
        )

    fun removeFromSavedResources(newsResourceId: String) {
        viewModelScope.launch {
            shouldDisplayUndoBookmark = true
            lastRemovedBookmarkId = newsResourceId
            userDataRepository.setNewsResourceBookmarked(newsResourceId, false)
        }
    }


    fun onClearAllSelection(){
       isMultiSelectOn = false
        _selectedResources.value = emptySet()

    }


    fun onToggleSelection(newsResourceId: String){
        _selectedResources.update {
            if(it.contains(newsResourceId)){
               it - newsResourceId
            }else{
                it + newsResourceId
            }
        }
    }

    fun onInitMultiSelection(newsResourceId: String){
        isMultiSelectOn = true
        onToggleSelection(newsResourceId)
    }

    fun onSubmitMultiSelection(){
        batchRemoveFromSavedResources()
        onClearAllSelection()
    }

    fun batchRemoveFromSavedResources(){
        val selectedResources = _selectedResources.value
        viewModelScope.launch {
            userDataRepository.setNewsResourcesBookmarked(selectedResources,false)
        }

    }

    fun shouldShowNoteBottomSheet(userNewsResource: UserNewsResource) {
        activeUserNewsResource = userNewsResource
        showNoteBottomSheet = true
    }

    fun dismissNoteBottomSheet() {
        showNoteBottomSheet = false
        activeUserNewsResource = null
    }

    fun setNewsResourceViewed(newsResourceId: String, viewed: Boolean) {
        viewModelScope.launch {
            userDataRepository.setNewsResourceViewed(newsResourceId, viewed)
        }
    }

    fun updateUserNewsResource(userNewsResource: UserNewsResource) {
        viewModelScope.launch {
            userNewsResourceRepository.updateUserNewsResource(userNewsResource)
        }
    }

    fun undoBookmarkRemoval() {
        viewModelScope.launch {
            lastRemovedBookmarkId?.let {
                userDataRepository.setNewsResourceBookmarked(it, true)
            }
        }
        clearUndoState()
    }

    fun clearUndoState() {
        shouldDisplayUndoBookmark = false
        lastRemovedBookmarkId = null
    }
}
