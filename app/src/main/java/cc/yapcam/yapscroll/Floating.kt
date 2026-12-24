package cc.yapcam.yapscroll

import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.media.AudioRecordingConfiguration
import android.media.MediaRecorder.AudioSource
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import android.view.Display
import android.view.Gravity
import android.view.MotionEvent
import android.view.Surface
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * The script in a small window over whatever app the person films in. The clock alone moves it: Android gives the
 * microphone to the app that records, and taking it would leave that video without sound. Android does tell when an app
 * begins to record sound and when it stops, never which app or what is said: the script starts and stops with it. No service keeps it alive:
 * Android holds on to an app whose window is on the screen, and says in its own notification that the window is there.
 */
class Floating private constructor(app: Context, script: Script, from: Int) : LifecycleOwner, SavedStateRegistryOwner {
    private val display = app.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
    private val context: Context = if (Build.VERSION.SDK_INT >= 30) app.createDisplayContext(display).createWindowContext(KIND, null) else app
    private val library = Library.of(app)
    private val windows = context.getSystemService(WindowManager::class.java)
    private val dp = context.resources.displayMetrics.density
    val reader = Reader(script).apply { shadow = true; if (from > 0) seek(from) }

    private val life = LifecycleRegistry(this)
    private val saved = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = life
    override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry

    /** Whether the text ran, long enough to count as one of the week's free ones, and to its end. */
    var played = false
        private set
    var counted = false
        private set
    var whole = false
        private set
    /** It opened over the settings page where the permission was given: whoever then steps back through the app is on the way out of it. */
    private var passes = 0L
    val passing get() = !played && passes > 0 && SystemClock.elapsedRealtime() - passes < 180_000

    fun passed() { passes = 0 }

    /** Where the finger is on the screen: the window moves under it, so a place inside the window would not do. */
    private val finger = Point()
    @SuppressLint("ViewConstructor")
    private inner class Frame : FrameLayout(this@Floating.context) {
        override fun dispatchTouchEvent(event: MotionEvent): Boolean { finger.set(event.rawX.roundToInt(), event.rawY.roundToInt()); return super.dispatchTouchEvent(event) }
        override fun onConfigurationChanged(now: Configuration) { super.onConfigurationChanged(now); turns() }
    }
    private val frame = Frame()

    val place = WindowManager.LayoutParams(0, 0, KIND, WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED, PixelFormat.TRANSLUCENT).apply {
        gravity = Gravity.TOP or Gravity.LEFT
        title = "YapScroll script"
        if (Build.VERSION.SDK_INT >= 30) { setFitInsetsTypes(0); layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS }
        else layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }

    private fun sides() = Point().also { @Suppress("DEPRECATION") display.getRealSize(it) }
    private fun onItsSide() = display.rotation == Surface.ROTATION_90 || display.rotation == Surface.ROTATION_270
    /** Whether this phone or tablet stands upright when it is not turned. */
    private val stands = sides().let { it.x < it.y } != onItsSide()
    private var last = display.rotation to sides().let { minOf(it.x, it.y) }
    private val main = Handler(Looper.getMainLooper())
    private val look = Runnable { val now = display.rotation to sides().let { minOf(it.x, it.y) }; if (now != last) { last = now; home(); move() } }

    /** A phone can tell of a turn while it still gives the side from before it, and then say no more: it is asked again a moment later, or the window would stay beside the screen. */
    private fun turns() { main.removeCallbacks(look); look.run(); for (wait in longArrayOf(150, 500, 1500)) main.postDelayed(look, wait) }
    private val turned = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(id: Int) = Unit
        override fun onDisplayRemoved(id: Int) = Unit
        override fun onDisplayChanged(id: Int) { if (id == display.displayId) turns() }
    }

    /** Just after a turn Android can still give the size from before it: which side is up comes from the turn itself. */
    private fun screen() = sides().let { val short = minOf(it.x, it.y); val long = maxOf(it.x, it.y); if (stands != onItsSide()) Point(short, long) else Point(long, short) }

    /** Next to the lens: under it on an upright phone, beside it on one held sideways. */
    private fun home() {
        val screen = screen()
        val cutout = display.cutout
        val upright = screen.x < screen.y
        val o = library.options
        val wide = if (o.floatWide > 0) o.floatWide * dp else minOf(screen.x - 20 * dp, 440 * dp)
        size((if (upright) wide else minOf(wide, screen.x * 0.46f)).roundToInt(), ((if (o.floatHigh > 0) o.floatHigh else 216) * dp).roundToInt())
        val gap = (6 * dp).roundToInt()
        if (upright) { place.x = (screen.x - place.width) / 2; place.y = maxOf(cutout?.safeInsetTop ?: 0, (28 * dp).roundToInt()) + gap }
        else {
            val left = display.rotation != Surface.ROTATION_270
            place.x = if (left) (cutout?.safeInsetLeft ?: 0) + gap else screen.x - (cutout?.safeInsetRight ?: 0) - gap - place.width
            place.y = (screen.y - place.height) / 2
        }
    }

    private fun size(wide: Int, high: Int) {
        val screen = screen()
        place.width = wide.coerceIn((LEAST_WIDE * dp).roundToInt().coerceAtMost(screen.x), screen.x)
        place.height = high.coerceIn((LEAST_HIGH * dp).roundToInt().coerceAtMost(screen.y), (screen.y * 0.9f).roundToInt())
    }

    /** Wherever a finger leaves it, the bar with its buttons stays within reach. */
    private fun to(x: Int, y: Int) {
        val screen = screen(); val bar = (BAR * dp).roundToInt()
        place.x = x.coerceIn(-place.width / 2, screen.x - place.width / 2)
        place.y = y.coerceIn(0, maxOf(0, screen.y - place.height + bar / 4))
    }

    private fun move() { runCatching { windows.updateViewLayout(frame, place) } }

    private val sound = app.getSystemService(AudioManager::class.java)
    private val recordings = object : AudioManager.AudioRecordingCallback() { override fun onRecordingConfigChanged(all: List<AudioRecordingConfiguration>) = films(all) }
    private var filming = films(sound.activeRecordingConfigurations, tell = false)
    /** Where the text stood when a recording started it, and when that was. */
    private var began = 0
    private var beganAt = 0L
    private val withFilm = Runnable {
        if (!filming || reader.running || counting > 0 || tuning) return@Runnable
        if (reader.ended) reader.seek(0)
        began = reader.place.toInt(); beganAt = SystemClock.elapsedRealtime()
        told = true; played = true
        reader.start(null)
    }

    /** A camera, a recorder or a live video. A call has the microphone too, and so do dictation and the assistant: no reading begins with those. */
    private fun films(all: List<AudioRecordingConfiguration>, tell: Boolean = true): Boolean {
        val now = all.any { it.clientAudioSource in FILMS }
        if (!tell || now == filming) return now
        filming = now
        main.removeCallbacks(withFilm)
        if (!library.options.floatWith) return now
        // Some apps open the microphone for an instant to see whether they may: that is no recording yet.
        if (now) main.postDelayed(withFilm, 400) else { count?.cancel(); counting = 0; reader.stop() }
        return now
    }

    private fun open(): Boolean {
        saved.performRestore(null)
        life.currentState = Lifecycle.State.CREATED
        frame.setViewTreeLifecycleOwner(this)
        frame.setViewTreeSavedStateRegistryOwner(this)
        frame.addView(ComposeView(context).apply { setContent { YapTheme { Window() } } })
        home()
        return runCatching { windows.addView(frame, place) }.onSuccess {
            life.currentState = Lifecycle.State.RESUMED
            context.getSystemService(DisplayManager::class.java).registerDisplayListener(turned, main)
            sound.registerAudioRecordingCallback(recordings, main)
        }.onFailure { Log.w(Listener.TAG, "no floating window", it) }.isSuccess
    }

    private fun shut() {
        reader.stop()
        context.getSystemService(DisplayManager::class.java).unregisterDisplayListener(turned)
        sound.unregisterAudioRecordingCallback(recordings)
        main.removeCallbacks(look); main.removeCallbacks(withFilm)
        life.currentState = Lifecycle.State.DESTROYED
        runCatching { windows.removeViewImmediate(frame) }
    }

    private var count: Job? by mutableStateOf(null)
    private var counting by mutableStateOf(0)
    private var tuning by mutableStateOf(false)
    private var told by mutableStateOf(false)
    private var ran = 0

    @OptIn(ExperimentalComposeUiApi::class)
    @Composable
    private fun Window() {
        val o = library.options
        val scope = rememberCoroutineScope()
        val direction = LocalLayoutDirection.current
        reader.wpm = o.wpm.toFloat()
        val going = reader.running || counting > 0

        fun press() {
            tuning = false; told = true
            if (going) {
                count?.cancel(); counting = 0; reader.stop()
                // An app that opens the microphone before it films started the script too soon: held at once, it stands where it was.
                if (beganAt > 0 && SystemClock.elapsedRealtime() - beganAt < 5000) reader.seek(began)
                beganAt = 0
                return
            }
            beganAt = 0
            // Whoever stopped half way goes on at once; a reading that begins leaves time to look into the lens.
            val begins = reader.ended || reader.place < 1f
            if (reader.ended) reader.seek(0)
            count = scope.launch { if (o.countdown && begins) for (n in 3 downTo 1) { counting = n; delay(1000) }; counting = 0; played = true; reader.start(null) }
        }
        LaunchedEffect(going) { frame.keepScreenOn = going }
        LaunchedEffect(reader.running) { while (reader.running) { delay(1000); if (++ran >= COUNTS_AFTER && !counted) { counted = true; library.countFloat() } } }
        LaunchedEffect(reader.ended) { if (reader.ended) { if (counted) { whole = true; library.countFinished() }; delay(1200); reader.stop() } }

        val shape = RoundedCornerShape(18.dp)
        // Left and right mean the screen's here, in Arabic and Hebrew too: the corner is pulled where it is drawn.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }.clip(shape).background(Ground.copy(alpha = 1f - o.floatSee / 100f)).border(1.dp, Line, shape)) {
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
                    if (tuning) CompositionLocalProvider(LocalLayoutDirection provides direction) { Tuning() }
                    else {
                        PromptText(reader, o.copy(textSize = o.floatSize, mirror = false), Modifier.fillMaxSize().clickable(interactionSource = null, indication = null, role = Role.Button, onClickLabel = stringResource(if (going) R.string.pause else R.string.practice)) { press() }.padding(horizontal = 14.dp), 0.08f)
                        if (counting > 0) Box(Modifier.size(84.dp).clip(CircleShape).background(Color(0xCC000000)), Alignment.Center) { Text("$counting", Modifier.testTag("float-countdown"), fontSize = 52.sp, lineHeight = 56.sp, fontWeight = FontWeight.Bold) }
                        else if (!told) Text(stringResource(if (o.floatWith) R.string.float_tip_with else R.string.float_tip), Modifier.testTag("float-tip").align(Alignment.BottomCenter).fillMaxWidth().background(Blue).padding(horizontal = 12.dp, vertical = 8.dp), color = Color(0xFF00102B), fontSize = 14.sp, lineHeight = 18.sp, textAlign = TextAlign.Center)
                    }
                }
                Bar(going, ::press)
            }
        }
    }

    /** What moves the window when it is pulled, with everything a finger needs while filming. */
    @Composable
    private fun Bar(going: Boolean, press: () -> Unit) {
        val o = library.options
        fun speed(by: Int) = library.change { it.copy(wpm = (it.wpm + by).coerceIn(60, 260)) }
        Row(Modifier.fillMaxWidth().height(BAR.dp).background(Color(0x73000000)).pointerInput(Unit) {
            var from = Point(); var at = Point()
            detectDragGestures(onDragStart = { from = Point(finger); at = Point(place.x, place.y) }) { change, _ -> change.consume(); to(at.x + finger.x - from.x, at.y + finger.y - from.y); move() }
        }.testTag("float-bar"), verticalAlignment = Alignment.CenterVertically) {
            RoundIcon(if (going) R.drawable.ic_pause else R.drawable.ic_play, stringResource(if (going) R.string.pause else R.string.practice), Modifier.padding(start = 4.dp).testTag("float-play"), 44.dp, if (going) Blue else Color(0x33FFFFFF), onClick = press)
            RoundIcon(R.drawable.ic_minus, stringResource(R.string.slower), Modifier.padding(start = 4.dp).testTag("float-slower"), 40.dp, Color.Transparent) { speed(-10) }
            Text("${o.wpm}", Modifier.widthIn(min = 32.dp).testTag("float-speed"), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            RoundIcon(R.drawable.ic_add, stringResource(R.string.faster), Modifier.testTag("float-faster"), 40.dp, Color.Transparent) { speed(10) }
            Spacer(Modifier.weight(1f))
            RoundIcon(R.drawable.ic_settings, stringResource(R.string.settings), Modifier.testTag("float-settings"), 40.dp, if (tuning) Color(0x33FFFFFF) else Color.Transparent) { if (going) press(); tuning = !tuning }
            RoundIcon(R.drawable.ic_close, stringResource(R.string.close), Modifier.testTag("float-close"), 40.dp, Color.Transparent) { close() }
            Box(Modifier.size(36.dp, BAR.dp).pointerInput(Unit) {
                var from = Point(); var was = Point()
                detectDragGestures(onDragStart = { from = Point(finger); was = Point(place.width, place.height) },
                    onDragEnd = { val upright = screen().let { it.x < it.y }; library.change { it.copy(floatWide = if (upright) (place.width / dp).roundToInt() else it.floatWide, floatHigh = (place.height / dp).roundToInt()) } }) { change, _ ->
                    change.consume(); size(was.x + finger.x - from.x, was.y + finger.y - from.y); move()
                }
            }.testTag("float-corner"), Alignment.Center) { Icon(painterResource(R.drawable.ic_resize), stringResource(R.string.resize), Modifier.size(18.dp), tint = Quiet) }
        }
    }

    @Composable
    private fun Tuning() {
        val o = library.options
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 4.dp)) {
            Label(stringResource(R.string.size), "${o.floatSize}")
            Slider(o.floatSize.toFloat(), { v -> library.change { it.copy(floatSize = v.roundToInt()) } }, Modifier.testTag("float-size"), valueRange = 14f..56f)
            Label(stringResource(R.string.see_through), "${o.floatSee}%")
            Slider(o.floatSee.toFloat(), { v -> library.change { it.copy(floatSee = v.roundToInt()) } }, Modifier.testTag("float-see"), valueRange = 0f..90f)
            Choice(stringResource(R.string.float_with), stringResource(R.string.float_with_note), tag = "float-with") { Switch(o.floatWith, { v -> library.change { it.copy(floatWith = v) } }) }
            Choice(stringResource(R.string.countdown)) { Switch(o.countdown, { v -> library.change { it.copy(countdown = v) } }) }
            Choice(stringResource(R.string.scripts), onClick = {
                val app = context.applicationContext
                app.startActivity(Intent(app, MainActivity::class.java).setAction(MainActivity.SCRIPTS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }, tag = "float-scripts")
        }
    }

    companion object {
        private const val KIND = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        private const val BAR = 48
        private const val LEAST_WIDE = 300
        private const val LEAST_HIGH = 116
        /** Seconds the text runs before an opening counts as used: a look at it is free. */
        private const val COUNTS_AFTER = 10
        private val FILMS = setOf(AudioSource.DEFAULT, AudioSource.MIC, AudioSource.CAMCORDER, AudioSource.UNPROCESSED, AudioSource.VOICE_PERFORMANCE)

        var open: Floating? by mutableStateOf(null)
            private set

        fun allowed(context: Context) = Settings.canDrawOverlays(context)

        /** Android's small-memory edition has no such permission to give. */
        fun possible(context: Context) = allowed(context) || !context.getSystemService(android.app.ActivityManager::class.java).isLowRamDevice

        fun show(context: Context, script: Script, from: Int): Boolean {
            close()
            val it = Floating(context.applicationContext, script, from)
            return it.open().also { on -> if (on) open = it }
        }

        fun close(): Floating? { stopWaiting(); val was = open; open = null; was?.shut(); return was }

        /** What to do once the permission is given, and how to stop listening for it. */
        private class Waiting(val go: () -> Unit, val stop: () -> Unit)
        private var waiting: Waiting? = null
        private fun stopWaiting() { waiting?.stop?.invoke(); waiting = null }

        /** Back from the settings page: a phone that did not tell of the change is asked. */
        fun returned() { waiting?.go?.invoke() }

        /** Opens the phone's own page for the permission. The script floats the moment it is given there. */
        fun ask(activity: MainActivity, script: Script, from: Int) {
            val app = activity.applicationContext
            stopWaiting()
            val main = Handler(Looper.getMainLooper())
            // From Android 12 on the settings page hides such windows while it is open: this one shows as soon as it is left.
            val go = { if (waiting != null && allowed(app)) { stopWaiting(); if (show(app, script, from)) open?.passes = SystemClock.elapsedRealtime() } }
            val listener = AppOpsManager.OnOpChangedListener { _, _ -> main.post(go) }
            val permissions = app.getSystemService(AppOpsManager::class.java)
            waiting = Waiting(go) { permissions.stopWatchingMode(listener) }
            permissions.startWatchingMode(AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW, app.packageName, listener)
            val page = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.fromParts("package", app.packageName, null))
            runCatching { activity.startActivity(page) }.onFailure { runCatching { activity.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", app.packageName, null))) } }
        }
    }
}
