package com.ae.apps.tripmeter.ui.trips

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.ae.apps.lib.custom.views.EmptyRecyclerView
import com.ae.apps.tripmeter.R
import com.ae.apps.tripmeter.activities.MainNavigation
import com.ae.apps.tripmeter.models.Trip
import com.ae.apps.tripmeter.ui.ViewModelFactory
import kotlinx.coroutines.launch

/**
 * Lists the trips. Trip members are phone contacts, so the list needs the contacts permission;
 * without it the screen explains why.
 */
class TripsListFragment : Fragment() {

    private val viewModel: TripsViewModel by viewModels { ViewModelFactory.instance }

    private val requestContactsPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                showTrips()
            } else {
                Toast.makeText(
                    requireContext(),
                    R.string.str_permission_contacts_reason,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    private lateinit var root: FrameLayout
    private var tripsShown = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        root = FrameLayout(inflater.context)
        tripsShown = false
        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        if (hasContactsPermission()) {
            showTrips()
        } else {
            showNoAccess()
            if (savedInstanceState == null) requestPermission()
        }
    }

    override fun onResume() {
        super.onResume()
        (activity as? MainNavigation)?.setFabAction(::showAddTripDialog)
    }

    private fun hasContactsPermission() = ContextCompat.checkSelfPermission(
        requireContext(),
        Manifest.permission.READ_CONTACTS
    ) == PackageManager.PERMISSION_GRANTED

    private fun requestPermission() {
        if (shouldShowRequestPermissionRationale(Manifest.permission.READ_CONTACTS)) {
            AlertDialog.Builder(requireContext())
                .setTitle(R.string.str_permission_title)
                .setMessage(R.string.str_permission_contacts_reason)
                .setPositiveButton(android.R.string.ok) { _, _ ->
                    requestContactsPermission.launch(Manifest.permission.READ_CONTACTS)
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        } else {
            requestContactsPermission.launch(Manifest.permission.READ_CONTACTS)
        }
    }

    private fun showNoAccess() {
        val view = layoutInflater.inflate(R.layout.fragment_trip_empty, root, false)
        view.findViewById<TextView>(
            R.id.txtPlaceHolder
        ).setText(R.string.str_permission_contacts_reason)
        root.removeAllViews()
        root.addView(view)
    }

    private fun showTrips() {
        if (tripsShown) return
        tripsShown = true

        val view = layoutInflater.inflate(R.layout.fragment_trips_list, root, false)
        val adapter = TripsAdapter(
            onOpen = { (activity as? MainNavigation)?.showTripDetails(it.id) },
            onRename = {
                EditTripDialogFragment.newInstance(
                    it.id
                ).show(childFragmentManager, EditTripDialogFragment.TAG)
            },
            onDelete = ::confirmDelete
        )
        view.findViewById<EmptyRecyclerView>(R.id.list).apply {
            layoutManager = LinearLayoutManager(context)
            this.adapter = adapter
            setEmptyView(view.findViewById(R.id.empty_view))
        }
        root.removeAllViews()
        root.addView(view)

        viewModel.load()
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.trips.collect { trips -> if (trips != null) adapter.submitList(trips) }
            }
        }
    }

    private fun showAddTripDialog() {
        if (!hasContactsPermission()) {
            requestPermission()
            return
        }
        AddTripDialogFragment().show(childFragmentManager, AddTripDialogFragment.TAG)
    }

    private fun confirmDelete(trip: Trip) {
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.str_trip_delete_confirm)
            .setPositiveButton(android.R.string.ok) { _, _ ->
                viewModel.deleteTrip(trip.id)
                Toast.makeText(
                    requireContext(),
                    R.string.str_trip_deleted,
                    Toast.LENGTH_SHORT
                ).show()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }
}
