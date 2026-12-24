package cc.yapcam.yapscroll

import android.hardware.display.DisplayManager
import android.view.Surface
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.union
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import android.Manifest
import android.content.ContentValues
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recording
import androidx.camera.video.AudioStats
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.camera.view.video.AudioConfig
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Store pictures are taken on a phone without a camera: a test puts a picture here, and nothing else ever does. No speech files are fetched then. */
object Stage { var picture by mutableStateOf<android.graphics.Bitmap?>(null) }

/** What the last finished take left behind. */
class Take(val uri: Uri, val followed: Boolean)

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun Prompter(activity: MainActivity) {
    val context = LocalContext.current
    val library = Library.of(context)
    val speech = Speech.of(context)
    val options = library.options
    val script = library.current
    val scope = rememberCoroutineScope()
    val owner = LocalLifecycleOwner.current

    fun allowed(what: String) = ContextCompat.checkSelfPermission(context, what) == PackageManager.PERMISSION_GRANTED
    var camera by remember { mutableStateOf(allowed(Manifest.permission.CAMERA)) }
    var microphone by remember { mutableStateOf(allowed(Manifest.permission.RECORD_AUDIO)) }
    var afterAsking by remember { mutableStateOf<(() -> Unit)?>(null) }
    var refused by remember { mutableStateOf(false) }
    val asking = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { answer ->
        camera = allowed(Manifest.permission.CAMERA); microphone = allowed(Manifest.permission.RECORD_AUDIO)
        refused = answer.values.any { !it }
        val next = afterAsking; afterAsking = null
        next?.invoke()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { camera = allowed(Manifest.permission.CAMERA); microphone = allowed(Manifest.permission.RECORD_AUDIO) }

    val reader = remember(script?.id, script?.body) { Reader(script ?: Script(title = "", body = "")) }
    reader.wpm = options.wpm.toFloat()
    activity.reader = reader
    var language by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(script?.id, script?.body, script?.language) {
        language = script?.let { speech.languageOf(it) }
        val pack = language?.let { speech.pack(it) }
        // Ready before it is needed, on a connection that costs nothing by the megabyte.
        if (Stage.picture == null && options.voice && pack != null && pack.megabytes < 200 && !speech.ready(pack) && speech.unmetered()) speech.fetch(pack)
    }
    val pack = language?.let { speech.pack(it) }.takeIf { Stage.picture == null }
    val fetch = pack?.let { speech.fetches[it.id] }
    LifecycleStartEffect(pack, fetch, options.voice) {
        if (options.voice && pack != null && fetch == null && speech.ready(pack)) Listener.prepare(speech.folder(pack))
        onStopOrDispose { }
    }

    val controller = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.VIDEO_CAPTURE)
            videoCaptureQualitySelector = QualitySelector.fromOrderedList(listOf(Quality.FHD, Quality.HD, Quality.SD), FallbackStrategy.lowerQualityOrHigherThan(Quality.SD))
        }
    }
    LaunchedEffect(options.front) {
        val want = if (options.front) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
        runCatching { controller.cameraSelector = want }
    }

    var recording by remember { mutableStateOf<Recording?>(null) }
    var seconds by remember { mutableStateOf(0L) }
    var counting by remember { mutableStateOf(0) }
    var count by remember { mutableStateOf<Job?>(null) }
    var take by remember { mutableStateOf<Take?>(null) }
    /** How CameraX stands with the video's microphone, kept to log each change. */
    var soundState by remember { mutableStateOf(-1) }
    var failed by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf(false) }
    var askFetch by remember { mutableStateOf<(() -> Unit)?>(null) }
    var askFloat by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun ear(): Reader.Ear? = if (!options.voice) null else Reader.Ear(pack?.takeIf { speech.ready(it) }?.let { speech.folder(it) })

    fun begin() { reader.start(ear()) }

    /** The files are fetched without a word where that costs nothing; a large one, or one on mobile data, is asked about first. */
    fun heard(then: () -> Unit) {
        if (!options.voice || pack == null || speech.ready(pack) || fetch is Speech.Fetch.Going) then()
        else if (speech.unmetered() && pack.megabytes < 200) { speech.fetch(pack); then() }
        else askFetch = then
    }

    /** The speech files came while reading: the words lead from here on. */
    LaunchedEffect(pack, fetch) { if (pack != null && fetch == null && speech.ready(pack) && reader.running && reader.hearing == Reader.Hearing.SPEAKING_ONLY && !reader.slow) reader.hearWords(Reader.Ear(speech.folder(pack))) }

    fun finishRead() {
        val whole = reader.ended && reader.followed
        reader.stop()
        // The first time the voice carried a read to its end is when someone knows what this is worth.
        if (whole && recording == null && !library.pro && !library.offered) { library.markOffered(); activity.page = MainActivity.Page.Pro(MainActivity.Why.FIRST_READ) }
    }

    fun record() {
        val name = "YapScroll " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH.mm.ss"))
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name); put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4"); put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/YapScroll")
        }
        val into = MediaStoreOutputOptions.Builder(context.contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI).setContentValues(values).build()
        take = null; failed = false; seconds = 0
        val voice = options.voice
        var going = false
        recording = runCatching {
            controller.startRecording(into, AudioConfig.create(microphone), ContextCompat.getMainExecutor(context)) { event ->
                when (event) {
                    is VideoRecordEvent.Status -> {
                        val sound = event.recordingStats.audioStats.audioState
                        // The script waits for the first picture and sound in the file: whoever starts to speak now is in the video from the
                        // first word. The listening opens the microphone second, since Android 10 may keep it from whoever comes later.
                        if (event.recordingStats.recordedDurationNanos > 0) {
                            if (!going) { going = true; counting = 0; begin() }
                            else if (sound != AudioStats.AUDIO_STATE_DISABLED) reader.videoSound(sound != AudioStats.AUDIO_STATE_SOURCE_SILENCED, event.recordingStats.audioStats.audioAmplitude)
                        }
                        seconds = event.recordingStats.recordedDurationNanos / 1_000_000_000
                        if (sound != soundState) { soundState = sound; android.util.Log.i(Listener.TAG, "the video's sound: state $sound") }
                    }
                    is VideoRecordEvent.Finalize -> {
                        val long = event.recordingStats.recordedDurationNanos
                        val followed = voice && reader.followed
                        val whole = reader.ended || reader.place >= reader.words * 0.8f
                        recording = null
                        counting = 0
                        reader.stop()
                        val good = !event.hasError() || event.error == VideoRecordEvent.Finalize.ERROR_SOURCE_INACTIVE || event.error == VideoRecordEvent.Finalize.ERROR_INSUFFICIENT_STORAGE
                        if (good && event.outputResults.outputUri != Uri.EMPTY && long > 0) {
                            take = Take(event.outputResults.outputUri, followed)
                            if (followed && long >= 3_000_000_000L) {
                                if (!library.pro) library.countTake()
                                if (whole) library.countFinished()
                                if (!library.pro && !library.offered) { library.markOffered(); activity.page = MainActivity.Page.Pro(MainActivity.Why.FIRST_TAKE) }
                                else if (whole && library.finishedTakes == 2) Rating.ask(activity)
                            }
                        } else failed = event.error != VideoRecordEvent.Finalize.ERROR_NO_VALID_DATA // stopped before the first picture: nothing was lost
                    }
                    else -> Unit
                }
            }
        }.getOrElse { android.util.Log.e(Listener.TAG, "recording", it); failed = true; counting = 0; reader.stop(); null }
    }

    fun countThenRecord() {
        if (options.voice && !library.mayFollow) { activity.page = MainActivity.Page.Pro(MainActivity.Why.USED); return }
        if (!options.camera) library.change { it.copy(camera = true) }
        reader.stop()
        // Someone who put the script at a line records from there, every time; everyone else from the start.
        reader.seek(reader.beginning)
        count = scope.launch { if (options.countdown) for (n in 3 downTo 1) { counting = n; delay(1000) }; record() }
    }

    fun pressRecord() {
        if (camera && microphone) { heard(::countThenRecord); return }
        afterAsking = { if (allowed(Manifest.permission.CAMERA)) heard(::countThenRecord) }
        asking.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
    }

    fun pressRead() {
        if (reader.running) { finishRead(); return }
        if (options.voice && !microphone) { afterAsking = { if (allowed(Manifest.permission.RECORD_AUDIO)) heard(::begin) }; asking.launch(arrayOf(Manifest.permission.RECORD_AUDIO)); return }
        heard(::begin)
    }

    fun pressFloat() {
        val now = script ?: return
        reader.stop()
        val from = reader.beginning
        when {
            !library.mayFloat -> activity.page = MainActivity.Page.Pro(MainActivity.Why.FLOATS_USED)
            !Floating.allowed(context) -> askFloat = { askFloat = null; Floating.ask(activity, now, from) }
            Floating.show(context, now, from) -> activity.moveTaskToBack(true)
        }
    }

    fun stopRecording() { count?.cancel(); counting = 0; recording?.stop() }

    /** The buttons of a remote, a pedal or a keyboard. A take that follows the voice needs no holding: it waits by itself. */
    fun press(key: Key) {
        val filming = recording != null || counting > 0
        when (key) {
            Key.RECORD -> if (filming) stopRecording() else pressRecord()
            Key.GO -> if (!filming) { if (!script?.body.isNullOrBlank()) pressRead() } else if (recording != null && !options.voice) { if (reader.running) reader.stop() else reader.start(null) }
            Key.BACK -> reader.back(BACK_LINES)
            Key.TOP -> reader.top()
            Key.FASTER, Key.SLOWER -> library.change { it.copy(wpm = (it.wpm + if (key == Key.FASTER) 10 else -10).coerceIn(60, 260)) }
            Key.LARGER, Key.SMALLER -> library.change { it.copy(textSize = (it.textSize + if (key == Key.LARGER) 2 else -2).coerceIn(18, 72)) }
            Key.MIRROR -> library.change { it.copy(mirror = !it.mirror) }
        }
    }
    SideEffect { activity.remote = ::press }
    DisposableEffect(Unit) { onDispose { activity.remote = null } }
    // Without something chosen on the screen, Android takes the first key after a touch for choosing it, and a pedal's first press would be lost.
    val keys = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { keys.requestFocus() } }

    LaunchedEffect(reader.ended) { if (reader.ended && recording == null) { delay(900); finishRead() } }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { count?.cancel(); counting = 0; recording?.stop(); reader.stop() }
    DisposableEffect(reader) { onDispose { reader.stop() } }
    val awake = reader.running || recording != null || counting > 0
    DisposableEffect(awake) {
        if (awake) activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) else activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { }
    }

    BoxWithConstraints(Modifier.fillMaxSize().focusRequester(keys).focusTarget()) {
        val wide = maxWidth > maxHeight
        val showCamera = camera && options.camera
        if (showCamera) {
            AndroidView({ PreviewView(it).apply { scaleType = PreviewView.ScaleType.FILL_CENTER; implementationMode = PreviewView.ImplementationMode.COMPATIBLE; this.controller = controller } }, Modifier.fillMaxSize())
            DisposableEffect(Unit) { runCatching { controller.bindToLifecycle(owner) }; onDispose { controller.unbind() } }
            Stage.picture?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
        }
        val lens = lensSide()
        /** Held sideways, the lens is at the short side: the script is a column beside it, so the eyes stay on the lens. */
        val beside = lens != null && wide && maxHeight < 560.dp
        val panel = if (!showCamera) maxHeight * (if (wide) 0.72f else 0.7f) else maxHeight * (if (wide) 0.52f else 0.42f)
        val words: @Composable (Modifier) -> Unit = { place ->
            val dark = listOf(Color(0xD9000000), Color(0xA6000000), if (showCamera) Color(0x00000000) else Color(0xA6000000))
            Box(place.background(when { !beside -> Brush.verticalGradient(0f to dark[0], 0.82f to dark[1], 1f to dark[2]); lens == Lens.LEFT -> Brush.horizontalGradient(0f to dark[0], 0.86f to dark[1], 1f to dark[2]); else -> Brush.horizontalGradient(0f to dark[2], 0.14f to dark[1], 1f to dark[0]) })) {
                if (script == null || script.body.isBlank()) Empty(activity)
                else {
                    // On a wide screen the lines stay as short as on a phone: long ones make the eyes travel.
                    val longest = with(LocalDensity.current) { (options.textSize * 24).sp.toDp() }
                    PromptText(reader, options, Modifier.align(Alignment.TopCenter).widthIn(max = longest).fillMaxSize().windowInsetsPadding(if (beside) WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical).union(WindowInsets.safeDrawing.only(if (lens == Lens.LEFT) WindowInsetsSides.Left else WindowInsetsSides.Right)) else WindowInsets.safeDrawing).padding(horizontal = 18.dp), if (beside) 0.22f else 0f)
                    if (!awake) RoundIcon(R.drawable.ic_edit, stringResource(R.string.edit), Modifier.align(Alignment.BottomEnd).padding(14.dp).testTag("edit"), 44.dp) { activity.page = MainActivity.Page.Edit(script) }
                }
            }
        }
        val rest: @Composable (Modifier) -> Unit = { place ->
            Column(place) {
                Column(Modifier.weight(1f).fillMaxWidth().then(if (beside) Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)) else Modifier).padding(horizontal = 16.dp, vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Said(reader, options.voice, pack, fetch, language, seconds.takeIf { recording != null })
                    if (!awake) After(activity, library, take, failed, refused && (!camera || !microphone), options.voice) { take = null }
                    if (!awake && take == null && !script?.body.isNullOrBlank() && Floating.possible(context)) Chip(Modifier.padding(top = 8.dp).testTag("float"), onClick = ::pressFloat) {
                        Icon(painterResource(R.drawable.ic_float), null, Modifier.size(18.dp)); Spacer(Modifier.width(8.dp)); Text(stringResource(R.string.float_over), fontSize = 14.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                val sides = when { !beside -> WindowInsetsSides.Horizontal; lens == Lens.LEFT -> WindowInsetsSides.Right; else -> WindowInsetsSides.Left }
                Controls(Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(sides + WindowInsetsSides.Bottom)).fillMaxWidth(), wide, options.voice, awake = recording != null || counting > 0, reading = reader.running,
                    empty = script?.body.isNullOrBlank(), front = options.front && showCamera,
                    onMode = { voice -> if (options.voice != voice) { reader.stop(); library.change { it.copy(voice = voice) } } },
                    onScripts = { reader.stop(); activity.page = MainActivity.Page.Scripts }, onRead = ::pressRead, onRecord = { if (recording != null || counting > 0) stopRecording() else pressRecord() },
                    onFlip = { library.change { it.copy(front = !it.front, camera = true) } }, onSettings = { reader.stop(); settings = true })
            }
        }
        if (beside) Row(Modifier.fillMaxSize()) {
            // A row begins at the right in Arabic and Hebrew; the lens does not.
            if ((lens == Lens.LEFT) == (LocalLayoutDirection.current == LayoutDirection.Ltr)) { words(Modifier.weight(0.48f).fillMaxHeight()); rest(Modifier.weight(0.52f).fillMaxHeight()) }
            else { rest(Modifier.weight(0.52f).fillMaxHeight()); words(Modifier.weight(0.48f).fillMaxHeight()) }
        } else Column(Modifier.fillMaxSize()) {
            words(Modifier.fillMaxWidth().height(panel))
            rest(Modifier.weight(1f).fillMaxWidth())
        }
        if (counting > 0) Text("$counting", Modifier.align(Alignment.Center).testTag("countdown"), fontSize = 110.sp, lineHeight = 110.sp, fontWeight = FontWeight.Bold)
    }
    askFetch?.let { then ->
        AlertDialog({ askFetch = null }, containerColor = Card, text = { Text(stringResource(R.string.fetch_ask, Speech.nameOf(language ?: "en"), pack?.megabytes ?: 0), Modifier.testTag("fetch"), color = Color.White) },
            confirmButton = { TextButton({ pack?.let { speech.fetch(it) }; askFetch = null; then() }) { Text(stringResource(R.string.fetch_yes)) } },
            dismissButton = { TextButton({ askFetch = null; then() }) { Text(stringResource(R.string.not_now)) } })
    }
    askFloat?.let { go ->
        // A dialog is a window of its own, which does not take over that tags count as resource ids.
        AlertDialog({ askFloat = null }, modifier = Modifier.semantics { testTagsAsResourceId = true }, containerColor = Card, title = { Text(stringResource(R.string.float_over)) }, text = { Text(stringResource(R.string.float_how, stringResource(R.string.app_name)), Modifier.testTag("float-how"), color = Color.White) },
            confirmButton = { TextButton(go, Modifier.testTag("float-go")) { Text(stringResource(R.string.go_on)) } }, dismissButton = { TextButton({ askFloat = null }) { Text(stringResource(R.string.not_now)) } })
    }
    if (settings) SettingsSheet(activity, script, language) { settings = false }
}

/** How far one press of "back" goes, as on yapcam.cc. */
private const val BACK_LINES = 2

private enum class Lens { LEFT, RIGHT }

/** Which side of a phone held sideways its lens is on; null when the lens is above the screen, as on an upright phone and most tablets. */
@Composable
private fun lensSide(): Lens? {
    val view = LocalView.current
    val context = LocalContext.current
    var turn by remember { mutableStateOf(view.display?.rotation ?: Surface.ROTATION_0) }
    DisposableEffect(view) {
        val displays = context.getSystemService(DisplayManager::class.java)
        val listener = object : DisplayManager.DisplayListener {
            override fun onDisplayAdded(id: Int) = Unit
            override fun onDisplayRemoved(id: Int) = Unit
            override fun onDisplayChanged(id: Int) { view.display?.let { if (it.displayId == id) turn = it.rotation } }
        }
        displays.registerDisplayListener(listener, null)
        turn = view.display?.rotation ?: turn
        onDispose { displays.unregisterDisplayListener(listener) }
    }
    return when (turn) { Surface.ROTATION_90 -> Lens.LEFT; Surface.ROTATION_270 -> Lens.RIGHT; else -> null }
}

/** @param down how far down the panel the line being read stands, as a part of its height. */
@Composable
internal fun PromptText(reader: Reader, options: Options, modifier: Modifier, down: Float) {
    val density = LocalDensity.current
    BoxWithConstraints(modifier.clipToBounds().testTag("script").graphicsLayer { scaleX = if (options.mirror) -1f else 1f }
        .pointerInput(reader) { detectVerticalDragGestures(onDragEnd = { reader.dropped() }, onDragCancel = { reader.dropped() }) { change, by -> change.consume(); reader.drag(by) } }) {
        val width = constraints.maxWidth
        val px = with(density) { options.textSize.sp.toPx() }
        val layout = remember(reader, width, px) { reader.layoutFor(width, px) }
        LaunchedEffect(reader, layout) { while (true) withFrameNanos { reader.step(it) } }
        val top = with(density) { 14.dp.toPx() } + constraints.maxHeight * down
        Canvas(Modifier.fillMaxSize()) {
            reader.frame
            drawIntoCanvas { canvas ->
                val c = canvas.nativeCanvas
                c.save()
                c.clipRect(0f, 0f, size.width, size.height)
                c.translate(0f, top - reader.offset)
                layout.draw(c)
                c.restore()
            }
        }
    }
}

@Composable
private fun Empty(activity: MainActivity) {
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(20.dp), Arrangement.Center, Alignment.CenterHorizontally) {
        Text(stringResource(R.string.empty_title), fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(stringResource(R.string.empty_body), Modifier.padding(top = 6.dp, bottom = 16.dp), color = Quiet, textAlign = TextAlign.Center)
        WideButton(stringResource(R.string.empty_button), Modifier.testTag("write")) { activity.page = MainActivity.Page.Edit(null) }
    }
}

/** One line on what the app is doing right now. */
@Composable
private fun Said(reader: Reader, voice: Boolean, pack: Speech.Pack?, fetch: Speech.Fetch?, language: String?, seconds: Long?) {
    if (seconds != null) Chip(Modifier.padding(bottom = 6.dp)) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(Red)); Spacer(Modifier.width(8.dp))
        Text("%d:%02d".format(seconds / 60, seconds % 60), Modifier.testTag("timer"), fontWeight = FontWeight.SemiBold)
    }
    if (!voice) return
    val going = fetch as? Speech.Fetch.Going
    val text = when {
        reader.running && reader.hearing == Reader.Hearing.CLOSED -> stringResource(R.string.mic_closed)
        reader.running && reader.slow -> stringResource(R.string.slow_phone)
        going != null -> stringResource(R.string.learning, going.percent, pack!!.megabytes)
        fetch is Speech.Fetch.Failed -> stringResource(R.string.learning_failed)
        reader.running && reader.hearing == Reader.Hearing.OPENING -> stringResource(R.string.preparing)
        reader.running && reader.hearing == Reader.Hearing.WORDS -> stringResource(R.string.here)
        reader.running && reader.hearing == Reader.Hearing.SPEAKING_ONLY -> stringResource(R.string.paced)
        !reader.running && language != null && pack == null -> stringResource(R.string.no_words_yet, Speech.nameOf(language))
        else -> null
    } ?: return
    val speech = Speech.of(LocalContext.current)
    Chip(onClick = if (fetch is Speech.Fetch.Failed && pack != null) ({ speech.fetch(pack) }) else null) {
        if (reader.running && reader.hearing != Reader.Hearing.CLOSED) { Icon(painterResource(R.drawable.ic_mic), null, Modifier.size(16.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, Modifier.testTag("said"), fontSize = 14.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
    }
}

/** After a take: where it is, and what is left this week. */
@Composable
private fun After(activity: MainActivity, library: Library, take: Take?, failed: Boolean, refused: Boolean, voice: Boolean, done: () -> Unit) {
    val context = LocalContext.current
    if (refused) Chip(Modifier.padding(top = 8.dp), onClick = { runCatching { activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))) } }) {
        Text(stringResource(R.string.permissions_off), fontSize = 14.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
    }
    if (failed) Chip(Modifier.padding(top = 8.dp)) { Text(stringResource(R.string.not_saved), Modifier.testTag("failed"), fontSize = 14.sp, lineHeight = 18.sp) }
    if (take == null) return
    fun open(send: Boolean) {
        val intent = if (send) Intent.createChooser(Intent(Intent.ACTION_SEND).setType("video/mp4").putExtra(Intent.EXTRA_STREAM, take.uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), null)
        else Intent(Intent.ACTION_VIEW).setDataAndType(take.uri, "video/mp4").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching { activity.startActivity(intent) }
    }
    Column(Modifier.padding(top = 8.dp).widthIn(max = 460.dp).clip(RoundedCornerShape(20.dp)).background(Color(0xCC000000)).padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.saved), Modifier.weight(1f).testTag("saved"), fontWeight = FontWeight.SemiBold)
            Text(stringResource(R.string.view), Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button) { open(false) }.padding(12.dp), color = Blue, fontWeight = FontWeight.SemiBold)
            RoundIcon(R.drawable.ic_share, stringResource(R.string.share), size = 44.dp, ground = Color.Transparent) { open(true) }
            RoundIcon(R.drawable.ic_close, stringResource(R.string.close), size = 44.dp, ground = Color.Transparent) { done() }
        }
        if (voice && !library.pro && take.followed) Text(if (library.freeLeft == 1) stringResource(R.string.one_left) else if (library.freeLeft == 0) stringResource(R.string.none_left) else stringResource(R.string.some_left, library.freeLeft, Library.FREE_TAKES),
            Modifier.padding(end = 8.dp, bottom = 8.dp).clickable { activity.page = MainActivity.Page.Pro(MainActivity.Why.SETTINGS) }, color = Quiet, fontSize = 14.sp, lineHeight = 18.sp)
    }
}

@Composable
private fun Controls(modifier: Modifier, wide: Boolean, voice: Boolean, awake: Boolean, reading: Boolean, empty: Boolean, front: Boolean, onMode: (Boolean) -> Unit, onScripts: () -> Unit, onRead: () -> Unit, onRecord: () -> Unit, onFlip: () -> Unit, onSettings: () -> Unit) {
    val mode: @Composable () -> Unit = {
        Row(Modifier.clip(RoundedCornerShape(24.dp)).background(Color(0xB3000000)).padding(4.dp)) {
            for ((is_, label) in listOf(true to R.string.follow, false to R.string.fixed)) {
                val on = voice == is_
                Box(Modifier.clip(RoundedCornerShape(20.dp)).background(if (on) Color.White else Color.Transparent).clickable(role = Role.Tab) { onMode(is_) }.testTag(if (is_) "voice" else "fixed").padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text(stringResource(label), color = if (on) Color.Black else Color.White, fontSize = 14.sp, lineHeight = 18.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    Column(modifier.padding(bottom = if (wide) 8.dp else 18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(if (wide) 8.dp else 16.dp)) {
        if (!awake && !reading) mode()
        Row(Modifier.fillMaxWidth().widthIn(max = 520.dp).padding(horizontal = 14.dp), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
            if (awake) Spacer(Modifier.size(48.dp)) else RoundIcon(R.drawable.ic_scripts, stringResource(R.string.scripts), Modifier.testTag("scripts"), onClick = onScripts)
            if (awake) Spacer(Modifier.size(48.dp)) else RoundIcon(if (reading) R.drawable.ic_pause else R.drawable.ic_play, stringResource(if (reading) R.string.pause else R.string.practice), Modifier.testTag("read"), enabled = !empty, ground = if (reading) Blue else Color(0x99000000), onClick = onRead)
            val label = stringResource(if (awake) R.string.stop else R.string.record)
            Box(Modifier.size(76.dp).clip(CircleShape).border(4.dp, Color.White, CircleShape).clickable(role = Role.Button, onClickLabel = label, onClick = onRecord).testTag("record"), Alignment.Center) {
                Box(Modifier.size(if (awake) 30.dp else 58.dp).clip(if (awake) RoundedCornerShape(8.dp) else CircleShape).background(Red))
                Icon(painterResource(if (awake) R.drawable.ic_pause else R.drawable.ic_play), label, Modifier.size(1.dp), tint = Color.Transparent)
            }
            if (awake) Spacer(Modifier.size(48.dp)) else RoundIcon(R.drawable.ic_flip, stringResource(R.string.flip), Modifier.testTag("flip"), onClick = onFlip)
            if (awake) Spacer(Modifier.size(48.dp)) else RoundIcon(R.drawable.ic_settings, stringResource(R.string.settings), Modifier.testTag("settings"), onClick = onSettings)
        }
    }
}
