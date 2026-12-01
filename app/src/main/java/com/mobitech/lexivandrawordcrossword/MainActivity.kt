package com.mobitech.lexivandrawordcrossword

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mobitech.lexivandrawordcrossword.ui.LexivandraRoot
import com.mobitech.lexivandrawordcrossword.ui.theme.LexivandraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        (application as LexivandraApp).container.ads.gatherConsent(this)
        setContent {
            LexivandraTheme {
                LexivandraRoot()
            }
        }
    }
}
