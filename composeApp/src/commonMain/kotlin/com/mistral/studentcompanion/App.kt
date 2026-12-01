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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.mistral.studentcompanion.ui.screens.CourseDetailScreen
import com.mistral.studentcompanion.ui.screens.CoursesScreen
import com.mistral.studentcompanion.ui.screens.ScheduleScreen
import com.mistral.studentcompanion.ui.screens.WorkDetailScreen
import com.mistral.studentcompanion.ui.screens.WorkScreen
import kotlinx.coroutines.launch

object AppNavigation {
    var pop: (() -> Boolean)? = null
}

sealed class Screen {
    data object WorkList : Screen()
    data object CourseList : Screen()
    data object Schedule : Screen()
    data class WorkDetail(val periodId: Long) : Screen()
    data class CourseDetail(val courseId: Long) : Screen()
}

private data class Tab(val root: Screen, val label: String, val icon: ImageVector)

private val tabs = listOf(
    Tab(Screen.WorkList, "Travail", Icons.Filled.Work),
    Tab(Screen.CourseList, "Cours", Icons.Filled.School),
    Tab(Screen.Schedule, "Emploi du temps", Icons.Filled.DateRange)
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun App(viewModel: AppViewModel) {
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(initialPage = 0) { tabs.size }
    var detail by remember { mutableStateOf<Screen?>(null) }

    AppNavigation.pop = { if (detail != null) { detail = null; true } else false }

    LaunchedEffect(pagerState.currentPage) {
        detail = null
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (val d = detail) {
                            is Screen.WorkDetail -> "Projet"
                            is Screen.CourseDetail -> "Matière"
                            else -> tabs[pagerState.currentPage].label
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    if (detail != null) {
                        IconButton(onClick = { detail = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.background
            ) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = detail == null && pagerState.currentPage == index,
                        onClick = {
                            detail = null
                            scope.launch { pagerState.animateScrollToPage(index) }
                        },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) }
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
                    HorizontalPager(
                        state = pagerState,
                        beyondViewportPageCount = 1,
                        key = { it }
                    ) { page ->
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
                        }
                    }
                } else {
                    when (val screen = current) {
                        is Screen.WorkDetail -> WorkDetailScreen(viewModel, screen.periodId)
                        is Screen.CourseDetail -> CourseDetailScreen(viewModel, screen.courseId)
                        else -> {}
                    }
                }
            }
        }
    }
}
