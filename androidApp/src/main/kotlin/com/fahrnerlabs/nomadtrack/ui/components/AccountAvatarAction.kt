package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.R
import androidx.compose.ui.res.stringResource
import com.fahrnerlabs.nomadtrack.ui.theme.nomadColors

/**
 * The account affordance of a top-level header: the 36 dp avatar in a 48 dp target
 * that opens a menu to Profile and Settings.
 */
@Composable
fun AccountAvatarAction(
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.nomadColors
    var menuOpen by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        IconButton(
            onClick = { menuOpen = true },
            modifier = Modifier.size(48.dp).testTag("account_avatar_button"),
        ) {
            Surface(
                shape = CircleShape,
                color = colors.track,
                contentColor = colors.muted,
                modifier = Modifier.size(36.dp).testTag("account_avatar_face"),
            ) {
                NomadIcon(
                    icon = NomadIcons.User,
                    contentDescription = stringResource(R.string.shell_account_menu),
                    tint = colors.muted,
                    size = NomadIconSize.Tile,
                    modifier = Modifier.padding(8.dp),
                )
            }
        }
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.shell_tab_profile)) },
                leadingIcon = { NomadIcon(NomadIcons.User, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onProfileClick()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.shell_tab_settings)) },
                leadingIcon = { NomadIcon(NomadIcons.Settings, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onSettingsClick()
                },
            )
        }
    }
}
