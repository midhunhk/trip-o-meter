package com.ae.apps.tripmeter.ui.tripdetails

import android.widget.ImageView
import com.ae.apps.tripmeter.models.Member

/** Shows the member's contact photo, or the default profile picture. */
fun ImageView.setMemberPhoto(member: Member) {
    if (member.photo != null) {
        setImageBitmap(member.photo)
    } else {
        setImageResource(com.ae.apps.lib.core.R.drawable.profile_icon_5)
    }
}
