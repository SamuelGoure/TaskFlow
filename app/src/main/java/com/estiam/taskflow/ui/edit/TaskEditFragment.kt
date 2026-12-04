package com.estiam.taskflow.ui.edit

import android.os.Bundle
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.MenuProvider
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import com.estiam.taskflow.R
import com.estiam.taskflow.data.local.Category
import com.estiam.taskflow.data.local.Priority
import com.estiam.taskflow.databinding.FragmentTaskEditBinding
import com.estiam.taskflow.ui.AppViewModelFactory
import com.estiam.taskflow.util.collectWhenStarted
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

class TaskEditFragment : Fragment(R.layout.fragment_task_edit) {

    private val viewModel: TaskEditViewModel by viewModels { AppViewModelFactory.Factory }
    private var _binding: FragmentTaskEditBinding? = null
    private val binding get() = _binding!!

    private var appliedFormVersion = 0
    private var renderedCategories: List<Category>? = null
    private var updatingViews = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentTaskEditBinding.bind(view)

        binding.inputTitle.doAfterTextChanged { if (!updatingViews) viewModel.onTitleChanged(it.toString()) }
        binding.inputDescription.doAfterTextChanged { if (!updatingViews) viewModel.onDescriptionChanged(it.toString()) }

        binding.togglePriority.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (updatingViews || !isChecked) return@addOnButtonCheckedListener
            viewModel.onPrioritySelected(
                when (checkedId) {
                    R.id.button_priority_low -> Priority.LOW
                    R.id.button_priority_high -> Priority.HIGH
                    else -> Priority.MEDIUM
                }
            )
        }
        binding.chipGroupCategory.setOnCheckedStateChangeListener { group, ids ->
            if (updatingViews) return@setOnCheckedStateChangeListener
            viewModel.onCategorySelected(ids.firstOrNull()?.let { group.findViewById<Chip>(it)?.tag as? Long })
        }
        binding.switchCompleted.setOnCheckedChangeListener { _, checked ->
            if (!updatingViews) viewModel.onCompletedChanged(checked)
        }
        binding.buttonSave.setOnClickListener { viewModel.save() }

        setupMenu()
        collectWhenStarted(viewModel.uiState) { render(it) }
        collectWhenStarted(viewModel.events) { handleEvent(it) }
    }

    private fun render(state: TaskEditUiState) {
        updatingViews = true
        // Activity.title does not update a Toolbar whose title was already set by Navigation: use the ActionBar.
        (requireActivity() as AppCompatActivity).supportActionBar?.title =
            getString(if (state.isNewTask) R.string.title_new_task else R.string.title_edit_task)
        binding.progressLoading.isVisible = state.isLoading
        binding.formContainer.isVisible = !state.isLoading
        binding.switchCompleted.isVisible = !state.isNewTask

        if (appliedFormVersion != state.formVersion) {
            binding.inputTitle.setText(state.form.title)
            binding.inputDescription.setText(state.form.description)
            appliedFormVersion = state.formVersion
        }
        binding.layoutTitle.error = state.titleError
        binding.layoutDescription.error = state.descriptionError

        val priorityButton = when (state.form.priority) {
            Priority.LOW -> R.id.button_priority_low
            Priority.MEDIUM -> R.id.button_priority_medium
            Priority.HIGH -> R.id.button_priority_high
        }
        if (binding.togglePriority.checkedButtonId != priorityButton) binding.togglePriority.check(priorityButton)
        if (binding.switchCompleted.isChecked != state.form.isCompleted) binding.switchCompleted.isChecked = state.form.isCompleted

        renderCategories(state.categories, state.form.categoryId)
        binding.buttonSave.isEnabled = !state.isSaving
        updatingViews = false
    }

    private fun renderCategories(categories: List<Category>, selectedId: Long?) {
        val group = binding.chipGroupCategory
        if (renderedCategories != categories) {
            group.removeAllViews()
            group.addView(createChip(getString(R.string.category_none), null))
            categories.forEach { group.addView(createChip(it.name, it.id)) }
            renderedCategories = categories
        }
        for (i in 0 until group.childCount) {
            val chip = group.getChildAt(i) as Chip
            val shouldCheck = chip.tag == selectedId
            if (chip.isChecked != shouldCheck) chip.isChecked = shouldCheck
        }
    }

    private fun createChip(label: String, id: Long?): Chip =
        (layoutInflater.inflate(R.layout.view_filter_chip, binding.chipGroupCategory, false) as Chip).apply {
            this.id = View.generateViewId()
            text = label
            tag = id
        }

    private fun handleEvent(event: TaskEditEvent) {
        when (event) {
            TaskEditEvent.Saved -> {
                Snackbar.make(requireActivity().findViewById(android.R.id.content), R.string.task_saved, Snackbar.LENGTH_SHORT).show()
                findNavController().navigateUp()
            }
            TaskEditEvent.Deleted -> findNavController().navigateUp()
            TaskEditEvent.NotFound -> {
                Snackbar.make(requireActivity().findViewById(android.R.id.content), R.string.task_not_found, Snackbar.LENGTH_LONG).show()
                findNavController().navigateUp()
            }
        }
    }

    private fun setupMenu() {
        requireActivity().addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                if (!viewModel.uiState.value.isNewTask) menuInflater.inflate(R.menu.menu_task_edit, menu)
            }

            override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
                if (menuItem.itemId != R.id.action_delete) return false
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle(R.string.delete_task_title)
                    .setMessage(R.string.delete_task_message)
                    .setNegativeButton(R.string.cancel, null)
                    .setPositiveButton(R.string.delete) { _, _ -> viewModel.delete() }
                    .show()
                return true
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        appliedFormVersion = 0
        renderedCategories = null
        _binding = null
    }

    companion object {
        const val ARG_TASK_ID = "taskId"
        const val NEW_TASK_ID = -1L
    }
}
