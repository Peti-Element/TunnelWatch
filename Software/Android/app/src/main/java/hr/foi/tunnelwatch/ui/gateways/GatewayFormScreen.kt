package hr.foi.tunnelwatch.ui.gateways

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import hr.foi.tunnelwatch.R
import hr.foi.tunnelwatch.domain.GatewayFieldError

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GatewayFormScreen(viewModel: GatewayFormViewModel, onDone: () -> Unit) {
    val state = viewModel.state

    // Nakon uspješnog spremanja vraćamo se na popis
    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onDone()
    }

    val title = if (state.isEditing) R.string.gateway_edit_title else R.string.gateway_add

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(title)) }) }) { padding ->
        Column(
            modifier = Modifier.padding(padding).padding(16.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::onNameChange,
                label = { Text(stringResource(R.string.gateway_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.address,
                onValueChange = viewModel::onAddressChange,
                label = { Text(stringResource(R.string.gateway_address)) },
                singleLine = true,
                isError = state.addressError != null,
                supportingText = { state.addressError?.let { Text(errorText(it)) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = state.port,
                onValueChange = viewModel::onPortChange,
                label = { Text(stringResource(R.string.gateway_port)) },
                singleLine = true,
                isError = state.portError != null,
                supportingText = { state.portError?.let { Text(errorText(it)) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
            ) {
                TextButton(onClick = onDone) { Text(stringResource(R.string.cancel)) }
                Button(onClick = viewModel::save, enabled = !state.isSaving) { Text(stringResource(R.string.save)) }
            }
        }
    }
}

@Composable
private fun errorText(error: GatewayFieldError): String = stringResource(
    when (error) {
        GatewayFieldError.ADDRESS_EMPTY -> R.string.error_address_empty
        GatewayFieldError.PORT_NOT_A_NUMBER -> R.string.error_port_not_number
        GatewayFieldError.PORT_OUT_OF_RANGE -> R.string.error_port_out_of_range
    }
)
