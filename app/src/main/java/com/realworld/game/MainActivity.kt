package com.realworld.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.realworld.game.ui.AppRoot
import com.realworld.game.ui.RealWorldTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RealWorldTheme { AppRoot() } }
    }
}
