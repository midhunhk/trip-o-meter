package com.ae.apps.tripmeter.ui.tripdetails

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import com.ae.apps.tripmeter.R
import com.ae.apps.tripmeter.models.Member
import com.ae.apps.tripmeter.ui.TripMeterDialogFragment
import com.ae.apps.tripmeter.ui.ViewModelFactory
import com.ae.apps.tripmeter.ui.tripdetails.TripDetailsViewModel.AddExpenseError
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Adds an expense to the trip of its parent [TripDetailsFragment]. */
class AddExpenseDialogFragment : TripMeterDialogFragment(R.layout.fragment_add_expense_dialog) {

    private val viewModel: TripDetailsViewModel by viewModels(
        ownerProducer = { requireParentFragment() },
        factoryProducer = { ViewModelFactory.instance }
    )

    private var memberBoxes: List<CheckBox> = emptyList()
    private var paidBy: Spinner? = null

    // Restored choices, applied when the trip's members are shown
    private var uncheckedIds: List<String> = emptyList()
    private var paidById: String? = null

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        uncheckedIds = savedInstanceState?.getStringArrayList(STATE_UNCHECKED).orEmpty()
        paidById = savedInstanceState?.getString(STATE_PAID_BY)

        val amount = view.findViewById<EditText>(R.id.txtExpenseAmount)
        val note = view.findViewById<EditText>(R.id.txtExpenseNote)
        val category = view.findViewById<EditText>(R.id.txtExpenseCategory)

        view.findViewById<Button>(R.id.btnCancel).setOnClickListener { dismiss() }
        view.findViewById<Button>(R.id.btnExpenseAdd).setOnClickListener {
            val error = viewModel.addExpense(
                amountText = amount.text,
                paidById = selectedPayerId(),
                memberIds = memberBoxes.filter { it.isChecked }.map { it.tag as String },
                category = category.text.toString(),
                note = note.text.toString()
            )
            if (error == null) {
                dismiss()
            } else {
                Toast.makeText(requireContext(), messageFor(error), Toast.LENGTH_SHORT).show()
            }
        }

        // After process death the dialog can be restored before the trip has loaded again
        viewLifecycleOwner.lifecycleScope.launch {
            showMembers(view, viewModel.state.filterNotNull().first().members)
        }
    }

    private fun showMembers(view: View, members: List<Member>) {
        val spinner = view.findViewById<Spinner>(R.id.txtExpenseContributor)
        spinner.adapter = MemberSpinnerAdapter(members)
        members.indexOfFirst { it.id == paidById }.takeIf { it >= 0 }?.let(spinner::setSelection)
        paidBy = spinner

        val container = view.findViewById<LinearLayout>(R.id.tripMembersContainer)
        memberBoxes = members.map { member ->
            CheckBox(requireContext()).apply {
                // Added in code without ids, so the checked state is saved by this fragment
                isSaveEnabled = false
                text = member.name ?: getString(R.string.str_unknown_member)
                tag = member.id
                isChecked = member.id !in uncheckedIds
                container.addView(this)
            }
        }
    }

    private fun selectedPayerId() = (paidBy?.selectedItem as? Member)?.id

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (memberBoxes.isNotEmpty()) {
            uncheckedIds = memberBoxes.filterNot { it.isChecked }.map { it.tag as String }
            paidById = selectedPayerId()
        }
        outState.putStringArrayList(STATE_UNCHECKED, ArrayList(uncheckedIds))
        outState.putString(STATE_PAID_BY, paidById)
    }

    private fun messageFor(error: AddExpenseError) = when (error) {
        AddExpenseError.AMOUNT_MISSING -> R.string.str_error_expense_amount_missing
        AddExpenseError.AMOUNT_INVALID -> R.string.str_error_expense_amount_invalid
        AddExpenseError.MEMBERS_MISSING -> R.string.str_error_expense_members
        AddExpenseError.PAYER_MISSING -> R.string.str_error_expense_payer
        AddExpenseError.NOT_LOADED -> R.string.str_error_trip_loading
    }

    private inner class MemberSpinnerAdapter(members: List<Member>) :
        ArrayAdapter<Member>(requireContext(), R.layout.contact_spinner_item, members) {

        override fun getView(position: Int, convertView: View?, parent: ViewGroup) =
            bind(position, convertView, parent)

        override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup) =
            bind(position, convertView, parent)

        private fun bind(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView
                ?: LayoutInflater.from(
                    context
                ).inflate(R.layout.contact_spinner_item, parent, false)
            val member = getItem(position)
            view.findViewById<TextView>(R.id.contactName).text =
                member?.name ?: getString(R.string.str_unknown_member)
            return view
        }
    }

    companion object {
        const val TAG = "add_expense"
        private const val STATE_UNCHECKED = "unchecked_members"
        private const val STATE_PAID_BY = "paid_by"
    }
}
