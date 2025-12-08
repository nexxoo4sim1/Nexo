package com.example.damandroid.util

import android.content.Context
import androidx.appcompat.app.AppCompatActivity

/**
 * Classe de base pour les activités qui supportent le changement de langue
 */
open class BaseActivity : AppCompatActivity() {
    
    override fun attachBaseContext(newBase: Context) {
        val language = LocaleManager.getSavedLanguage(newBase)
        val context = LocaleManager.setLocale(newBase, language)
        super.attachBaseContext(context)
    }
}

