package com.example.kbt_kval_darbs.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.example.kbt_kval_darbs.R
import com.example.kbt_kval_darbs.data.models.Body

@Composable
fun BodySelector(
    selectedParts: Set<Body>,
    onPartClick: (Body) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val title = stringResource(
        if (selectedParts.isEmpty() && !expanded) R.string.add_body_areas else R.string.body_area_optional
    )
    val expansionState = stringResource(
        if (expanded) R.string.body_areas_expanded else R.string.body_areas_collapsed
    )
    val summary = if (!expanded && selectedParts.isNotEmpty()) {
        Body.entries.filter { it in selectedParts }
            .map { stringResource(it.labelRes) }
            .joinToString(", ")
    } else null
    val cardColor = MaterialTheme.colorScheme.surfaceContainerLow

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = cardColor)
    ) {
        ListItem(
            headlineContent = { Text(title) },
            supportingContent = summary?.let { { Text(it) } },
            trailingContent = {
                Icon(
                    painterResource(R.drawable.ic_chevron),
                    contentDescription = null,
                    modifier = Modifier.rotate(if (expanded) -90f else 90f)
                )
            },
            modifier = Modifier
                .heightIn(min = 48.dp)
                .clickable(enabled = enabled, role = Role.Button) { expanded = !expanded }
                .semantics { stateDescription = expansionState },
            colors = ListItemDefaults.colors(containerColor = cardColor)
        )
        if (expanded) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
            ) {
                Body.entries.chunked(2).forEach { pair ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { region ->
                            val selected = region in selectedParts
                            FilterChip(
                                selected = selected,
                                enabled = enabled,
                                onClick = { onPartClick(region) },
                                modifier = Modifier.weight(1f),
                                label = { Text(stringResource(region.labelRes)) },
                                leadingIcon = {
                                    val iconSize = Modifier.size(FilterChipDefaults.IconSize)
                                    if (selected) {
                                        Icon(
                                            painterResource(R.drawable.ic_check),
                                            contentDescription = null,
                                            modifier = iconSize
                                        )
                                    } else {
                                        Spacer(iconSize)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
