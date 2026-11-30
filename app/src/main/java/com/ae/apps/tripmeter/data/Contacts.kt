package com.ae.apps.tripmeter.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract.Contacts
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.ae.apps.tripmeter.database.ContactNames

/** A contact picked in the system contact picker. */
data class PickedContact(val contactId: String, val name: String)

/**
 * What the app reads from the phone's contacts. Blocking; call off the main thread.
 *
 * [namesOf] needs the READ_CONTACTS permission, which the app declares but never asks for: it is
 * only there so that the move to the version 2 database can name the members of trips saved by
 * earlier versions, which needed the permission.
 */
interface ContactsReader : ContactNames {

    /**
     * Reads a contact returned by the system contact picker. The picker grants access to that
     * one contact, so this needs no permission.
     */
    fun readPicked(contactUri: String): PickedContact?
}

class AndroidContactsReader(context: Context) : ContactsReader {

    private val appContext = context.applicationContext
    private val resolver = appContext.contentResolver

    private fun canReadContacts() = ContextCompat.checkSelfPermission(
        appContext,
        Manifest.permission.READ_CONTACTS
    ) == PackageManager.PERMISSION_GRANTED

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

    override fun namesOf(contactIds: Collection<String>): Map<String, String> {
        val ids = contactIds.filter { id -> id.all(Char::isDigit) && id.isNotEmpty() }
        if (ids.isEmpty() || !canReadContacts()) return emptyMap()
        val names = HashMap<String, String>()
        // Stay well below SQLite's limit on query parameters
        for (chunk in ids.chunked(500)) {
            resolver.query(
                Contacts.CONTENT_URI,
                arrayOf(Contacts._ID, Contacts.DISPLAY_NAME),
                "${Contacts._ID} IN (${chunk.joinToString(",") { "?" }})",
                chunk.toTypedArray(),
                null
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val name = cursor.getString(1)
                    if (!name.isNullOrBlank()) names[cursor.getLong(0).toString()] = name
                }
            }
        }
        return names
    }
}
