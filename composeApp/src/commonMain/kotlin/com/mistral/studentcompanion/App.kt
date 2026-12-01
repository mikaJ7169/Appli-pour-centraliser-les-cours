package com.mistral.studentcompanion

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.mistral.studentcompanion.ui.screens.CourseDetailScreen
import com.mistral.studentcompanion.ui.screens.CoursesScreen
import com.mistral.studentcompanion.ui.screens.ScheduleScreen
import com.mistral.studentcompanion.ui.screens.WorkDetailScreen
import com.mistral.studentcompanion.ui.screens.WorkScreen

sealed class Screen {
    data object WorkList : Screen()
    data class WorkDetail(val periodId: Long) : Screen()
    data object CourseList : Screen()
    data class CourseDetail(val courseId: Long) : Screen()
    data object Schedule : Screen()

    val title: String
        get() = when (this) {
            WorkList -> "Travail"
            is WorkDetail -> "Projet en entreprise"
            CourseList -> "Cours"
            is CourseDetail -> "Matière"
            Schedule -> "Emploi du temps"
        }
}

private data class Tab(val root: Screen, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Screen.WorkList, "Travail", Icons.Filled.Work),
    Tab(Screen.CourseList, "Cours", Icons.Filled.School),
    Tab(Screen.Schedule, "Emploi du temps", Icons.Filled.DateRange)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun App(viewModel: AppViewModel) {
    val stack = remember { mutableStateListOf<Screen>(Screen.WorkList) }
    val current = stack.last()

    val currentRoot: Screen = when (current) {
        is Screen.WorkDetail -> Screen.WorkList
        is Screen.CourseDetail -> Screen.CourseList
        else -> current
    }

    fun push(screen: Screen) {
        stack.add(screen)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(current.title, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    if (stack.size > 1) {
                        IconButton(onClick = { stack.removeAt(stack.lastIndex) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                        }
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = currentRoot == tab.root,
                        onClick = {
                            stack.clear()
                            stack.add(tab.root)
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
                    )
                }
            }
        }
    ) { padding ->
        androidx.compose.animation.Crossfade(
            targetState = current,
            animationSpec = androidx.compose.animation.core.tween(320),
            modifier = Modifier.padding(padding)
        ) { screen ->
            when (screen) {
                is Screen.WorkList -> WorkScreen(viewModel, onOpenPeriod = { push(Screen.WorkDetail(it)) })
                is Screen.WorkDetail -> WorkDetailScreen(viewModel, screen.periodId)
                is Screen.CourseList -> CoursesScreen(viewModel, onOpenCourse = { push(Screen.CourseDetail(it)) })
                is Screen.CourseDetail -> CourseDetailScreen(viewModel, screen.courseId)
                Screen.Schedule -> ScheduleScreen(viewModel)
            }
        }
    }
}
