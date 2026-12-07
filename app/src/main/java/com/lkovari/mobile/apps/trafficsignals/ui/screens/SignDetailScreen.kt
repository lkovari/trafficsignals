package com.lkovari.mobile.apps.trafficsignals.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lkovari.mobile.apps.trafficsignals.R
import com.lkovari.mobile.apps.trafficsignals.data.TrafficSign

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignDetailScreen(
    signs: List<TrafficSign>,
    index: Int,
    onBack: () -> Unit,
    onSelect: (TrafficSign) -> Unit
) {
    val sign = signs[index]
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.sign_detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null
                        )
                    }
                }
            )
        }
    ) { inner ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(sign.imageRes),
                contentDescription = stringResource(sign.nameRes ?: sign.titleRes),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentScale = ContentScale.Fit
            )
            val nameRes = sign.nameRes
            val name = if (nameRes == null) null else stringResource(nameRes)
            val title = stringResource(sign.titleRes)
            val paragraph = stringResource(R.string.kresz_paragraph, sign.kreszParagraph)
            val inForceFrom = if (sign.inForceFrom2027) {
                stringResource(R.string.kresz_in_force_from)
            } else {
                null
            }
            val detail = buildString {
                if (name != null) {
                    append(name)
                    append("\n\n")
                }
                append(title)
                append("\n\n")
                append(paragraph)
                if (inForceFrom != null) {
                    append("\n\n")
                    append(inForceFrom)
                }
            }
            Text(
                text = detail,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 12.dp, bottom = 12.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { onSelect(signs[index - 1]) },
                    enabled = index > 0,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.previous_sign))
                }
                Button(
                    onClick = { onSelect(signs[index + 1]) },
                    enabled = index < signs.lastIndex,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.next_sign))
                }
            }
        }
    }
}
