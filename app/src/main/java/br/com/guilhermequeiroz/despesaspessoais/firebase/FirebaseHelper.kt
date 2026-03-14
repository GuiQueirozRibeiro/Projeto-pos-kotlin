package br.com.guilhermequeiroz.despesaspessoais.firebase

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import br.com.guilhermequeiroz.despesaspessoais.models.Expense

object FirebaseHelper {

    val auth: FirebaseAuth = FirebaseAuth.getInstance()

    val database: FirebaseDatabase = FirebaseDatabase.getInstance()

    val currentUser: FirebaseUser? get() = auth.currentUser

    val isLoggedIn: Boolean get() = auth.currentUser != null

    fun expensesRef(): DatabaseReference? {
        val uid = currentUser?.uid ?: return null
        return database.reference.child("expenses").child(uid)
    }

    fun userProfileRef(): DatabaseReference? {
        val uid = currentUser?.uid ?: return null
        return database.reference.child("users").child(uid)
    }

    fun register(
        name: String,
        email: String,
        password: String,
        onSuccess: (uid: String) -> Unit,
        onError: (msg: String) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val user = result.user ?: run { onError("Erro interno"); return@addOnSuccessListener }

                user.updateProfile(
                    UserProfileChangeRequest.Builder().setDisplayName(name).build()
                ).addOnCompleteListener {
                    val profileData = mapOf(
                        "displayName" to name,
                        "email" to email,
                        "createdAt" to System.currentTimeMillis()
                    )
                    database.reference.child("users").child(user.uid)
                        .setValue(profileData)

                    onSuccess(user.uid)
                }
            }
            .addOnFailureListener { e -> onError(e.localizedMessage ?: "Erro no registro") }
    }

    fun login(
        email: String,
        password: String,
        onSuccess: (uid: String) -> Unit,
        onError: (msg: String) -> Unit
    ) {
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid ?: run { onError("Erro interno"); return@addOnSuccessListener }
                onSuccess(uid)
            }
            .addOnFailureListener { e -> onError(e.localizedMessage ?: "Erro no login") }
    }

    fun logout() = auth.signOut()

    fun saveExpense(expense: Expense, onComplete: (success: Boolean) -> Unit = {}) {
        val ref = expensesRef() ?: run { onComplete(false); return }

        val key = if (expense.id.isNotEmpty()) expense.id else ref.push().key ?: run {
            onComplete(false); return
        }
        expense.id = key

        ref.child(key).setValue(expense.toMap())
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    fun deleteExpense(expenseId: String, onComplete: (success: Boolean) -> Unit = {}) {
        val ref = expensesRef() ?: run { onComplete(false); return }
        ref.child(expenseId).removeValue()
            .addOnSuccessListener { onComplete(true) }
            .addOnFailureListener { onComplete(false) }
    }

    fun loadExpenses(onResult: (List<Expense>) -> Unit) {
        val ref = expensesRef() ?: run { onResult(emptyList()); return }

        ref.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val expenses = mutableListOf<Expense>()
                snapshot.children.forEach { child ->
                    val id = child.key ?: return@forEach
                    val title = child.child("title").getValue(String::class.java) ?: ""
                    val value = child.child("value").getValue(Double::class.java) ?: 0.0
                    val date = child.child("date").getValue(Long::class.java) ?: 0L

                    expenses.add(Expense(id = id, title = title, value = value, date = date, sync = true))
                }
                onResult(expenses)
            }

            override fun onCancelled(error: DatabaseError) {
                onResult(emptyList())
            }
        })
    }

    fun syncPendingExpenses(localExpenses: List<Expense>, onComplete: () -> Unit) {
        val ref = expensesRef() ?: run { onComplete(); return }
        val pending = localExpenses.filter { !it.sync }

        if (pending.isEmpty()) { onComplete(); return }

        var remaining = pending.size
        pending.forEach { expense ->
            val key = if (expense.id.isNotEmpty()) expense.id else ref.push().key ?: return@forEach
            expense.id = key

            ref.child(key).setValue(expense.toMap())
                .addOnCompleteListener {
                    remaining--
                    if (remaining <= 0) onComplete()
                }
        }
    }
}
