package com.mobitech.lexivandrawordcrossword.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mobitech.lexivandrawordcrossword.ui.GameViewModel
import com.mobitech.lexivandrawordcrossword.ui.Screen
import com.mobitech.lexivandrawordcrossword.ui.components.ScreenHeader
import com.mobitech.lexivandrawordcrossword.ui.components.findActivity
import com.mobitech.lexivandrawordcrossword.ui.theme.Palette

@Composable
fun SettingsScreen(vm: GameViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val s = state.settings
    Column(Modifier.fillMaxSize()) {
        ScreenHeader("Settings", onBack = { vm.back() })
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SettingRow("Sound effects", "Soft chimes for found words and rewards", s.sound) {
                vm.updateSettings(s.copy(sound = it))
            }
            SettingRow("Haptics", "Gentle vibration when tracing letters", s.haptics) {
                vm.updateSettings(s.copy(haptics = it))
            }
            SettingRow("Confirm hints", "Ask before spending coins on a hint", s.confirmHints) {
                vm.updateSettings(s.copy(confirmHints = it))
            }
            SettingRow("Reduce motion", "Turn off shakes and pop animations", s.reduceMotion) {
                vm.updateSettings(s.copy(reduceMotion = it))
            }
            Spacer(Modifier.width(1.dp))
            Text(
                "Progress is saved on this device automatically. Puzzles work fully offline; ads appear only when you are online. No accounts or purchases.",
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.InkSoft,
                modifier = Modifier.padding(vertical = 12.dp),
            )
            val privacyRequired by vm.ads.privacyOptionsRequired.collectAsStateWithLifecycle()
            val activity = LocalContext.current.findActivity()
            if (privacyRequired && activity != null) {
                OutlinedButton(
                    onClick = { vm.ads.showPrivacyOptions(activity) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                ) { Text("Ad privacy choices") }
            }
            OutlinedButton(onClick = { vm.navigate(Screen.About) }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)) {
                Text("About & credits")
            }
        }
    }
}

@Composable
private fun SettingRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = Palette.InkSoft)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedTrackColor = Palette.Teal),
        )
    }
}
