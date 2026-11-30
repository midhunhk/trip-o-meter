package com.ae.apps.tripmeter.ui.tripdetails

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ae.apps.lib.custom.views.EmptyRecyclerView
import com.ae.apps.tripmeter.R
import com.ae.apps.tripmeter.domain.Money
import com.ae.apps.tripmeter.models.MemberBalance
import com.ae.apps.tripmeter.models.TripExpense
import com.ae.apps.tripmeter.ui.ViewModelFactory
import com.ae.apps.tripmeter.ui.common.showInitials
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** A tab of [TripDetailsFragment], showing part of its [TripDetailsViewModel] state in a list. */
abstract class TripTabFragment<T : Any>(private val adapter: ListAdapter<T, *>) : Fragment() {

    private val viewModel: TripDetailsViewModel by viewModels(
        ownerProducer = { requireParentFragment() },
        factoryProducer = { ViewModelFactory.instance }
    )

    @get:androidx.annotation.LayoutRes
    protected abstract val layout: Int

    protected abstract fun itemsOf(state: TripDetailsState): List<T>

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(layout, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<EmptyRecyclerView>(R.id.list).apply {
            layoutManager = LinearLayoutManager(context)
            adapter = this@TripTabFragment.adapter
            setEmptyView(view.findViewById(R.id.empty_view))
        }
        collect(viewModel.state)
    }

    private fun collect(state: StateFlow<TripDetailsState?>) {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                state.collect { if (it != null) adapter.submitList(itemsOf(it)) }
            }
        }
    }
}

/** The trip's expenses. */
class TripExpensesTabFragment : TripTabFragment<TripExpense>(ExpensesAdapter()) {
    override val layout = R.layout.fragment_tripexpense_list
    override fun itemsOf(state: TripDetailsState) = state.expenses
}

/** What each member owes or is owed. */
class TripBalancesTabFragment : TripTabFragment<MemberBalance>(BalancesAdapter()) {
    override val layout = R.layout.fragment_tripmembershare_list
    override fun itemsOf(state: TripDetailsState) = state.balances
}

private class ExpensesAdapter :
    ListAdapter<TripExpense, ExpensesAdapter.ViewHolder>(
        diff {
            it.id
        }
    ) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ViewHolder(
        LayoutInflater.from(parent.context).inflate(R.layout.fragment_tripexpense, parent, false)
    )

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val expense = getItem(position)
        holder.note.text = expense.note
        holder.amount.text = Money.format(expense.amount)
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val note: TextView = view.findViewById(R.id.id)
        val amount: TextView = view.findViewById(R.id.txtExpenseAmount)
    }
}

private class BalancesAdapter :
    ListAdapter<MemberBalance, BalancesAdapter.ViewHolder>(
        diff {
            it.member.id
        }
    ) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ViewHolder(
        LayoutInflater.from(
            parent.context
        ).inflate(R.layout.fragment_tripmembershare, parent, false)
    )

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = getItem(position)
        holder.name.text = item.member.name
        holder.avatar.showInitials(item.member.name, holder.avatarSize)
        holder.amount.text = Money.format(item.balance)
        // Owed money is green, money owed by the member red
        holder.amount.setTextColor(
            when {
                item.balance < 0 -> Color.GREEN
                item.balance > 0 -> Color.RED
                else -> holder.name.currentTextColor
            }
        )
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val avatar: ImageView = view.findViewById(R.id.contactImage)
        val avatarSize = view.resources.getDimensionPixelSize(R.dimen.image_size)
        val name: TextView = view.findViewById(R.id.txtContactName)
        val amount: TextView = view.findViewById(R.id.txtExpenseAmount)
    }
}

private fun <T : Any> diff(id: (T) -> Any) = object : DiffUtil.ItemCallback<T>() {
    override fun areItemsTheSame(oldItem: T, newItem: T) = id(oldItem) == id(newItem)

    @Suppress("DiffUtilEquals") // the items are data classes
    override fun areContentsTheSame(oldItem: T, newItem: T) = oldItem == newItem
}
