package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name resolves in English by default`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("My Personal Finances", context.getString(R.string.app_name))
  }

  @Test
  @Config(qualifiers = "ar")
  fun `app name resolves in Arabic when the device locale is Arabic`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("شؤوني المالية", context.getString(R.string.app_name))
  }
}
