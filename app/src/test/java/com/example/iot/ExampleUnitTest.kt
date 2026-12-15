package com.example.iot

import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testPreloadedUsers() {
        val users = UserRepository.getAllUsers()
        assertTrue("Debe contener al menos 5 usuarios de prueba", users.size >= 5)
        val jorge = users.find { it.fullName == "Jorge Luis Cortes Gallardo" }
        assertNotNull("Jorge Luis Cortes Gallardo debe estar precargado", jorge)
    }

    @Test
    fun testEmailValidation() {
        assertTrue(ValidationUtils.isValidEmail("test@example.com"))
        assertTrue(ValidationUtils.isValidEmail("benjamin.fuentes34@inacapmail.cl"))
        assertFalse(ValidationUtils.isValidEmail("invalid-email"))
        assertFalse(ValidationUtils.isValidEmail(""))
        assertFalse(ValidationUtils.isValidEmail("user@.com"))
    }

    @Test
    fun testPasswordRobustness() {
        // >= 8 chars, 1 uppercase, 1 lowercase, 1 number, 1 special char
        assertTrue(ValidationUtils.isRobustPassword("Admin123!"))
        assertTrue(ValidationUtils.isRobustPassword("Password123#"))
        assertFalse("Menos de 8 chars debe fallar", ValidationUtils.isRobustPassword("Pass1!"))
        assertFalse("Sin mayúscula debe fallar", ValidationUtils.isRobustPassword("password123!"))
        assertFalse("Sin minúscula debe fallar", ValidationUtils.isRobustPassword("PASSWORD123!"))
        assertFalse("Sin número debe fallar", ValidationUtils.isRobustPassword("Password!"))
        assertFalse("Sin especial debe fallar", ValidationUtils.isRobustPassword("Password123"))
    }

    @Test
    fun testNameValidation() {
        assertTrue(ValidationUtils.isValidName("Jorge Luis"))
        assertTrue(ValidationUtils.isValidName("Matías Ignacio"))
        assertTrue(ValidationUtils.isValidName("Peña Muñoz"))
        assertFalse(ValidationUtils.isValidName("User123"))
        assertFalse(ValidationUtils.isValidName("User@Name"))
        assertFalse(ValidationUtils.isValidName(""))
    }

    @Test
    fun testNormalizationAccentInsensitive() {
        val name1 = "Matías Ignacio"
        val name2 = "matias ignacio"
        assertEquals(ValidationUtils.normalize(name1), ValidationUtils.normalize(name2))

        val nameAccented = "José María Peña"
        val query = "jose maria pena"
        assertTrue(ValidationUtils.normalize(nameAccented).contains(ValidationUtils.normalize(query)))
    }

    @Test
    fun testUserRepositoryCrud() {
        val initialCount = UserRepository.getAllUsers().size
        val added = UserRepository.addUser("Carlos", "Santana", "carlos.santana@example.com", "Password123!")
        assertEquals(initialCount + 1, UserRepository.getAllUsers().size)

        // Email duplicate check
        assertTrue(UserRepository.emailExists("carlos.santana@example.com"))
        assertTrue(UserRepository.emailExists("CARLOS.SANTANA@EXAMPLE.COM"))

        // Update
        val updated = UserRepository.updateUser(added.id, "Carlos Alberto", "Santana", "carlos.santana@example.com")
        assertTrue(updated)
        val fetched = UserRepository.getUserById(added.id)
        assertEquals("Carlos Alberto", fetched?.firstName)

        // Delete
        val deleted = UserRepository.deleteUser(added.id)
        assertTrue(deleted)
        assertNull(UserRepository.getUserById(added.id))
    }
}