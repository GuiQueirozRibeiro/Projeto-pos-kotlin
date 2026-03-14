package br.com.guilhermequeiroz.despesaspessoais.activities

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import br.com.guilhermequeiroz.despesaspessoais.R
import br.com.guilhermequeiroz.despesaspessoais.databinding.ActivityExpenseFormBinding
import br.com.guilhermequeiroz.despesaspessoais.firebase.FirebaseHelper
import br.com.guilhermequeiroz.despesaspessoais.models.Expense
import br.com.guilhermequeiroz.despesaspessoais.utils.SessionManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID


class ExpenseFormActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID    = "expense_id"
        const val EXTRA_TITLE = "expense_title"
        const val EXTRA_VALUE = "expense_value"
        const val EXTRA_DATE  = "expense_date"
    }

    private lateinit var binding: ActivityExpenseFormBinding
    private lateinit var session: SessionManager

    private val dateFmt = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
    private val calendar = Calendar.getInstance()

    private var editingId: String? = null
    private var isEditMode = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityExpenseFormBinding.inflate(layoutInflater)
        setContentView(binding.root)

        session = SessionManager(this)

        checkIfEditing()
        setupDatePicker()
        setupSave()
        setupDelete()

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }


    private fun checkIfEditing() {
        editingId = intent.getStringExtra(EXTRA_ID)
        isEditMode = !editingId.isNullOrEmpty()

        if (isEditMode) {
            supportActionBar?.title = getString(R.string.form_title_edit)
            binding.etTitle.setText(intent.getStringExtra(EXTRA_TITLE) ?: "")
            val v = intent.getDoubleExtra(EXTRA_VALUE, 0.0)
            if (v > 0) binding.etValue.setText(String.format(Locale.US, "%.2f", v))
            val d = intent.getLongExtra(EXTRA_DATE, 0L)
            if (d > 0) { calendar.timeInMillis = d; binding.etDate.setText(dateFmt.format(calendar.time)) }
            binding.btnDelete.visibility = View.VISIBLE
        } else {
            supportActionBar?.title = getString(R.string.form_title_new)
            binding.etDate.setText(dateFmt.format(calendar.time))
        }
    }

    private fun setupDatePicker() {
        binding.etDate.setOnClickListener {
            DatePickerDialog(this, { _, y, m, d ->
                calendar.set(y, m, d)
                binding.etDate.setText(dateFmt.format(calendar.time))
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
        }
    }

    private fun setupSave() {
        binding.btnSave.setOnClickListener {
            val title = binding.etTitle.text.toString().trim()
            val valueStr = binding.etValue.text.toString().trim()

            if (title.isEmpty()) { binding.tilTitle.error = getString(R.string.error_required); return@setOnClickListener }
            else binding.tilTitle.error = null

            val value = valueStr.replace(",", ".").toDoubleOrNull()
            if (value == null || value <= 0) { binding.tilValue.error = getString(R.string.error_invalid_value); return@setOnClickListener }
            else binding.tilValue.error = null

            if (binding.etDate.text.isNullOrEmpty()) { binding.tilDate.error = getString(R.string.error_required); return@setOnClickListener }
            else binding.tilDate.error = null

            val expense = Expense(
                id = editingId ?: UUID.randomUUID().toString(),
                title = title,
                value = value,
                date = calendar.timeInMillis,
                sync = false
            )

            session.saveExpense(expense)

            FirebaseHelper.saveExpense(expense) { ok ->
                if (ok) { expense.sync = true; session.saveExpense(expense) }
            }

            Toast.makeText(this, getString(R.string.msg_expense_saved), Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun setupDelete() {
        binding.btnDelete.setOnClickListener {
            AlertDialog.Builder(this)
                .setMessage(getString(R.string.msg_delete_confirm))
                .setPositiveButton(getString(R.string.btn_yes)) { _, _ ->
                    editingId?.let { id ->
                        session.deleteExpense(id)
                        FirebaseHelper.deleteExpense(id)
                        Toast.makeText(this, getString(R.string.msg_expense_deleted), Toast.LENGTH_SHORT).show()
                        finish()
                    }
                }
                .setNegativeButton(getString(R.string.btn_cancel), null)
                .show()
        }
    }
}
