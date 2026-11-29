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

package com.google.samples.apps.nowinandroid.core.model.data

data class SelectionUserNewsResource(
    var isSelected: Boolean = false,
    val userNewsResource: UserNewsResource,
)

fun UserNewsResource.toSelectionUserNewsResource(
    isSelected: Boolean = false,
): SelectionUserNewsResource = SelectionUserNewsResource(
    isSelected = isSelected,
    userNewsResource = this,
)

fun List<UserNewsResource>.mapToSelectionUserNewsResources(): List<SelectionUserNewsResource> =
    map { it.toSelectionUserNewsResource() }
