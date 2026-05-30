package com.example.iris.features.search_images.model

import app.cash.turbine.test
import com.example.iris.entities.image.api.ImageEntity
import com.example.iris.entities.image.api.ImageRepository
import com.example.iris.shared.ml.ClipJniBridge
import android.util.Log
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private lateinit var clipBridge: ClipJniBridge
    private lateinit var imageRepository: ImageRepository

    private val allImagesFlow = MutableStateFlow<List<ImageEntity>>(emptyList())

    @Before
    fun setUp() {
        mockkStatic(Log::class)
        every { Log.i(any(), any()) } returns 0
        every { Log.w(any(), any<String>()) } returns 0
        every { Log.d(any(), any()) } returns 0
        every { Log.e(any(), any()) } returns 0

        clipBridge = mockk(relaxed = true)
        imageRepository = mockk(relaxed = true)

        Dispatchers.setMain(testDispatcher)
        every { imageRepository.getAll() } returns allImagesFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        unmockkStatic(Log::class)
    }

    @Test
    fun testInitialStateHasEmptyQueryAndNoResults() = runTest(testDispatcher) {
        val viewModel = SearchViewModel(clipBridge, imageRepository)
        viewModel.uiState.test {
            val state = awaitItem()
            assertEquals("", state.query)
            assertTrue(state.results.isEmpty())
            assertFalse(state.isSearching)
        }
    }

    @Test
    fun testReactiveFlowPopulatesEmptyQueryResults() = runTest(testDispatcher) {
        val viewModel = SearchViewModel(clipBridge, imageRepository)
        viewModel.uiState.test {
            // Initial state
            var state = awaitItem()
            assertTrue(state.results.isEmpty())

            // Emit items in database
            val dummyEntity = ImageEntity(id = 1, filePath = "path1", fileName = "img1.jpg")
            allImagesFlow.value = listOf(dummyEntity)

            // Should collect and display
            state = awaitItem()
            assertEquals(1, state.results.size)
            assertEquals("img1.jpg", state.results[0].image.fileName)
            assertEquals(100, state.results[0].matchPercent)
        }
    }

    @Test
    fun testSearchExecutionWithMatchingVectors() = runTest(testDispatcher) {
        val mockEmbedding = floatArrayOf(0.1f, 0.2f)
        val dummyEntity = ImageEntity(id = 1, filePath = "path1", fileName = "img1.jpg", embedding = floatArrayOf(0.1f, 0.2f))

        coEvery { clipBridge.extractTextEmbedding("test query") } returns mockEmbedding
        coEvery { imageRepository.searchSimilar(mockEmbedding, any()) } returns listOf(dummyEntity to 1.0f)

        val viewModel = SearchViewModel(clipBridge, imageRepository)

        viewModel.uiState.test {
            var state = awaitItem() // initial
            assertEquals("", state.query)

            // Trigger event INSIDE the test block
            viewModel.onEvent(SearchEvent.UpdateQuery("test query"))

            state = awaitItem() // query updated
            assertEquals("test query", state.query)

            // Under debounce we wait and advance the virtual clock
            testDispatcher.scheduler.advanceTimeBy(400) // advance past 350ms debounce

            state = awaitItem() // isSearching = true
            assertTrue(state.isSearching)

            state = awaitItem() // search finished with results
            assertEquals("test query", state.query)
            assertEquals(1, state.results.size)
            assertEquals(100, state.results[0].matchPercent)
            assertFalse(state.isSearching)
        }
    }
}
