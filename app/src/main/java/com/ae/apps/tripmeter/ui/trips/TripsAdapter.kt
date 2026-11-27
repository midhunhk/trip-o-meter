package com.ae.apps.tripmeter.ui.trips

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.PopupMenu
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ae.apps.tripmeter.R
import com.ae.apps.tripmeter.models.Trip
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TripsAdapter(
    private val onOpen: (Trip) -> Unit,
    private val onRename: (Trip) -> Unit,
    private val onDelete: (Trip) -> Unit
) : ListAdapter<Trip, TripsAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ViewHolder(
        LayoutInflater.from(parent.context).inflate(R.layout.fragment_trip, parent, false)
    )

    override fun onBindViewHolder(holder: ViewHolder, position: Int) =
        holder.bind(getItem(position))

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        private val name = view.findViewById<TextView>(R.id.tripName)
        private val date = view.findViewById<TextView>(R.id.tripDate)
        private val memberCount = view.findViewById<TextView>(R.id.tripMemberCount)
        private val menu = view.findViewById<ImageView>(R.id.tripMenu)

        fun bind(trip: Trip) {
            name.text = trip.name
            date.text =
                SimpleDateFormat(DATE_FORMAT, Locale.getDefault()).format(Date(trip.startDate))
            memberCount.text = itemView.resources.getQuantityString(
                R.plurals.str_trip_member_count,
                trip.memberIds.size,
                trip.memberIds.size
            )
            itemView.setOnClickListener { onOpen(trip) }
            menu.setOnClickListener { showMenu(trip) }
        }

        private fun showMenu(trip: Trip) {
            PopupMenu(menu.context, menu).apply {
                inflate(R.menu.trip_popup_menu)
                setOnMenuItemClickListener { item ->
                    when (item.itemId) {
                        R.id.action_delete_trip -> onDelete(trip)
                        R.id.action_edit_trip_name -> onRename(trip)
                        else -> return@setOnMenuItemClickListener false
                    }
                    true
                }
            }.show()
        }
    }

    private companion object {
        const val DATE_FORMAT = "EEE, dd MMM yyyy"

        val DIFF = object : DiffUtil.ItemCallback<Trip>() {
            override fun areItemsTheSame(oldItem: Trip, newItem: Trip) = oldItem.id == newItem.id
            override fun areContentsTheSame(oldItem: Trip, newItem: Trip) = oldItem == newItem
        }
    }
}
