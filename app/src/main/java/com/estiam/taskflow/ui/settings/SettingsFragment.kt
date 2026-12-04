package com.estiam.taskflow.ui.settings

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.estiam.taskflow.R
import com.estiam.taskflow.data.prefs.SortOrder
import com.estiam.taskflow.databinding.FragmentSettingsBinding
import com.estiam.taskflow.ui.AppViewModelFactory
import com.estiam.taskflow.util.collectWhenStarted

class SettingsFragment : Fragment(R.layout.fragment_settings) {

    private val viewModel: SettingsViewModel by viewModels { AppViewModelFactory.Factory }
    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private var updating = false

    private val sortButtons = mapOf(
        SortOrder.NEWEST_FIRST to R.id.radio_newest,
        SortOrder.OLDEST_FIRST to R.id.radio_oldest,
        SortOrder.PRIORITY_HIGH_FIRST to R.id.radio_priority,
        SortOrder.TITLE_A_Z to R.id.radio_title
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentSettingsBinding.bind(view)

        binding.radioGroupSort.setOnCheckedChangeListener { _, checkedId ->
            if (updating) return@setOnCheckedChangeListener
            sortButtons.entries.firstOrNull { it.value == checkedId }?.let { viewModel.setSortOrder(it.key) }
        }
        binding.switchShowCompleted.setOnCheckedChangeListener { _, checked ->
            if (!updating) viewModel.setShowCompleted(checked)
        }

        collectWhenStarted(viewModel.uiState) { prefs ->
            if (prefs == null) return@collectWhenStarted
            updating = true
            val buttonId = sortButtons.getValue(prefs.sortOrder)
            if (binding.radioGroupSort.checkedRadioButtonId != buttonId) binding.radioGroupSort.check(buttonId)
            if (binding.switchShowCompleted.isChecked != prefs.showCompleted) binding.switchShowCompleted.isChecked = prefs.showCompleted
            updating = false
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
