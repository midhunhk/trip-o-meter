package com.ae.apps.tripmeter.ui.trips

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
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

/**
 * Adds a trip: a name and its members, typed in or picked from the contacts. Picking a contact
 * goes through the system picker, so the app needs no contacts permission. Shown by
 * [TripsListFragment].
 */
class AddTripDialogFragment : TripMeterDialogFragment(R.layout.fragment_add_trip_dialog) {

    private val viewModel: TripsViewModel by viewModels(
        ownerProducer = { requireParentFragment() },
        factoryProducer = { ViewModelFactory.instance }
    )

    private val pickContact =
        registerForActivityResult(ActivityResultContracts.PickContact()) { uri ->
            uri?.let { viewModel.addNewTripMemberFromContact(it.toString()) }
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        if (savedInstanceState == null) viewModel.startNewTrip()

        val name = view.findViewById<EditText>(R.id.txtTripName)
        val memberName = view.findViewById<EditText>(R.id.txtMemberName)
        val members = view.findViewById<LinearLayout>(R.id.selectedContactsContainer)

        val addTypedMember = {
            if (viewModel.addNewTripMember(memberName.text.toString())) {
                memberName.text = null
            } else if (memberName.text.isNotBlank()) {
                Toast.makeText(
                    requireContext(),
                    R.string.str_error_member_exists,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
        view.findViewById<Button>(R.id.btnMemberNameAdd).setOnClickListener { addTypedMember() }
        memberName.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) addTypedMember()
            actionId == EditorInfo.IME_ACTION_DONE
        }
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
                viewModel.newTripMembers.collect { added ->
                    members.removeAllViews()
                    for (member in added) {
                        members.addView(
                            TextView(requireContext()).apply {
                                text = getString(R.string.str_member_remove, member.name)
                                setPadding(0, padding, 0, padding)
                                contentDescription =
                                    getString(R.string.str_member_remove_description, member.name)
                                setOnClickListener { viewModel.removeNewTripMember(member) }
                            }
                        )
                    }
                }
            }
        }
    }

    private val padding get() = resources.getDimensionPixelSize(R.dimen.member_row_padding)

    companion object {
        const val TAG = "add_trip"
    }
}
