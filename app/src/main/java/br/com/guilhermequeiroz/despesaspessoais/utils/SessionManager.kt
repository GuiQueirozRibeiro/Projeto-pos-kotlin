package br.com.guilhermequeiroz.despesaspessoais.utils

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import br.com.guilhermequeiroz.despesaspessoais.models.Expense

class SessionManager(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("despesas_prefs", Context.MODE_PRIVATE)

    private val gson = Gson()

    companion object {
        private const val KEY_LOGGED_IN = "is_logged_in"
        private const val KEY_USER_UID = "user_uid"
        private const val KEY_USER_NAME = "user_name"
        private const val KEY_USER_EMAIL = "user_email"
        private const val KEY_EXPENSES = "expenses_json"
    }

    var isLoggedIn: Boolean
        get() = prefs.getBoolean(KEY_LOGGED_IN, false)
        set(value) = prefs.edit().putBoolean(KEY_LOGGED_IN, value).apply()

    var userUid: String
        get() = prefs.getString(KEY_USER_UID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_USER_UID, value).apply()

    var userName: String
        get() = prefs.getString(KEY_USER_NAME, "") ?: ""
        set(value) = prefs.edit().putString(KEY_USER_NAME, value).apply()

    var userEmail: String
        get() = prefs.getString(KEY_USER_EMAIL, "") ?: ""
        set(value) = prefs.edit().putString(KEY_USER_EMAIL, value).apply()

    fun saveLogin(uid: String, name: String, email: String) {
        prefs.edit().apply {
            putBoolean(KEY_LOGGED_IN, true)
            putString(KEY_USER_UID, uid)
            putString(KEY_USER_NAME, name)
            putString(KEY_USER_EMAIL, email)
            apply()
        }
    }

    fun logout() {
        prefs.edit().apply {
            putBoolean(KEY_LOGGED_IN, false)
            remove(KEY_USER_UID)
            apply()
        }
    }

    fun saveExpenses(expenses: List<Expense>) {
        val json = gson.toJson(expenses)
        prefs.edit().putString(KEY_EXPENSES, json).apply()
    }

    fun loadExpenses(): MutableList<Expense> {
        val json = prefs.getString(KEY_EXPENSES, null) ?: return mutableListOf()
        val type = object : TypeToken<MutableList<Expense>>() {}.type
        return try {
            gson.fromJson(json, type) ?: mutableListOf()
        } catch (e: Exception) {
            mutableListOf()
        }
    }

    fun saveExpense(expense: Expense) {
        val expenses = loadExpenses()
        val index = expenses.indexOfFirst { it.id == expense.id }
        if (index >= 0) {
            expenses[index] = expense
        } else {
            expenses.add(expense)
        }
        saveExpenses(expenses)
    }

    fun deleteExpense(expenseId: String) {
        val expenses = loadExpenses()
        expenses.removeAll { it.id == expenseId }
        saveExpenses(expenses)
    }
}
