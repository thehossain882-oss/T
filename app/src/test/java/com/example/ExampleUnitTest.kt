package com.example

import com.example.core.AppLanguage
import com.example.core.BengaliStrings
import com.example.core.EnglishStrings
import com.example.core.ThemeMode
import com.example.data.NovaAdminRepository
import com.example.data.NovaCatalogDefaults
import com.example.data.extractYouTubeVideoId
import com.example.data.isBootstrappedAdminIdentity
import com.example.data.isValidHttpsUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun extractYouTubeVideoId_handlesSupportedFormats() {
        assertEquals("dQw4w9WgXcQ", extractYouTubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", extractYouTubeVideoId("https://www.youtube.com/watch?feature=share&v=dQw4w9WgXcQ&t=12"))
        assertEquals("dQw4w9WgXcQ", extractYouTubeVideoId("https://youtu.be/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", extractYouTubeVideoId("https://www.youtube.com/embed/dQw4w9WgXcQ"))
        assertEquals("dQw4w9WgXcQ", extractYouTubeVideoId("https://www.youtube.com/shorts/dQw4w9WgXcQ"))
        assertNull(extractYouTubeVideoId("https://example.com/video.mp4"))
        assertNull(extractYouTubeVideoId(""))
    }

    @Test
    fun catalogDefaults_containsClasses6To10AndCoreSubjects() {
        assertEquals(listOf("class_6", "class_7", "class_8", "class_9", "class_10"), NovaCatalogDefaults.classes.map { it.id })
        assertTrue(NovaCatalogDefaults.subjects.any { it.id == "geography" })
        assertEquals("Geography", NovaCatalogDefaults.subjectLabel("geography", "Fallback", isBengali = false))
        assertEquals("ভূগোল", NovaCatalogDefaults.subjectLabel("geography", "Fallback", isBengali = true))
        assertEquals("Class 8", NovaCatalogDefaults.classLabel("class_8", isBengali = false))
        assertEquals("অষ্টম শ্রেণি", NovaCatalogDefaults.classLabel("class_8", isBengali = true))
    }

    @Test
    fun preferencesEnums_parseWithSafeFallbacks() {
        assertEquals(AppLanguage.BENGALI, AppLanguage.fromCode("bn"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromCode("en"))
        assertEquals(AppLanguage.BENGALI, AppLanguage.fromCode("invalid"))
        assertEquals(AppLanguage.BENGALI, AppLanguage.fromCode(null))

        assertEquals(ThemeMode.LIGHT, ThemeMode.fromKey("light"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromKey("dark"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromKey("system"))
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromKey("unknown"))
    }

    @Test
    fun novaStrings_preserveExactBrandAndFounderIdentity() {
        listOf(BengaliStrings, EnglishStrings).forEach { strings ->
            assertEquals("NOVA-1.0", strings.appName)
            assertEquals("A Promise of Improvement", strings.tagline)
            assertEquals("Tuhin Hossain", strings.founderName)
            assertEquals("Created by Tuhin Hossain", strings.createdByFounder)
        }
    }

    @Test
    fun bootstrappedAdminIdentity_requiresVerifiedMatchingEmail() {
        assertTrue(isBootstrappedAdminIdentity("thehossain882@gmail.com", isEmailVerified = true))
        assertTrue(isBootstrappedAdminIdentity(" TheHossain882@gmail.com ", isEmailVerified = true))
        assertFalse(isBootstrappedAdminIdentity("thehossain882@gmail.com", isEmailVerified = false))
        assertFalse(isBootstrappedAdminIdentity("student@example.com", isEmailVerified = true))
        assertFalse(isBootstrappedAdminIdentity(null, isEmailVerified = true))
    }

    @Test
    fun httpsUrlValidation_rejectsInsecureOrMalformedUrls() {
        assertTrue(isValidHttpsUrl("https://example.com/book.pdf"))
        assertTrue(isValidHttpsUrl("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
        assertFalse(isValidHttpsUrl("http://example.com/book.pdf"))
        assertFalse(isValidHttpsUrl("https://"))
        assertFalse(isValidHttpsUrl("https://example.com/bad url.pdf"))
        assertFalse(isValidHttpsUrl("javascript:alert(1)"))
    }

    @Test
    fun adminRepository_restrictsDeleteCollectionsAndDocIds() {
        assertTrue("studyMaterials" in NovaAdminRepository.ALLOWED_CONTENT_COLLECTIONS)
        assertTrue("notices" in NovaAdminRepository.ALLOWED_CONTENT_COLLECTIONS)
        assertFalse("users" in NovaAdminRepository.ALLOWED_CONTENT_COLLECTIONS)
        assertFalse("admins" in NovaAdminRepository.ALLOWED_CONTENT_COLLECTIONS)
        assertTrue(NovaAdminRepository.isValidFirestoreDocId("abc_123-XYZ"))
        assertFalse(NovaAdminRepository.isValidFirestoreDocId("bad/path"))
        assertFalse(NovaAdminRepository.isValidFirestoreDocId(""))
    }
}
