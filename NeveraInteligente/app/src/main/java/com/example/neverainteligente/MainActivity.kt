package com.example.neverainteligente

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class MainActivity : AppCompatActivity() {

    // Instancia de FirebaseAuth para manejar el login
    private var auth: FirebaseAuth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)


        // Obtengo la instancia de FirebaseAuth que usaremos para login
        auth = FirebaseAuth.getInstance()

        // Referencias a los elementos del layout
        val emailEditText = findViewById<EditText>(R.id.emailEditText)
        val passwordEditText = findViewById<EditText>(R.id.passwordEditText)
        val loginButton = findViewById<Button>(R.id.loginButton)
        val goToRegisterButton = findViewById<Button>(R.id.goToRegisterButton)

        // Botón de Iniciar Sesión
        loginButton.setOnClickListener {

            // Obtengo el texto de los campos eliminando espacios extra
            val email = emailEditText.text.toString().trim()
            val password = passwordEditText.text.toString().trim()

            // Validación básica: ambos campos son obligatorios
            if (email.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Todos los campos son obligatorios", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            // Intentar Iniciar Sesión en Firebase
            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener { task ->

                    if (task.isSuccessful) {
                        // Si el Login es correcto → ir a la pantalla principal (FridgeActivity)
                        startActivity(Intent(this, FridgeActivity::class.java))
                        // Cierra esta actividad para que no vuelva atrás al login
                        finish()
                    } else {
                        // Si falla, mostramos el mensaje de error de Firebase
                        Toast.makeText(
                            this,
                            "Error: ${task.exception?.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
        }

        // Botón de "crear una cuenta"
        goToRegisterButton.setOnClickListener {
            // Abre la pantalla RegisterActivity para registrarse
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    // onStart() se ejecuta SIEMPRE que la actividad vuelve a mostrarse
    override fun onStart() {
        super.onStart()

        // currentUser devuelve el usuario actualmente autenticado (o null si no hay)
        val currentUser = auth.currentUser

        // Si ya hay un usuario logueado → saltamos el login automáticamente
        if (currentUser != null) {

            // Ir directo a FridgeActivity
            startActivity(Intent(this, FridgeActivity::class.java))
            // Cerrar la pantalla de login (ya no es necesaria)
            finish()
        }
    }
}
