package com.ae.apps.tripmeter.ui

import android.view.ViewGroup
import androidx.annotation.LayoutRes
import androidx.appcompat.app.AppCompatDialogFragment

/** A dialog that fills the screen width. */
open class TripMeterDialogFragment(@LayoutRes contentLayoutId: Int) :
    AppCompatDialogFragment(contentLayoutId) {

    override fun onStart() {
        super.onStart()
        dialog?.window?.setLayout(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }
}
