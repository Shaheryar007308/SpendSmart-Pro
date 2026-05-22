package com.spendsmart.pro.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.spendsmart.pro.databinding.ActivitySignupBinding

class SignupActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignupBinding
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        binding.btnBack.setOnClickListener { finish() }
        binding.btnSignUp.setOnClickListener { performSignUp() }
        binding.tvLogin.setOnClickListener { finish() }
    }

    private fun performSignUp() {
        val name            = binding.etName.text.toString().trim()
        val email           = binding.etEmail.text.toString().trim()
        val password        = binding.etPassword.text.toString().trim()
        val confirmPassword = binding.etConfirmPassword.text.toString().trim()

        // ── Validation ──
        var hasError = false

        if (name.isEmpty()) {
            binding.tilName.error = "Name is required"
            hasError = true
        } else binding.tilName.error = null

        if (email.isEmpty() || !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = "Enter a valid email address"
            hasError = true
        } else binding.tilEmail.error = null

        if (password.length < 6) {
            binding.tilPassword.error = "Password must be at least 6 characters"
            hasError = true
        } else binding.tilPassword.error = null

        if (password != confirmPassword) {
            binding.tilConfirmPassword.error = "Passwords do not match"
            hasError = true
        } else binding.tilConfirmPassword.error = null

        if (hasError) return

        // ── Create Firebase account ──
        showLoading(true)

        auth.createUserWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName(name)
                        .build()

                    user?.updateProfile(profileUpdates)
                        ?.addOnCompleteListener { profileTask ->
                            showLoading(false)
                            if (profileTask.isSuccessful) {
                                Toast.makeText(this, "Account created! Check your email 📧", Toast.LENGTH_SHORT).show()
                                val intent = Intent(this, OtpVerificationActivity::class.java)
                                intent.putExtra("USER_EMAIL", email)
                                startActivity(intent)
                            } else {
                                Toast.makeText(this, "Signup success, but failed to save name.", Toast.LENGTH_SHORT).show()
                                val intent = Intent(this, OtpVerificationActivity::class.java)
                                intent.putExtra("USER_EMAIL", email)
                                startActivity(intent)
                            }
                        }
                } else {
                    showLoading(false)
                    val errorMsg = when {
                        task.exception?.message?.contains("email address is already in use") == true ->
                            "This email is already registered. Try logging in."
                        task.exception?.message?.contains("badly formatted") == true ->
                            "Invalid email format."
                        else -> "Signup failed: ${task.exception?.message}"
                    }
                    Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show()
                }
            }
    }

    private fun showLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnSignUp.isEnabled = !loading
        binding.btnSignUp.text = if (loading) "Creating Account…" else "Send Verification Code"
    }
}