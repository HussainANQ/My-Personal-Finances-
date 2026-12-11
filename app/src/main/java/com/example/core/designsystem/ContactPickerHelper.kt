package com.example.core.designsystem

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract

/**
 * Safely reads the display name for a contact picked via [androidx.activity.result.contract.ActivityResultContracts.PickContact]
 * using the system's temporary URI read grant (no `READ_CONTACTS` manifest permission required).
 */
fun resolveContactDisplayName(context: Context, contactUri: Uri): String? = runCatching {
    val projection = arrayOf(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
    context.contentResolver.query(contactUri, projection, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
            val idx = cursor.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
            if (idx >= 0) cursor.getString(idx)?.trim() else null
        } else {
            null
        }
    }
}.getOrNull()
