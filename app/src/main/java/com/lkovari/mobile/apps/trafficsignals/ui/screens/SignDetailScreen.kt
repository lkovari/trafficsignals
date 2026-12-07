package com.lkovari.mobile.apps.trafficsignals.ui.screens

import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Share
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.lkovari.mobile.apps.trafficsignals.R
import com.lkovari.mobile.apps.trafficsignals.data.SignCatalog
import com.lkovari.mobile.apps.trafficsignals.data.TrafficSign
import com.lkovari.mobile.apps.trafficsignals.data.resolveRelatedIds
import com.lkovari.mobile.apps.trafficsignals.ui.copy
import java.io.File
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MissingSignScreen(onBack: () -> Unit) {
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.sign_missing)) },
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
        Text(
            text = stringResource(R.string.sign_missing),
            modifier = Modifier
                .padding(inner)
                .padding(20.dp),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignDetailScreen(
    signs: List<TrafficSign>,
    initialIndex: Int,
    onBack: () -> Unit,
    onOpenSign: (TrafficSign) -> Unit,
    onOpenStack: (TrafficSign, TrafficSign) -> Unit
) {
    val context = LocalContext.current
    val inForceLabel = stringResource(R.string.kresz_in_force_from)
    val pagerState = rememberPagerState(
        initialPage = initialIndex,
        pageCount = { signs.size }
    )
    val scope = rememberCoroutineScope()
    val sign = signs[pagerState.currentPage]
    val copy = sign.copy(context, inForceLabel)
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = copy.lead,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { shareSign(context, sign, copy.shareText) }) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = stringResource(R.string.share_sign)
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
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                SignPage(
                    sign = signs[page],
                    inForceLabel = inForceLabel,
                    onOpenSign = onOpenSign,
                    onOpenStack = onOpenStack,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                    },
                    enabled = pagerState.currentPage > 0,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.previous_sign))
                }
                Button(
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    },
                    enabled = pagerState.currentPage < signs.lastIndex,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.next_sign))
                }
            }
        }
    }
}

@Composable
private fun SignPage(
    sign: TrafficSign,
    inForceLabel: String,
    onOpenSign: (TrafficSign) -> Unit,
    onOpenStack: (TrafficSign, TrafficSign) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val kreszUrl = stringResource(R.string.about_kresz_url)
    val copy = sign.copy(context, inForceLabel)
    val nameRes = sign.nameRes
    val name = if (nameRes == null) null else stringResource(nameRes)
    val title = stringResource(sign.titleRes)
    val knownIds = remember { SignCatalog.signs.map { item -> item.id }.toSet() }
    val related = resolveRelatedIds(sign.id, sign.relatedIds, knownIds)
    val confused = resolveRelatedIds(sign.id, sign.confusedIds, knownIds)
    val scrollState = rememberScrollState()
    LaunchedEffect(sign.id) {
        scrollState.scrollTo(0)
    }
    Column(
        modifier = modifier.padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        ZoomableSign(sign = sign, description = copy.lead)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(top = 12.dp, bottom = 12.dp)
        ) {
            val code = sign.kreszCode
            if (code != null) {
                Text(
                    text = code,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (!name.isNullOrBlank()) {
                Text(
                    text = name,
                    modifier = Modifier.padding(top = if (code == null) 0.dp else 12.dp),
                    style = MaterialTheme.typography.titleLarge
                )
            }
            Text(
                text = title,
                modifier = Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = stringResource(R.string.kresz_paragraph, sign.kreszParagraph),
                modifier = Modifier
                    .padding(top = 12.dp)
                    .clickable { uriHandler.openUri(kreszUrl) },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary
            )
            if (sign.inForceFrom2027) {
                Text(
                    text = inForceLabel,
                    modifier = Modifier.padding(top = 12.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            RelatedBlock(
                title = stringResource(R.string.related_signs),
                ids = related,
                onOpenSign = { other ->
                    val stack = SignCatalog.stackOf(sign.id, other.id)
                    if (stack == null) {
                        onOpenSign(other)
                    } else {
                        onOpenStack(stack.first, stack.second)
                    }
                }
            )
            RelatedBlock(
                title = stringResource(R.string.confused_signs),
                ids = confused,
                onOpenSign = onOpenSign
            )
        }
    }
}

@Composable
private fun ZoomableSign(
    sign: TrafficSign,
    description: String
) {
    var scale by remember(sign.id) { mutableFloatStateOf(1f) }
    var offset by remember(sign.id) { mutableStateOf(Offset.Zero) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val next = (scale * zoomChange).coerceIn(1f, 4f)
        scale = next
        offset = if (next <= 1f) Offset.Zero else offset + panChange
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
            .clipToBounds(),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(sign.imageRes),
            contentDescription = description,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                }
                .transformable(state = transformState),
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
private fun RelatedBlock(
    title: String,
    ids: List<String>,
    onOpenSign: (TrafficSign) -> Unit
) {
    if (ids.isEmpty()) {
        return
    }
    Text(
        text = title,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleMedium
    )
    ids.forEach { id ->
        val related = SignCatalog.signById(id) ?: return@forEach
        val context = LocalContext.current
        val inForceLabel = stringResource(R.string.kresz_in_force_from)
        val lead = related.copy(context, inForceLabel).lead
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenSign(related) }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(related.imageRes),
                contentDescription = lead,
                modifier = Modifier.size(48.dp),
                contentScale = ContentScale.Fit
            )
            Text(
                text = lead,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun shareSign(context: android.content.Context, sign: TrafficSign, text: String) {
    val bitmap = BitmapFactory.decodeResource(context.resources, sign.imageRes)
    if (bitmap == null) {
        val textIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(textIntent, null))
        return
    }
    val directory = File(context.cacheDir, "shared")
    directory.mkdirs()
    val file = File(directory, "${sign.id}.png")
    file.outputStream().use { stream ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
    }
    bitmap.recycle()
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, text)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        clipData = ClipData.newUri(context.contentResolver, sign.id, uri)
    }
    context.startActivity(Intent.createChooser(intent, null))
}
