package cc.yapcam.yapscroll

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import android.content.Intent
import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.icu.util.ULocale
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
private fun Head(title: String, back: () -> Unit, backIcon: Int = R.drawable.ic_back, end: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        RoundIcon(backIcon, stringResource(R.string.close), Modifier.testTag("back"), ground = Color.Transparent, onClick = back)
        Text(title, Modifier.weight(1f).padding(horizontal = 6.dp), fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        end()
    }
}

@Composable
private fun countOf(body: String, wpm: Int): String {
    // A long script is counted beside the screen's own work, so typing in it stays quick.
    val n = if (body.length < 20_000) remember(body) { Follower.wordRanges(body).size }
    else produceState<Int?>(null, body) { if (value != null) delay(250); value = withContext(Dispatchers.Default) { Follower.wordRanges(body).size } }.value ?: return ""
    if (n == 0) return stringResource(R.string.empty)
    val s = (n * 60f / wpm).roundToInt()
    val time = if (s < 60) stringResource(R.string.sec, s) else stringResource(R.string.min, s / 60, s % 60)
    return stringResource(R.string.words, NumberFormat.getInstance().format(n), time)
}

@Composable
fun ScriptsPage(activity: MainActivity) {
    val library = Library.of(activity)
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { it?.let(activity::openFile) }
    var sure by remember { mutableStateOf<Script?>(null) }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 12.dp)) {
        Head(stringResource(R.string.scripts), { activity.page = MainActivity.Page.Prompter })
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp), Arrangement.spacedBy(10.dp)) {
            WideButton(stringResource(R.string.new_script), Modifier.weight(1f).testTag("new")) { activity.page = MainActivity.Page.Edit(null) }
            WideButton(stringResource(R.string.open_file), Modifier.weight(1f).testTag("open"), filled = false) { files.launch(arrayOf("text/*", "application/rtf", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "application/vnd.openxmlformats-officedocument.presentationml.presentation", "application/vnd.oasis.opendocument.text")) }
        }
        LazyColumn(Modifier.fillMaxSize().testTag("list"), contentPadding = PaddingValues(4.dp, 8.dp, 4.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(library.scripts, { it.id }) { script ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card).clickable(role = Role.Button) { library.change { it.copy(open = script.id) }; activity.page = MainActivity.Page.Prompter }.padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(script.title.ifBlank { script.body.lineSequence().first().take(60) }.ifBlank { stringResource(R.string.empty) }, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(countOf(script.body, library.options.wpm), color = Quiet, fontSize = 14.sp, lineHeight = 20.sp)
                    }
                    RoundIcon(R.drawable.ic_edit, stringResource(R.string.edit), ground = Color.Transparent, tint = Quiet) { activity.page = MainActivity.Page.Edit(script) }
                    RoundIcon(R.drawable.ic_delete, stringResource(R.string.delete), ground = Color.Transparent, tint = Quiet) { sure = script }
                }
            }
        }
    }
    sure?.let { script ->
        AlertDialog({ sure = null }, title = { Text(stringResource(R.string.sure)) }, text = { Text(script.title) }, containerColor = Card,
            confirmButton = { TextButton({ library.delete(script.id); sure = null }) { Text(stringResource(R.string.yes_delete), color = Red) } },
            dismissButton = { TextButton({ sure = null }) { Text(stringResource(R.string.keep)) } })
    }
}

/** While a file is read: nothing to see when it is quick, a turning circle when it takes a moment. Back gives up on it. */
@Composable
fun Opening(giveUp: () -> Unit) {
    BackHandler(onBack = giveUp)
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(400); slow = true }
    Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null) {}.background(if (slow) Color(0xB3000000) else Color.Transparent).testTag("opening"), Alignment.Center) { if (slow) CircularProgressIndicator(color = Blue) }
}

@Composable
fun EditPage(activity: MainActivity, script: Script?) {
    val library = Library.of(activity)
    val title = remember { TextFieldState(script?.title ?: "") }
    val body = remember { TextFieldState(script?.body ?: "", TextRange.Zero) }
    /** This script as the library has it: one that was only just begun, or shared to the app, is not there yet. */
    var kept by remember { mutableStateOf(script?.takeIf { s -> library.scripts.any { it.id == s.id } }) }
    fun keep() {
        val text = body.text.trim().toString()
        if (text.isEmpty()) return
        val name = title.text.trim().toString().ifEmpty { text.lineSequence().first().take(48) }
        if (kept?.let { it.title == name && it.body == text } == true) return
        kept = (kept ?: script ?: Script(title = "", body = "")).copy(title = name, body = text, edited = System.currentTimeMillis()).also(library::put)
    }
    fun leave() {
        keep()
        kept?.let { k -> if (library.current?.id != k.id) library.change { it.copy(open = k.id) } }
        activity.page = MainActivity.Page.Prompter
    }
    // Whoever goes to another app in the middle of a script finds it here again, also when the phone closed this app meanwhile.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { keep() }
    BackHandler { leave() }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).imePadding().padding(horizontal = 12.dp)) {
        Head(stringResource(if (script == null) R.string.new_script else R.string.edit), ::leave) {
            Box(Modifier.clip(RoundedCornerShape(20.dp)).background(Blue).clickable(role = Role.Button) { leave() }.testTag("done").padding(horizontal = 18.dp, vertical = 10.dp)) { Text(stringResource(R.string.done), color = Color(0xFF00102B), fontWeight = FontWeight.SemiBold) }
        }
        Field(title, stringResource(R.string.title), Modifier.fillMaxWidth().testTag("title"), TextStyle(Color.White, 20.sp, FontWeight.SemiBold, lineHeight = 26.sp), one = true)
        Field(body, stringResource(R.string.paste), Modifier.fillMaxWidth().weight(1f).testTag("body"), TextStyle(Color.White, 18.sp, lineHeight = 27.sp), one = false)
        Count(body, library.options.wpm)
    }
}

/** By itself, so a letter typed draws this line again and not the page. */
@Composable
private fun Count(body: TextFieldState, wpm: Int) {
    val text by remember(body) { derivedStateOf { body.text.toString() } }
    Text(countOf(text, wpm), Modifier.padding(8.dp), color = Quiet, fontSize = 14.sp, lineHeight = 18.sp)
}

/** The field holds its text itself. One that gets its text back from the page after every letter loses and doubles letters in a long script on a slow phone. */
@Composable
private fun Field(state: TextFieldState, hint: String, modifier: Modifier, style: TextStyle, one: Boolean) {
    BasicTextField(
        state, modifier.padding(8.dp),
        inputTransformation = { if (length > ScriptFile.LONGEST) replace(ScriptFile.LONGEST, length, "") },
        textStyle = style, keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        lineLimits = if (one) TextFieldLineLimits.SingleLine else TextFieldLineLimits.Default, cursorBrush = SolidColor(Blue),
        decorator = { inner -> Box { if (state.text.isEmpty()) Text(hint, color = Quiet, style = style.copy(color = Quiet)); inner() } },
    )
}

@Composable
internal fun Choice(title: String, note: String? = null, onClick: (() -> Unit)? = null, tag: String = "", end: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier).testTag(tag).heightIn(min = 52.dp).padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title)
            if (note != null) Text(note, color = Quiet, fontSize = 14.sp, lineHeight = 19.sp)
        }
        end()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(activity: MainActivity, script: Script?, language: String?, close: () -> Unit) {
    val library = Library.of(activity)
    val speech = Speech.of(activity)
    val shop = Shop.of(activity)
    val o = library.options
    var choosing by remember { mutableStateOf(false) }
    ModalBottomSheet(close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = Color(0xFF15181B), contentColor = Color.White) {
        // A sheet is a window of its own, which does not take over that tags count as resource ids.
        Column(Modifier.semantics { testTagsAsResourceId = true }.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            if (choosing && script != null) {
                Head(stringResource(R.string.voice_language), { choosing = false })
                val all = remember { speech.languages.map { it to Speech.nameOf(it) }.sortedBy { it.second.lowercase() } }
                Choice(stringResource(R.string.by_itself), onClick = { library.put(script.copy(language = null)); choosing = false }) { if (script.language == null) Icon(painterResource(R.drawable.ic_check), null, tint = Blue) }
                for ((code, name) in all) {
                    val pack = speech.pack(code)!!
                    Choice(name, if (speech.ready(pack)) null else stringResource(R.string.once, pack.megabytes), { library.put(script.copy(language = code)); if (o.voice) speech.fetch(pack); choosing = false }) { if (script.language == code) Icon(painterResource(R.drawable.ic_check), null, tint = Blue) }
                }
                return@Column
            }
            Label(stringResource(R.string.size), "${o.textSize}")
            Slider(o.textSize.toFloat(), { v -> library.change { it.copy(textSize = v.roundToInt()) } }, Modifier.testTag("size"), valueRange = Library.sizes(activity).let { it.first.toFloat()..it.last.toFloat() })
            Label(stringResource(R.string.fixed), stringResource(R.string.wpm, o.wpm))
            Slider(o.wpm.toFloat(), { v -> library.change { it.copy(wpm = (v / 5).roundToInt() * 5) } }, Modifier.testTag("speed"), valueRange = 60f..260f)
            if (script != null && language != null) Choice(stringResource(R.string.voice_language), Speech.nameOf(language), { choosing = true }, "language")
            Choice(stringResource(R.string.show_camera), stringResource(R.string.show_camera_note), tag = "camera") { Switch(o.camera, { v -> library.change { it.copy(camera = v) } }) }
            Choice(stringResource(R.string.countdown)) { Switch(o.countdown, { v -> library.change { it.copy(countdown = v) } }) }
            Choice(stringResource(R.string.mirror)) { Switch(o.mirror, { v -> library.change { it.copy(mirror = v) } }) }
            Choice(stringResource(R.string.remote), stringResource(R.string.remote_note), tag = "remote")
            Column(Modifier.padding(vertical = 10.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card).padding(8.dp)) {
                if (library.pro) {
                    Choice(stringResource(R.string.pro_on, stringResource(R.string.pro_name)), stringResource(R.string.pro_manage), { activity.web(Store.SUBSCRIPTIONS) })
                } else {
                    Choice(stringResource(R.string.get, stringResource(R.string.pro_name)), stringResource(R.string.some_left, library.freeLeft, Library.FREE_TAKES), { close(); activity.page = MainActivity.Page.Pro(MainActivity.Why.SETTINGS) }, "pro")
                    Choice(stringResource(R.string.restore), onClick = { shop.owned(ask = true) })
                }
                shop.news?.let { Text(newsText(it), Modifier.padding(8.dp), color = Quiet, fontSize = 14.sp, lineHeight = 19.sp) }
            }
            Text(stringResource(R.string.stays), Modifier.padding(8.dp), color = Quiet, fontSize = 14.sp, lineHeight = 20.sp)
            Choice(stringResource(R.string.rate, stringResource(R.string.app_name)), onClick = { runCatching { activity.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(Store.IN_APP))) }.onFailure { activity.web(Store.PAGE) } })
            Choice(stringResource(R.string.share_app, stringResource(R.string.app_name)), onClick = { activity.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, Store.PAGE), null)) })
            Choice(stringResource(R.string.contact), onClick = { activity.web("https://yapcam.cc/support") })
            Choice(stringResource(R.string.privacy), onClick = { activity.web("https://yapcam.cc/legal/privacy") })
            Choice(stringResource(R.string.terms), onClick = { activity.web("https://yapcam.cc/legal/terms") })
            Choice(stringResource(R.string.about_speech), "sherpa-onnx, Kroko ASR, PengChengStarling, Vosk", { activity.web("https://github.com/founden-bot/yapscroll-android/blob/main/NOTICE.md") })
            Text(stringResource(R.string.version, BuildConfig.VERSION_NAME), Modifier.padding(8.dp), color = Quiet, fontSize = 13.sp)
        }
    }
}

@Composable
internal fun Label(name: String, value: String) = Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp)) { Text(name, Modifier.weight(1f)); Text(value, color = Quiet) }

@Composable
private fun newsText(news: Shop.News) = when (news) {
    Shop.News.BOUGHT -> stringResource(R.string.pro_on, stringResource(R.string.pro_name))
    Shop.News.PENDING -> stringResource(R.string.pending, stringResource(R.string.pro_name))
    Shop.News.FAILED -> stringResource(R.string.unreachable)
    Shop.News.NOTHING_FOUND -> stringResource(R.string.nothing_found, stringResource(R.string.pro_name))
}

/** What Pro is and costs, in the store's own prices for this person. */
@Composable
fun ProPage(activity: MainActivity, why: MainActivity.Why) {
    val library = Library.of(activity)
    val shop = Shop.of(activity)
    val pro = stringResource(R.string.pro_name)
    val plans = shop.plans
    var chosen by remember { mutableStateOf(Shop.Period.YEAR) }
    val plan = plans.firstOrNull { it.period == chosen } ?: plans.firstOrNull()
    var reviewTaps by remember { mutableIntStateOf(0) }
    var reviewDialog by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shop.news = null; shop.open() }
    fun leave() { activity.page = MainActivity.Page.Prompter }
    val close: @Composable () -> Unit = { RoundIcon(R.drawable.ic_close, stringResource(R.string.close), Modifier.testTag("back"), ground = Color.Transparent, onClick = ::leave) }
    val what: @Composable () -> Unit = {
        Text(
            when { why == MainActivity.Why.FIRST_TAKE -> stringResource(R.string.saved); why == MainActivity.Why.FIRST_READ -> stringResource(R.string.that_was); else -> pro },
            Modifier.testTag("pro-headline").clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                if (!library.pro) {
                    reviewTaps++
                    if (reviewTaps >= 5) { reviewTaps = 0; reviewDialog = true }
                }
            },
            fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold,
        )
        val trial = plans.firstOrNull { it.period == Shop.Period.YEAR }?.trialDays ?: 0
        Text(when {
            library.pro -> stringResource(R.string.yours)
            why == MainActivity.Why.USED -> stringResource(R.string.used, Library.FREE_TAKES)
            why == MainActivity.Why.FLOATS_USED -> stringResource(R.string.float_used, Library.FREE_FLOATS)
            why == MainActivity.Why.FIRST_FLOAT -> stringResource(R.string.float_left, library.floatsLeft, Library.FREE_FLOATS)
            why == MainActivity.Why.FIRST_READ && trial > 0 -> stringResource(R.string.like_that_trial, pro, lengthOf(trial))
            why == MainActivity.Why.FIRST_READ -> stringResource(R.string.like_that, pro, Library.FREE_TAKES)
            else -> stringResource(R.string.every_take)
        }, color = Quiet)
        for ((icon, title, note) in listOf(Triple(R.drawable.ic_mic, R.string.f1, R.string.f1_note), Triple(R.drawable.ic_float, R.string.float_over, R.string.float_note), Triple(R.drawable.ic_check, R.string.f2, R.string.f2_note)))
            Row(verticalAlignment = Alignment.Top) {
                Box(Modifier.padding(top = 2.dp, end = 12.dp).size(36.dp).clip(CircleShape).background(Card), Alignment.Center) { Icon(painterResource(icon), null, Modifier.size(18.dp), tint = Blue) }
                Column { Text(stringResource(title), fontWeight = FontWeight.SemiBold); Text(stringResource(note), color = Quiet, fontSize = 14.sp, lineHeight = 20.sp) }
            }
    }
    val offers: @Composable () -> Unit = {
        if (plans.isEmpty()) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Card).padding(16.dp), Arrangement.spacedBy(10.dp)) {
            if (shop.unreachable) { Text(stringResource(R.string.unreachable), color = Quiet); WideButton(stringResource(R.string.again), filled = false) { shop.open() } }
            else for (i in 0..2) Box(Modifier.fillMaxWidth().heightIn(min = 40.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF262A30)))
        }
        for (p in plans) PlanCard(p, p == plan) { chosen = p.period }
        shop.news?.let { Text(newsText(it), color = Quiet) }
    }
    val small: @Composable () -> Unit = {
        Text(stringResource(R.string.renews), color = Quiet, fontSize = 13.sp, lineHeight = 18.sp)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(18.dp)) { Link(R.string.terms) { activity.web("https://yapcam.cc/legal/terms") }; Link(R.string.privacy) { activity.web("https://yapcam.cc/legal/privacy") }; Link(R.string.restore) { shop.owned(ask = true) } }
    }
    val buttons: @Composable () -> Unit = {
        if (library.pro) WideButton(stringResource(R.string.done), Modifier.fillMaxWidth(), onClick = ::leave)
        else {
            WideButton(when { plan == null -> stringResource(R.string.go_on); plan.trialDays > 0 -> stringResource(R.string.start_trial); plan.period == Shop.Period.ONCE -> stringResource(R.string.buy_for, plan.price); else -> stringResource(R.string.subscribe_for, per(plan)) }, Modifier.fillMaxWidth().testTag("buy"), enabled = plan != null) { plan?.let { shop.buy(activity, it) } }
            WideButton(if (why == MainActivity.Why.USED) stringResource(R.string.fixed_instead) else if (why == MainActivity.Why.SETTINGS) stringResource(R.string.keep_free, Library.FREE_TAKES) else stringResource(R.string.not_now), Modifier.fillMaxWidth().testTag("later"), filled = false) {
                if (why == MainActivity.Why.USED) library.change { it.copy(voice = false) }
                leave()
            }
        }
    }
    val gap = Arrangement.spacedBy(10.dp)
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        // A phone on its side is too low for everything below each other: the prices stand beside what they buy.
        if (maxHeight < 480.dp && maxWidth > maxHeight) Row(Modifier.fillMaxSize().padding(8.dp)) {
            close()
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp), gap) { what(); if (!library.pro) small() }
            Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 12.dp)) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) { if (!library.pro) offers() }
                Column(Modifier.padding(top = 8.dp), Arrangement.spacedBy(6.dp)) { buttons() }
            }
        } else Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(8.dp)) { close() }
            Column(Modifier.weight(1f).widthIn(max = 520.dp).verticalScroll(rememberScrollState()).padding(horizontal = 22.dp), gap) { what(); if (!library.pro) { offers(); small(); Spacer(Modifier.size(4.dp)) } }
            Column(Modifier.widthIn(max = 520.dp).padding(horizontal = 22.dp, vertical = 12.dp), Arrangement.spacedBy(8.dp)) { buttons() }
        }
    }
    if (reviewDialog) ReviewCodeDialog(onUnlocked = { library.grantReviewAccess() }, onDismiss = { reviewDialog = false })
}

@Composable
private fun Link(text: Int, onClick: () -> Unit) = Text(stringResource(text), Modifier.clickable(role = Role.Button, onClick = onClick).padding(vertical = 8.dp), color = Quiet, fontSize = 13.sp, lineHeight = 18.sp, textDecoration = TextDecoration.Underline)

/** "1 week" or "3 days", in the phone's language. */
private fun lengthOf(days: Int): String = MeasureFormat.getInstance(ULocale.getDefault(), MeasureFormat.FormatWidth.WIDE).format(if (days % 7 == 0) Measure(days / 7, MeasureUnit.WEEK) else Measure(days, MeasureUnit.DAY))

@Composable
private fun per(p: Shop.Plan) = stringResource(if (p.period == Shop.Period.YEAR) R.string.per_year else R.string.per_month, p.price)

@Composable
private fun PlanCard(p: Shop.Plan, on: Boolean, choose: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    val monthly = if (p.period == Shop.Period.YEAR && p.micros > 0) NumberFormat.getCurrencyInstance(Locale.getDefault()).apply { currency = Currency.getInstance(p.currency); if ((currency?.defaultFractionDigits ?: 2) == 0) maximumFractionDigits = 0 }.format(p.micros / 12 / 1_000_000.0) else ""
    Row(Modifier.fillMaxWidth().clip(shape).background(if (on) Color(0x33438CFF) else Card).border(if (on) 2.dp else 1.dp, if (on) Blue else Line, shape).clickable(role = Role.RadioButton, onClick = choose).testTag("plan-${p.period}").padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(stringResource(when (p.period) { Shop.Period.YEAR -> R.string.yearly; Shop.Period.MONTH -> R.string.monthly; else -> R.string.lifetime }), fontWeight = FontWeight.SemiBold)
            Text(when (p.period) {
                Shop.Period.YEAR -> if (p.trialDays > 0) stringResource(R.string.free_then, lengthOf(p.trialDays), per(p)) else if (monthly.isNotEmpty()) stringResource(R.string.month_billed_yearly, monthly) else stringResource(R.string.any_time)
                Shop.Period.MONTH -> stringResource(R.string.any_time)
                else -> stringResource(R.string.for_good)
            }, color = Quiet, fontSize = 14.sp, lineHeight = 19.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            if (p.period == Shop.Period.YEAR) Text(stringResource(R.string.best), Modifier.clip(RoundedCornerShape(8.dp)).background(Blue).padding(horizontal = 8.dp, vertical = 2.dp), color = Color(0xFF00102B), fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(p.price, fontWeight = FontWeight.SemiBold)
        }
    }
}
