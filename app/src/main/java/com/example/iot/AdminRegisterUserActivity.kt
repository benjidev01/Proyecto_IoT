package com.example.iot

import android.content.Intent
import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class AdminRegisterUserActivity : AppCompatActivity() {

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

        // 1. Validaciones de formulario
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

        if (!ValidationUtils.isValidEmail(email)) {
            AlertUtils.showError(this, "Formato Inválido", "El formato del correo electrónico ingresado no es válido.") {
                etEmail.requestFocus()
            }
            return
        }

        val localRepo = LocalUserRepository(this)
        if (localRepo.emailExists(email)) {
            AlertUtils.showError(this, "Correo Duplicado", "Ya existe un usuario registrado localmente con este correo electrónico.") {
                etEmail.requestFocus()
            }
            return
        }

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

        if (password != confirmPassword) {
            AlertUtils.showError(this, "Contraseñas no Coinciden", "Las contraseñas ingresadas no son iguales.") {
                etConfirmPassword.requestFocus()
            }
            return
        }

        // 2. Guardar primero en SQLite como pendiente de sincronización
        val localId = localRepo.insertUser(null, firstName, lastName, email, password, estadoSync = 0, operacionPendiente = "INSERT")
        if (localId == -1L) {
            AlertUtils.showError(this, "Error Local", "No se pudo guardar el usuario en la base de datos local.") {
                etEmail.requestFocus()
            }
            return
        }

        // Programar sincronización con WorkManager
        SyncWorker.enqueueSync(this)

        // 3. Intentar registrar en AWS en segundo plano
        btnRegister.isEnabled = false
        val loading = AlertUtils.showLoading(this, "Registrando usuario...")

        Thread {
            val result = ApiClient.register(firstName, lastName, email, password)
            runOnUiThread {
                loading.dismissWithAnimation()
                btnRegister.isEnabled = true

                if (result.success) {
                    val usuarioObj = result.data?.optJSONObject("usuario")
                    val servidorId = usuarioObj?.optInt("id", 0) ?: 0
                    if (servidorId > 0) {
                        localRepo.upsertFromServer(servidorId, firstName, lastName, email)
                    }

                    AlertUtils.showSuccess(
                        this,
                        "Usuario Registrado",
                        result.message.ifEmpty { "El usuario ha sido registrado exitosamente." }
                    ) {
                        val intent = Intent(this, LoginActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        startActivity(intent)
                        finish()
                    }
                } else {
                    AlertUtils.showSuccess(
                        this,
                        "Registro Offline",
                        "Sin conexión con el servidor. El usuario se guardó localmente como pendiente de sincronización."
                    ) {
                        val intent = Intent(this, LoginActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                        }
                        startActivity(intent)
                        finish()
                    }
                }
            }
        }.start()
    }
}
