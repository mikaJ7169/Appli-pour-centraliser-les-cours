package com.mistral.studentcompanion

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.mistral.studentcompanion.ui.screens.CoursesScreen
import com.mistral.studentcompanion.ui.screens.ExamsScreen
import com.mistral.studentcompanion.ui.screens.RemindersScreen
import com.mistral.studentcompanion.ui.screens.ScheduleScreen
import com.mistral.studentcompanion.ui.screens.WorkScreen

private data class Tab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab("courses", "Cours", Icons.Filled.School),
    Tab("schedule", "Emploi du temps", Icons.Filled.DateRange),
    Tab("exams", "Évaluations", Icons.Filled.Event),
    Tab("reminders", "Rappels", Icons.Filled.Notifications),
    Tab("work", "Travail", Icons.Filled.Work)
)

@Composable
fun App(viewModel: AppViewModel) {
    var currentTab by rememberSaveable { mutableStateOf("courses") }

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentTab == tab.route,
                        onClick = { currentTab = tab.route },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        androidx.compose.foundation.layout.Box(Modifier.padding(padding)) {
            when (currentTab) {
                "courses" -> CoursesScreen(viewModel)
                "schedule" -> ScheduleScreen(viewModel)
                "exams" -> ExamsScreen(viewModel)
                "reminders" -> RemindersScreen(viewModel)
                "work" -> WorkScreen(viewModel)
            }
        }
    }
}
