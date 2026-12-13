package feature.nav.viewmodel

import feature.nav.state.NavIntent
import feature.nav.view.Screen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class NavViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    
    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `test SetCurrentScreen intent updates currentScreen`() = runTest {
        val viewModel = NavViewModel()
        
        assertEquals(null, viewModel.navState.value.currentScreen)
        
        viewModel.sendIntent(NavIntent.SetCurrentScreen(Screen.SettingsScreen))
        testScheduler.advanceUntilIdle()
        
        assertEquals(Screen.SettingsScreen, viewModel.navState.value.currentScreen)
    }
}
