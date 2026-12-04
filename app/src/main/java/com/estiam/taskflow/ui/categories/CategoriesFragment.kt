package com.estiam.taskflow.ui.categories

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.estiam.taskflow.R
import com.estiam.taskflow.data.local.Category
import com.estiam.taskflow.databinding.FragmentCategoriesBinding
import com.estiam.taskflow.ui.AppViewModelFactory
import com.estiam.taskflow.util.collectWhenStarted
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class CategoriesFragment : Fragment(R.layout.fragment_categories) {

    private val viewModel: CategoriesViewModel by viewModels { AppViewModelFactory.Factory }
    private var _binding: FragmentCategoriesBinding? = null
    private val binding get() = _binding!!
    private var lastAddedCount = -1

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentCategoriesBinding.bind(view)

        val adapter = CategoryAdapter(onDelete = ::confirmDelete)
        binding.recyclerCategories.adapter = adapter

        binding.buttonAdd.setOnClickListener { submit() }
        binding.inputName.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) { submit(); true } else false
        }
        binding.inputName.doAfterTextChanged { if (binding.layoutName.error != null) viewModel.clearError() }

        collectWhenStarted(viewModel.uiState) { state ->
            binding.progressLoading.isVisible = state.isLoading
            adapter.submitList(state.categories)
            binding.textEmpty.isVisible = !state.isLoading && state.categories.isEmpty()
            binding.layoutName.error = state.nameError
            if (lastAddedCount == -1) lastAddedCount = state.addedCount
            if (state.addedCount != lastAddedCount) {
                lastAddedCount = state.addedCount
                binding.inputName.text = null
            }
        }
    }

    private fun submit() = viewModel.addCategory(binding.inputName.text?.toString().orEmpty())

    private fun confirmDelete(category: Category) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.delete_category_title, category.name))
            .setMessage(R.string.delete_category_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ -> viewModel.deleteCategory(category) }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        lastAddedCount = -1
        _binding = null
    }
}
