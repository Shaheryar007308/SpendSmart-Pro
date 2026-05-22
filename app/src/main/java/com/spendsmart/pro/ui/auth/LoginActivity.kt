package com.spendsmart.pro.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.spendsmart.pro.databinding.ActivityLoginBinding
import com.spendsmart.pro.ui.dashboard.DashboardActivity

class LoginActivity : AppCompatActivity() {

    // ViewBinding
    private lateinit var binding: ActivityLoginBinding

    // Firebase Authentication
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Set up ViewBinding
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Initialize Firebase Auth
        auth = FirebaseAuth.getInstance()

        // If user is already logged in and verified, go directly to Dashboard
        if (auth.currentUser != null) {
            checkEmailVerificationAndProceed()
            return
        }

        // Button Listeners
        binding.btnLogin.setOnClickListener {
            performLogin()
        }

        // Sign Up link
        binding.tvSignUp.setOnClickListener {
            startActivity(Intent(this, SignupActivity::class.java))
        }
    }

    private fun performLogin() {
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        // Input Validation
        if (email.isEmpty()) {
            binding.tilEmail.error = "Email is required"
            return
        }
        if (password.isEmpty()) {
            binding.tilPassword.error = "Password is required"
            return
        }
        if (password.length < 6) {
            binding.tilPassword.error = "Password must be at least 6 characters"
            return
        }

        // Clear errors
        binding.tilEmail.error = null
        binding.tilPassword.error = null

        // Show loading
        showLoading(true)

        // Firebase Login
        auth.signInWithEmailAndPassword(email, password)
            .addOnCompleteListener(this) { task ->
                showLoading(false)

                if (task.isSuccessful) {
                    // Check if email is verified
                    val user = auth.currentUser
                    if (user != null && user.isEmailVerified) {
                        Toast.makeText(this, "Welcome back! 🎉", Toast.LENGTH_SHORT).show()
                        goToDashboard()
                    } else {
                        // Email not verified
                        Toast.makeText(
                            this,
                            "Please verify your email first.\nCheck your inbox (and spam) for the verification link.",
                            Toast.LENGTH_LONG
                        ).show()

                        // Optional: Send verification email again
                        user?.sendEmailVerification()

                        // Go to verification screen
                        val intent = Intent(this, OtpVerificationActivity::class.java)
                        intent.putExtra("USER_EMAIL", email)
                        startActivity(intent)
                    }
                } else {
                    // Login failed
                    Toast.makeText(
                        this,
                        "Login failed: ${task.exception?.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
    }

    private fun checkEmailVerificationAndProceed() {
        val user = auth.currentUser
        if (user != null && user.isEmailVerified) {
            goToDashboard()
        } else {
            // User exists but not verified → force verification
            Toast.makeText(this, "Please verify your email first", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, OtpVerificationActivity::class.java)
            intent.putExtra("USER_EMAIL", user?.email)
            startActivity(intent)
            finish()
        }
    }

    private fun showLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled = !loading
    }

    private fun goToDashboard() {
        val intent = Intent(this, DashboardActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        startActivity(intent)
        finish()
    }
}