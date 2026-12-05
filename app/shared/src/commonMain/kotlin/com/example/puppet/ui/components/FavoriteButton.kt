package com.example.puppet.ui.components

import androidx.compose.material3.Icon
import androidx.compose.material3.IconToggleButton
import androidx.compose.runtime.Composable
import com.example.puppet.resources.Res
import com.example.puppet.resources.add_favorite
import com.example.puppet.resources.favorite_filled
import com.example.puppet.resources.favorite_outline
import com.example.puppet.resources.remove_favorite
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun FavoriteButton(selected: Boolean, onToggle: () -> Unit) {
    IconToggleButton(checked = selected, onCheckedChange = { onToggle() }) {
        Icon(
            painter = painterResource(if (selected) Res.drawable.favorite_filled else Res.drawable.favorite_outline),
            contentDescription = stringResource(
                if (selected) Res.string.remove_favorite else Res.string.add_favorite,
            ),
        )
    }
}
