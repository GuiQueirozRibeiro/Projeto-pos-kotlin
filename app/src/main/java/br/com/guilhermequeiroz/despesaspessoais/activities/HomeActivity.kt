package br.com.guilhermequeiroz.despesaspessoais.activities

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import br.com.guilhermequeiroz.despesaspessoais.R
import br.com.guilhermequeiroz.despesaspessoais.adapters.ExpenseAdapter
import br.com.guilhermequeiroz.despesaspessoais.databinding.ActivityHomeBinding
import br.com.guilhermequeiroz.despesaspessoais.firebase.FirebaseHelper
import br.com.guilhermequeiroz.despesaspessoais.models.Expense
import br.com.guilhermequeiroz.despesaspessoais.utils.SessionManager
import java.text.NumberFormat
import java.util.Locale

class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var session: SessionManager
    private lateinit var adapter: ExpenseAdapter
    private val expenses = mutableListOf<Expense>()

    private val ptBR = Locale.Builder().setLanguage("pt").setRegion("BR").build()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        session = SessionManager(this)
        supportActionBar?.title = getString(R.string.home_title)

        setupRecyclerView()

        binding.fabAdd.setOnClickListener {
            val intent = Intent(this, ExpenseFormActivity::class.java)
            startActivity(intent)
        }

        showUserInfo()
    }

    override fun onResume() {
        super.onResume()
        loadExpenses()
    }

    private fun setupRecyclerView() {
        adapter = ExpenseAdapter(expenses) { expense ->
            val intent = Intent(this, ExpenseFormActivity::class.java).apply {
                putExtra(ExpenseFormActivity.EXTRA_ID, expense.id)
                putExtra(ExpenseFormActivity.EXTRA_TITLE, expense.title)
                putExtra(ExpenseFormActivity.EXTRA_VALUE, expense.value)
                putExtra(ExpenseFormActivity.EXTRA_DATE, expense.date)
                putExtra(ExpenseFormActivity.EXTRA_DESC, expense.description)
                putExtra(ExpenseFormActivity.EXTRA_URL, expense.imageUrl)
                putExtra(ExpenseFormActivity.EXTRA_LAT, expense.latitude)
                putExtra(ExpenseFormActivity.EXTRA_LON, expense.longitude)
            }
            startActivity(intent)
        }
        binding.rvExpenses.layoutManager = LinearLayoutManager(this)
        binding.rvExpenses.adapter = adapter
    }

    private fun showUserInfo() {
        binding.tvUserEmail.text = session.userEmail
        FirebaseHelper.currentUser?.let { user ->
            binding.tvUserEmail.text = user.email ?: session.userEmail
            user.displayName?.let { session.userName = it }
        }
    }

    private fun loadExpenses() {
        val local = session.loadExpenses()
        updateList(local)

        if (FirebaseHelper.isLoggedIn) {
            FirebaseHelper.syncPendingExpenses(local) {
                FirebaseHelper.loadExpenses { remote ->
                    runOnUiThread {
                        if (remote.isNotEmpty()) {
                            session.saveExpenses(remote)
                            updateList(remote)
                        }
                    }
                }
            }
        }
    }

    private fun updateList(data: List<Expense>) {
        expenses.clear()
        expenses.addAll(data.sortedByDescending { it.date })
        adapter.notifyDataSetChanged()

        binding.tvEmpty.visibility = if (expenses.isEmpty()) View.VISIBLE else View.GONE
        binding.rvExpenses.visibility = if (expenses.isEmpty()) View.GONE else View.VISIBLE

        val total = expenses.sumOf { it.value }
        val fmt = NumberFormat.getCurrencyInstance(ptBR)
        binding.tvTotal.text = fmt.format(total)
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu_home, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == R.id.action_logout) {
            AlertDialog.Builder(this)
                .setMessage(getString(R.string.msg_logout_confirm))
                .setPositiveButton(getString(R.string.btn_yes)) { _, _ ->
                    FirebaseHelper.logout()
                    session.logout()
                    val intent = Intent(this, LoginActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                }
                .setNegativeButton(getString(R.string.btn_no), null)
                .show()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}