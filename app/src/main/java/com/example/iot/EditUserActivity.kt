package com.example.iot

import android.os.Bundle
import android.widget.EditText
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.AppCompatButton

class EditUserActivity : AppCompatActivity() {

    private lateinit var etFirstName: EditText
    private lateinit var etLastName: EditText
    private lateinit var etEmail: EditText
    private lateinit var btnModificar: AppCompatButton
    private lateinit var btnEliminar: AppCompatButton

    private var currentUser: User? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_edit_user)

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener { finish() }

        val userId = intent.getIntExtra("EXTRA_USER_ID", -1)

        if (userId == -1) {
            AlertUtils.showError(
                this,
                "Error",
                "No se recibió el ID del usuario."
            ) {
                finish()
            }
            return
        }

        currentUser = User(
            id = userId,
            firstName = intent.getStringExtra("EXTRA_FIRST_NAME") ?: "",
            lastName = intent.getStringExtra("EXTRA_LAST_NAME") ?: "",
            email = intent.getStringExtra("EXTRA_EMAIL") ?: "",
            password = ""
        )

        etFirstName = findViewById(R.id.etFirstName)
        etLastName = findViewById(R.id.etLastName)
        etEmail = findViewById(R.id.etEmail)
        btnModificar = findViewById(R.id.btnModificar)
        btnEliminar = findViewById(R.id.btnEliminar)

        currentUser?.let { user ->
            etFirstName.setText(user.firstName)
            etLastName.setText(user.lastName)
            etEmail.setText(user.email)
        }

        btnModificar.setOnClickListener {
            handleModifyUser()
        }

        btnEliminar.setOnClickListener {
            handleDeleteUser()
        }
    }

    private fun handleModifyUser() {
        val user = currentUser ?: return

        val firstName = etFirstName.text.toString().trim()
        val lastName = etLastName.text.toString().trim()
        val email = etEmail.text.toString().trim()

        if (firstName.isEmpty()) {
            AlertUtils.showError(
                this,
                "Campo Obligatorio",
                "Por favor ingrese los nombres."
            ) {
                etFirstName.requestFocus()
            }
            return
        }

        if (!ValidationUtils.isValidName(firstName)) {
            AlertUtils.showError(
                this,
                "Formato Inválido",
                "El campo nombres solo debe contener letras y espacios."
            ) {
                etFirstName.requestFocus()
            }
            return
        }

        if (lastName.isEmpty()) {
            AlertUtils.showError(
                this,
                "Campo Obligatorio",
                "Por favor ingrese los apellidos."
            ) {
                etLastName.requestFocus()
            }
            return
        }

        if (!ValidationUtils.isValidName(lastName)) {
            AlertUtils.showError(
                this,
                "Formato Inválido",
                "El campo apellidos solo debe contener letras y espacios."
            ) {
                etLastName.requestFocus()
            }
            return
        }

        if (email.isEmpty()) {
            AlertUtils.showError(
                this,
                "Campo Obligatorio",
                "Por favor ingrese el correo electrónico."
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

        val localRepo = LocalUserRepository(this)
        if (localRepo.emailExists(email, user.id)) {
            AlertUtils.showError(
                this,
                "Correo Duplicado",
                "Ya existe otro usuario registrado con este correo electrónico en la base local."
            ) {
                etEmail.requestFocus()
            }
            return
        }

        // 1. Guardar cambios en SQLite localmente (operación pendiente UPDATE)
        val updatedLocal = localRepo.updateUser(user.id, firstName, lastName, email)
        if (!updatedLocal) {
            AlertUtils.showError(this, "Error Local", "No se pudo actualizar el usuario en la base de datos local.")
            return
        }

        // Programar sincronización con WorkManager
        SyncWorker.enqueueSync(this)

        // 2. Intentar actualizar en AWS en segundo plano
        val loading = AlertUtils.showLoading(this, "Actualizando usuario...")

        Thread {
            val result = ApiClient.updateUser(
                user.id,
                firstName,
                lastName,
                email
            )

            runOnUiThread {
                loading.dismissWithAnimation()
                if (result.success) {
                    localRepo.upsertFromServer(user.id, firstName, lastName, email)
                    AlertUtils.showSuccess(
                        this,
                        "Usuario Modificado",
                        "Los datos del usuario se actualizaron correctamente en AWS."
                    ) {
                        finish()
                    }
                } else {
                    AlertUtils.showSuccess(
                        this,
                        "Actualizado Offline",
                        "Sin conexión con el servidor. Los cambios se guardaron localmente como pendientes."
                    ) {
                        finish()
                    }
                }
            }
        }.start()
    }

    private fun handleDeleteUser() {
        val user = currentUser ?: return

        AlertUtils.showConfirm(
            context = this,
            title = "Confirmar Eliminación",
            message = "¿Está seguro de eliminar definitivamente a ${user.fullName}?",
            confirmText = "Sí, eliminar",
            cancelText = "Cancelar"
        ) {
            val localRepo = LocalUserRepository(this)
            val deletedLocal = localRepo.deleteUser(user.id)

            if (!deletedLocal) {
                AlertUtils.showError(this, "Error Local", "No se pudo eliminar el usuario localmente.")
                return@showConfirm
            }

            // Programar sincronización con WorkManager
            SyncWorker.enqueueSync(this)

            val loading = AlertUtils.showLoading(this, "Eliminando usuario...")

            Thread {
                val result = ApiClient.deleteUser(user.id)

                runOnUiThread {
                    loading.dismissWithAnimation()
                    AlertUtils.showSuccess(
                        this,
                        "Usuario Eliminado",
                        if (result.success) "El usuario ha sido eliminado correctamente del servidor y de la base local." else "El usuario fue eliminado localmente y la operación de borrado quedó pendiente para el servidor."
                    ) {
                        finish()
                    }
                }
            }.start()
        }
    }
}
