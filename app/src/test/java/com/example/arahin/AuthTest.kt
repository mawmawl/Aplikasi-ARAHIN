package com.example.arahin

import com.example.arahin.data.Auth
import com.example.arahin.data.Passwords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The rules behind the sign-in form. These are the parts of the database layer that can be proven
 * without a device; the SQL itself is exercised on-device by `tools/db_test.py`.
 */
class AuthTest {

    // ------------------------------------------------------------------ hashing

    @Test
    fun `a password verifies against its own hash and nothing else`() {
        val stored = Passwords.hash("rahasia123")
        assertTrue(Passwords.verify("rahasia123", stored))
        assertFalse(Passwords.verify("rahasia124", stored))
        assertFalse(Passwords.verify("", stored))
        assertFalse(Passwords.verify("RAHASIA123", stored))
    }

    @Test
    fun `the same password hashes differently every time (per-user salt)`() {
        val a = Passwords.hash("rahasia123")
        val b = Passwords.hash("rahasia123")
        assertNotEquals(a, b)
        assertTrue(Passwords.verify("rahasia123", a))
        assertTrue(Passwords.verify("rahasia123", b))
    }

    @Test
    fun `the stored value never contains the password in the clear`() {
        val stored = Passwords.hash("rahasia123")
        assertFalse(stored.contains("rahasia123"))
        assertTrue(stored.startsWith("pbkdf2_sha256$120000$"))
        assertEquals(4, stored.split("$").size)
    }

    @Test
    fun `malformed stored values fail closed instead of throwing`() {
        assertFalse(Passwords.verify("x", ""))
        assertFalse(Passwords.verify("x", "plaintext"))
        assertFalse(Passwords.verify("x", "pbkdf2_sha256\$notanumber\$a\$b"))
        assertFalse(Passwords.verify("x", "pbkdf2_sha256\$1000\$!!!!\$b"))
        assertFalse(Passwords.verify("x", "md5\$1000\$a\$b"))
    }

    @Test
    fun `base64 round-trips every byte value`() {
        val bytes = ByteArray(256) { it.toByte() }
        val encoded = Passwords.encode64(bytes)
        val decoded = Passwords.decode64(encoded)
        assertTrue(bytes.contentEquals(decoded))
        // padding cases: 1 and 2 leftover bytes
        assertEquals(Passwords.encode64(byteArrayOf(1)), Passwords.encode64(byteArrayOf(1)))
        assertTrue(Passwords.encode64(byteArrayOf(1, 2)).endsWith("="))
        assertTrue(Passwords.encode64(byteArrayOf(1)).endsWith("=="))
        assertNull(Passwords.decode64("not base64!"))
    }

    // --------------------------------------------------------------- validation

    @Test
    fun `email must look like an address`() {
        assertNull(Auth.emailError("raka.pratama@email.com"))
        assertNull(Auth.emailError("a@b.co"))
        assertEquals("Email wajib diisi", Auth.emailError("  "))
        assertEquals("Format email tidak valid", Auth.emailError("raka.email.com"))
        assertEquals("Format email tidak valid", Auth.emailError("@email.com"))
        assertEquals("Format email tidak valid", Auth.emailError("raka@email"))
        assertEquals("Format email tidak valid", Auth.emailError("raka@email."))
        assertEquals("Email tidak boleh ada spasi", Auth.emailError("raka pratama@email.com"))
    }

    @Test
    fun `passwords need length, a letter and a digit`() {
        assertNull(Auth.passwordError("arahin2026"))
        assertEquals("Kata sandi minimal 8 karakter", Auth.passwordError("ar1"))
        assertEquals("Kata sandi harus ada angkanya", Auth.passwordError("arahinpurwokerto"))
        assertEquals("Kata sandi harus ada hurufnya", Auth.passwordError("12345678"))
    }

    @Test
    fun `names need at least three characters`() {
        assertNull(Auth.nameError("Raka"))
        assertEquals("Nama wajib diisi", Auth.nameError("   "))
        assertEquals("Nama minimal 3 karakter", Auth.nameError("Ra"))
    }

    @Test
    fun `login only shape-checks, so a bad password is the database's call`() {
        assertNull(Auth.loginError("raka@email.com", "salah"))
        assertEquals("Kata sandi wajib diisi", Auth.loginError("raka@email.com", ""))
        assertEquals("Email wajib diisi", Auth.loginError("", "salah"))
    }

    // ------------------------------------------------------------ start routing

    @Test
    fun `the app only shows the intro once and skips login when a session exists`() {
        assertEquals("02A", Auth.startRoute(onboardingDone = false, loggedIn = false))
        assertEquals("03", Auth.startRoute(onboardingDone = true, loggedIn = false))
        assertEquals("04", Auth.startRoute(onboardingDone = true, loggedIn = true))
        // A remembered session does not skip an intro that was never completed.
        assertEquals("02A", Auth.startRoute(onboardingDone = false, loggedIn = true))
    }
}
