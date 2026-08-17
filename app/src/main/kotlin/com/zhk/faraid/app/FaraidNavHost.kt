package com.zhk.faraid.app

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.zhk.faraid.feature.R as FeatureR
import com.zhk.faraid.data.export.PdfReportBuilder
import com.zhk.faraid.feature.calculator.CalculatorAction
import com.zhk.faraid.feature.calculator.CalculatorRoute
import com.zhk.faraid.feature.calculator.CalculatorViewModel
import com.zhk.faraid.feature.calculator.estateComposition
import com.zhk.faraid.feature.calculator.debtComposition
import com.zhk.faraid.feature.home.HomeScreen
import com.zhk.faraid.feature.results.ResultsScreen
import com.zhk.faraid.feature.saved.SavedCasesScreen
import com.zhk.faraid.feature.saved.SavedResultViewModel
import com.zhk.faraid.feature.settings.SettingsScreen
import java.io.File

object Routes {
    const val SPLASH = "splash"
    const val HOME = "home"
    const val CALCULATOR = "calculator"
    const val RESULTS = "results"
    const val SAVED = "saved"
    const val SAVED_RESULT = "saved_result/{id}"
    const val SETTINGS = "settings"
    const val LEARN = "learn"

    fun savedResult(id: Long) = "saved_result/$id"
}

/**
 * The calculator and its results share one ViewModel, scoped to the calculator route rather than to
 * the activity. That keeps the wizard's answers alive while the user moves between entering heirs
 * and reading the result, and clears them when they leave the flow — so the next calculation never
 * starts with the previous family's details still filled in.
 */
@Composable
fun FaraidNavHost() {
    val navController = rememberNavController()
    val context = LocalContext.current
    val appVersion = remember(context) {
        val info = if (Build.VERSION.SDK_INT >= 33) {
            context.packageManager.getPackageInfo(context.packageName, android.content.pm.PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        info.versionName ?: "1.0.0"
    }

    NavHost(
        navController = navController,
        startDestination = Routes.HOME,
        enterTransition = {
            fadeIn(tween(220)) + slideInHorizontally(tween(280)) { it / 8 }
        },
        exitTransition = { fadeOut(tween(180)) },
        popEnterTransition = { fadeIn(tween(220)) },
        popExitTransition = {
            fadeOut(tween(180)) + slideOutHorizontally(tween(280)) { it / 8 }
        },
    ) {
        composable(Routes.SPLASH, enterTransition = { fadeIn() }, exitTransition = { fadeOut() }) {
            SplashScreen(
                onFinished = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.SPLASH) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                onNewCalculation = { navController.navigate(Routes.CALCULATOR) },
                onSavedCases = { navController.navigate(Routes.SAVED) },
                onLearn = { navController.navigate(Routes.LEARN) },
                onSettings = { navController.navigate(Routes.SETTINGS) },
            )
        }

        calculatorGraph(navController)

        composable(Routes.SAVED) {
            SavedCasesScreen(
                onBack = { navController.popBackStack() },
                onOpen = { id -> navController.navigate(Routes.savedResult(id)) },
                onStartCalculation = {
                    navController.navigate(Routes.CALCULATOR) {
                        popUpTo(Routes.HOME)
                    }
                },
            )
        }

        composable(
            route = Routes.SAVED_RESULT,
            arguments = listOf(navArgument("id") { type = NavType.LongType }),
        ) {
            SavedResultRoute(onBack = { navController.popBackStack() })
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = { navController.popBackStack() }, appVersion = appVersion)
        }
        composable(Routes.LEARN) {
            LearnScreen(onBack = { navController.popBackStack() })
        }
    }
}

private fun NavGraphBuilder.calculatorGraph(navController: NavHostController) {
    composable(Routes.CALCULATOR) { entry ->
        CalculatorRoute(
            onBack = { navController.popBackStack() },
            onResult = { navController.navigate(Routes.RESULTS) },
            viewModel = hiltViewModel(entry),
        )
    }
    composable(Routes.RESULTS) {
        val parentEntry = remember(navController) { navController.getBackStackEntry(Routes.CALCULATOR) }
        val viewModel: CalculatorViewModel = hiltViewModel(parentEntry)
        val state by viewModel.uiState.collectAsStateWithLifecycle()
        val context = LocalContext.current
        val reportTitle = state.documentLabel().ifBlank { stringResource(FeatureR.string.default_report_title) }
        val manName = state.personName(com.zhk.faraid.core.model.Sex.MALE)
        val womanName = state.personName(com.zhk.faraid.core.model.Sex.FEMALE)
        ResultsScreen(
            result = state.result,
            showTrace = state.showTrace,
            engineFailure = state.engineFailure,
            saveMessage = state.saveMessage,
            isSaving = state.isSaving,
            isReadOnly = false,
            heirSummary = state.heirCounts,
            assets = state.estateComposition(),
            debts = state.debtComposition(),
            spouseResult = state.spouseResult,
            documentTitle = if (state.documentLabel().isNotEmpty()) {
                stringResource(FeatureR.string.estate_of, state.documentLabel())
            } else {
                ""
            },
            manEstateTitle = manName.takeIf { it.isNotEmpty() }?.let {
                stringResource(FeatureR.string.results_named_estate, it)
            },
            womanEstateTitle = womanName.takeIf { it.isNotEmpty() }?.let {
                stringResource(FeatureR.string.results_named_estate, it)
            },
            suggestedSaveLabel = state.documentLabel(),
            onBack = { navController.popBackStack() },
            onShareText = {
                viewModel.reportText(reportTitle)?.let { context.sharePlainText(reportTitle, it) }
            },
            onSharePdf = {
                viewModel.reportText(reportTitle)?.let { text ->
                    val file = File(context.cacheDir, "faraid-report.pdf")
                    PdfReportBuilder().write(file, text)
                    context.sharePdf(reportTitle, file)
                }
            },
            onSave = { label -> viewModel.onAction(CalculatorAction.Save(label)) },
            onDismissMessage = { viewModel.onAction(CalculatorAction.DismissMessage) },
            onStartOver = {
                viewModel.onAction(CalculatorAction.StartOver)
                navController.popBackStack(Routes.CALCULATOR, inclusive = false)
            },
        )
    }
}

@Composable
private fun SavedResultRoute(onBack: () -> Unit, viewModel: SavedResultViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val reportTitle = state.label.ifBlank { stringResource(FeatureR.string.default_report_title) }
    when {
        state.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        state.missing -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(FeatureR.string.saved_missing), style = MaterialTheme.typography.bodyMedium)
        }
        else -> ResultsScreen(
            result = state.result,
            showTrace = state.showTrace,
            engineFailure = null,
            saveMessage = null,
            isSaving = false,
            isReadOnly = true,
            documentTitle = state.label,
            suggestedSaveLabel = state.label,
            onBack = onBack,
            onShareText = {
                viewModel.reportText()?.let { context.sharePlainText(reportTitle, it) }
            },
            onSharePdf = {
                viewModel.reportText()?.let { text ->
                    val file = File(context.cacheDir, "faraid-report.pdf")
                    PdfReportBuilder().write(file, text)
                    context.sharePdf(reportTitle, file)
                }
            },
            onSave = {},
            onDismissMessage = {},
        )
    }
}

internal fun Context.sharePlainText(title: String, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    startActivity(Intent.createChooser(intent, title))
}

internal fun Context.sharePdf(title: String, file: File) {
    val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_STREAM, uri)
        clipData = ClipData.newRawUri(title, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    startActivity(Intent.createChooser(intent, title))
}
