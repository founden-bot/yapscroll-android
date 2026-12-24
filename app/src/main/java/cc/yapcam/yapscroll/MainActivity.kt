package cc.yapcam.yapscroll

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.lifecycleScope
import com.android.installreferrer.api.InstallReferrerClient
import com.android.installreferrer.api.InstallReferrerStateListener
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runInterruptible

private val simplify: (String) -> String by lazy {
    runCatching { android.icu.text.Transliterator.getInstance("Traditional-Simplified") }.getOrNull()?.let { t -> { word: String -> t.transliterate(word) } } ?: { word: String -> word }
}

/** One window: the prompter, and what opens over it. */
class MainActivity : ComponentActivity() {
    sealed interface Page { object Prompter : Page; object Scripts : Page; class Edit(val script: Script?) : Page; class Pro(val why: Why) : Page }
    enum class Why { SETTINGS, FIRST_TAKE, FIRST_READ, USED, FIRST_FLOAT, FLOATS_USED }

    var page by mutableStateOf<Page>(Page.Prompter)
    /** What the prompter shows now, for the tests to read. */
    var reader: Reader? = null

    @OptIn(ExperimentalComposeUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Follower.simplified = simplify
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        if (savedInstanceState == null) { if (Library.of(this).fresh && ScriptLink.idOf(intent.data ?: Uri.EMPTY) == null) fromInstall(); take(intent) }
        setContent {
            YapTheme {
                Box(Modifier.fillMaxSize().background(Ground).semantics { testTagsAsResourceId = true }) {
                    when (val p = page) {
                        is Page.Prompter -> Prompter(this@MainActivity)
                        is Page.Scripts -> { BackHandler { page = Page.Prompter }; ScriptsPage(this@MainActivity) }
                        // A script shared while another is open in the editor gets an editor of its own; the other was kept when this app was left.
                        is Page.Edit -> key(p) { EditPage(this@MainActivity, p.script) }
                        is Page.Pro -> { BackHandler { page = Page.Prompter }; ProPage(this@MainActivity, p.why) }
                    }
                    if (opening != null) Opening { opening?.cancel(); opening = null }
                }
            }
        }
    }

    /** What the prompter does with a remote's buttons, while it is on the screen. */
    var remote: ((Key) -> Unit)? = null

    /** Someone goes from button to button with a keyboard's Tab key: Enter and Space press the one they are at, until the screen is touched. */
    private var tabbed = false

    override fun dispatchTouchEvent(event: MotionEvent): Boolean { tabbed = false; return super.dispatchTouchEvent(event) }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_TAB) tabbed = true
        val act = remote?.takeIf { page is Page.Prompter && !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed } ?: return super.dispatchKeyEvent(event)
        val key = Key.of(event.keyCode) ?: return super.dispatchKeyEvent(event)
        if (tabbed && event.keyCode in Key.PRESSING) return super.dispatchKeyEvent(event)
        if (event.action == KeyEvent.ACTION_DOWN && (event.repeatCount == 0 || key.again)) act(key)
        return true
    }

    override fun onResume() { super.onResume(); Shop.of(this).open() }

    override fun onStop() { super.onStop(); Listener.letGo() }

    /** Back in the app, the script is here again and no longer over others. */
    override fun onStart() {
        super.onStart()
        Floating.returned()
        val floating = Floating.open ?: return
        if (floating.passing) { floating.passed(); window.decorView.post { moveTaskToBack(true) }; return }
        Floating.close()
        val library = Library.of(this)
        if (floating.counted && !library.pro && !library.offered) { library.markOffered(); page = Page.Pro(Why.FIRST_FLOAT) }
        else if (floating.whole && library.finishedTakes == 2) Rating.ask(this)
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); take(intent) }

    /** A script another app shares: its words, or a file. */
    private fun take(intent: Intent?) {
        val i = intent ?: return
        if (i.action == Intent.ACTION_SEND) {
            val words = i.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
            @Suppress("DEPRECATION") val file = i.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
            if (file != null) openFile(file) else if (!words.isNullOrBlank()) page = Page.Edit(Script(title = i.getStringExtra(Intent.EXTRA_SUBJECT) ?: "", body = words.take(ScriptFile.LONGEST)))
        } else if (i.action == Intent.ACTION_VIEW) i.data?.let { at -> val id = ScriptLink.idOf(at); if (id != null) openLink(id) else openFile(at) }
        else if (i.action == SCRIPTS) { Floating.close(); page = Page.Scripts }
    }

    /** The file being read now. One in the cloud is fetched first, and that takes as long as it takes. */
    private var opening by mutableStateOf<Job?>(null)

    fun openFile(uri: Uri) {
        opening?.cancel()
        opening = lifecycleScope.launch {
            val read = runInterruptible(Dispatchers.IO) { ScriptFile.read(contentResolver, uri) }
            opening = null
            if (read == null) Toast.makeText(this@MainActivity, R.string.unreadable, Toast.LENGTH_LONG).show()
            else page = Page.Edit(Script(title = read.title, body = read.text))
        }
    }

    /** A script from yapcam.cc, put under the lens at once. One that was opened here before is there as it was left, with what was changed in it. */
    private fun openLink(id: String, asked: Boolean = true) {
        val library = Library.of(this)
        val own = "link-$id"
        fun show(script: Script) { library.put(script); page = Page.Prompter }
        library.scripts.firstOrNull { it.id == own }?.let { return show(it) }
        opening?.cancel()
        opening = lifecycleScope.launch {
            val read = runInterruptible(Dispatchers.IO) { ScriptLink.fetch(id) }
            opening = null
            if (read != null) show(Script(id = own, title = read.title.ifEmpty { read.text.lineSequence().first().take(48) }, body = read.text))
            else if (asked) Toast.makeText(this@MainActivity, R.string.link_lost, Toast.LENGTH_LONG).show()
        }
    }

    /** Whoever came to Google Play from their script on yapcam.cc finds it here at the first start: Google Play passes its id on. */
    private fun fromInstall() {
        val play = InstallReferrerClient.newBuilder(this).build()
        runCatching {
            play.startConnection(object : InstallReferrerStateListener {
                override fun onInstallReferrerSetupFinished(code: Int) {
                    val id = if (code == InstallReferrerClient.InstallReferrerResponse.OK) runCatching { ScriptLink.idIn(play.installReferrer.installReferrer) }.getOrNull() else null
                    runCatching { play.endConnection() }
                    if (id != null && !isFinishing && !isDestroyed) openLink(id, asked = false)
                }
                override fun onInstallReferrerServiceDisconnected() {}
            })
        }
    }

    companion object { const val SCRIPTS = "cc.yapcam.yapscroll.SCRIPTS" }

    fun web(address: String) { runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(address))) } }
}
