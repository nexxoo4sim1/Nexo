package com.example.damandroid.util

import android.content.Context
import android.content.SharedPreferences

/**
 * Gestion du stockage du compte bancaire de l'utilisateur
 */
class BankAccountStore(context: Context) {
    private val preferences: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * Récupérer le compte bancaire sauvegardé
     */
    fun getBankAccount(): String? {
        return preferences.getString(KEY_BANK_ACCOUNT, null)
    }

    /**
     * Sauvegarder le compte bancaire
     */
    fun saveBankAccount(bankAccount: String) {
        preferences.edit()
            .putString(KEY_BANK_ACCOUNT, bankAccount)
            .apply()
    }

    /**
     * Supprimer le compte bancaire sauvegardé
     */
    fun clearBankAccount() {
        preferences.edit()
            .remove(KEY_BANK_ACCOUNT)
            .apply()
    }

    /**
     * Vérifier si un compte bancaire est sauvegardé
     */
    fun hasBankAccount(): Boolean {
        return !getBankAccount().isNullOrEmpty()
    }

    companion object {
        private const val PREFS_NAME = "bank_account_store"
        private const val KEY_BANK_ACCOUNT = "bank_account"
    }
}

