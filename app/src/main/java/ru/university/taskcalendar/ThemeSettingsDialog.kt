package ru.university.taskcalendar

import android.app.Dialog
import android.content.res.Configuration
import android.os.Bundle
import androidx.fragment.app.DialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class ThemeSettingsDialog : DialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val dark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val choices = arrayOf(getString(R.string.task_theme_light), getString(R.string.task_theme_dark))
        return MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.task_settings)
            .setSingleChoiceItems(choices, if (dark) 1 else 0) { dialog, index ->
                dialog.dismiss()
                (requireActivity().application as CalendarApplication).setDarkTheme(index == 1)
            }
            .create()
    }
}
