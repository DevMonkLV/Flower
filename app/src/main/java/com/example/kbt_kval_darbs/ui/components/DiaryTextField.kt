package com.example.kbt_kval_darbs.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.kbt_kval_darbs.R
import com.example.kbt_kval_darbs.data.models.DIARY_FIELD_CHARACTER_LIMIT

@Composable
internal fun DiaryTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: @Composable () -> Unit,
    enabled: Boolean,
    placeholder: (@Composable () -> Unit)? = null,
    minLines: Int = 1,
    maxLines: Int = 5
) {
    var rejected by remember { mutableStateOf(false) }
    val tooLong = rejected || value.length > DIARY_FIELD_CHARACTER_LIMIT
    OutlinedTextField(
        value = value,
        onValueChange = { proposed ->
            rejected = proposed.length > DIARY_FIELD_CHARACTER_LIMIT && proposed.length >= value.length
            if (!rejected) onValueChange(proposed)
        },
        label = label,
        enabled = enabled,
        placeholder = placeholder,
        isError = tooLong,
        supportingText = if (tooLong) {
            { Text(stringResource(R.string.diary_text_limit, DIARY_FIELD_CHARACTER_LIMIT)) }
        } else null,
        modifier = Modifier.fillMaxWidth(),
        minLines = minLines,
        maxLines = maxLines,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    )
}
