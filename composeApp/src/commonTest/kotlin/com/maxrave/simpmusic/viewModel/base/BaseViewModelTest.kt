package com.maxrave.simpmusic.viewModel.base

import com.maxrave.domain.data.entities.NewFormatEntity
import com.maxrave.domain.data.entities.SongEntity
import com.maxrave.domain.data.model.browse.album.Track
import com.maxrave.domain.data.model.mediaService.SponsorSkipSegments
import com.maxrave.domain.data.player.GenericCommandButton
import com.maxrave.domain.data.player.GenericMediaItem
import com.maxrave.domain.data.player.PlayerError
import com.maxrave.domain.mediaservice.handler.ControlState
import com.maxrave.domain.mediaservice.handler.MediaPlayerHandler
import com.maxrave.domain.mediaservice.handler.NowPlayingTrackState
import com.maxrave.domain.mediaservice.handler.PlayerEvent
import com.maxrave.domain.mediaservice.handler.QueueData
import com.maxrave.domain.mediaservice.handler.RepeatState
import com.maxrave.domain.mediaservice.handler.SimpleMediaState
import com.maxrave.domain.mediaservice.handler.SleepTimerState
import com.maxrave.domain.mediaservice.handler.ToastType
import com.maxrave.domain.mediaservice.player.MediaPlayerInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FakeMediaPlayerHandler : MediaPlayerHandler {
    var resetCalled = false
    var queueDataSet: QueueData.Data? = null
    var loadMediaItemCalled = false
    var loadMediaItemTrack: Any? = null
    var loadMediaItemType: String? = null
    var loadMediaItemIndex: Int? = null
    var shufflePlaylistCalled = false
    var shufflePlaylistIndex: Int = -1

    override val player: MediaPlayerInterface
        get() = throw NotImplementedError()
    override val simpleMediaState: StateFlow<SimpleMediaState> = MutableStateFlow(SimpleMediaState.Initial)
    override val nowPlaying: StateFlow<GenericMediaItem?> = MutableStateFlow(null)
    override val queueData: StateFlow<QueueData?> = MutableStateFlow(null)
    override val controlState: MutableStateFlow<ControlState> = MutableStateFlow(ControlState(false, false, RepeatState.None, false, false, false, false, 1f))
    override val nowPlayingState: MutableStateFlow<NowPlayingTrackState> = MutableStateFlow(NowPlayingTrackState.initial())
    override val sleepTimerState: StateFlow<SleepTimerState> = MutableStateFlow(SleepTimerState(false, 0))
    override val skipSegments: StateFlow<List<SponsorSkipSegments>?> = MutableStateFlow(null)
    override val format: StateFlow<NewFormatEntity?> = MutableStateFlow(null)
    override val currentSongIndex: StateFlow<Int> = MutableStateFlow(0)

    override var onUpdateNotification: (List<GenericCommandButton>) -> Unit = {}
    override var pushPlayerError: (PlayerError) -> Unit = {}
    override var showToast: (ToastType) -> Unit = {}

    override suspend fun onPlayerEvent(playerEvent: PlayerEvent) {}
    override fun toggleRadio() {}
    override fun toggleLike() {}
    override fun like(liked: Boolean) {}
    override fun resetSongAndQueue() {}
    override fun sleepStart(minutes: Int) {}
    override fun sleepStop() {}
    override fun removeMediaItem(position: Int) {}
    override fun addMediaItem(mediaItem: GenericMediaItem, playWhenReady: Boolean) {}
    override fun clearMediaItems() {}
    override fun addMediaItemList(mediaItemList: List<GenericMediaItem>) {}
    override fun playMediaItemInMediaSource(index: Int) {}
    override fun currentSongIndex(): Int = 0
    override fun currentOrderIndex(): Int = 0
    override suspend fun swap(from: Int, to: Int) {}
    override fun resetCrossfade() {}

    override fun shufflePlaylist(randomTrackIndex: Int) {
        shufflePlaylistCalled = true
        shufflePlaylistIndex = randomTrackIndex
    }

    override fun loadMore() {}
    override fun getRelated(videoId: String) {}

    override fun setQueueData(queueData: QueueData.Data) {
        queueDataSet = queueData
    }

    override fun getCurrentMediaItem(): GenericMediaItem? = null
    override suspend fun moveItemUp(position: Int) {}
    override suspend fun moveItemDown(position: Int) {}
    override fun addFirstMediaItemToIndex(mediaItem: GenericMediaItem?, index: Int) {}

    override fun reset() {
        resetCalled = true
    }

    override suspend fun load(downloaded: Int, index: Int?) {}
    override suspend fun loadMoreCatalog(listTrack: ArrayList<Track>, isAddToQueue: Boolean) {}
    override suspend fun updateCatalog(downloaded: Int, index: Int?): Boolean = false
    override fun addQueueToPlayer() {}
    override fun loadPlaylistOrAlbum(index: Int?) {}
    override fun setCurrentSongIndex(index: Int) {}
    override suspend fun playNext(track: Track) {}

    override suspend fun <T> loadMediaItem(anyTrack: T, type: String, index: Int?) {
        loadMediaItemCalled = true
        loadMediaItemTrack = anyTrack
        loadMediaItemType = type
        loadMediaItemIndex = index
    }

    override fun getPlayerDuration(): Long = 0
    override fun getProgress(): Long = 0
    override fun startProgressUpdate() {}
    override fun stopProgressUpdate() {}
    override fun startBufferedUpdate() {}
    override fun stopBufferedUpdate() {}
    override fun mayBeNormalizeVolume() {}
    override fun mayBeSaveRecentSong(runBlocking: Boolean) {}
    override fun mayBeSavePlaybackState() {}
    override fun mayBeRestoreQueue() {}
    override fun shouldReleaseOnTaskRemoved(): Boolean = false
    override fun release() {}
}

class TestBaseViewModel : BaseViewModel() {
    fun getMediaPlayerHandler(): MediaPlayerHandler = mediaPlayerHandler
}

class BaseViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @OptIn(ExperimentalCoroutinesApi::class)
    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        startKoin {
            modules(module {
                single<MediaPlayerHandler> { FakeMediaPlayerHandler() }
            })
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
        stopKoin()
    }

    @Test
    fun testSetQueueData() = runTest {
        val viewModel = TestBaseViewModel()
        val queueData = QueueData.Data()

        viewModel.setQueueData(queueData)

        val fakeHandler = viewModel.getMediaPlayerHandler() as FakeMediaPlayerHandler
        assertTrue(fakeHandler.resetCalled, "MediaPlayerHandler.reset() should be called")
        assertEquals(queueData, fakeHandler.queueDataSet, "MediaPlayerHandler.setQueueData() should be called with correct data")
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun testLoadMediaItem() = runTest {
        val viewModel = TestBaseViewModel()
        val track = "test_track"
        val type = "test_type"
        val index = 5

        viewModel.loadMediaItem(track, type, index)
        advanceUntilIdle() // let the coroutine run

        val fakeHandler = viewModel.getMediaPlayerHandler() as FakeMediaPlayerHandler
        assertTrue(fakeHandler.loadMediaItemCalled, "MediaPlayerHandler.loadMediaItem() should be called")
        assertEquals(track, fakeHandler.loadMediaItemTrack)
        assertEquals(type, fakeHandler.loadMediaItemType)
        assertEquals(index, fakeHandler.loadMediaItemIndex)
    }

    @Test
    fun testShufflePlaylist() = runTest {
        val viewModel = TestBaseViewModel()
        val firstPlayIndex = 3

        viewModel.shufflePlaylist(firstPlayIndex)

        val fakeHandler = viewModel.getMediaPlayerHandler() as FakeMediaPlayerHandler
        assertTrue(fakeHandler.shufflePlaylistCalled, "MediaPlayerHandler.shufflePlaylist() should be called")
        assertEquals(firstPlayIndex, fakeHandler.shufflePlaylistIndex)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun testGetNowPlayingVideoId_Playing() = runTest {
        val fakeHandler = FakeMediaPlayerHandler()
        stopKoin()
        startKoin {
            modules(module {
                single<MediaPlayerHandler> { fakeHandler }
            })
        }

        val viewModel = TestBaseViewModel()

        val songEntity = SongEntity(videoId = "vid_123", title = "Test Song", artists = emptyList(), album = null, duration = null, formatInfo = null)
        val playingState = NowPlayingTrackState(GenericMediaItem.EMPTY, null, songEntity)
        val playingControlState = ControlState(isPlaying = true, isShuffle = false, repeatState = RepeatState.None, isLiked = false, isNextAvailable = false, isPreviousAvailable = false, isCrossfading = false, volume = 1f)

        fakeHandler.nowPlayingState.value = playingState
        fakeHandler.controlState.value = playingControlState
        advanceUntilIdle() // let the collect run

        assertEquals("vid_123", viewModel.nowPlayingVideoId.value)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun testGetNowPlayingVideoId_NotPlaying() = runTest {
        val fakeHandler = FakeMediaPlayerHandler()
        stopKoin()
        startKoin {
            modules(module {
                single<MediaPlayerHandler> { fakeHandler }
            })
        }

        val viewModel = TestBaseViewModel()

        val songEntity = SongEntity(videoId = "vid_123", title = "Test Song", artists = emptyList(), album = null, duration = null, formatInfo = null)
        val playingState = NowPlayingTrackState(GenericMediaItem.EMPTY, null, songEntity)
        val notPlayingControlState = ControlState(isPlaying = false, isShuffle = false, repeatState = RepeatState.None, isLiked = false, isNextAvailable = false, isPreviousAvailable = false, isCrossfading = false, volume = 1f)

        fakeHandler.nowPlayingState.value = playingState
        fakeHandler.controlState.value = notPlayingControlState
        advanceUntilIdle() // let the collect run

        assertEquals("", viewModel.nowPlayingVideoId.value)
    }
}
