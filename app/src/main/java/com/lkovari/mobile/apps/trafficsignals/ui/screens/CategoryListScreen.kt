package com.lkovari.mobile.apps.trafficsignals.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lkovari.mobile.apps.trafficsignals.R
import com.lkovari.mobile.apps.trafficsignals.data.AppLanguage
import com.lkovari.mobile.apps.trafficsignals.data.SignCatalog
import com.lkovari.mobile.apps.trafficsignals.data.SignCategory
import com.lkovari.mobile.apps.trafficsignals.data.TrafficSign
import com.lkovari.mobile.apps.trafficsignals.data.queryIsBlank
import com.lkovari.mobile.apps.trafficsignals.ui.LanguageSwitcher
import com.lkovari.mobile.apps.trafficsignals.ui.SignSearchField
import com.lkovari.mobile.apps.trafficsignals.ui.copy
import com.lkovari.mobile.apps.trafficsignals.ui.matches

private const val CategoryColumns = 2

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryListScreen(
    language: AppLanguage,
    onLanguage: (AppLanguage) -> Unit,
    onCategory: (SignCategory) -> Unit,
    onSign: (TrafficSign) -> Unit,
    onAbout: () -> Unit
) {
    val context = LocalContext.current
    val inForceLabel = stringResource(R.string.kresz_in_force_from)
    var query by rememberSaveable { mutableStateOf("") }
    val searching = !queryIsBlank(query)
    val results = if (searching) {
        SignCatalog.signs.filter { sign -> sign.matches(context, query, inForceLabel) }
    } else {
        emptyList()
    }
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.menuTitle)) },
                actions = {
                    LanguageSwitcher(selected = language, onSelect = onLanguage)
                    IconButton(onClick = onAbout) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(R.string.menu_info)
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
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            SignSearchField(
                query = query,
                onQueryChange = { query = it },
                modifier = Modifier.padding(bottom = 4.dp)
            )
            if (!searching) {
                CategoryGrid(
                    onCategory = onCategory,
                    modifier = Modifier.weight(1f)
                )
            } else if (results.isEmpty()) {
                Text(
                    text = stringResource(R.string.search_no_results),
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(results, key = { sign -> sign.id }) { sign ->
                        SearchResultRow(sign = sign, onClick = { onSign(sign) })
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryGrid(
    onCategory: (SignCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val rows = SignCatalog.categories.chunked(CategoryColumns)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { category ->
                    CategoryTile(
                        category = category,
                        onClick = { onCategory(category) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
                repeat(CategoryColumns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(
    category: SignCategory,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val count = SignCatalog.signsIn(category).size
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(SignCatalog.categoryIconRes(category)),
                contentDescription = stringResource(SignCatalog.categoryTitleRes(category)),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(6.dp),
                contentScale = ContentScale.Fit
            )
            Text(
                text = stringResource(SignCatalog.categoryTitleRes(category)),
                modifier = Modifier.padding(horizontal = 6.dp),
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.category_sign_count, count),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SearchResultRow(
    sign: TrafficSign,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val inForceLabel = stringResource(R.string.kresz_in_force_from)
    val copy = sign.copy(context, inForceLabel)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(sign.imageRes),
                contentDescription = copy.lead,
                modifier = Modifier.size(64.dp),
                contentScale = ContentScale.Fit
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = copy.lead,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(SignCatalog.categoryTitleRes(sign.category)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val code = sign.kreszCode
                if (code != null) {
                    Text(
                        text = code,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
