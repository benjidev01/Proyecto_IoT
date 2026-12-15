package com.example.iot

import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.widget.EditText
import android.widget.ImageView

object UiUtils {
    /**
     * Configures the password visibility toggle on an EditText and an ImageView.
     * When password is not visible -> displays ic_eye_closed.
     * When password is visible     -> displays ic_eye_open.
     */
    fun setupPasswordToggle(editText: EditText, eyeIcon: ImageView) {
        var isVisible = false
        editText.transformationMethod = PasswordTransformationMethod.getInstance()
        eyeIcon.setImageResource(R.drawable.ic_eye_closed)

        eyeIcon.setOnClickListener {
            isVisible = !isVisible
            if (isVisible) {
                editText.transformationMethod = HideReturnsTransformationMethod.getInstance()
                eyeIcon.setImageResource(R.drawable.ic_eye_open)
            } else {
                editText.transformationMethod = PasswordTransformationMethod.getInstance()
                eyeIcon.setImageResource(R.drawable.ic_eye_closed)
            }
            editText.setSelection(editText.text.length)
        }
    }
}
