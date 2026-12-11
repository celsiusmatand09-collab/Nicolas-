package com.example.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.model.AudioFile
import com.example.data.model.LiturgicalReading
import com.example.data.model.Partition
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Generates real PDF files locally for Demo partitions/readings or downloads remote PDFs from
 * Supabase Storage signed URLs, renders pages with Android PdfRenderer, and exports/shares safely.
 */
object LiturgicalPdfHelper {

    private val httpClient by lazy { OkHttpClient() }

    suspend fun preparePartitionPdfFile(
        context: Context,
        partition: Partition,
        resolvedUrl: String?
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val safeName = (partition.pdfFileName ?: "${partition.title}.pdf")
                .replace(Regex("[^A-Za-z0-9._-]"), "_")
            val targetFile = File(dir, safeName)

            when {
                resolvedUrl != null && resolvedUrl.startsWith("http") -> {
                    val req = Request.Builder().url(resolvedUrl).build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) error("Téléchargement impossible (${resp.code})")
                        resp.body?.byteStream()?.use { input ->
                            FileOutputStream(targetFile).use { output -> input.copyTo(output) }
                        } ?: error("Fichier PDF vide.")
                    }
                }
                resolvedUrl != null && resolvedUrl.startsWith("content://") -> {
                    context.contentResolver.openInputStream(Uri.parse(resolvedUrl))?.use { input ->
                        FileOutputStream(targetFile).use { output -> input.copyTo(output) }
                    } ?: error("Impossible de lire le PDF importé.")
                }
                else -> {
                    generateSacredPartitionPdf(targetFile, partition)
                }
            }
            targetFile
        }
    }

    suspend fun prepareReadingPdfFile(
        context: Context,
        reading: LiturgicalReading,
        resolvedUrl: String?
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "docs").apply { mkdirs() }
            val safeName = "Liturgie_${reading.celebrationDate}.pdf".replace(" ", "_")
            val targetFile = File(dir, safeName)

            when {
                resolvedUrl != null && resolvedUrl.startsWith("http") -> {
                    val req = Request.Builder().url(resolvedUrl).build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) error("Téléchargement impossible (${resp.code})")
                        resp.body?.byteStream()?.use { input ->
                            FileOutputStream(targetFile).use { output -> input.copyTo(output) }
                        } ?: error("Document PDF vide.")
                    }
                }
                resolvedUrl != null && resolvedUrl.startsWith("content://") -> {
                    context.contentResolver.openInputStream(Uri.parse(resolvedUrl))?.use { input ->
                        FileOutputStream(targetFile).use { output -> input.copyTo(output) }
                    } ?: error("Impossible d'ouvrir le document importé.")
                }
                else -> {
                    generateLiturgicalSheetPdf(targetFile, reading)
                }
            }
            targetFile
        }
    }

    fun savePdfToDownloads(context: Context, sourceFile: File): Result<String> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, sourceFile.name)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/ChoraleSaintNicolas")
            }
            val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Impossible de créer le fichier dans Téléchargements.")
            context.contentResolver.openOutputStream(uri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            }
            "Enregistré dans Téléchargements/ChoraleSaintNicolas/${sourceFile.name}"
        } else {
            val outDir = File(context.filesDir, "downloads").apply { mkdirs() }
            val dest = File(outDir, sourceFile.name)
            sourceFile.copyTo(dest, overwrite = true)
            "Enregistré : ${dest.name}"
        }
    }

    fun sharePdfFile(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Partager / Ouvrir le PDF"))
    }

    suspend fun renderPdfPages(file: File): List<Bitmap> = withContext(Dispatchers.IO) {
        val bitmaps = mutableListOf<Bitmap>()
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                for (i in 0 until renderer.pageCount) {
                    renderer.openPage(i).use { page ->
                        val scale = 2
                        val bmp = Bitmap.createBitmap(
                            page.width * scale,
                            page.height * scale,
                            Bitmap.Config.ARGB_8888
                        )
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmaps.add(bmp)
                    }
                }
            }
        }
        bitmaps
    }

    private fun generateSacredPartitionPdf(file: File, partition: Partition) {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        canvas.drawColor(Color.rgb(252, 249, 242))

        val headerPaint = Paint().apply {
            color = Color.rgb(122, 28, 40)
            textSize = 12f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val titlePaint = Paint().apply {
            color = Color.rgb(31, 27, 24)
            textSize = 24f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = Paint().apply {
            color = Color.rgb(97, 88, 82)
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val goldPaint = Paint().apply {
            color = Color.rgb(197, 155, 56)
            strokeWidth = 2f
        }
        val staffPaint = Paint().apply {
            color = Color.rgb(55, 50, 48)
            strokeWidth = 1f
        }
        val notePaint = Paint().apply {
            color = Color.rgb(31, 27, 24)
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        canvas.drawText("CHORALE SAINT NICOLAS • PARTITION DE DÉMONSTRATION", 48f, 52f, headerPaint)
        canvas.drawLine(48f, 64f, 547f, 64f, goldPaint)

        canvas.drawText(partition.title, 48f, 102f, titlePaint)
        canvas.drawText(
            "${partition.composer}  |  ${partition.voiceParts}  |  ${partition.keySignature.ifBlank { "Polyphonie" }}",
            48f,
            128f,
            subPaint
        )
        canvas.drawText(
            "Temps liturgique : ${partition.liturgicalSeason} • Usage : ${partition.liturgicalUsage}",
            48f,
            148f,
            subPaint
        )

        // Draw 4 SATB choral staves for visual score preview
        val voiceLabels = listOf("Soprano", "Alto", "Ténor", "Basse")
        var yBase = 205f
        voiceLabels.forEachIndexed { vIdx, label ->
            canvas.drawText(label, 48f, yBase + 20f, headerPaint)
            for (line in 0..4) {
                val ly = yBase + line * 8f
                canvas.drawLine(112f, ly, 547f, ly, staffPaint)
            }
            // Bar lines
            canvas.drawLine(112f, yBase, 112f, yBase + 32f, staffPaint)
            canvas.drawLine(320f, yBase, 320f, yBase + 32f, staffPaint)
            canvas.drawLine(547f, yBase, 547f, yBase + 32f, staffPaint)

            // Musical notes across measures
            val noteOffsets = listOf(16, 8, 24, 16, 8, 0, 16, 24)
            noteOffsets.forEachIndexed { nIdx, off ->
                val nx = 145f + nIdx * 48f
                val ny = yBase + ((off + vIdx * 4) % 32)
                canvas.drawOval(nx - 5f, ny - 4f, nx + 5f, ny + 4f, notePaint)
                canvas.drawLine(nx + 5f, ny, nx + 5f, ny - 22f, staffPaint)
            }
            yBase += 78f
        }

        // Lyrics block
        canvas.drawText("Texte & incipit :", 48f, 540f, headerPaint)
        val words = partition.lyricsExcerpt.ifBlank { "Alléluia, louez le Seigneur dans son sanctuaire." }.split(" ")
        var lineText = ""
        var textY = 564f
        for (word in words) {
            val candidate = if (lineText.isEmpty()) word else "$lineText $word"
            if (subPaint.measureText(candidate) > 495f) {
                canvas.drawText(lineText, 48f, textY, subPaint)
                textY += 20f
                lineText = word
            } else {
                lineText = candidate
            }
        }
        if (lineText.isNotEmpty()) {
            canvas.drawText(lineText, 48f, textY, subPaint)
        }

        canvas.drawLine(48f, 785f, 547f, 785f, goldPaint)
        canvas.drawText(
            "Document généré localement pour répétition • Chorale Saint Nicolas",
            48f,
            806f,
            subPaint
        )

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
    }

    private fun generateLiturgicalSheetPdf(file: File, reading: LiturgicalReading) {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas
        canvas.drawColor(Color.rgb(252, 249, 242))

        val headerPaint = Paint().apply {
            color = Color.rgb(122, 28, 40)
            textSize = 12f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val titlePaint = Paint().apply {
            color = Color.rgb(31, 27, 24)
            textSize = 21f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(45, 40, 36)
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        canvas.drawText("FEUILLE LITURGIQUE • CHORALE SAINT NICOLAS", 48f, 50f, headerPaint)
        canvas.drawText(reading.celebrationTitle, 48f, 84f, titlePaint)
        canvas.drawText("Date : ${reading.celebrationDate}", 48f, 106f, bodyPaint)

        var y = 142f
        fun drawSection(heading: String, text: String) {
            if (y > 760f) return
            canvas.drawText(heading, 48f, y, headerPaint)
            y += 18f
            var line = ""
            for (word in text.split(" ")) {
                val cand = if (line.isEmpty()) word else "$line $word"
                if (bodyPaint.measureText(cand) > 495f) {
                    canvas.drawText(line, 48f, y, bodyPaint)
                    y += 16f
                    line = word
                    if (y > 780f) break
                } else {
                    line = cand
                }
            }
            if (line.isNotEmpty() && y <= 780f) {
                canvas.drawText(line, 48f, y, bodyPaint)
                y += 24f
            }
        }

        drawSection("Première lecture (${reading.firstReadingRef})", reading.firstReadingText)
        drawSection("Psaume (${reading.psalmRef}) — R/ ${reading.psalmRefrain}", reading.psalmText)
        if (reading.secondReadingRef.isNotBlank()) {
            drawSection("Deuxième lecture (${reading.secondReadingRef})", reading.secondReadingText)
        }
        drawSection("Évangile (${reading.gospelRef})", reading.gospelText)

        doc.finishPage(page)
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
    }
}

data class AudioPlayerState(
    val currentTrack: AudioFile? = null,
    val partitionTitle: String = "",
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val playbackSpeed: Float = 1.0f,
    val error: String? = null
)

class ChoirAudioPlayer(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val _state = MutableStateFlow(AudioPlayerState())
    val state: StateFlow<AudioPlayerState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null

    fun playTrack(track: AudioFile, partitionTitle: String, resolvedUrl: String?) {
        scope.launch {
            _state.value = AudioPlayerState(
                currentTrack = track,
                partitionTitle = partitionTitle,
                isLoading = true,
                playbackSpeed = _state.value.playbackSpeed
            )
            try {
                val sourcePath = withContext(Dispatchers.IO) {
                    when {
                        resolvedUrl != null && resolvedUrl.startsWith("http") -> resolvedUrl
                        resolvedUrl != null && resolvedUrl.startsWith("content://") -> resolvedUrl
                        else -> generateDemoChoralWav(track).absolutePath
                    }
                }
                startMediaPlayer(sourcePath, track, partitionTitle)
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    isPlaying = false,
                    error = e.message ?: "Erreur de lecture audio"
                )
            }
        }
    }

    private fun startMediaPlayer(source: String, track: AudioFile, partitionTitle: String) {
        releasePlayer()
        val player = MediaPlayer()
        mediaPlayer = player

        player.setOnPreparedListener { mp ->
            val speed = _state.value.playbackSpeed
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && speed != 1.0f) {
                runCatching { mp.playbackParams = PlaybackParams().setSpeed(speed) }
            }
            mp.start()
            _state.value = _state.value.copy(
                currentTrack = track,
                partitionTitle = partitionTitle,
                isLoading = false,
                isPlaying = true,
                durationMs = mp.duration.coerceAtLeast(1),
                positionMs = 0,
                error = null
            )
            startProgressTicker()
        }

        player.setOnCompletionListener {
            tickerJob?.cancel()
            _state.value = _state.value.copy(isPlaying = false, positionMs = _state.value.durationMs)
        }

        player.setOnErrorListener { _, _, _ ->
            _state.value = _state.value.copy(
                isLoading = false,
                isPlaying = false,
                error = "Impossible de lire le flux audio."
            )
            true
        }

        if (source.startsWith("content://")) {
            player.setDataSource(context, Uri.parse(source))
        } else {
            player.setDataSource(source)
        }
        player.prepareAsync()
    }

    fun togglePlayPause() {
        val mp = mediaPlayer ?: return
        if (mp.isPlaying) {
            mp.pause()
            _state.value = _state.value.copy(isPlaying = false)
        } else {
            mp.start()
            _state.value = _state.value.copy(isPlaying = true)
            startProgressTicker()
        }
    }

    fun seekTo(positionMs: Int) {
        val mp = mediaPlayer ?: return
        mp.seekTo(positionMs)
        _state.value = _state.value.copy(positionMs = positionMs)
    }

    fun cycleSpeed() {
        val next = when (_state.value.playbackSpeed) {
            1.0f -> 0.75f
            0.75f -> 1.25f
            else -> 1.0f
        }
        _state.value = _state.value.copy(playbackSpeed = next)
        val mp = mediaPlayer
        if (mp != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val wasPlaying = mp.isPlaying
                mp.playbackParams = PlaybackParams().setSpeed(next)
                if (!wasPlaying) mp.pause()
            }
        }
    }

    fun stop() {
        releasePlayer()
        _state.value = AudioPlayerState()
    }

    private fun startProgressTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && mp.isPlaying) {
                    _state.value = _state.value.copy(positionMs = mp.currentPosition)
                }
                delay(250)
            }
        }
    }

    fun releasePlayer() {
        tickerJob?.cancel()
        tickerJob = null
        mediaPlayer?.runCatching {
            if (isPlaying) stop()
            release()
        }
        mediaPlayer = null
    }

    /**
     * Synthesizes a real polyphonic organ/choral practice WAV file in cacheDir so demo tracks
     * produce genuine liturgical harmonies per voice part (Soprano, Alto, Ténor, Basse, Tutti).
     */
    private fun generateDemoChoralWav(track: AudioFile): File {
        val dir = File(context.cacheDir, "audio").apply { mkdirs() }
        val file = File(dir, "${track.id}_${track.voicePart.lowercase()}.wav")
        if (file.exists() && file.length() > 1000) return file

        val sampleRate = 22050
        val durationSec = 12
        val totalSamples = sampleRate * durationSec
        val pcm = ShortArray(totalSamples)

        // Harmonic progression in D minor / F major (sacred choral cadence)
        val chords = listOf(
            doubleArrayOf(293.66, 349.23, 440.00, 587.33), // Dm
            doubleArrayOf(261.63, 329.63, 392.00, 523.25), // C
            doubleArrayOf(233.08, 293.66, 349.23, 466.16), // Bb
            doubleArrayOf(220.00, 277.18, 329.63, 440.00), // A
            doubleArrayOf(293.66, 349.23, 440.00, 587.33), // Dm
            doubleArrayOf(196.00, 293.66, 392.00, 493.88), // G
            doubleArrayOf(220.00, 261.63, 329.63, 440.00), // Am
            doubleArrayOf(293.66, 369.99, 440.00, 587.33)  // D major Picardy third
        )
        val seedOffset = (track.partitionId.hashCode() and 3) * 0.05 + 1.0

        val samplesPerChord = totalSamples / chords.size
        for (i in 0 until totalSamples) {
            val chordIdx = (i / samplesPerChord).coerceAtMost(chords.lastIndex)
            val localPos = (i % samplesPerChord).toDouble() / samplesPerChord
            val env = sin(PI * localPos).coerceAtLeast(0.0) * (0.7 + 0.3 * exp(-localPos * 1.8))
            val t = i.toDouble() / sampleRate
            val chord = chords[chordIdx]

            val signal = when (track.voicePart.lowercase()) {
                "soprano" -> 0.65 * sin(2 * PI * chord[3] * seedOffset * t) +
                    0.2 * sin(2 * PI * chord[2] * seedOffset * t)
                "alto" -> 0.65 * sin(2 * PI * chord[2] * seedOffset * t) +
                    0.2 * sin(2 * PI * chord[1] * seedOffset * t)
                "ténor", "tenor" -> 0.65 * sin(2 * PI * chord[1] * seedOffset * t) +
                    0.2 * sin(2 * PI * chord[0] * seedOffset * t)
                "basse" -> 0.70 * sin(2 * PI * (chord[0] * 0.5) * seedOffset * t) +
                    0.25 * sin(2 * PI * chord[0] * seedOffset * t)
                else -> 0.25 * (
                    sin(2 * PI * chord[0] * seedOffset * t) +
                        sin(2 * PI * chord[1] * seedOffset * t) +
                        sin(2 * PI * chord[2] * seedOffset * t) +
                        sin(2 * PI * chord[3] * seedOffset * t)
                    )
            }
            pcm[i] = (signal * env * 12000.0).toInt().coerceIn(-32767, 32767).toShort()
        }

        writeWav(file, pcm, sampleRate)
        return file
    }

    private fun writeWav(file: File, pcm: ShortArray, sampleRate: Int) {
        val dataSize = pcm.size * 2
        val buffer = ByteBuffer.allocate(44 + dataSize).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray())
        buffer.putInt(36 + dataSize)
        buffer.put("WAVE".toByteArray())
        buffer.put("fmt ".toByteArray())
        buffer.putInt(16)
        buffer.putShort(1)
        buffer.putShort(1)
        buffer.putInt(sampleRate)
        buffer.putInt(sampleRate * 2)
        buffer.putShort(2)
        buffer.putShort(16)
        buffer.put("data".toByteArray())
        buffer.putInt(dataSize)
        pcm.forEach { buffer.putShort(it) }
        FileOutputStream(file).use { it.write(buffer.array()) }
    }
}
