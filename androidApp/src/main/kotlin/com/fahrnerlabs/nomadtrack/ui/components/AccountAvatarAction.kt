package com.fahrnerlabs.nomadtrack.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import com.fahrnerlabs.nomadtrack.ui.resources.Res
import com.fahrnerlabs.nomadtrack.ui.resources.shell_account_menu
import com.fahrnerlabs.nomadtrack.ui.resources.shell_tab_profile
import com.fahrnerlabs.nomadtrack.ui.resources.shell_tab_settings
import org.jetbrains.compose.resources.stringResource

/**
 * The account affordance for every tab-root top bar: a circular avatar button
 * that opens a menu to Profile and Settings.
 *
 * Defined once and dropped into each tab screen's `TopAppBar` `actions` slot
 * (Today / Trips / Visas) so the avatar is consistent everywhere *without* a
 * global top bar — each screen keeps its own collapsing large title and
 * per-screen scroll behavior. Replaces the former Profile and Settings bottom
 * nav tabs, decluttering the bar to three destinations.
 */
@Composable
fun AccountAvatarAction(
    onProfileClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        IconButton(onClick = { menuOpen = true }) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(40.dp),
            ) {
                // Surface propagates its min constraints to the single child, so
                // the symmetric padding both sizes the glyph and centers it in
                // the circle (40dp - 2*8dp = 24dp, the standard icon size).
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = stringResource(Res.string.shell_account_menu),
                    modifier = Modifier.padding(8.dp),
                )
            }
        }
        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.shell_tab_profile)) },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onProfileClick()
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.shell_tab_settings)) },
                leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                onClick = {
                    menuOpen = false
                    onSettingsClick()
                },
            )
        }
    }
}
