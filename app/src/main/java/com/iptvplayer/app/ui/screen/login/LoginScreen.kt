package com.iptvplayer.app.ui.screen.login

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text as FieldText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.iptvplayer.app.ui.components.CrtFrame
import com.iptvplayer.app.ui.components.RetroButton
import com.iptvplayer.app.ui.components.SectionLabel
import com.iptvplayer.app.ui.theme.Amber
import com.iptvplayer.app.ui.theme.Cabinet
import com.iptvplayer.app.ui.theme.Cream
import com.iptvplayer.app.ui.theme.LedRed
import com.iptvplayer.app.ui.theme.Muted
import com.iptvplayer.app.ui.theme.Phosphor
import com.iptvplayer.app.ui.theme.ledStyle

/** First run, and Settings → Account → Change login. */
@Composable
fun LoginScreen(
    onConnected: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val connectState by viewModel.connectState.collectAsStateWithLifecycle()
    val saved by viewModel.savedCredentials.collectAsStateWithLifecycle()
    val buttonFocus = remember { FocusRequester() }

    // Prefilled from the saved login (if any) once it loads; typing replaces it
    var serverUrl by remember(saved) { mutableStateOf(saved?.serverUrl ?: "") }
    var username  by remember(saved) { mutableStateOf(saved?.username ?: "") }
    var password  by remember(saved) { mutableStateOf(saved?.password ?: "") }

    // Sole navigation trigger on success
    LaunchedEffect(connectState) {
        if (connectState is ConnectState.Success) onConnected()
    }
    LaunchedEffect(Unit) { runCatching { buttonFocus.requestFocus() } }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Cabinet)
            .padding(horizontal = 64.dp, vertical = 48.dp),
        horizontalArrangement = Arrangement.spacedBy(56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The "TV" half: a test-card style stand-by screen
        CrtFrame(Modifier.weight(1f).aspectRatio(4f / 3f)) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(text = "CH 03", style = ledStyle(72f))
                Text(text = "PLEASE STAND BY", style = ledStyle(30f, Phosphor))
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(text = "IPTV Player", style = MaterialTheme.typography.displayMedium, color = Amber)
            Text(
                text = "Connect your Xtream Codes provider",
                style = MaterialTheme.typography.titleMedium,
                color = Muted,
            )
            Spacer(Modifier.height(6.dp))

            // Labels inside text fields must be the mobile M3 Text: it takes the field's label
            // color, while TV Text ignores it and renders black on the dark background
            OutlinedTextField(
                value = serverUrl,
                onValueChange = { serverUrl = it; viewModel.resetState() },
                label = { FieldText("Server URL") },
                placeholder = { FieldText("http://your-provider.com:8080") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = username,
                onValueChange = { username = it; viewModel.resetState() },
                label = { FieldText("Username") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; viewModel.resetState() },
                label = { FieldText("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )

            (connectState as? ConnectState.Error)?.let { error ->
                Text(text = error.message, color = LedRed, style = MaterialTheme.typography.bodyMedium)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                RetroButton(
                    text = if (connectState is ConnectState.Loading) "Connecting…" else "Connect",
                    onClick = { viewModel.connect(serverUrl, username, password) },
                    enabled = connectState !is ConnectState.Loading,
                    modifier = Modifier.focusRequester(buttonFocus),
                )
                if (connectState is ConnectState.Loading) {
                    Spacer(Modifier.width(16.dp))
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = Phosphor)
                }
            }
            SectionLabel("Your login is stored only on this TV", color = Muted.copy(alpha = 0.7f))
        }
    }
}
