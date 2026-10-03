package com.yonababy.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.yonababy.app.ui.AppViewModel
import com.yonababy.app.ui.Clay
import com.yonababy.app.ui.Cream
import com.yonababy.app.ui.DateScreen
import com.yonababy.app.ui.GuestScreen
import com.yonababy.app.ui.HomeScreen
import com.yonababy.app.ui.Route
import com.yonababy.app.ui.WeekScreen
import com.yonababy.app.ui.WelcomeScreen
import com.yonababy.app.ui.YonababyTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val model: AppViewModel = hiltViewModel()
            val state by model.state.collectAsState()
            YonababyTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Cream) {
                    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
                        when (state.route) {
                            Route.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center), color = Clay)
                            Route.Welcome, Route.Held -> WelcomeScreen(
                                state,
                                onStartGuest = model::openGuest,
                                onRetry = model::retrySession,
                                onAskRelease = model::askRelease,
                                onRelease = model::releaseSession,
                                onCancelRelease = model::cancelRelease,
                            )
                            Route.Guest -> GuestScreen(state, onBack = model::backToWelcome, onContinue = model::continueAsGuest)
                            Route.Date -> DateScreen(state, onSave = model::saveDate)
                            Route.Home -> HomeScreen(
                                state,
                                onOpenWeek = model::openWeek,
                                onEditDate = model::openDate,
                                onRelease = model::releaseSession,
                            )
                            is Route.Week -> WeekScreen(
                                state,
                                onBack = model::openHome,
                                onPrevious = { model.changeWeek((state.route as Route.Week).week - 1) },
                                onNext = { model.changeWeek((state.route as Route.Week).week + 1) },
                                onRetry = model::retryWeek,
                            )
                        }
                    }
                }
            }
        }
    }
}
