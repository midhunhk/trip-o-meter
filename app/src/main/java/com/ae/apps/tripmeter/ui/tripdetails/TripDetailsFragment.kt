package com.ae.apps.tripmeter.ui.tripdetails

import android.animation.ObjectAnimator
import android.os.Bundle
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.fragment.app.FragmentPagerAdapter
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.viewpager.widget.ViewPager
import com.ae.apps.lib.custom.views.RoundedImageView
import com.ae.apps.tripmeter.R
import com.ae.apps.tripmeter.activities.MainNavigation
import com.ae.apps.tripmeter.domain.Money
import com.ae.apps.tripmeter.models.Member
import com.ae.apps.tripmeter.ui.ViewModelFactory
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.launch

/**
 * One trip: its total, its members, and tabs for the expenses and each member's balance. The
 * tabs and the add expense dialog use this fragment's [TripDetailsViewModel].
 */
class TripDetailsFragment : Fragment(R.layout.fragment_trip_details) {

    private val viewModel: TripDetailsViewModel by viewModels { ViewModelFactory.instance }

    private var membersShown = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val name = view.findViewById<TextView>(R.id.txtTripName)
        val total = view.findViewById<TextView>(R.id.txtTripTotalAmount)
        val members = view.findViewById<LinearLayout>(R.id.tripMembersContainer)
        val toggleMembers = view.findViewById<ImageButton>(R.id.btnShowHideExpenseMembers)

        membersShown = savedInstanceState?.getBoolean(STATE_MEMBERS_SHOWN) ?: false
        members.visibility = if (membersShown) View.VISIBLE else View.GONE
        toggleMembers.rotation = if (membersShown) 180f else 0f
        toggleMembers.setOnClickListener {
            membersShown = !membersShown
            members.visibility = if (membersShown) View.VISIBLE else View.GONE
            ObjectAnimator.ofFloat(toggleMembers, "rotation", if (membersShown) 180f else 0f)
                .setDuration(200)
                .start()
        }

        view.findViewById<FloatingActionButton>(R.id.fab).setOnClickListener {
            if (viewModel.state.value != null) {
                AddExpenseDialogFragment().show(childFragmentManager, AddExpenseDialogFragment.TAG)
            }
        }

        val pager = view.findViewById<ViewPager>(R.id.viewpager)
        pager.adapter = TabsAdapter(childFragmentManager)
        view.findViewById<TabLayout>(R.id.tabs).setupWithViewPager(pager)

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                var shownMembers: List<Member>? = null
                viewModel.state.collect { state ->
                    if (state == null) return@collect
                    name.text = state.trip.name
                    total.text =
                        getString(R.string.str_total_expenses_amount, Money.format(state.total))
                    // Members change once, when their photos have been read
                    if (state.members != shownMembers) {
                        showMembers(members, state.members)
                        shownMembers = state.members
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // This screen has its own button for adding an expense
        (activity as? MainNavigation)?.setFabAction(null)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_MEMBERS_SHOWN, membersShown)
    }

    private fun showMembers(container: LinearLayout, members: List<Member>) {
        container.removeAllViews()
        val margin = resources.getDimensionPixelSize(R.dimen.member_photo_margin)
        val size = resources.getDimensionPixelSize(R.dimen.member_photo_size)
        for (member in members) {
            val photo = RoundedImageView(requireContext())
            photo.setMemberPhoto(member)
            photo.contentDescription = member.name
            val params = LinearLayout.LayoutParams(
                size,
                size
            )
            params.setMargins(margin, margin, margin, margin)
            container.addView(photo, params)
        }
    }

    // ViewPager and its FragmentPagerAdapter are replaced when the screens move to Compose
    @Suppress("DEPRECATION")
    private inner class TabsAdapter(fm: FragmentManager) :
        FragmentPagerAdapter(fm, BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT) {
        override fun getCount() = 2

        override fun getItem(position: Int): Fragment =
            if (position == 0) TripExpensesTabFragment() else TripBalancesTabFragment()

        override fun getPageTitle(position: Int): CharSequence =
            getString(if (position == 0) R.string.str_expenses else R.string.str_share)
    }

    companion object {
        private const val STATE_MEMBERS_SHOWN = "members_shown"

        fun newInstance(tripId: Long) = TripDetailsFragment().apply {
            arguments = Bundle().apply { putLong(TripDetailsViewModel.KEY_TRIP_ID, tripId) }
        }
    }
}
