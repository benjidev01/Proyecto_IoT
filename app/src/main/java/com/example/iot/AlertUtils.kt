package com.example.iot

import android.app.Activity
import android.content.Context
import cn.pedant.SweetAlert.SweetAlertDialog

object AlertUtils {

    fun showLoading(context: Context, title: String = "Cargando..."): SweetAlertDialog {
        val dialog = SweetAlertDialog(context, SweetAlertDialog.PROGRESS_TYPE)
        dialog.titleText = title
        dialog.setCancelable(false)
        dialog.show()
        return dialog
    }

    fun showError(
        context: Context,
        title: String,
        message: String,
        onDismiss: (() -> Unit)? = null
    ) {
        if (context is Activity && (context.isFinishing || context.isDestroyed)) return
        val dialog = SweetAlertDialog(context, SweetAlertDialog.ERROR_TYPE)
            .setTitleText(title)
            .setContentText(message)
            .setConfirmText("Aceptar")
        dialog.setConfirmClickListener {
            it.dismissWithAnimation()
            onDismiss?.invoke()
        }
        dialog.setCancelable(false)
        dialog.show()
    }

    fun showSuccess(
        context: Context,
        title: String,
        message: String,
        onConfirm: (() -> Unit)? = null
    ) {
        if (context is Activity && (context.isFinishing || context.isDestroyed)) return
        val dialog = SweetAlertDialog(context, SweetAlertDialog.SUCCESS_TYPE)
            .setTitleText(title)
            .setContentText(message)
            .setConfirmText("Aceptar")
        dialog.setConfirmClickListener {
            it.dismissWithAnimation()
            onConfirm?.invoke()
        }
        dialog.setCancelable(false)
        dialog.show()
    }

    fun showConfirm(
        context: Context,
        title: String,
        message: String,
        confirmText: String = "Sí, eliminar",
        cancelText: String = "Cancelar",
        onConfirm: () -> Unit
    ) {
        if (context is Activity && (context.isFinishing || context.isDestroyed)) return
        val dialog = SweetAlertDialog(context, SweetAlertDialog.WARNING_TYPE)
            .setTitleText(title)
            .setContentText(message)
            .setCancelText(cancelText)
            .setConfirmText(confirmText)
            .showCancelButton(true)
            .setCancelClickListener {
                it.cancel()
            }
            .setConfirmClickListener {
                it.dismissWithAnimation()
                onConfirm()
            }
        dialog.setCancelable(false)
        dialog.show()
    }
}
