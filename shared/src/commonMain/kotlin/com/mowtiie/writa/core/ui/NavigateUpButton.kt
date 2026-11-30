package com.mowtiie.writa.core.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mowtiie.writa.shared.generated.resources.Res
import com.mowtiie.writa.shared.generated.resources.ic_arrow_back
import com.mowtiie.writa.shared.generated.resources.navigate_up
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** The back arrow for full-screen forms that have no top bar, kept clear of the status bar and cutouts. */
@Composable
fun NavigateUpButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(Res.string.navigate_up)
    TooltipIconButton(
        label = label,
        onClick = onClick,
        modifier = modifier.windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Icon(painterResource(Res.drawable.ic_arrow_back), contentDescription = label)
    }
}
