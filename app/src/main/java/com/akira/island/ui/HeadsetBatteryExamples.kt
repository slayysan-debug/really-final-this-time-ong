package com.akira.island.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.akira.island.R
import com.akira.island.core.Notice
import com.akira.island.service.SystemEventNotices

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeadsetBatteryExamples(onExample: (Notice) -> Unit) {
    val strings = settingsStrings()
    val context = LocalContext.current
    val notices = remember(context) { SystemEventNotices(context) }
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(strings.getString(R.string.events_headphones_example), color = Ui.Sub,
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.align(Alignment.CenterVertically))
        TextButton(onClick = { onExample(notices.headset(on = true, level = 75)) },
            modifier = Modifier.align(Alignment.CenterVertically).heightIn(min = 48.dp)) {
            Text(strings.getString(R.string.events_percent, 75))
        }
        TextButton(onClick = { onExample(notices.headset(on = true)) },
            modifier = Modifier.align(Alignment.CenterVertically).heightIn(min = 48.dp)) {
            Text(strings.getString(R.string.events_headphones_unknown))
        }
    }
}
