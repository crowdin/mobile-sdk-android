package com.crowdin.platform

import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.util.DisplayMetrics
import com.crowdin.platform.data.DataManager
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.any
import org.mockito.Mockito.eq
import org.mockito.Mockito.mock
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`

class CrowdinResourcesTest {
    private val original = mock(Resources::class.java)
    private val dataManager = mock(DataManager::class.java)
    private lateinit var resources: CrowdinResources

    @Before
    fun setUp() {
        `when`(original.assets).thenReturn(mock(AssetManager::class.java))
        `when`(original.displayMetrics).thenReturn(DisplayMetrics())
        `when`(original.configuration).thenReturn(Configuration())
        `when`(original.getResourceEntryName(SYSTEM_ID))
            .thenThrow(Resources.NotFoundException("System resource is absent from the app"))
        resources = CrowdinResources(original, dataManager)
    }

    @Test
    fun stringMethodsUseOriginalResourcesWithoutEntryNameForSystemIds() {
        `when`(original.getString(SYSTEM_ID)).thenReturn("original")
        `when`(original.getString(eq(SYSTEM_ID), any())).thenReturn("formatted")
        `when`(original.getText(SYSTEM_ID)).thenReturn(TEXT)
        `when`(original.getText(SYSTEM_ID, DEFAULT_TEXT)).thenReturn(TEXT)

        assertEquals("original", resources.getString(SYSTEM_ID))
        assertEquals("formatted", resources.getString(SYSTEM_ID, "arg"))
        assertEquals(TEXT, resources.getText(SYSTEM_ID))
        assertEquals(TEXT, resources.getText(SYSTEM_ID, DEFAULT_TEXT))
        verifyNoInteractions(dataManager)
    }

    @Test
    fun arrayAndQuantityMethodsUseOriginalResourcesWithoutEntryNameForSystemIds() {
        `when`(original.getStringArray(SYSTEM_ID)).thenReturn(ARRAY)
        `when`(original.getQuantityText(SYSTEM_ID, QUANTITY)).thenReturn(TEXT)
        `when`(original.getQuantityString(SYSTEM_ID, QUANTITY)).thenReturn("quantity")
        `when`(original.getQuantityString(eq(SYSTEM_ID), eq(QUANTITY), any())).thenReturn("formatted quantity")

        assertArrayEquals(ARRAY, resources.getStringArray(SYSTEM_ID))
        assertEquals(TEXT, resources.getQuantityText(SYSTEM_ID, QUANTITY))
        assertEquals("quantity", resources.getQuantityString(SYSTEM_ID, QUANTITY))
        assertEquals("formatted quantity", resources.getQuantityString(SYSTEM_ID, QUANTITY, "arg"))
        verifyNoInteractions(dataManager)
    }

    @Test
    fun missingOriginalResourceStillThrowsNotFoundException() {
        `when`(original.getResourceEntryName(MISSING_ID)).thenReturn("missing_string")
        `when`(dataManager.getLocaleKeys(any())).thenReturn(emptyList())
        `when`(original.getString(MISSING_ID))
            .thenThrow(Resources.NotFoundException("Genuinely missing app resource"))

        assertThrows(Resources.NotFoundException::class.java) {
            resources.getString(MISSING_ID)
        }
    }

    private companion object {
        const val SYSTEM_ID = 0x214022e
        const val MISSING_ID = 42
        const val QUANTITY = 1
        val TEXT: CharSequence = "original text"
        val DEFAULT_TEXT: CharSequence = "default text"
        val ARRAY = arrayOf("one", "two")
    }
}
