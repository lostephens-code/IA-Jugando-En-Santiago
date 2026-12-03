package com.ejemplos.bars.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ejemplos.bars.ui.theme.BarsTheme

/** Blocks all navigation until the required server applications respond. */
@Composable
fun BackendGateScreen(status: String, checking: Boolean, retry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Aprendo IA Jugando", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Text(status, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
        if (checking) {
            Spacer(Modifier.height(24.dp))
            CircularProgressIndicator()
        } else {
            Spacer(Modifier.height(24.dp))
            Button(onClick = retry) { Text("Reintentar conexión") }
        }
    }
}

@Preview(showBackground = true, name = "Backend requerido")
@Composable private fun BackendGatePreview() = BarsTheme {
    Surface { BackendGateScreen("No se puede iniciar: levanta Eureka y los tres servicios.", false) {} }
}
