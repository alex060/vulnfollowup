package com.example.vulnfollowup.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.vulnfollowup.data.ApiClient
import com.example.vulnfollowup.data.ApiResult
import com.example.vulnfollowup.data.Session
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Login contra POST /api/auth/login (T15). Estados: reposo, cargando, error con mensaje y exito.
 * Tras el login muestra usuario y rol y comprueba el token con GET /api/auth/me.
 */
@Composable
fun LoginScreen(modifier: Modifier = Modifier) {
    var session by remember { mutableStateOf<Session?>(null) }
    var meCheck by remember { mutableStateOf<String?>(null) }

    if (session == null) {
        LoginForm(modifier) { s, check ->
            session = s
            meCheck = check
        }
    } else {
        val s = session!!
        Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Sesion iniciada", style = MaterialTheme.typography.headlineSmall)
            Text("Usuario: ${s.username}", modifier = Modifier.padding(top = 12.dp))
            Text("Rol: ${s.role}")
            meCheck?.let { Text(it, modifier = Modifier.padding(top = 8.dp)) }
            OutlinedButton(onClick = { session = null; meCheck = null }, modifier = Modifier.padding(top = 24.dp)) {
                Text("Cerrar sesion")
            }
        }
    }
}

@Composable
private fun LoginForm(modifier: Modifier, onLoggedIn: (Session, String) -> Unit) {
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun submit() {
        error = null
        loading = true
        scope.launch {
            val result = withContext(Dispatchers.IO) { ApiClient.login(username.trim(), password) }
            when (result) {
                is ApiResult.Error -> error = result.message
                is ApiResult.Ok -> {
                    val me = withContext(Dispatchers.IO) { ApiClient.me(result.value.token) }
                    val text = when (me) {
                        is ApiResult.Ok -> "Token verificado con /api/auth/me (${me.value})"
                        is ApiResult.Error -> "No se pudo verificar el token: ${me.message}"
                    }
                    onLoggedIn(result.value, text)
                }
            }
            loading = false
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("VulnFollowUp", style = MaterialTheme.typography.headlineMedium)
        Text("Inicia sesion", modifier = Modifier.padding(bottom = 16.dp))
        OutlinedTextField(
            value = username, onValueChange = { username = it },
            label = { Text("Usuario") }, singleLine = true, enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = password, onValueChange = { password = it },
            label = { Text("Contrasena") }, singleLine = true, enabled = !loading,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 12.dp))
        }
        if (loading) {
            CircularProgressIndicator(modifier = Modifier.padding(top = 16.dp))
        } else {
            Button(
                onClick = { submit() },
                enabled = username.isNotBlank() && password.isNotBlank(),
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp)
            ) { Text("Entrar") }
        }
    }
}
