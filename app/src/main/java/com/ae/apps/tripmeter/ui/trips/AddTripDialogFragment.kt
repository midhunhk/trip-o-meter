package com.ae.apps.tripmeter.ui.trips

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ae.apps.tripmeter.R
import com.ae.apps.tripmeter.ui.TripMeterDialogFragment
import com.ae.apps.tripmeter.ui.ViewModelFactory
import com.ae.apps.tripmeter.ui.trips.TripsViewModel.AddTripResult
import kotlinx.coroutines.launch

/** Adds a trip: a name and members picked from the contacts. Shown by [TripsListFragment]. */
class AddTripDialogFragment : TripMeterDialogFragment(R.layout.fragment_add_trip_dialog) {

    private val viewModel: TripsViewModel by viewModels(
        ownerProducer = { requireParentFragment() },
        factoryProducer = { ViewModelFactory.instance }
    )

    private val pickContact =
        registerForActivityResult(ActivityResultContracts.PickContact()) { uri ->
            uri?.lastPathSegment?.let(viewModel::addNewTripMember)
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        if (savedInstanceState == null) viewModel.startNewTrip()

        val name = view.findViewById<EditText>(R.id.txtTripName)
        val members = view.findViewById<LinearLayout>(R.id.selectedContactsContainer)

        view.findViewById<Button>(R.id.btnTripMemberAdd).setOnClickListener {
            pickContact.launch(null)
        }
        view.findViewById<Button>(R.id.btnCancel).setOnClickListener { dismiss() }
        view.findViewById<Button>(R.id.btnTripAdd).setOnClickListener {
            val message = when (viewModel.addTrip(name.text.toString())) {
                AddTripResult.ADDED -> null
                AddTripResult.NAME_MISSING -> R.string.str_error_trip_name
                AddTripResult.MEMBERS_MISSING -> R.string.str_error_trip_members
            }
            if (message == null) {
                dismiss()
            } else {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
            }
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.newTripMembers.collect { picked ->
                    members.removeAllViews()
                    for (member in picked) {
                        members.addView(TextView(requireContext()).apply { text = member.name })
                    }
                }
            }
        }
    }

    companion object {
        const val TAG = "add_trip"
    }
}
