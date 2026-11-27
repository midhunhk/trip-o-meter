package com.ae.apps.tripmeter.data

import android.content.Context
import com.ae.apps.lib.api.contacts.ContactsApiGateway
import com.ae.apps.lib.api.contacts.impl.ContactsApiGatewayImpl
import com.ae.apps.lib.api.contacts.types.ContactInfoFilterOptions
import com.ae.apps.lib.api.contacts.types.ContactInfoOptions
import com.ae.apps.tripmeter.models.Member

/** Looks up trip members in the phone's contacts. Needs the READ_CONTACTS permission. */
fun interface ContactsSource {
    /** Blocking; call off the main thread. */
    fun getMembers(ids: List<String>): List<Member>
}

/**
 * Reads contacts through lib-aeapps. The gateway only finds contacts it has read, and reading
 * them all is slow, so that happens once, on first use.
 */
class LibContactsSource(context: Context) : ContactsSource {

    private val appContext = context.applicationContext
    private var gateway: ContactsApiGateway? = null

    private val options = ContactInfoOptions.Builder()
        .includeContactPicture(true)
        .includePhoneDetails(false)
        .defaultContactPicture(com.ae.apps.lib.core.R.drawable.profile_icon_5)
        .build()

    override fun getMembers(ids: List<String>): List<Member> {
        val contacts = readGateway()
        return ids.map { id ->
            val contact = contacts.getContactInfo(id, options)
            Member(id = id, name = contact?.name, photo = contact?.picture)
        }
    }

    @Synchronized
    private fun readGateway(): ContactsApiGateway = gateway
        ?: ContactsApiGatewayImpl.Builder(appContext).build().also {
            it.initialize(ContactInfoFilterOptions.of(true))
            gateway = it
        }
}
