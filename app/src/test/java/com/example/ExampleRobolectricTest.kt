package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app brand and helpline resources match MAX TRACK Dindigul identity`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Max Track", context.getString(R.string.app_name))
        assertEquals("NEXT GENERATION MOBILITY", context.getString(R.string.brand_tagline))
        assertEquals("0451-2 888 777", context.getString(R.string.emergency_phone_display))
        assertEquals("7094888777", context.getString(R.string.support_phone_2_display))
        assertEquals("JK LABS TN57", context.getString(R.string.digital_partner_name))
        assertTrue(context.getString(R.string.firestore_database_id).isNotBlank())
    }
}
