package br.com.guilhermequeiroz.despesaspessoais.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import br.com.guilhermequeiroz.despesaspessoais.R
import br.com.guilhermequeiroz.despesaspessoais.databinding.ActivityRegisterBinding
import br.com.guilhermequeiroz.despesaspessoais.firebase.FirebaseHelper
import br.com.guilhermequeiroz.despesaspessoais.utils.SessionManager

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var session: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        session = SessionManager(this)

        binding.tvLoginLink.setOnClickListener {
            finish()
        }

        binding.btnRegister.setOnClickListener {
            val name = binding.etName.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()
            val confirm = binding.etConfirmPassword.text.toString().trim()

            if (!validate(name, email, password, confirm)) return@setOnClickListener

            binding.btnRegister.isEnabled = false

            FirebaseHelper.register(
                name = name,
                email = email,
                password = password,
                onSuccess = { uid ->
                    session.saveLogin(uid = uid, name = name, email = email)
                    Toast.makeText(this, getString(R.string.msg_register_success), Toast.LENGTH_SHORT).show()

                    val intent = Intent(this, HomeActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                    finish()
                },
                onError = { msg ->
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                    binding.btnRegister.isEnabled = true
                }
            )
        }
    }

    private fun validate(name: String, email: String, pw: String, confirm: String): Boolean {
        var ok = true
        if (name.isEmpty()) { binding.tilName.error = getString(R.string.error_required); ok = false }
        else binding.tilName.error = null

        if (email.isEmpty()) { binding.tilEmail.error = getString(R.string.error_required); ok = false }
        else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = getString(R.string.error_invalid_email); ok = false
        } else binding.tilEmail.error = null

        if (pw.isEmpty()) { binding.tilPassword.error = getString(R.string.error_required); ok = false }
        else if (pw.length < 6) { binding.tilPassword.error = getString(R.string.error_short_password); ok = false }
        else binding.tilPassword.error = null

        if (confirm != pw) { binding.tilConfirmPassword.error = getString(R.string.error_password_mismatch); ok = false }
        else binding.tilConfirmPassword.error = null

        return ok
    }
}
