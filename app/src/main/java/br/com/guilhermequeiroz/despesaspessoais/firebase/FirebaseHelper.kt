package br.com.guilhermequeiroz.despesaspessoais.firebase

import android.net.Uri
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.storage.FirebaseStorage
import br.com.guilhermequeiroz.despesaspessoais.models.Expense
import java.util.UUID

object FirebaseHelper {
    val auth: FirebaseAuth = FirebaseAuth.getInstance()
    val database: FirebaseDatabase = FirebaseDatabase.getInstance()
    val storage: FirebaseStorage = FirebaseStorage.getInstance()

    val currentUser: FirebaseUser? get() = auth.currentUser
    val isLoggedIn: Boolean get() = auth.currentUser != null

    fun expensesRef(): DatabaseReference? = currentUser?.uid?.let {
        database.reference.child("expenses").child(it)
    }

    fun logout() = auth.signOut()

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

    fun register(name: String, email: String, password: String, imageUri: Uri?, lat: Double, lon: Double, onSuccess: (String) -> Unit, onError: (String) -> Unit) {
        auth.createUserWithEmailAndPassword(email, password).addOnSuccessListener { result ->
            val user = result.user ?: return@addOnSuccessListener
            if (imageUri != null) {
                val ref = storage.reference.child("users/${user.uid}.jpg")
                ref.putFile(imageUri).addOnSuccessListener {
                    ref.downloadUrl.addOnSuccessListener { url ->
                        completeRegistration(user, name, email, url.toString(), lat, lon, onSuccess)
                    }
                }
            } else {
                completeRegistration(user, name, email, "", lat, lon, onSuccess)
            }
        }.addOnFailureListener { onError(it.localizedMessage ?: "Erro no registro") }
    }

    private fun completeRegistration(user: FirebaseUser, name: String, email: String, photoUrl: String, lat: Double, lon: Double, onSuccess: (String) -> Unit) {
        val profileUpdates = UserProfileChangeRequest.Builder().setDisplayName(name)
        if (photoUrl.isNotEmpty()) profileUpdates.setPhotoUri(Uri.parse(photoUrl))

        user.updateProfile(profileUpdates.build()).addOnCompleteListener {
            val data = mapOf(
                "displayName" to name,
                "email" to email,
                "photoUrl" to photoUrl,
                "lat" to lat,
                "lon" to lon,
                "createdAt" to System.currentTimeMillis()
            )
            database.reference.child("users").child(user.uid).setValue(data).addOnSuccessListener { onSuccess(user.uid) }
        }
    }

    fun uploadExpenseImage(uri: Uri, onComplete: (String) -> Unit) {
        val ref = storage.reference.child("expenses/${UUID.randomUUID()}.jpg")
        ref.putFile(uri).addOnSuccessListener { ref.downloadUrl.addOnSuccessListener { onComplete(it.toString()) } }
    }

    fun saveExpense(expense: Expense, onComplete: (Boolean) -> Unit = {}) {
        val ref = expensesRef() ?: run { onComplete(false); return }
        val key = expense.id.ifEmpty { ref.push().key ?: return }
        expense.id = key
        ref.child(key).setValue(expense.toMap()).addOnCompleteListener { onComplete(it.isSuccessful) }
    }

    fun deleteExpense(expenseId: String, onComplete: (Boolean) -> Unit = {}) {
        val ref = expensesRef() ?: run { onComplete(false); return }
        ref.child(expenseId).removeValue().addOnCompleteListener { onComplete(it.isSuccessful) }
    }

    fun loadExpenses(onResult: (List<Expense>) -> Unit) {
        expensesRef()?.addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<Expense>()
                snapshot.children.forEach { child ->
                    val expense = child.getValue(Expense::class.java)
                    expense?.let {
                        it.id = child.key ?: ""
                        it.sync = true
                        list.add(it)
                    }
                }
                onResult(list)
            }
            override fun onCancelled(error: DatabaseError) = onResult(emptyList())
        })
    }

    fun syncPendingExpenses(localExpenses: List<Expense>, onComplete: () -> Unit) {
        val ref = expensesRef() ?: run { onComplete(); return }
        val pending = localExpenses.filter { !it.sync }
        if (pending.isEmpty()) { onComplete(); return }

        var remaining = pending.size
        pending.forEach { expense ->
            val key = expense.id.ifEmpty { ref.push().key ?: "" }
            expense.id = key
            ref.child(key).setValue(expense.toMap()).addOnCompleteListener {
                remaining--
                if (remaining <= 0) onComplete()
            }
        }
    }
}