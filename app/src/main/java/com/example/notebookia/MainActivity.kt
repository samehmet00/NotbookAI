package com.example.notebookia

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.notebookia.ui.theme.NotebookIATheme
import com.example.notebookia.ui.ink.InkPlaygroundScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NotebookIATheme {
                InkPlaygroundScreen()
            }
        }
    }
}
