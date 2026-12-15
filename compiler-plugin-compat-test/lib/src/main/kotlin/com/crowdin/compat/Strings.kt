package com.crowdin.compat

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource

// One call for each overload the plugin replaces. The resource IDs are never looked up:
// this code is only compiled.

@Composable
fun plainString(): String = stringResource(1)

@Composable
fun formattedString(): String = stringResource(2, "arg")

@Composable
fun plainPlural(count: Int): String = pluralStringResource(3, count)

@Composable
fun formattedPlural(count: Int): String = pluralStringResource(4, count, count)
