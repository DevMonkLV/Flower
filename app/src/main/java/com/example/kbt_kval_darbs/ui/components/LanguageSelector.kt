package com.example.kbt_kval_darbs.ui.components

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat

@Composable
fun LanguageSelector(horizontalPadding: Dp = 0.dp) {
    val appLanguage = AppCompatDelegate.getApplicationLocales()
        .get(0)
        ?.language ?: LocalConfiguration.current.locales[0].language

    val currentLanguage = if (appLanguage == "lv") "lv" else "en"

    Column(Modifier.selectableGroup()) {
        LanguageOption(
            name = "Latviešu",
            horizontalPadding = horizontalPadding,
            selected = currentLanguage == "lv",
            onClick = { changeLanguage("lv") }
        )
        LanguageOption(
            name = "English",
            horizontalPadding = horizontalPadding,
            selected = currentLanguage == "en",
            onClick = { changeLanguage("en") }
        )
    }
}

private fun changeLanguage(language: String) {
    AppCompatDelegate.setApplicationLocales(
        LocaleListCompat.forLanguageTags(language)
    )
}

@Composable
private fun LanguageOption(
    name: String,
    horizontalPadding: Dp,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = horizontalPadding, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = null
        )
        Text(
            text = name,
            modifier = Modifier.padding(start = 8.dp)
        )
    }
}
