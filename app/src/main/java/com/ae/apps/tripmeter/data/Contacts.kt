package com.ae.apps.tripmeter.data

import android.content.Context
import android.provider.ContactsContract.Contacts
import androidx.core.net.toUri

/** A contact picked in the system contact picker. */
data class PickedContact(val contactId: String, val name: String)

/**
 * Reads contacts picked in the system contact picker. The picker grants access to the one
 * contact picked, so the app needs no contacts permission. Blocking; call off the main thread.
 */
fun interface ContactsReader {
    fun readPicked(contactUri: String): PickedContact?
}

class AndroidContactsReader(context: Context) : ContactsReader {

    private val resolver = context.applicationContext.contentResolver

    override fun readPicked(contactUri: String): PickedContact? = try {
        resolver.query(
            contactUri.toUri(),
            arrayOf(Contacts._ID, Contacts.DISPLAY_NAME),
            null,
            null,
            null
        )
            ?.use { cursor ->
                if (!cursor.moveToFirst()) return@use null
                val name = cursor.getString(1)?.trim()
                if (name.isNullOrEmpty()) {
                    null
                } else {
                    PickedContact(
                        cursor.getLong(0).toString(),
                        name
                    )
                }
            }
    } catch (e: SecurityException) {
        null
    }
}
