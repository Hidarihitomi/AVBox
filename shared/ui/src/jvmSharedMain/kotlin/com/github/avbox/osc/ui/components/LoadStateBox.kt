package com.github.avbox.osc.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.github.avbox.osc.ui.platform.PlatformLoadingIndicator
import org.jetbrains.compose.resources.DrawableResource

sealed interface LoadState {
    data object Loading : LoadState
    data object Empty : LoadState
    data class Error(val message: String? = null) : LoadState
}

@Composable
fun LoadStateBox(
    state: LoadState,
    emptyText: String,
    errorText: String,
    retryText: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    emptyIconRes: DrawableResource? = null,
    emptyAction: (@Composable () -> Unit)? = null,
    errorIconRes: DrawableResource? = null,
    loadingContent: @Composable () -> Unit = { PlatformLoadingIndicator(Modifier.size(64.dp)) },
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        when (state) {
            LoadState.Loading -> loadingContent()

            LoadState.Empty -> Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                emptyIconRes?.let { LoadStateBadge(it) }
                LoadStateMessage(emptyText)
                emptyAction?.invoke()
            }

            is LoadState.Error -> Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                errorIconRes?.let { LoadStateBadge(it) }
                LoadStateMessage(state.message ?: errorText)
                if (onRetry != null) {
                    LoadStateRetryButton(retryText, onRetry)
                }
            }
        }
    }
}

@Composable
internal expect fun LoadStateBadge(iconRes: DrawableResource)

@Composable
internal expect fun LoadStateMessage(text: String)

@Composable
internal expect fun LoadStateRetryButton(text: String, onRetry: () -> Unit)
