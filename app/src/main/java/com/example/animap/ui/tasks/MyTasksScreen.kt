package com.example.animap.ui.tasks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.animap.R
import com.example.animap.data.model.Report
import com.example.animap.data.repository.ReportRepository
import com.example.animap.ui.components.AniMapBottomBar
import com.example.animap.ui.detail.ResolutionAction
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import kotlinx.coroutines.flow.flowOf
import java.util.Locale

enum class TaskTab(val label: String) {
    ACTIVE("ACTIVE"),
    COMPLETED("COMPLETED"),
    MY_REPORTS("REPORTS")
}

private val CompletedStatuses = setOf("FED", "TREATED", "RESCUED", "RESOLVED")

@Composable
fun MyTasksScreen(
    allReports: List<Report>,
    currentUserId: String,
    onSelectReport: (Report) -> Unit = {},
    onQuickUpdateStatus: (Report, ResolutionAction) -> Unit = { _, _ -> },
    onReleaseTask: (Report) -> Unit = {},
    onNavigateToLocation: (Report) -> Unit = {},
    onExploreNearby: () -> Unit = {},
    onOpenReportForm: () -> Unit = {},
    onNavigateTab: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val isPreview = LocalInspectionMode.current
    val repository = remember(context, isPreview) {
        if (isPreview) null else ReportRepository(context.applicationContext)
    }

    val queriedTasks by remember(repository, currentUserId) {
        repository?.observeMyTasks(currentUserId) ?: flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val queriedMyReports by remember(repository, currentUserId) {
        repository?.observeMyReports(currentUserId) ?: flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val distanceLookup = remember(allReports) {
        allReports.associate { it.id to it.distanceKm }
    }

    var selectedTab by remember { mutableStateOf(TaskTab.ACTIVE) }
    var reportToUpdate by remember { mutableStateOf<Report?>(null) }

    val myTasksSource = remember(queriedTasks, allReports, currentUserId, distanceLookup) {
        val base = queriedTasks.ifEmpty {
            allReports.filter { it.claimedById == currentUserId }
        }
        base.map { r -> r.copy(distanceKm = r.distanceKm ?: distanceLookup[r.id]) }
    }

    val activeClaimedTasks = remember(myTasksSource) {
        myTasksSource.filter { report ->
            report.status.uppercase(Locale.US) !in CompletedStatuses
        }
    }

    val completedTasks = remember(myTasksSource) {
        myTasksSource.filter { report ->
            report.status.uppercase(Locale.US) in CompletedStatuses
        }
    }

    val submittedReports = remember(queriedMyReports, allReports, currentUserId, distanceLookup) {
        val base = queriedMyReports.ifEmpty {
            allReports.filter { it.reporterId == currentUserId }
        }
        base.map { r -> r.copy(distanceKm = r.distanceKm ?: distanceLookup[r.id]) }
    }

    val displayedList = when (selectedTab) {
        TaskTab.ACTIVE -> activeClaimedTasks
        TaskTab.COMPLETED -> completedTasks
        TaskTab.MY_REPORTS -> submittedReports
    }

    reportToUpdate?.let { targetReport ->
        QuickCompleteDialog(
            report = targetReport,
            onDismiss = { reportToUpdate = null },
            onConfirm = { action ->
                onQuickUpdateStatus(targetReport, action)
                reportToUpdate = null
            }
        )
    }

    Scaffold(
        containerColor = Cream,
        bottomBar = {
            AniMapBottomBar(
                selected = "My Tasks",
                onNavigate = onNavigateTab,
                onReport = onOpenReportForm,
                tasksBadge = activeClaimedTasks.size
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 16.dp,
                bottom = 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (activeClaimedTasks.size == 1) {
                            "1 ACTIVE RESCUE IN PROGRESS"
                        } else {
                            "${activeClaimedTasks.size} ACTIVE RESCUES IN PROGRESS"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily(Font(R.font.nunito_bold, FontWeight.Bold)),
                            letterSpacing = 0.6.sp,
                        ),
                        color = InkBrownSoft
                    )
                    Text(
                        text = "My Tasks",
                        style = MaterialTheme.typography.headlineLarge,
                        color = InkBrown
                    )
                }
            }

            item {
                TasksTabBar(
                    selectedTab = selectedTab,
                    activeCount = activeClaimedTasks.size,
                    completedCount = completedTasks.size,
                    myReportsCount = submittedReports.size,
                    onSelectTab = { selectedTab = it }
                )
            }

            if (displayedList.isEmpty()) {
                item {
                    EmptyTasksState(
                        tab = selectedTab,
                        onExploreNearby = onExploreNearby,
                        onCreateReport = onOpenReportForm
                    )
                }
            } else {
                items(
                    items = displayedList,
                    key = { "${selectedTab.name}_${it.id}" }
                ) { report ->
                    when (selectedTab) {
                        TaskTab.ACTIVE -> ActiveTaskCard(
                            report = report,
                            currentUserId = currentUserId,
                            repository = repository,
                            onCardClick = { onSelectReport(report) },
                            onNavigateClick = { exact ->
                                val target = if (exact != null) {
                                    report.copy(lat = exact.lat, lng = exact.lng)
                                } else {
                                    report
                                }
                                onNavigateToLocation(target)
                            },
                            onCompleteClick = { reportToUpdate = report },
                            onReleaseClick = { onReleaseTask(report) }
                        )

                        TaskTab.COMPLETED -> CompletedTaskCard(
                            report = report,
                            onCardClick = { onSelectReport(report) }
                        )

                        TaskTab.MY_REPORTS -> SubmittedReportCard(
                            report = report,
                            onCardClick = { onSelectReport(report) }
                        )
                    }
                }
            }
        }
    }
}

private fun previewTasksList(): List<Report> = listOf(
    Report(
        id = "task_active_1",
        animal = "DOG",
        condition = "INJURED",
        severity = "CRITICAL",
        status = "IN_PROGRESS",
        lat = 14.0682,
        lng = 121.3256,
        reporterId = "user_other",
        claimedById = "user_me",
        distanceKm = 0.6,
    ),
    Report(
        id = "task_done_1",
        animal = "CAT",
        condition = "HUNGRY",
        severity = "LOW",
        status = "FED",
        lat = 14.0701,
        lng = 121.3210,
        reporterId = "user_other",
        claimedById = "user_me",
        distanceKm = 1.1,
    ),
    Report(
        id = "report_mine_1",
        animal = "DOG",
        condition = "LOST",
        severity = "HIGH",
        status = "NEEDS_HELP",
        lat = 14.0660,
        lng = 121.3280,
        reporterId = "user_me",
        claimedById = null,
        distanceKm = 0.2,
    ),
)

@Preview(showBackground = true, name = "1. Populated Tasks")
@Composable
private fun MyTasksPopulatedPreview() {
    AniMapTheme {
        MyTasksScreen(
            allReports = previewTasksList(),
            currentUserId = "user_me",
        )
    }
}

@Preview(showBackground = true, name = "2. Empty Tasks")
@Composable
private fun MyTasksEmptyPreview() {
    AniMapTheme {
        MyTasksScreen(
            allReports = emptyList(),
            currentUserId = "user_me",
        )
    }
}