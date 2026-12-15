package com.example.iot

import android.content.Intent
import android.os.Bundle
import android.os.CountDownTimer
import android.text.Editable
import android.text.TextWatcher
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class RecoverPasswordActivity : AppCompatActivity() {

    private lateinit var etEmail: EditText
    private lateinit var btnRecuperar: AppCompatButton
    private lateinit var layoutCodeSection: LinearLayout
    private lateinit var etCode1: EditText
    private lateinit var etCode2: EditText
    private lateinit var etCode3: EditText
    private lateinit var etCode4: EditText
    private lateinit var etCode5: EditText
    private lateinit var etCode6: EditText
    private lateinit var tvTimer: TextView

    private var countDownTimer: CountDownTimer? = null
    private lateinit var codeBoxes: Array<EditText>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_recover_password)

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener { finish() }

        etEmail = findViewById(R.id.etEmail)
        btnRecuperar = findViewById(R.id.btnRecuperar)
        layoutCodeSection = findViewById(R.id.layoutCodeSection)
        etCode1 = findViewById(R.id.etCode1)
        etCode2 = findViewById(R.id.etCode2)
        etCode3 = findViewById(R.id.etCode3)
        etCode4 = findViewById(R.id.etCode4)
        etCode5 = findViewById(R.id.etCode5)
        etCode6 = findViewById(R.id.etCode6)
        tvTimer = findViewById(R.id.tvTimer)

        codeBoxes = arrayOf(etCode1, etCode2, etCode3, etCode4, etCode5, etCode6)

        setupCodeAutoAdvance()

        btnRecuperar.setOnClickListener {
            handleRequestCode()
        }
    }

    private fun handleRequestCode() {
        val email = etEmail.text.toString().trim()

        if (email.isEmpty()) {
            AlertUtils.showError(
                this,
                "Campo Obligatorio",
                "Por favor ingrese su correo electrónico."
            ) {
                etEmail.requestFocus()
            }
            return
        }

        if (!ValidationUtils.isValidEmail(email)) {
            AlertUtils.showError(
                this,
                "Formato Inválido",
                "El formato del correo electrónico ingresado no es válido."
            ) {
                etEmail.requestFocus()
            }
            return
        }

        btnRecuperar.isEnabled = false
        val loading = AlertUtils.showLoading(this, "Enviando código de recuperación...")

        Thread {
            val result = ApiClient.recoverPassword(email)
            runOnUiThread {
                loading.dismissWithAnimation()
                btnRecuperar.isEnabled = true
                if (result.success) {
                    layoutCodeSection.visibility = View.VISIBLE
                    for (box in codeBoxes) {
                        box.setText("")
                    }
                    etCode1.requestFocus()
                    startCountdownTimer()

                    AlertUtils.showSuccess(
                        this,
                        "Código Enviado",
                        result.message.ifEmpty { "Se ha enviado el código de verificación a su correo electrónico." }
                    )
                } else {
                    AlertUtils.showError(
                        this,
                        "Error",
                        result.message.ifEmpty { "No se pudo solicitar la recuperación de contraseña." }
                    ) {
                        etEmail.requestFocus()
                    }
                }
            }
        }.start()
    }

    private fun startCountdownTimer() {
        countDownTimer?.cancel()
        countDownTimer = object : CountDownTimer(60000, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                val seconds = millisUntilFinished / 1000
                tvTimer.text = "$seconds Segundos"
            }

            override fun onFinish() {
                tvTimer.text = "0 Segundos"
                AlertUtils.showError(
                    this@RecoverPasswordActivity,
                    "Tiempo Expirado",
                    "El tiempo para ingresar el código ha expirado. Presione RECUPERAR para solicitar uno nuevo."
                ) {
                    for (box in codeBoxes) {
                        box.setText("")
                    }
                    etCode1.requestFocus()
                }
            }
        }.start()
    }

    private fun setupCodeAutoAdvance() {
        for (i in codeBoxes.indices) {
            val currentBox = codeBoxes[i]

            currentBox.addTextChangedListener(object : TextWatcher {
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                    if (!s.isNullOrEmpty()) {
                        if (i < codeBoxes.size - 1) {
                            codeBoxes[i + 1].requestFocus()
                        } else {
                            // Último dígito ingresado: verificar código completo (6 dígitos)
                            verifyEnteredCode()
                        }
                    }
                }
                override fun afterTextChanged(s: Editable?) {}
            })

            currentBox.setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DEL) {
                    if (currentBox.text.isEmpty() && i > 0) {
                        codeBoxes[i - 1].requestFocus()
                        codeBoxes[i - 1].setText("")
                        return@setOnKeyListener true
                    }
                }
                false
            }
        }
    }

    private fun verifyEnteredCode() {
        val enteredCode = StringBuilder()
        for (box in codeBoxes) {
            enteredCode.append(box.text.toString().trim())
        }

        if (enteredCode.length == 6) {
            val email = etEmail.text.toString().trim()
            val loading = AlertUtils.showLoading(this, "Verificando código...")

            Thread {
                val result = ApiClient.verifyCode(email, enteredCode.toString())
                runOnUiThread {
                    loading.dismissWithAnimation()
                    if (result.success) {
                        countDownTimer?.cancel()
                        val dataObj = result.data
                        val token = dataObj?.optString("token")
                            .orEmpty()
                            .ifEmpty { dataObj?.optString("access_token").orEmpty() }
                            .ifEmpty { dataObj?.optString("reset_token").orEmpty() }

                        AlertUtils.showSuccess(
                            this,
                            "Código Correcto",
                            result.message.ifEmpty { "El código de verificación ha sido validado exitosamente." }
                        ) {
                            val intent = Intent(this, CreatePasswordActivity::class.java).apply {
                                putExtra("EXTRA_EMAIL", email)
                                putExtra("EXTRA_TOKEN", token)
                            }
                            startActivity(intent)
                            finish()
                        }
                    } else {
                        AlertUtils.showError(
                            this,
                            "Código Inválido",
                            result.message.ifEmpty { "El código ingresado es incorrecto o ha expirado." }
                        ) {
                            for (box in codeBoxes) {
                                box.setText("")
                            }
                            etCode1.requestFocus()
                        }
                    }
                }
            }.start()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        countDownTimer?.cancel()
    }
}
