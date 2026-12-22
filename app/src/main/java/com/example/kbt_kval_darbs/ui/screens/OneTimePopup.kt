package com.example.kbt_kval_darbs.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.kbt_kval_darbs.R
import com.example.kbt_kval_darbs.ui.components.LanguageSelector

@Composable
fun OneTimePopup(
    showDialog: Boolean,
    onDismiss: () -> Unit
) {
    if (showDialog) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = {
                Text(text = stringResource(R.string.welcome_title))
            },
            text = {
                Column {
                    Text(text = stringResource(R.string.welcome_lang_choice))

                    Spacer(modifier = Modifier.height(16.dp))

                    LanguageSelector()

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = stringResource(R.string.welcome_disclaimer)
                    )
                }
            },
            confirmButton = {
                Button(onClick = onDismiss) {
                    Text(text = stringResource(R.string.ok))
                }
            }
        )
    }
}
