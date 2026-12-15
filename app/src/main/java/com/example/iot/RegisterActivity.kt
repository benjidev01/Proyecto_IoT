package com.example.iot

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class RegisterActivity : AppCompatActivity() {

    private lateinit var etFirstName: EditText
    private lateinit var etLastName: EditText
    private lateinit var etEmail: EditText
    private lateinit var etPassword: EditText
    private lateinit var etConfirmPassword: EditText
    private lateinit var ivTogglePassword: ImageView
    private lateinit var ivToggleConfirmPassword: ImageView
    private lateinit var btnRegister: AppCompatButton

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener { finish() }

        etFirstName = findViewById(R.id.etFirstName)
        etLastName = findViewById(R.id.etLastName)
        etEmail = findViewById(R.id.etEmail)
        etPassword = findViewById(R.id.etPassword)
        etConfirmPassword = findViewById(R.id.etConfirmPassword)
        ivTogglePassword = findViewById(R.id.ivTogglePassword)
        ivToggleConfirmPassword = findViewById(R.id.ivToggleConfirmPassword)
        btnRegister = findViewById(R.id.btnRegister)

        // Configuración de visualización de contraseñas con icono de ojo
        UiUtils.setupPasswordToggle(etPassword, ivTogglePassword)
        UiUtils.setupPasswordToggle(etConfirmPassword, ivToggleConfirmPassword)

        btnRegister.setOnClickListener {
            handleRegister()
        }
    }

    private fun handleRegister() {
        val firstName = etFirstName.text.toString().trim()
        val lastName = etLastName.text.toString().trim()
        val email = etEmail.text.toString().trim()
        val password = etPassword.text.toString()
        val confirmPassword = etConfirmPassword.text.toString()

        // 1. Campos obligatorios no vacíos
        if (firstName.isEmpty()) {
            AlertUtils.showError(this, "Campo Obligatorio", "Por favor ingrese sus nombres.") {
                etFirstName.requestFocus()
            }
            return
        }

        if (!ValidationUtils.isValidName(firstName)) {
            AlertUtils.showError(this, "Formato Inválido", "El campo nombres solo debe contener letras y espacios.") {
                etFirstName.requestFocus()
            }
            return
        }

        if (lastName.isEmpty()) {
            AlertUtils.showError(this, "Campo Obligatorio", "Por favor ingrese sus apellidos.") {
                etLastName.requestFocus()
            }
            return
        }

        if (!ValidationUtils.isValidName(lastName)) {
            AlertUtils.showError(this, "Formato Inválido", "El campo apellidos solo debe contener letras y espacios.") {
                etLastName.requestFocus()
            }
            return
        }

        if (email.isEmpty()) {
            AlertUtils.showError(this, "Campo Obligatorio", "Por favor ingrese su correo electrónico.") {
                etEmail.requestFocus()
            }
            return
        }

        // 2. Formato de correo válido
        if (!ValidationUtils.isValidEmail(email)) {
            AlertUtils.showError(this, "Formato Inválido", "El formato del correo electrónico ingresado no es válido.") {
                etEmail.requestFocus()
            }
            return
        }

        // 3. Clave obligatoria y robusta
        if (password.isEmpty()) {
            AlertUtils.showError(this, "Campo Obligatorio", "Por favor ingrese su contraseña.") {
                etPassword.requestFocus()
            }
            return
        }

        if (!ValidationUtils.isRobustPassword(password)) {
            AlertUtils.showError(
                this,
                "Contraseña Débil",
                "La contraseña debe contener al menos 8 caracteres, 1 mayúscula, 1 minúscula, 1 número y 1 carácter especial."
            ) {
                etPassword.requestFocus()
            }
            return
        }

        if (confirmPassword.isEmpty()) {
            AlertUtils.showError(this, "Campo Obligatorio", "Por favor repita su contraseña.") {
                etConfirmPassword.requestFocus()
            }
            return
        }

        // 4. Coincidencia idéntica
        if (password != confirmPassword) {
            AlertUtils.showError(this, "Contraseñas no Coinciden", "Las contraseñas ingresadas no son iguales.") {
                etConfirmPassword.requestFocus()
            }
            return
        }

        // 5. Registro en AWS (MariaDB controla duplicados)
        btnRegister.isEnabled = false
        val loading = AlertUtils.showLoading(this, "Registrando en AWS...")

        Thread {
            val result = ApiClient.register(firstName, lastName, email, password)
            runOnUiThread {
                loading.dismissWithAnimation()
                btnRegister.isEnabled = true
                if (result.success) {
                    AlertUtils.showSuccess(
                        this,
                        "Registro Exitoso",
                        result.message.ifEmpty { "Su cuenta ha sido creada exitosamente. Inicie sesión para continuar." }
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
                        "Error de Registro",
                        result.message.ifEmpty { "No se pudo registrar en el servidor AWS." }
                    ) {
                        etEmail.requestFocus()
                    }
                }
            }
        }.start()
    }
}
