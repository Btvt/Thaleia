package com.paper.thaleia

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.paper.thaleia.data.CycleRepository
import com.paper.thaleia.data.local.ThaleiaDatabase
import com.paper.thaleia.ui.ThaleiaApp
import com.paper.thaleia.ui.theme.ThaleiaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ThaleiaTheme {
                val context = LocalContext.current.applicationContext
                val repository = remember {
                    val database = ThaleiaDatabase.getInstance(context)
                    CycleRepository(database.cycleDao(), database.dayLogDao())
                }
                ThaleiaApp(repository)
            }
        }
    }
}
