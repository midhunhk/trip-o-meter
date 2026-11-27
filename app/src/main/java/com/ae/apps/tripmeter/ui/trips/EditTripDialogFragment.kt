package com.ae.apps.tripmeter.ui.trips

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.fragment.app.viewModels
import com.ae.apps.tripmeter.R
import com.ae.apps.tripmeter.ui.TripMeterDialogFragment
import com.ae.apps.tripmeter.ui.ViewModelFactory

/** Renames a trip. Shown by [TripsListFragment]. */
class EditTripDialogFragment : TripMeterDialogFragment(R.layout.fragment_edit_trip_dialog) {

    private val viewModel: TripsViewModel by viewModels(
        ownerProducer = { requireParentFragment() },
        factoryProducer = { ViewModelFactory.instance }
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val tripId = requireArguments().getLong(ARG_TRIP_ID)
        val name = view.findViewById<EditText>(R.id.txtTripName)
        if (savedInstanceState == null) name.setText(viewModel.findTrip(tripId)?.name)

        view.findViewById<Button>(R.id.btnCancel).setOnClickListener { dismiss() }
        view.findViewById<Button>(R.id.btnTripUpdate).setOnClickListener {
            if (viewModel.renameTrip(tripId, name.text.toString())) {
                dismiss()
            } else {
                Toast.makeText(
                    requireContext(),
                    R.string.str_error_trip_name,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    companion object {
        const val TAG = "edit_trip"
        private const val ARG_TRIP_ID = "trip_id"

        fun newInstance(tripId: Long) = EditTripDialogFragment().apply {
            arguments = Bundle().apply { putLong(ARG_TRIP_ID, tripId) }
        }
    }
}
