/*
 * Copyright 2026 The Android Open Source Project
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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.samples.apps.nowinandroid.core.designsystem.component.NiaButton
import com.google.samples.apps.nowinandroid.core.model.data.UserNewsResource


@Composable
fun NoteBottomSheetView(
    modifier: Modifier,
    userNewsResource: UserNewsResource,
    onNoteUpdated: (UserNewsResource) -> Unit
){

    var note by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {

        note = userNewsResource.note

    }

    Column(
        modifier = modifier.padding(top=30.dp, bottom = 24.dp, start = 16.dp, end = 16.dp)
    ) {

        TextField(value = note, onValueChange = {
            note = it
        })

        Spacer(Modifier.height(14.dp))


        NiaButton(modifier = Modifier.fillMaxWidth(), enabled = note.isNotEmpty(), onClick = {
            onNoteUpdated(userNewsResource.addNote(note))
        }) {
            Text(if(userNewsResource.note.isEmpty()) "Create Note" else "Update Note")
        }



    }

}