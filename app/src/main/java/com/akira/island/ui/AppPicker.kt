package com.akira.island.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.akira.island.core.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun AppPicker(
    title: String,
    initial: Set<String>,
    onDismiss: () -> Unit,
    onApply: (Set<String>) -> Unit,
    limit: Int = Int.MAX_VALUE,
) {
    val context = LocalContext.current
    var labels by remember { mutableStateOf<Map<String, String>?>(null) }
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(initial) }
    LaunchedEffect(Unit) {
        labels = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val apps = pm.queryIntentActivities(launcher, 0).distinctBy { it.activityInfo.packageName }
                .associate { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            // Retain existing choices even if the app has no visible launcher activity.
            val missing = (initial - apps.keys).associateWith { it }
            (apps + missing).entries.sortedBy { it.value.lowercase() }.associate { it.toPair() }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(query, { query = it }, label = { Text(tr("Поиск приложений", "Search apps")) },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                val apps = labels
                if (apps == null) {
                    Text(tr("Загрузка…", "Loading…"))
                } else {
                    val search = query.trim()
                    val matches = apps.entries.filter { (pkg, label) ->
                        label.contains(search, ignoreCase = true) || pkg.contains(search, ignoreCase = true)
                    }
                    if (matches.isEmpty()) Text(tr("Приложения не найдены", "No matching apps"))
                    LazyColumn(Modifier.heightIn(max = 300.dp)) {
                        items(matches, key = { it.key }) { (pkg, label) ->
                            val checked = pkg in selected
                            val enabled = checked || selected.size < limit
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(checked, enabled = enabled, role = Role.Checkbox) { on ->
                                    selected = if (on) selected + pkg else selected - pkg
                                },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Checkbox(checked, onCheckedChange = null, enabled = enabled)
                                Text(label)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onApply(selected) }) {
                val count = if (limit == Int.MAX_VALUE) "${selected.size}" else "${selected.size}/$limit"
                Text(tr("Готово", "Done") + " ($count)")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Отмена", "Cancel")) } },
    )
}
