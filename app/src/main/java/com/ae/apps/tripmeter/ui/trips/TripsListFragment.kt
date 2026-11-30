package com.ae.apps.tripmeter.ui.trips

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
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

/** Lists the trips. */
class TripsListFragment : Fragment(R.layout.fragment_trips_list) {

    private val viewModel: TripsViewModel by viewModels { ViewModelFactory.instance }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val adapter = TripsAdapter(
            onOpen = { (activity as? MainNavigation)?.showTripDetails(it.id) },
            onRename = {
                EditTripDialogFragment.newInstance(it.id)
                    .show(childFragmentManager, EditTripDialogFragment.TAG)
            },
            onDelete = ::confirmDelete
        )
        view.findViewById<EmptyRecyclerView>(R.id.list).apply {
            layoutManager = LinearLayoutManager(context)
            this.adapter = adapter
            setEmptyView(view.findViewById(R.id.empty_view))
        }

        viewModel.load()
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.trips.collect { trips -> if (trips != null) adapter.submitList(trips) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        (activity as? MainNavigation)?.setFabAction {
            AddTripDialogFragment().show(childFragmentManager, AddTripDialogFragment.TAG)
        }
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
