package com.example.studybuddy.screenshots

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import com.example.studybuddy.compose.theme.CompaneroTheme

/** Envuelve una pantalla para capturas: tema, superficie y modo de vista previa (sin animaciones). */
@Composable
fun Screen(dark: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalInspectionMode provides true) {
        CompaneroTheme(darkTheme = dark) {
            Surface(color = MaterialTheme.colorScheme.background) { content() }
        }
    }
}
