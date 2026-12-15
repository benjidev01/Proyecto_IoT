package com.example.iot

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class DeveloperActivity : AppCompatActivity() {

    private lateinit var tvEmail: TextView
    private lateinit var btnGithub: View
    private lateinit var btnLinkedin: View
    private lateinit var btnPortfolio: View

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_developer)

        findViewById<ImageView>(R.id.btnBack)?.setOnClickListener { finish() }

        tvEmail = findViewById(R.id.tvEmail)
        btnGithub = findViewById(R.id.btnGithub)
        btnLinkedin = findViewById(R.id.btnLinkedin)
        btnPortfolio = findViewById(R.id.btnPortfolio)

        tvEmail.setOnClickListener {
            val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("mailto:benjamin.fuentes34@inacapmail.cl")
            }
            tryOpenIntent(mailIntent)
        }

        btnGithub.setOnClickListener {
            val browserIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://github.com/benjidev01/Proyecto_IoT")
            )
            tryOpenIntent(browserIntent)
        }

        btnLinkedin.setOnClickListener {
            val browserIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.linkedin.com")
            )
            tryOpenIntent(browserIntent)
        }

        btnPortfolio.setOnClickListener {
            val browserIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://github.com/benjidev01")
            )
            tryOpenIntent(browserIntent)
        }
    }

    private fun tryOpenIntent(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: Exception) {
            // Manejo preventivo si no hay cliente web o correo disponible
        }
    }
}
