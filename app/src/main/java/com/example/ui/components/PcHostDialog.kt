package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PcHostEntity

@Composable
fun PcHostDialog(
    existing: PcHostEntity?,
    onDismiss: () -> Unit,
    onSave: (id: Long, alias: String, host: String, portText: String, token: String) -> String?
) {
    var alias by remember(existing) { mutableStateOf(existing?.alias ?: "") }
    var host by remember(existing) { mutableStateOf(existing?.host ?: "") }
    var port by remember(existing) { mutableStateOf(existing?.port?.toString() ?: "8765") }
    var token by remember(existing) { mutableStateOf(existing?.token ?: "") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) {
                    stringResource(R.string.connect_add_pc)
                } else {
                    stringResource(R.string.connect_edit_pc)
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = alias,
                    onValueChange = { alias = it.take(32) },
                    label = { Text(stringResource(R.string.connect_alias_label)) },
                    placeholder = { Text(stringResource(R.string.connect_alias_placeholder)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pc_alias_input")
                )

                OutlinedTextField(
                    value = host,
                    onValueChange = {
                        host = it.trim()
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.connect_host_label)) },
                    placeholder = { Text(stringResource(R.string.connect_host_placeholder)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pc_host_input")
                )

                OutlinedTextField(
                    value = port,
                    onValueChange = {
                        port = it.filter { ch -> ch.isDigit() }.take(5)
                        errorMessage = null
                    },
                    label = { Text(stringResource(R.string.connect_port_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pc_port_input")
                )

                OutlinedTextField(
                    value = token,
                    onValueChange = { token = it.take(64) },
                    label = { Text(stringResource(R.string.connect_token_label)) },
                    placeholder = { Text(stringResource(R.string.connect_token_placeholder)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pc_token_input")
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.shortcuts_cancel))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val error = onSave(existing?.id ?: 0L, alias, host, port, token)
                    if (error != null) {
                        errorMessage = error
                    } else {
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("save_pc_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        }
    )
}
