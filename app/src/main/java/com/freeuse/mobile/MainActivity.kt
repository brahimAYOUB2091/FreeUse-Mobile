package com.freeuse.mobile

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModelProvider
import com.freeuse.mobile.ui.TaskScreen
import com.freeuse.mobile.ui.TaskViewModel
import com.freeuse.mobile.ui.TaskViewModelFactory

class MainActivity : ComponentActivity() {
    private lateinit var viewModel: TaskViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as FreeUseApplication
        viewModel = ViewModelProvider(
            this,
            TaskViewModelFactory(
                app.taskRepository,
                app.reminderRepository,
                app.reminderAlarmScheduler
            )
        ).get(TaskViewModel::class.java)
        setContent { TaskScreen(viewModel) }
    }

    override fun onResume() {
        super.onResume()
        if (::viewModel.isInitialized) viewModel.onAppOpened()
    }
}
