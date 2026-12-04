package com.estiam.taskflow.ui.tasks

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.ItemTouchHelper
import androidx.recyclerview.widget.RecyclerView
import com.estiam.taskflow.R
import com.estiam.taskflow.data.local.Category
import com.estiam.taskflow.data.prefs.SortOrder
import com.estiam.taskflow.databinding.FragmentTaskListBinding
import com.estiam.taskflow.domain.StatusFilter
import com.estiam.taskflow.ui.AppViewModelFactory
import com.estiam.taskflow.ui.edit.TaskEditFragment
import com.estiam.taskflow.util.collectWhenStarted
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar

class TaskListFragment : Fragment(R.layout.fragment_task_list) {

    private val viewModel: TaskListViewModel by viewModels { AppViewModelFactory.Factory }
    private var _binding: FragmentTaskListBinding? = null
    private val binding get() = _binding!!

    private lateinit var adapter: TaskAdapter
    private var renderedCategories: List<Category>? = null
    private var updatingChips = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentTaskListBinding.bind(view)

        adapter = TaskAdapter(
            onClick = { task -> openEditor(task.id) },
            onCheckedChange = { task, checked -> viewModel.onTaskCheckedChanged(task, checked) }
        )
        binding.recyclerTasks.adapter = adapter
        attachSwipeToDelete(binding.recyclerTasks)

        binding.inputSearch.doAfterTextChanged { viewModel.onSearchChanged(it?.toString().orEmpty()) }

        binding.chipGroupStatus.setOnCheckedStateChangeListener { _, ids ->
            if (updatingChips) return@setOnCheckedStateChangeListener
            val filter = when (ids.firstOrNull()) {
                R.id.chip_pending -> StatusFilter.PENDING
                R.id.chip_completed -> StatusFilter.COMPLETED
                else -> StatusFilter.ALL
            }
            viewModel.onStatusSelected(filter)
        }
        binding.chipGroupCategories.setOnCheckedStateChangeListener { group, ids ->
            if (updatingChips) return@setOnCheckedStateChangeListener
            val chip = ids.firstOrNull()?.let { group.findViewById<Chip>(it) }
            viewModel.onCategorySelected(chip?.tag as? Long)
        }

        binding.fabAddTask.setOnClickListener { openEditor(TaskEditFragment.NEW_TASK_ID) }
        binding.buttonEmptyAction.setOnClickListener { openEditor(TaskEditFragment.NEW_TASK_ID) }

        collectWhenStarted(viewModel.uiState) { render(it) }
    }

    private fun render(state: TaskListUiState) {
        binding.progressLoading.isVisible = state.isLoading
        adapter.submitList(state.tasks)

        // Statistics card (progress tracking feature)
        val stats = state.stats
        binding.textProgressValue.text = getString(R.string.stats_progress, stats.completed, stats.total)
        binding.textProgressPercent.text = getString(R.string.stats_percent, stats.completionPercent)
        binding.progressCompletion.setProgressCompat(stats.completionPercent, true)
        binding.textStatsDetail.text = getString(R.string.stats_detail, stats.pending, stats.highPriorityPending)

        // Visible effect of the DataStore preferences
        val sortLabel = getString(sortLabelRes(state.sortOrder))
        binding.textSortInfo.text = if (state.showCompleted) {
            getString(R.string.sort_info, sortLabel)
        } else {
            getString(R.string.sort_info_hidden_completed, sortLabel)
        }

        // Search field: only set text when restoring, to avoid moving the cursor while typing.
        if (binding.inputSearch.text?.toString() != state.query.search) {
            binding.inputSearch.setText(state.query.search)
        }

        updatingChips = true
        val statusChip = when (state.query.status) {
            StatusFilter.ALL -> R.id.chip_all
            StatusFilter.PENDING -> R.id.chip_pending
            StatusFilter.COMPLETED -> R.id.chip_completed
        }
        if (binding.chipGroupStatus.checkedChipId != statusChip) binding.chipGroupStatus.check(statusChip)
        renderCategoryChips(state.categories, state.query.categoryId)
        updatingChips = false

        // Empty states
        val empty = !state.isLoading && state.tasks.isEmpty()
        binding.layoutEmpty.isVisible = empty
        binding.recyclerTasks.isVisible = !empty
        if (empty) {
            val noTasks = state.emptyReason == EmptyReason.NO_TASKS
            binding.textEmptyTitle.setText(if (noTasks) R.string.empty_no_tasks_title else R.string.empty_no_match_title)
            binding.textEmptyMessage.setText(if (noTasks) R.string.empty_no_tasks_message else R.string.empty_no_match_message)
            binding.buttonEmptyAction.isVisible = noTasks
        }
    }

    private fun renderCategoryChips(categories: List<Category>, selectedId: Long?) {
        val group = binding.chipGroupCategories
        if (renderedCategories != categories) {
            group.removeAllViews()
            group.addView(createCategoryChip(getString(R.string.filter_all_categories), null))
            categories.forEach { group.addView(createCategoryChip(it.name, it.id)) }
            renderedCategories = categories
        }
        for (i in 0 until group.childCount) {
            val chip = group.getChildAt(i) as Chip
            val shouldCheck = chip.tag == selectedId
            if (chip.isChecked != shouldCheck) chip.isChecked = shouldCheck
        }
    }

    private fun createCategoryChip(label: String, id: Long?): Chip =
        (layoutInflater.inflate(R.layout.view_filter_chip, binding.chipGroupCategories, false) as Chip).apply {
            this.id = View.generateViewId()
            text = label
            tag = id
        }

    private fun attachSwipeToDelete(recyclerView: RecyclerView) {
        val callback = object : ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT or ItemTouchHelper.RIGHT) {
            override fun onMove(rv: RecyclerView, vh: RecyclerView.ViewHolder, target: RecyclerView.ViewHolder) = false

            override fun onSwiped(viewHolder: RecyclerView.ViewHolder, direction: Int) {
                val position = viewHolder.bindingAdapterPosition
                if (position == RecyclerView.NO_POSITION) return
                val task = adapter.currentList[position].task
                viewModel.deleteTask(task)
                Snackbar.make(binding.root, getString(R.string.task_deleted, task.title), Snackbar.LENGTH_LONG)
                    .setAnchorView(binding.fabAddTask)
                    .setAction(R.string.undo) { viewModel.undoDelete(task) }
                    .show()
            }
        }
        ItemTouchHelper(callback).attachToRecyclerView(recyclerView)
    }

    private fun openEditor(taskId: Long) {
        findNavController().navigate(
            R.id.action_taskList_to_taskEdit,
            bundleOf(TaskEditFragment.ARG_TASK_ID to taskId)
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        renderedCategories = null
        _binding = null
    }

    companion object {
        fun sortLabelRes(order: SortOrder): Int = when (order) {
            SortOrder.NEWEST_FIRST -> R.string.sort_newest
            SortOrder.OLDEST_FIRST -> R.string.sort_oldest
            SortOrder.PRIORITY_HIGH_FIRST -> R.string.sort_priority
            SortOrder.TITLE_A_Z -> R.string.sort_title
        }
    }
}
