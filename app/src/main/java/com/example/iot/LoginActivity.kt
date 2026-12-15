package com.example.iot

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class LoginActivity : AppCompatActivity() {

    private lateinit var etUser: EditText
    private lateinit var etPassword: EditText
    private lateinit var ivTogglePassword: ImageView
    private lateinit var btnLogin: AppCompatButton
    private lateinit var tvRegister: TextView
    private lateinit var tvForgotPassword: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        etUser = findViewById(R.id.etUser)
        etPassword = findViewById(R.id.etPassword)
        ivTogglePassword = findViewById(R.id.ivTogglePassword)
        btnLogin = findViewById(R.id.btnLogin)
        tvRegister = findViewById(R.id.tvRegister)
        tvForgotPassword = findViewById(R.id.tvForgotPassword)

        // Configuración de visualización de contraseña con icono de ojo
        UiUtils.setupPasswordToggle(etPassword, ivTogglePassword)

        btnLogin.setOnClickListener {
            handleLogin()
        }

        tvRegister.setOnClickListener {
            val intent = Intent(this, RegisterActivity::class.java)
            startActivity(intent)
        }

        tvForgotPassword.setOnClickListener {
            val intent = Intent(this, RecoverPasswordActivity::class.java)
            startActivity(intent)
        }
    }

    private fun handleLogin() {
        // Bloquear/deshabilitar botón para evitar dobles clics
        btnLogin.isEnabled = false

        val emailOrUser = etUser.text.toString().trim()
        val password = etPassword.text.toString()

        // 1. Campos obligatorios no vacíos
        if (emailOrUser.isEmpty()) {
            AlertUtils.showError(
                this,
                "Campo Obligatorio",
                "Por favor ingrese su correo electrónico."
            ) {
                btnLogin.isEnabled = true
                etUser.requestFocus()
            }
            return
        }

        if (password.isEmpty()) {
            AlertUtils.showError(
                this,
                "Campo Obligatorio",
                "Por favor ingrese su clave de acceso."
            ) {
                btnLogin.isEnabled = true
                etPassword.requestFocus()
            }
            return
        }

        // 2. Formato de correo electrónico (si contiene @ o formato)
        if (emailOrUser.contains("@") && !ValidationUtils.isValidEmail(emailOrUser)) {
            AlertUtils.showError(
                this,
                "Formato Inválido",
                "El formato del correo electrónico ingresado no es válido."
            ) {
                btnLogin.isEnabled = true
                etUser.requestFocus()
            }
            return
        }

        // 3. Robustez de contraseña
        if (!ValidationUtils.isRobustPassword(password)) {
            AlertUtils.showError(
                this,
                "Contraseña Débil",
                "La contraseña debe contener al menos 8 caracteres, 1 mayúscula, 1 minúscula, 1 número y 1 carácter especial."
            ) {
                btnLogin.isEnabled = true
                etPassword.requestFocus()
            }
            return
        }

        // 4. Autenticación contra API AWS en segundo plano
        btnLogin.isEnabled = false
        val loading = AlertUtils.showLoading(this, "Autenticando con AWS...")

        Thread {
            val result = ApiClient.login(emailOrUser, password)
            runOnUiThread {
                loading.dismissWithAnimation()
                btnLogin.isEnabled = true
                if (result.success) {
                    AlertUtils.showSuccess(
                        this,
                        "¡Bienvenido!",
                        result.message.ifEmpty { "Inicio de sesión exitoso." }
                    ) {
                        val intent = Intent(this, MainMenuActivity::class.java)
                        startActivity(intent)
                        finish()
                    }
                } else {
                    val serverMsg = result.message.lowercase()
                    val errorMessage = when {
                        serverMsg.contains("error de conexión") || serverMsg.contains("no se pudo conectar") ->
                            result.message.ifEmpty { "Error de conexión con el servidor AWS." }
                        serverMsg.contains("no existe") || serverMsg.contains("no registrado") || serverMsg.contains("no encontrado") || serverMsg.contains("usuario no") ->
                            "Correo no registrado, regístrese antes de iniciar sesión"
                        serverMsg.contains("clave") || serverMsg.contains("contraseña") || serverMsg.contains("incorrecta") || serverMsg.contains("credenciales") ->
                            "Contraseña incorrecta"
                        serverMsg.contains("bloqueada") || serverMsg.contains("bloqueado") ->
                            result.message
                        else ->
                            result.message.ifEmpty { "Contraseña incorrecta" }
                    }

                    AlertUtils.showError(
                        this,
                        "Acceso Denegado",
                        errorMessage
                    ) {
                        etPassword.requestFocus()
                    }
                }
            }
        }.start()
    }
}
