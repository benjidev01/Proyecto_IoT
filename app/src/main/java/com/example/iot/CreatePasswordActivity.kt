package com.example.iot

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class CreatePasswordActivity : AppCompatActivity() {

    private lateinit var etPassword: EditText
    private lateinit var etConfirmPassword: EditText
    private lateinit var ivTogglePassword: ImageView
    private lateinit var ivToggleConfirmPassword: ImageView
    private lateinit var btnCrear: AppCompatButton
    private var recoveryEmail: String? = null
    private var recoveryToken: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_password)

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener { finish() }

        recoveryEmail = intent.getStringExtra("EXTRA_EMAIL")
        recoveryToken = intent.getStringExtra("EXTRA_TOKEN") ?: ""

        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        ivTogglePassword = findViewById(R.id.ivTogglePassword)
        ivToggleConfirmPassword = findViewById(R.id.ivToggleConfirmPassword)
        btnCrear = findViewById(R.id.btnCrear)

        // Configuración de visibilidad de contraseñas con icono de ojo
        UiUtils.setupPasswordToggle(etPassword, ivTogglePassword)
        UiUtils.setupPasswordToggle(etConfirmPassword, ivToggleConfirmPassword)

        btnCrear.setOnClickListener {
            handleCreatePassword()
        }
    }

    private fun handleCreatePassword() {
        val password = etPassword.text.toString()
        val confirmPassword = etConfirmPassword.text.toString()

        // 1. Campos obligatorios no vacíos
        if (password.isEmpty()) {
            AlertUtils.showError(
                this,
                "Campo Obligatorio",
                "Por favor ingrese la nueva contraseña."
            ) {
                etPassword.requestFocus()
            }
            return
        }

        if (confirmPassword.isEmpty()) {
            AlertUtils.showError(
                this,
                "Campo Obligatorio",
                "Por favor confirme la nueva contraseña."
            ) {
                etConfirmPassword.requestFocus()
            }
            return
        }

        // 2. Coincidencia idéntica entre ambas contraseñas
        if (password != confirmPassword) {
            AlertUtils.showError(
                this,
                "Contraseñas no Coinciden",
                "Las contraseñas ingresadas deben ser exactamente iguales."
            ) {
                etConfirmPassword.requestFocus()
            }
            return
        }

        // 3. Robustez de la contraseña
        if (!ValidationUtils.isRobustPassword(password)) {
            AlertUtils.showError(
                this,
                "Contraseña Débil",
                "La contraseña debe contener al menos 8 caracteres, mínimo 1 mayúscula, 1 minúscula, 1 número y 1 carácter especial."
            ) {
                etPassword.requestFocus()
            }
            return
        }

        val email = recoveryEmail ?: ""
        val token = recoveryToken ?: ""

        if (email.isEmpty()) {
            AlertUtils.showError(this, "Error", "No se encontró el correo de recuperación.") {
                finish()
            }
            return
        }

        btnCrear.isEnabled = false
        val loading = AlertUtils.showLoading(this, "Actualizando contraseña en AWS...")

        Thread {
            val result = ApiClient.resetPassword(email, token, password, confirmPassword)
            runOnUiThread {
                loading.dismissWithAnimation()
                btnCrear.isEnabled = true
                if (result.success) {
                    // Limpiar datos temporales
                    recoveryEmail = null
                    recoveryToken = null

                    AlertUtils.showSuccess(
                        this,
                        "Contraseña Actualizada",
                        result.message.ifEmpty { "Su contraseña ha sido modificada con éxito. Por favor inicie sesión." }
                    ) {
                        val intent = Intent(this, LoginActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        startActivity(intent)
                        finish()
                    }
                } else {
                    AlertUtils.showError(
                        this,
                        "Error al actualizar",
                        result.message.ifEmpty { "No se pudo actualizar la contraseña en el servidor." }
                    ) {
                        etPassword.requestFocus()
                    }
                }
            }
        }.start()
    }
}
