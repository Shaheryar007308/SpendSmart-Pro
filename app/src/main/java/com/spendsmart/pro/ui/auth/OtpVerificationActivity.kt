package com.spendsmart.pro.ui.auth

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.spendsmart.pro.databinding.ActivityOtpVerificationBinding
import com.spendsmart.pro.ui.dashboard.DashboardActivity

class OtpVerificationActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOtpVerificationBinding
    private lateinit var auth: FirebaseAuth

    // Email we're verifying (passed from SignupActivity)
    private var userEmail: String = ""

    // Countdown timer for resend button
    private var countDownTimer: CountDownTimer? = null
    private val TIMER_DURATION = 60_000L   // 60 seconds
    private val TIMER_INTERVAL = 1_000L    // tick every 1 second

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOtpVerificationBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        // Get the email that was passed from SignupActivity
        userEmail = intent.getStringExtra("USER_EMAIL") ?: ""

        // Show the email in the subtitle
        binding.tvEmailSentTo.text =
            "We sent a verification link to\n$userEmail\n\nClick the link in that email, then come back here."

        setupButtons()
        startResendTimer()

        // Send the first verification email automatically when screen opens
        sendVerificationEmail()
    }

    private fun setupButtons() {
        // Back — goes back to signup (user can cancel)
        binding.btnBack.setOnClickListener {
            // Delete the unverified account so they can try again cleanly
            auth.currentUser?.delete()
            finish()
        }

        // "I've Verified" — check with Firebase if email is confirmed
        binding.btnCheckVerification.setOnClickListener {
            checkEmailVerified()
        }

        // Resend — only enabled after countdown
        binding.btnResend.setOnClickListener {
            sendVerificationEmail()
            startResendTimer()
        }
    }

    // ─── Send Firebase verification email ───────────────────
    private fun sendVerificationEmail() {
        val user: FirebaseUser? = auth.currentUser
        if (user == null) {
            showError("Session expired. Please sign up again.")
            finish()
            return
        }

        showLoading(true)
        user.sendEmailVerification()
            .addOnCompleteListener { task ->
                showLoading(false)
                if (task.isSuccessful) {
                    Toast.makeText(
                        this,
                        "✅ Verification email sent to $userEmail",
                        Toast.LENGTH_LONG
                    ).show()
                } else {
                    showError("Failed to send email: ${task.exception?.message}")
                }
            }
    }

    // ─── Check if user clicked the link in their email ──────
    private fun checkEmailVerified() {
        val user: FirebaseUser? = auth.currentUser
        if (user == null) {
            showError("Session expired. Please sign up again.")
            finish()
            return
        }

        showLoading(true)

        // Reload forces Firebase to fetch the latest verification status
        user.reload()
            .addOnCompleteListener { reloadTask ->
                showLoading(false)
                if (reloadTask.isSuccessful) {
                    if (auth.currentUser?.isEmailVerified == true) {
                        // ✅ Email IS verified — go to Dashboard!
                        Toast.makeText(this, "🎉 Email verified! Welcome!", Toast.LENGTH_SHORT).show()
                        goToDashboard()
                    } else {
                        // ❌ Not verified yet
                        Toast.makeText(
                            this,
                            "Email not verified yet.\nPlease click the link in your email first.",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                } else {
                    showError("Could not check verification: ${reloadTask.exception?.message}")
                }
            }
    }

    // ─── Countdown timer for resend button ──────────────────
    private fun startResendTimer() {
        // Disable resend button during countdown
        binding.btnResend.isEnabled = false
        binding.btnResend.alpha = 0.5f

        countDownTimer?.cancel()

        countDownTimer = object : CountDownTimer(TIMER_DURATION, TIMER_INTERVAL) {
            override fun onTick(millisUntilFinished: Long) {
                val secondsLeft = millisUntilFinished / 1000
                binding.tvTimer.text = "Resend available in ${secondsLeft}s"
            }

            override fun onFinish() {
                binding.tvTimer.text = "Didn't receive the email?"
                binding.btnResend.isEnabled = true
                binding.btnResend.alpha = 1.0f
            }
        }.start()
    }

    private fun showLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnCheckVerification.isEnabled = !loading
        binding.btnResend.isEnabled = !loading
    }

    private fun showError(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }

    private fun goToDashboard() {
        startActivity(Intent(this, DashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }
}