package com.mistral.studentcompanion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.mistral.studentcompanion.ui.screens.CourseDetailScreen
import com.mistral.studentcompanion.ui.screens.CoursesScreen
import com.mistral.studentcompanion.ui.screens.ScheduleScreen
import com.mistral.studentcompanion.ui.screens.SettingsScreen
import com.mistral.studentcompanion.ui.screens.TasksScreen
import com.mistral.studentcompanion.ui.screens.WorkDetailScreen
import com.mistral.studentcompanion.ui.screens.WorkScreen
import com.mistral.studentcompanion.ui.theme.StudentCompanionTheme
import kotlinx.coroutines.launch

object AppNavigation {
    var pop: (() -> Boolean)? = null
}

sealed class Screen {
    data object WorkList : Screen()
    data object CourseList : Screen()
    data object Schedule : Screen()
    data object Tasks : Screen()
    data object Settings : Screen()
    data class WorkDetail(val periodId: Long) : Screen()
    data class CourseDetail(val courseId: Long) : Screen()
}

private data class Tab(val root: Screen, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Screen.WorkList, "Travail", Icons.Filled.Work),
    Tab(Screen.CourseList, "Cours", Icons.Filled.School),
    Tab(Screen.Schedule, "Emploi du temps", Icons.Filled.DateRange),
    Tab(Screen.Tasks, "Tâches", Icons.Filled.Checklist),
    Tab(Screen.Settings, "Réglages", Icons.Filled.Settings)
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun App(viewModel: AppViewModel) {
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0) { tabs.size }
    var detail by remember { mutableStateOf<Screen?>(null) }
    val theme by viewModel.theme.collectAsState()

    AppNavigation.pop = { if (detail != null) { detail = null; true } else false }

    LaunchedEffect(pagerState.currentPage) {
        detail = null
    }

    StudentCompanionTheme(themeName = theme) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
                    tabs.forEachIndexed { index, tab ->
                        NavigationBarItem(
                            selected = detail == null && pagerState.currentPage == index,
                            onClick = {
                                detail = null
                                scope.launch { pagerState.animateScrollToPage(index) }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(Modifier.padding(padding)) {
                AnimatedContent(
                    targetState = detail,
                    transitionSpec = {
                        if (targetState != null) {
                            (slideInHorizontally(tween(320)) { it / 3 } + fadeIn(tween(320)))
                                .togetherWith(
                                    slideOutHorizontally(tween(280)) { -it / 4 } + fadeOut(tween(280))
                                )
                        } else {
                            (slideInHorizontally(tween(320)) { -it / 3 } + fadeIn(tween(320)))
                                .togetherWith(
                                    slideOutHorizontally(tween(280)) { it / 4 } + fadeOut(tween(280))
                                )
                        }
                    },
                    label = "nav"
                ) { current ->
                    if (current == null) {
                        HorizontalPager(state = pagerState, key = { it }) { page ->
                            when (tabs[page].root) {
                                Screen.WorkList -> WorkScreen(
                                    viewModel,
                                    onOpenPeriod = { detail = Screen.WorkDetail(it) }
                                )
                                Screen.CourseList -> CoursesScreen(
                                    viewModel,
                                    onOpenCourse = { detail = Screen.CourseDetail(it) }
                                )
                                Screen.Schedule -> ScheduleScreen(viewModel)
                                Screen.Tasks -> TasksScreen(viewModel)
                                Screen.Settings -> SettingsScreen(viewModel)
                                else -> {}
                            }
                        }
                    } else {
                        Box {
                            when (val screen = current) {
                                is Screen.WorkDetail -> WorkDetailScreen(viewModel, screen.periodId)
                                is Screen.CourseDetail -> CourseDetailScreen(viewModel, screen.courseId)
                                else -> {}
                            }
                            FilledTonalIconButton(
                                onClick = { detail = null },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                            }
                        }
                    }
                }
            }
        }
    }
}
