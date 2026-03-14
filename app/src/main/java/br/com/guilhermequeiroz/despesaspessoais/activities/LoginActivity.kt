package br.com.guilhermequeiroz.despesaspessoais.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import br.com.guilhermequeiroz.despesaspessoais.R
import br.com.guilhermequeiroz.despesaspessoais.databinding.ActivityLoginBinding
import br.com.guilhermequeiroz.despesaspessoais.firebase.FirebaseHelper
import br.com.guilhermequeiroz.despesaspessoais.utils.SessionManager

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var session: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        session = SessionManager(this)

        if (session.isLoggedIn && FirebaseHelper.isLoggedIn) {
            navigateToHome()
            return
        }

        binding.tvRegisterLink.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }

        binding.btnLogin.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString().trim()

            if (!validate(email, password)) return@setOnClickListener

            binding.btnLogin.isEnabled = false
            binding.btnLogin.text = getString(R.string.loading)

            FirebaseHelper.login(
                email = email,
                password = password,
                onSuccess = { uid ->
                    val user = FirebaseHelper.currentUser
                    session.saveLogin(
                        uid = uid,
                        name = user?.displayName ?: "",
                        email = email
                    )
                    Toast.makeText(this, getString(R.string.msg_login_success), Toast.LENGTH_SHORT).show()

                    navigateToHome()
                },
                onError = { msg ->
                    Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                    binding.btnLogin.isEnabled = true
                    binding.btnLogin.text = getString(R.string.btn_login)
                }
            )
        }
    }

    private fun validate(email: String, password: String): Boolean {
        var ok = true
        if (email.isEmpty()) {
            binding.tilEmail.error = getString(R.string.error_required); ok = false
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = getString(R.string.error_invalid_email); ok = false
        } else binding.tilEmail.error = null

        if (password.isEmpty()) {
            binding.tilPassword.error = getString(R.string.error_required); ok = false
        } else if (password.length < 6) {
            binding.tilPassword.error = getString(R.string.error_short_password); ok = false
        } else binding.tilPassword.error = null

        return ok
    }

    private fun navigateToHome() {
        val intent = Intent(this, HomeActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
