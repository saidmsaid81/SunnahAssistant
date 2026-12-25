package com.thesunnahrevival.sunnahassistant.views.toDoDetails

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Card
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.thesunnahrevival.sunnahassistant.R
import com.thesunnahrevival.sunnahassistant.data.model.entity.ToDo
import com.thesunnahrevival.sunnahassistant.theme.extendedColors

@Composable
fun ResolveMalformedToDosScreen(
    malformedToDos: List<ToDo>,
    onFixClick: (ToDo) -> Unit,
    onDeleteClick: (ToDo) -> Unit,
    onDeleteAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors

    Surface(
        modifier = modifier.fillMaxSize(),
        color = extendedColors.screenBackground
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = stringResource(R.string.resolve_malformed_to_dos),
                style = MaterialTheme.typography.h6,
                fontWeight = FontWeight.Bold,
                color = extendedColors.textPrimary,
                modifier = Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 8.dp)
            )

            if (malformedToDos.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDeleteAllClick) {
                        Text(
                            text = stringResource(R.string.delete_all).uppercase(),
                            color = extendedColors.danger,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.button
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(malformedToDos, key = { it.id }) { toDo ->
                    MalformedToDoCard(
                        toDo = toDo,
                        onFixClick = onFixClick,
                        onDeleteClick = onDeleteClick
                    )
                }
            }
        }
    }
}

@Composable
fun MalformedToDoCard(
    toDo: ToDo,
    onFixClick: (ToDo) -> Unit,
    onDeleteClick: (ToDo) -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = MaterialTheme.extendedColors

    Card(
        shape = RoundedCornerShape(4.dp),
        backgroundColor = extendedColors.cardBackground,
        elevation = 4.dp,
        border = BorderStroke(1.dp, extendedColors.cardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = toDo.name ?: "",
                style = MaterialTheme.typography.subtitle1,
                fontWeight = FontWeight.Medium,
                color = extendedColors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(8.dp))

            TextButton(onClick = { onFixClick(toDo) }) {
                Text(
                    text = stringResource(R.string.fix).uppercase(),
                    color = MaterialTheme.colors.primary,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.button
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            TextButton(onClick = { onDeleteClick(toDo) }) {
                Text(
                    text = stringResource(R.string.delete).uppercase(),
                    color = extendedColors.danger,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.button
                )
            }
        }
    }
}
