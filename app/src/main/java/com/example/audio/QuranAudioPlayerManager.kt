package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import com.example.core.model.AudioPlayerState
import com.example.core.model.AudioRepeatMode
import com.example.core.model.AyahItem
import com.example.core.model.ReciterOption
import com.example.core.model.SurahInfo
import com.example.core.util.ConnectivityObserver
import com.example.data.repository.QuranRepository
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class QuranAudioPlayerManager(
    private val quranRepository: QuranRepository,
    context: Context? = null,
    private val connectivityObserver: ConnectivityObserver? = null
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioCacheRoot: File? = context?.applicationContext?.let {
        File(it.filesDir, "quran_audio")
    }

    private var mediaPlayer: MediaPlayer? = null
    private var progressJob: Job? = null
    private var cacheJob: Job? = null
    private var currentSurah: SurahInfo? = null
    private var currentAyahs: List<AyahItem> = emptyList()
    private var playbackToken: Long = 0L

    private var autoAdvanceEnabled: Boolean = true

    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    fun setAutoAdvance(enabled: Boolean) {
        autoAdvanceEnabled = enabled
    }

    fun playAyah(
        surah: SurahInfo,
        ayahs: List<AyahItem>,
        ayahNumber: Int,
        reciter: ReciterOption = _state.value.reciter,
        speed: Float = _state.value.playbackSpeed
    ) {
        val current = _state.value
        if (
            current.isActive &&
            current.surahNumber == surah.number &&
            current.currentAyahNumber == ayahNumber &&
            current.reciter == reciter &&
            current.errorMessage == null
        ) {
            togglePlayPause()
            return
        }

        currentSurah = surah
        currentAyahs = ayahs.sortedBy { it.ayahNumber }
        val target = currentAyahs.firstOrNull { it.ayahNumber == ayahNumber } ?: return

        val keepRange = current.surahNumber == surah.number &&
            current.hasActiveRange &&
            target.ayahNumber in current.rangeStartAyah..current.rangeEndAyah

        _state.update {
            it.copy(
                isActive = true,
                isPlaying = false,
                isBuffering = true,
                surahNumber = surah.number,
                surahNameLatin = surah.nameLatin,
                currentAyahNumber = target.ayahNumber,
                totalAyahsInSurah = surah.versesCount,
                currentPositionMs = 0,
                durationMs = 0,
                reciter = reciter,
                playbackSpeed = speed,
                errorMessage = null,
                rangeStartAyah = if (keepRange) current.rangeStartAyah else 0,
                rangeEndAyah = if (keepRange) current.rangeEndAyah else 0,
                repeatMode = if (!keepRange && it.repeatMode == AudioRepeatMode.REPEAT_RANGE) {
                    AudioRepeatMode.NONE
                } else {
                    it.repeatMode
                }
            )
        }

        startStreaming(
            globalAyahNumber = target.globalAyahNumber,
            reciter = reciter,
            bitrate = 128,
            speed = speed
        )
    }

    fun playAyahRange(
        surah: SurahInfo,
        ayahs: List<AyahItem>,
        startAyah: Int,
        endAyah: Int,
        reciter: ReciterOption = _state.value.reciter,
        speed: Float = _state.value.playbackSpeed
    ) {
        val sorted = ayahs.sortedBy { it.ayahNumber }
        if (sorted.isEmpty()) return
        val minNum = sorted.first().ayahNumber
        val maxNum = sorted.last().ayahNumber
        val safeStart = startAyah.coerceIn(minNum, maxNum)
        val safeEnd = endAyah.coerceIn(safeStart, maxNum)
        currentSurah = surah
        currentAyahs = sorted
        val target = sorted.firstOrNull { it.ayahNumber >= safeStart } ?: return

        _state.update {
            it.copy(
                isActive = true,
                isPlaying = false,
                isBuffering = true,
                surahNumber = surah.number,
                surahNameLatin = surah.nameLatin,
                currentAyahNumber = target.ayahNumber,
                totalAyahsInSurah = surah.versesCount,
                currentPositionMs = 0,
                durationMs = 0,
                reciter = reciter,
                repeatMode = AudioRepeatMode.REPEAT_RANGE,
                playbackSpeed = speed,
                errorMessage = null,
                rangeStartAyah = safeStart,
                rangeEndAyah = safeEnd
            )
        }

        startStreaming(
            globalAyahNumber = target.globalAyahNumber,
            reciter = reciter,
            bitrate = 128,
            speed = speed
        )
    }

    fun setRepeatRange(startAyah: Int, endAyah: Int) {
        val total = _state.value.totalAyahsInSurah.coerceAtLeast(1)
        val safeStart = startAyah.coerceIn(1, total)
        val safeEnd = endAyah.coerceIn(safeStart, total)
        _state.update {
            it.copy(
                repeatMode = AudioRepeatMode.REPEAT_RANGE,
                rangeStartAyah = safeStart,
                rangeEndAyah = safeEnd
            )
        }
    }

    fun clearRepeatRange() {
        _state.update {
            it.copy(
                rangeStartAyah = 0,
                rangeEndAyah = 0,
                repeatMode = if (it.repeatMode == AudioRepeatMode.REPEAT_RANGE) {
                    AudioRepeatMode.NONE
                } else {
                    it.repeatMode
                }
            )
        }
    }

    fun togglePlayPause() {
        val player = mediaPlayer ?: run {
            val s = currentSurah
            val ayahNum = _state.value.currentAyahNumber
            if (s != null && currentAyahs.isNotEmpty()) {
                val target = currentAyahs.firstOrNull { it.ayahNumber == ayahNum } ?: return
                _state.update { it.copy(isBuffering = true, errorMessage = null) }
                startStreaming(
                    globalAyahNumber = target.globalAyahNumber,
                    reciter = _state.value.reciter,
                    bitrate = 128,
                    speed = _state.value.playbackSpeed
                )
            }
            return
        }

        if (_state.value.isBuffering) return

        if (player.isPlaying) {
            player.pause()
            stopProgressTicker()
            _state.update { it.copy(isPlaying = false) }
        } else {
            applySpeedToPlayer(player, _state.value.playbackSpeed)
            player.start()
            _state.update { it.copy(isPlaying = true) }
            startProgressTicker()
        }
    }

    fun nextAyah() {
        val currentState = _state.value
        val currentNum = currentState.currentAyahNumber
        val surah = currentSurah
        if (currentState.repeatMode == AudioRepeatMode.REPEAT_RANGE && currentState.hasActiveRange && surah != null) {
            val nextInRange = currentAyahs.firstOrNull {
                it.ayahNumber > currentNum && it.ayahNumber <= currentState.rangeEndAyah
            } ?: currentAyahs.firstOrNull { it.ayahNumber >= currentState.rangeStartAyah }
            if (nextInRange != null) {
                playAyah(
                    surah = surah,
                    ayahs = currentAyahs,
                    ayahNumber = nextInRange.ayahNumber,
                    reciter = currentState.reciter,
                    speed = currentState.playbackSpeed
                )
            }
            return
        }

        val next = currentAyahs.firstOrNull { it.ayahNumber > currentNum }
        if (next != null && surah != null) {
            playAyah(
                surah = surah,
                ayahs = currentAyahs,
                ayahNumber = next.ayahNumber,
                reciter = currentState.reciter,
                speed = currentState.playbackSpeed
            )
        } else if (currentState.repeatMode == AudioRepeatMode.REPEAT_SURAH && surah != null && currentAyahs.isNotEmpty()) {
            playAyah(
                surah = surah,
                ayahs = currentAyahs,
                ayahNumber = currentAyahs.first().ayahNumber,
                reciter = currentState.reciter,
                speed = currentState.playbackSpeed
            )
        } else {
            nextSurah()
        }
    }

    fun previousAyah() {
        val currentState = _state.value
        val currentNum = currentState.currentAyahNumber
        val prev = currentAyahs.lastOrNull { it.ayahNumber < currentNum }
        val surah = currentSurah
        if (prev != null && surah != null) {
            playAyah(
                surah = surah,
                ayahs = currentAyahs,
                ayahNumber = prev.ayahNumber,
                reciter = currentState.reciter,
                speed = currentState.playbackSpeed
            )
        }
    }

    fun nextSurah() {
        val currentSurahNum = _state.value.surahNumber
        if (currentSurahNum !in 1..113) {
            stop()
            return
        }
        val nextSurahNum = currentSurahNum + 1
        scope.launch {
            _state.update { it.copy(isBuffering = true, errorMessage = null) }
            val surahInfo = quranRepository.getSurahInfo(nextSurahNum)
            val ayahsResult = quranRepository.ensureSurahAyahsLoaded(nextSurahNum)
            val ayahs = ayahsResult.getOrNull().orEmpty()
            if (surahInfo != null && ayahs.isNotEmpty()) {
                playAyah(
                    surah = surahInfo,
                    ayahs = ayahs,
                    ayahNumber = ayahs.first().ayahNumber,
                    reciter = _state.value.reciter,
                    speed = _state.value.playbackSpeed
                )
            } else {
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "Gagal memuat surah berikutnya"
                    )
                }
            }
        }
    }

    fun cycleRepeatMode() {
        val current = _state.value
        val next = when (current.repeatMode) {
            AudioRepeatMode.NONE -> AudioRepeatMode.REPEAT_ONE_AYAH
            AudioRepeatMode.REPEAT_ONE_AYAH -> AudioRepeatMode.REPEAT_SURAH
            AudioRepeatMode.REPEAT_SURAH -> if (current.hasActiveRange) AudioRepeatMode.REPEAT_RANGE else AudioRepeatMode.NONE
            AudioRepeatMode.REPEAT_RANGE -> AudioRepeatMode.NONE
        }
        _state.update { it.copy(repeatMode = next) }
    }

    fun cyclePlaybackSpeed() {
        val next = when (_state.value.playbackSpeed) {
            0.75f -> 1.0f
            1.0f -> 1.25f
            1.25f -> 1.5f
            else -> 0.75f
        }
        setPlaybackSpeed(next)
    }

    fun setPlaybackSpeed(speed: Float) {
        _state.update { it.copy(playbackSpeed = speed) }
        mediaPlayer?.let { player ->
            if (!_state.value.isBuffering) {
                applySpeedToPlayer(player, speed)
            }
        }
    }

    fun setReciter(reciter: ReciterOption) {
        if (_state.value.reciter == reciter) return
        val wasActive = _state.value.isActive
        _state.update { it.copy(reciter = reciter) }
        val surah = currentSurah
        val currentNum = _state.value.currentAyahNumber
        if (wasActive && surah != null && currentAyahs.isNotEmpty()) {
            val target = currentAyahs.firstOrNull { it.ayahNumber == currentNum } ?: return
            _state.update { it.copy(isBuffering = true, isPlaying = false, errorMessage = null) }
            startStreaming(
                globalAyahNumber = target.globalAyahNumber,
                reciter = reciter,
                bitrate = 128,
                speed = _state.value.playbackSpeed
            )
        }
    }

    fun seekTo(positionMs: Int) {
        val player = mediaPlayer ?: return
        if (_state.value.isBuffering) return
        val clamped = positionMs.coerceIn(0, _state.value.durationMs.coerceAtLeast(0))
        runCatching {
            player.seekTo(clamped)
            _state.update { it.copy(currentPositionMs = clamped) }
        }
    }

    fun stop() {
        playbackToken++
        releasePlayer()
        currentSurah = null
        currentAyahs = emptyList()
        _state.update {
            AudioPlayerState(
                reciter = it.reciter,
                repeatMode = if (it.repeatMode == AudioRepeatMode.REPEAT_RANGE) AudioRepeatMode.NONE else it.repeatMode,
                playbackSpeed = it.playbackSpeed
            )
        }
    }

    private fun startStreaming(
        globalAyahNumber: Int,
        reciter: ReciterOption,
        bitrate: Int,
        speed: Float
    ) {
        val token = ++playbackToken
        releasePlayer()

        val localCacheFile = audioCacheFileFor(reciter, globalAyahNumber)
        val hasLocalCache = localCacheFile != null && localCacheFile.exists() && localCacheFile.length() > 1024L

        if (!hasLocalCache && connectivityObserver?.isOnlineNow() == false) {
            _state.update {
                it.copy(
                    isBuffering = false,
                    isPlaying = false,
                    errorMessage = "Mode offline — audio ayat ini belum tersimpan di perangkat."
                )
            }
            return
        }

        val url = "https://cdn.islamic.network/quran/audio/$bitrate/${reciter.id}/$globalAyahNumber.mp3"
        val dataSource = if (hasLocalCache) localCacheFile!!.absolutePath else url

        val player = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setOnPreparedListener { prepared ->
                if (token != playbackToken) {
                    prepared.release()
                    return@setOnPreparedListener
                }
                applySpeedToPlayer(prepared, speed)
                prepared.start()
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = true,
                        durationMs = prepared.duration.coerceAtLeast(0),
                        currentPositionMs = 0,
                        errorMessage = null
                    )
                }
                startProgressTicker()
                if (!hasLocalCache && localCacheFile != null) {
                    cacheAudioInBackground(url, localCacheFile)
                }
            }
            setOnCompletionListener {
                if (token != playbackToken) return@setOnCompletionListener
                handleAyahCompleted()
            }
            setOnErrorListener { _, _, _ ->
                if (token != playbackToken) return@setOnErrorListener true
                if (hasLocalCache) {
                    // Corrupted local file: remove and retry streaming if online
                    localCacheFile?.delete()
                    if (connectivityObserver?.isOnlineNow() != false) {
                        startStreaming(
                            globalAyahNumber = globalAyahNumber,
                            reciter = reciter,
                            bitrate = bitrate,
                            speed = speed
                        )
                        return@setOnErrorListener true
                    }
                }
                if (bitrate == 128 && connectivityObserver?.isOnlineNow() != false) {
                    startStreaming(
                        globalAyahNumber = globalAyahNumber,
                        reciter = reciter,
                        bitrate = 64,
                        speed = speed
                    )
                } else {
                    stopProgressTicker()
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            isPlaying = false,
                            errorMessage = if (connectivityObserver?.isOnlineNow() == false) {
                                "Mode offline — audio tidak tersedia secara lokal."
                            } else {
                                "Audio tidak dapat diputar. Periksa koneksi internet Anda."
                            }
                        )
                    }
                }
                true
            }
        }

        mediaPlayer = player
        runCatching {
            player.setDataSource(dataSource)
            player.prepareAsync()
        }.onFailure {
            if (token == playbackToken) {
                releasePlayer()
                _state.update {
                    it.copy(
                        isBuffering = false,
                        isPlaying = false,
                        errorMessage = "Gagal menyiapkan sumber audio."
                    )
                }
            }
        }
    }

    private fun audioCacheFileFor(reciter: ReciterOption, globalAyahNumber: Int): File? {
        val root = audioCacheRoot ?: return null
        val safeReciterDir = File(root, reciter.id.replace(Regex("[^a-zA-Z0-9._-]"), "_"))
        return File(safeReciterDir, "$globalAyahNumber.mp3")
    }

    private fun cacheAudioInBackground(url: String, targetFile: File) {
        cacheJob?.cancel()
        cacheJob = scope.launch(Dispatchers.IO) {
            runCatching {
                targetFile.parentFile?.mkdirs()
                val tmp = File(targetFile.parentFile, "${targetFile.name}.tmp")
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 20_000
                }
                try {
                    if (conn.responseCode in 200..299) {
                        conn.inputStream.use { input ->
                            tmp.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                        if (tmp.length() > 1024L) {
                            tmp.renameTo(targetFile)
                        } else {
                            tmp.delete()
                        }
                    }
                } finally {
                    conn.disconnect()
                }
            }
        }
    }

    fun inspectSurahAudioStatus(
        surahNumber: Int,
        ayahs: List<AyahItem>,
        reciter: ReciterOption = _state.value.reciter
    ): com.example.core.model.SurahAudioDownloadStatus {
        var count = 0
        var totalBytes = 0L
        ayahs.forEach { ayah ->
            val file = audioCacheFileFor(reciter, ayah.globalAyahNumber)
            if (file != null && file.exists() && file.length() > 1024L) {
                count++
                totalBytes += file.length()
            }
        }
        return com.example.core.model.SurahAudioDownloadStatus(
            surahNumber = surahNumber,
            reciter = reciter,
            cachedAyahAudioCount = count,
            totalAyahCount = ayahs.size,
            actualSizeBytes = totalBytes
        )
    }

    suspend fun downloadSurahAudio(
        ayahs: List<AyahItem>,
        reciter: ReciterOption = _state.value.reciter,
        onProgress: (completed: Int, total: Int) -> Unit = { _, _ -> }
    ): Result<Int> = kotlinx.coroutines.withContext(Dispatchers.IO) {
        if (connectivityObserver?.isOnlineNow() == false) {
            return@withContext Result.failure(IllegalStateException("Mode offline — tidak dapat mengunduh audio."))
        }
        if (ayahs.isEmpty()) {
            return@withContext Result.failure(IllegalStateException("Data ayat surah belum tersedia."))
        }
        val root = audioCacheRoot
            ?: return@withContext Result.failure(IllegalStateException("Direktori penyimpanan audio tidak tersedia."))
        root.mkdirs()

        var downloaded = 0
        val total = ayahs.size
        for ((index, ayah) in ayahs.sortedBy { it.ayahNumber }.withIndex()) {
            val target = audioCacheFileFor(reciter, ayah.globalAyahNumber) ?: continue
            if (target.exists() && target.length() > 1024L) {
                downloaded++
                onProgress(index + 1, total)
                continue
            }
            val success = downloadSingleAudioFile(reciter, ayah.globalAyahNumber, target)
            if (!success) {
                return@withContext Result.failure(
                    IllegalStateException("Unduhan audio terhenti pada ayat ${ayah.ayahNumber}. File yang selesai tetap tersimpan.")
                )
            }
            downloaded++
            onProgress(index + 1, total)
        }
        Result.success(downloaded)
    }

    fun deleteSurahAudio(
        ayahs: List<AyahItem>,
        reciter: ReciterOption = _state.value.reciter
    ): Long {
        var freed = 0L
        ayahs.forEach { ayah ->
            val file = audioCacheFileFor(reciter, ayah.globalAyahNumber)
            if (file != null && file.exists()) {
                val len = file.length()
                if (file.delete()) {
                    freed += len
                }
            }
        }
        return freed
    }

    private fun downloadSingleAudioFile(
        reciter: ReciterOption,
        globalAyahNumber: Int,
        targetFile: File
    ): Boolean {
        for (bitrate in listOf(128, 64)) {
            val url = "https://cdn.islamic.network/quran/audio/$bitrate/${reciter.id}/$globalAyahNumber.mp3"
            val ok = runCatching {
                targetFile.parentFile?.mkdirs()
                val tmp = File(targetFile.parentFile, "${targetFile.name}.tmp")
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10_000
                    readTimeout = 20_000
                }
                try {
                    if (conn.responseCode in 200..299) {
                        conn.inputStream.use { input ->
                            tmp.outputStream().use { output ->
                                input.copyTo(output)
                            }
                        }
                        if (tmp.length() > 1024L) {
                            tmp.renameTo(targetFile)
                            true
                        } else {
                            tmp.delete()
                            false
                        }
                    } else {
                        false
                    }
                } finally {
                    conn.disconnect()
                }
            }.getOrDefault(false)
            if (ok) return true
        }
        return false
    }

    private fun handleAyahCompleted() {
        stopProgressTicker()
        val currentState = _state.value
        val surah = currentSurah
        when (currentState.repeatMode) {
            AudioRepeatMode.REPEAT_ONE_AYAH -> {
                val target = currentAyahs.firstOrNull { it.ayahNumber == currentState.currentAyahNumber }
                if (surah != null && target != null) {
                    startStreaming(
                        globalAyahNumber = target.globalAyahNumber,
                        reciter = currentState.reciter,
                        bitrate = 128,
                        speed = currentState.playbackSpeed
                    )
                }
            }

            AudioRepeatMode.REPEAT_RANGE -> {
                if (surah != null && currentAyahs.isNotEmpty()) {
                    val rangeStart = if (currentState.hasActiveRange) currentState.rangeStartAyah else currentAyahs.first().ayahNumber
                    val rangeEnd = if (currentState.hasActiveRange) currentState.rangeEndAyah else currentAyahs.last().ayahNumber
                    val nextInRange = currentAyahs.firstOrNull {
                        it.ayahNumber > currentState.currentAyahNumber && it.ayahNumber <= rangeEnd
                    } ?: currentAyahs.firstOrNull { it.ayahNumber >= rangeStart }
                    if (nextInRange != null) {
                        _state.update {
                            it.copy(
                                isPlaying = false,
                                isBuffering = true,
                                currentAyahNumber = nextInRange.ayahNumber,
                                currentPositionMs = 0,
                                durationMs = 0,
                                errorMessage = null
                            )
                        }
                        startStreaming(
                            globalAyahNumber = nextInRange.globalAyahNumber,
                            reciter = currentState.reciter,
                            bitrate = 128,
                            speed = currentState.playbackSpeed
                        )
                    } else {
                        _state.update { it.copy(isPlaying = false, currentPositionMs = it.durationMs) }
                    }
                }
            }

            AudioRepeatMode.REPEAT_SURAH -> {
                val next = currentAyahs.firstOrNull { it.ayahNumber > currentState.currentAyahNumber }
                if (next != null && surah != null) {
                    playAyah(
                        surah = surah,
                        ayahs = currentAyahs,
                        ayahNumber = next.ayahNumber,
                        reciter = currentState.reciter,
                        speed = currentState.playbackSpeed
                    )
                } else if (surah != null && currentAyahs.isNotEmpty()) {
                    playAyah(
                        surah = surah,
                        ayahs = currentAyahs,
                        ayahNumber = currentAyahs.first().ayahNumber,
                        reciter = currentState.reciter,
                        speed = currentState.playbackSpeed
                    )
                } else {
                    _state.update { it.copy(isPlaying = false, currentPositionMs = it.durationMs) }
                }
            }

            AudioRepeatMode.NONE -> {
                val next = if (autoAdvanceEnabled) {
                    currentAyahs.firstOrNull { it.ayahNumber > currentState.currentAyahNumber }
                } else {
                    null
                }
                if (next != null && surah != null) {
                    playAyah(
                        surah = surah,
                        ayahs = currentAyahs,
                        ayahNumber = next.ayahNumber,
                        reciter = currentState.reciter,
                        speed = currentState.playbackSpeed
                    )
                } else {
                    _state.update { it.copy(isPlaying = false, currentPositionMs = it.durationMs) }
                }
            }
        }
    }

    private fun applySpeedToPlayer(player: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val wasPlaying = player.isPlaying
                val params = player.playbackParams
                params.speed = speed
                player.playbackParams = params
                if (!wasPlaying && player.isPlaying) {
                    player.pause()
                }
            }
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer
                if (player != null && player.isPlaying) {
                    _state.update {
                        it.copy(
                            currentPositionMs = player.currentPosition.coerceAtLeast(0),
                            durationMs = player.duration.coerceAtLeast(it.durationMs)
                        )
                    }
                }
                delay(250L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun releasePlayer() {
        stopProgressTicker()
        runCatching {
            mediaPlayer?.reset()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }
}
