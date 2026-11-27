package com.cdi.amigooculto

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Ola(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Composable
fun Ola(modifier: Modifier = Modifier) {
    Text(text = "Olá, Amigo Oculto!", modifier = modifier)
}

@Preview(showBackground = true)
@Composable
private fun OlaPreview() {
    MaterialTheme {
        Ola()
    }
}
