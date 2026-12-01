package com.mobitech.lexivandrawordcrossword

import android.app.Application
import com.mobitech.lexivandrawordcrossword.ads.AdsManager
import com.mobitech.lexivandrawordcrossword.core.AtomicFileStore
import com.mobitech.lexivandrawordcrossword.core.ContentLoader
import com.mobitech.lexivandrawordcrossword.core.GameContent
import com.mobitech.lexivandrawordcrossword.core.GameRepository
import com.mobitech.lexivandrawordcrossword.core.WordDictionary
import java.io.File

class LexivandraApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Holds the app-wide singletons. Everything is bundled, so the game works fully offline. */
class AppContainer(private val app: Application) {
    val content: GameContent by lazy {
        ContentLoader.load { path -> app.assets.open("content/$path").bufferedReader().use { it.readText() } }
    }

    val dictionary: WordDictionary by lazy {
        WordDictionary(app.assets.open("words/words.txt").bufferedReader().useLines { it.toList() })
    }

    val ads: AdsManager by lazy { AdsManager(app) }

    val repository: GameRepository by lazy {
        GameRepository(AtomicFileStore(File(File(app.filesDir, "save"), "progress.json")))
    }
}
