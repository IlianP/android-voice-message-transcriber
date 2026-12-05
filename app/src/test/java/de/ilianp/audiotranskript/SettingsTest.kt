package de.ilianp.audiotranskript

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsTest {

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val legacy get() = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    @After
    fun tearDown() {
        legacy.edit().clear().commit()
        Settings(context).languageCode = ""
    }

    @Test
    fun `the old plaintext file keeps its language but loses its Groq key`() {
        legacy.edit()
            .putString("api_key", "gsk-alt")
            .putString("language", "en")
            .putString("fal_api_key", "fal-alt")
            .commit()

        val settings = Settings(context)

        assertEquals("en", settings.languageCode)
        assertTrue("Alte Klartext-Datei nicht geleert: ${legacy.all}", legacy.all.isEmpty())
    }
}
