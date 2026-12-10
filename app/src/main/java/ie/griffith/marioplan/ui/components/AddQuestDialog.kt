package ie.griffith.marioplan.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

// Dialog for adding a task. It only collects the text and the morning/afternoon choice;
// the parent decides what to do with them (onAdd) and when to close it (onDismiss).
@Composable
fun AddQuestDialog(
    onDismiss: () -> Unit,
    onAdd: (String, Boolean) -> Unit
) {
    // State of the two inputs. They live only while the dialog is open.
    var title by remember { mutableStateOf("") }
    var afternoon by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("A new adventure") },
        text = {
            Column {
                // TextField pattern: show the state, update it in onValueChange.
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task description") },
                    singleLine = true
                )
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Afternoon task", Modifier.weight(1f))
                    Switch(
                        checked = afternoon,
                        onCheckedChange = { afternoon = it }
                    )
                }
            }
        },
        // The Add button is disabled while the text is empty.
        confirmButton = {
            TextButton(
                enabled = title.isNotBlank(),
                onClick = { onAdd(title.trim(), afternoon) }
            ) {
                Text("Add Task")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}