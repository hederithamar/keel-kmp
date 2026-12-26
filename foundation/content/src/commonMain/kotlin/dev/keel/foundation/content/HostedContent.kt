package dev.keel.foundation.content

import dev.keel.foundation.common.AppLanguage
import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.attempt
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.common.AppVersion
import dev.keel.foundation.domain.NoCrashReporter
import dev.keel.foundation.domain.AppVisibility
import dev.keel.foundation.domain.ContentGate
import dev.keel.foundation.domain.GateReply
import dev.keel.foundation.domain.NoContentGate
import dev.keel.foundation.domain.LanguageSettings
import dev.keel.foundation.domain.ContentSignals
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import dev.keel.foundation.domain.NoAnalytics
import dev.keel.foundation.domain.CrashReporter
import dev.keel.foundation.domain.AnalyticsTracker
import dev.keel.foundation.startup.InitContext
import dev.keel.foundation.startup.InitPhase
import dev.keel.foundation.startup.Initializer
import com.russhwolf.settings.Settings
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.ContributesIntoSet
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.Provider
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metro.binding
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.plugins.expectSuccess
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readRawBytes
import io.ktor.http.isSuccess
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * What the app reads from Hosting (`{layoutsBaseUrl}…`): screens, branch directory, configuration.
 *
 * Everything is stored on the phone and **is not requested again until it changes**. How it is known to have changed:
 * `manifest.json` (generated on every deploy) carries a hash per file. The app checks it at startup and, while the
 * app is open, once more than [MANIFEST_TTL] has passed; it only downloads the files whose hash changed.
 * Deploying = every phone updates at its next check. "Pull to refresh" forces the check.
 *
 * **Nobody waits on the network for what they already have:** if it is time to check the manifest and what is saved
 * matches the last known one, `get` returns it instantly and checks in the background; what changed is announced in
 * `changes` and downloaded on the next `get`. Only what was never downloaded, or is already known to have changed,
 * waits.
 *
 * With no manifest (no network the first time, or a file that is not listed in it) a time-based validity is used
 * ([UNLISTED_TTL]). With no network, always the last saved copy.
 *
 * **Minimum version:** a file can require an app version (`"minApp": "1.1.0"` in the file; the manifest gathers it
 * into `minApp`). An older app does not download it or get told it changed: it keeps its saved copy or the bundled one.
 * The saved one only if this same build downloaded it: a copy from an earlier build is older than the one the app
 * ships with, so `get` returns null and whoever asks uses the bundled one (desktop used to stay with a home screen
 * from weeks ago). That way new content does not reach an app that cannot display it.
 *
 * **Languages:** whoever asks names the file without its language ("screens/home.json") and gets it in the person's:
 * `{language}/{path}`, or the fallback language's if that one is not published, or `{path}` if it has no languages
 * ([ContentLanguages]). The fallback is per file: a file never mixes languages. [language] says which one it came in.
 *
 * **Only for some people:** what Hosting cannot protect comes from the [ContentGate], under the same path. Its catalog
 * (what this account may download) counts as part of the manifest: what is no longer in it, or belongs to another
 * account, is removed from the phone, and so is what Hosting stops publishing. With no network, what is saved stays.
 */
interface HostedContent {
    /** Paths whose saved content stopped being current after a check: whoever shows them requests them again. */
    val changes: SharedFlow<Set<String>>

    /** The saved copy, with no network (to draw the first frame). */
    fun cached(path: String): String?

    /** The current content: the saved copy if it is up to date; otherwise from the server (and saved). Null if there never was any. */
    suspend fun get(path: String): String?

    /**
     * A file that is not text (a PDF), downloaded on the spot and not saved: it is requested only
     * when the person is about to send it. Null with no network or if it does not exist.
     */
    suspend fun bytes(path: String): ByteArray? = null

    /**
     * Where [path] is downloaded from, for what the app does not read itself (an audio, an image). Null with no network the
     * first time, or if this person may not have it. Its session expires in an hour: ask again every time it is used.
     */
    suspend fun source(path: String): FileSource? = null

    /**
     * What there is for this person in [folder] ("pieces/catalog/"): a list that names content comes split, one file per
     * content, so nobody learns of what they may not see. In no particular order. Read them with [pieces].
     */
    suspend fun paths(folder: String): List<String> = emptyList()

    /** [paths] according to what is already known, with no network. */
    fun cachedPaths(folder: String): List<String> = emptyList()

    /**
     * The contents this person gets from the [ContentGate], by slug; null when there is no gate or it has not answered yet.
     * What is missing from it cannot be opened, even if nobody turned it off.
     */
    val granted: StateFlow<Set<String>?> get() = NothingGranted

    /** The language [path] comes in for this person ("es"): the app's, or the fallback's when it is not translated yet. */
    fun language(path: String): String = AppLanguage.code

    /** The person changed the app's language: what comes in another file now is announced in [changes]. */
    suspend fun languageChanged() {}

    /** Checks the manifest if it has expired (or always, with [force]). */
    suspend fun sync(force: Boolean = false)

    /** Removes the saved copy of [path], in every language: what is no longer offered does not stay on the phone. [get] downloads it again. */
    suspend fun forget(path: String) {}

    /** What only the [ContentGate] hands, by content slug, for whoever administers it. Empty with no gate; null if it could not be read. */
    suspend fun gated(): Map<String, GatedContent>? = emptyMap()

    /** Another account signed in, or this one signed out: what only the previous one could see goes away. */
    suspend fun accountChanged() {}

    /**
     * What is saved for [path] right away (if any), then the current one, and again every time a deploy changes it. It
     * does not repeat text equal to the previous one and it never completes. It is the way to read something that is
     * shown while the app is open: whoever uses it does not have to remember to listen to [changes].
     * With nothing saved and no network it emits null once.
     */
    fun observe(path: String): Flow<String?> = channelFlow {
        val stale = Channel<Unit>(Channel.CONFLATED)
        // Listen before reading: a change that arrives while downloading is not lost.
        launch(start = CoroutineStart.UNDISPATCHED) { changes.collect { if (path in it) stale.trySend(Unit) } }
        var last = cached(path)
        if (last != null) send(last)
        val first = get(path)
        if (first != null && first != last) send(first) else if (last == null) send(null)
        if (first != null) last = first
        for (signal in stale) {
            val fresh = get(path) ?: continue
            if (fresh != last) {
                last = fresh
                send(fresh)
            }
        }
    }

    /**
     * The backend release number carried by the latest manifest (`2026.11.26.1`; in test
     * `dev.2026.11.26.<commit>`). null if there is no manifest yet.
     */
    val release: String? get() = null
}

private val NothingGranted: StateFlow<Set<String>?> = MutableStateFlow(null)

/** Where a file is: its [url] and, if only some people may have it, the [session] to show there. */
data class FileSource(val url: String, val session: String? = null)

/**
 * Every piece of the list [whole], which comes split in [folder] ([HostedContent.paths]); where it is not split (a server
 * from before the gate), the whole list as the only piece. Empty: there is nothing for this person. Null: some piece could
 * not be read, so what was known stays (half a list would look like the rest was removed).
 */
suspend fun HostedContent.pieces(folder: String, whole: String): List<String>? = coroutineScope {
    val split = paths(folder)
    when {
        split.isNotEmpty() -> split.map { path -> async { get(path) } }.awaitAll().takeIf { null !in it }?.filterNotNull()
        // The server says what it has, and neither the pieces nor the list are for this person.
        cachedPaths("").isNotEmpty() && cachedPaths(whole).isEmpty() -> emptyList()
        else -> get(whole)?.let(::listOf)
    }
}

/** The [pieces] saved on the phone, with no network; if some are missing, the whole list from before, if it is still there. */
fun HostedContent.cachedPieces(folder: String, whole: String): List<String> {
    val split = cachedPaths(folder).map(::cached)
    return if (split.isNotEmpty() && null !in split) split.filterNotNull() else cached(whole)?.let(::listOf) ?: split.filterNotNull()
}

/**
 * [release]: the release number. [files]: each file's hash. [minApp]: the minimum app version that each file that
 * declares one requires. [gate]: the address of the [ContentGate]; null = this server has none.
 */
@Serializable
internal data class Manifest(
    val schemaVersion: Int = 1,
    val release: String? = null,
    val files: Map<String, String> = emptyMap(),
    val minApp: Map<String, String> = emptyMap(),
    val gate: String? = null,
)

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<HostedContent>())
class ManifestHostedContent(
    config: AppConfig,
    private val settings: Settings,
    private val files: ContentFiles = SettingsContentFiles(settings),
    private val gate: ContentGate = NoContentGate,
    private val httpClient: Provider<HttpClient>,
) : HostedContent {
    private val base = config.layoutsBaseUrl?.trimEnd('/')
    private val manifestLock = Mutex()
    private val fetchLocks = mutableMapOf<String, Mutex>()
    private val locksLock = Mutex()

    /** What Hosting publishes. */
    private var hosted: Manifest? = settings.getStringOrNull(KEY_MANIFEST)?.let(::parseManifest)

    /** What the gate lets this account download. Another account's does not count, even before it is removed. */
    private var grantNow: Granted? = settings.getStringOrNull(KEY_GRANTED)
        ?.let { attempt { json.decodeFromString(Granted.serializer(), it) }.getOrNull() }

    private val _granted = MutableStateFlow(slugsOfAccount())
    override val granted: StateFlow<Set<String>?> = _granted.asStateFlow()

    private fun slugsOfAccount(): Set<String>? = grantNow?.takeIf { it.account == gate.account }?.content?.keys

    /** Both together: a path of the gate wins over the same one in Hosting. */
    private var manifest: Manifest? = merged()

    private fun merged(): Manifest? {
        val mine = grantNow?.takeIf { it.account == gate.account }?.files.orEmpty()
        return if (mine.isEmpty()) hosted else (hosted ?: Manifest()).let { it.copy(files = it.files + mine) }
    }

    override val release: String? get() = manifest?.release

    /** Where [path] can be, best first: the person's language, the fallback's and the file with no language. */
    private fun places(path: String, manifest: Manifest? = this.manifest): List<String> = ContentLanguages.places(path).filter {
        // A translation that needs a newer app gives way to the fallback's file; that one follows its own rule (see `fetch`).
        it == path || (it in manifest?.files.orEmpty() && (ContentLanguages.isFallback(it) || !tooNew(it, manifest)))
    }

    override fun language(path: String): String = ContentLanguages.of(places(path).first())

    override suspend fun languageChanged() {
        val translated = manifest?.files.orEmpty().keys.filter { ContentLanguages.withoutLanguage(it) != it }
        translated.map(ContentLanguages::withoutLanguage).toSet().takeIf { it.isNotEmpty() }?.let { _changes.emit(it) }
    }

    /** The saved copy in the best language there is one in: without network, better in another language than nothing. */
    override fun cached(path: String): String? = places(path).firstNotNullOfOrNull(::saved)

    /** This app's version, for each file's minimum version (tests set another). */
    internal var appVersion: String = AppVersion.name

    /** This build's number: a copy saved by an earlier build does not beat the bundled one. */
    internal var appBuild: Int = AppVersion.build

    /** true if [path] was saved by a build earlier than this one (or one that did not record it). */
    private fun savedByOlderBuild(path: String): Boolean = settings.getInt(KEY_BUILD + path, 0) < appBuild

    /** true if the file requires a newer app version than this one: it is not downloaded and whatever copy exists stays. */
    private fun tooNew(path: String, manifest: Manifest?): Boolean =
        manifest?.minApp?.get(path)?.let { !AppVersion.isAtLeast(appVersion, it) } == true

    /** When the manifest was checked in this run (0 = not yet). */
    private var checkedAt = 0L

    private val _changes = MutableSharedFlow<Set<String>>(extraBufferCapacity = 4)
    override val changes: SharedFlow<Set<String>> = _changes.asSharedFlow()

    /** From its file; what was stored before (in `Settings`) moves to a file the first time and is removed from `Settings`. */
    private fun saved(path: String): String? {
        // An empty one is not a copy: the phone turned off while it was being written.
        files.read(path)?.takeIf { it.isNotEmpty() }?.let { return it }
        if (files is SettingsContentFiles) return null
        val old = settings.getStringOrNull(SettingsContentFiles.KEY + path) ?: return null
        files.write(path, old)
        settings.remove(SettingsContentFiles.KEY + path)
        return old
    }

    override suspend fun sync(force: Boolean) {
        val url = base ?: return
        manifestLock.withLock {
            if (!force && !syncDue()) return
            if (syncHosting(url)) syncGate()
        }
    }

    /** false if Hosting did not answer: then the gate is not asked either. */
    private suspend fun syncHosting(url: String): Boolean {
        // "Only if changed": with the previous response's hash (ETag), Hosting answers 304 with no body if it is unchanged.
        val etag = settings.getStringOrNull(KEY_ETAG)?.takeIf { hosted != null }
        val response = try {
            httpClient().get("$url/$MANIFEST") {
                expectSuccess = false
                etag?.let { header(HttpHeaders.IfNoneMatch, it) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } ?: return false
        if (response.status == HttpStatusCode.NotModified) {
            checkedAt = now()
            return true
        }
        if (!response.status.isSuccess()) return false
        val fresh = try {
            parseManifest(response.bodyAsText())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } ?: return false
        checkedAt = now()
        response.headers[HttpHeaders.ETag]?.let { settings.putString(KEY_ETAG, it) } ?: settings.remove(KEY_ETAG)
        hosted = fresh
        settings.putString(KEY_MANIFEST, json.encodeToString(Manifest.serializer(), fresh))
        adopt()
        return true
    }

    /** Asks the gate what this account may download. With no answer, what was known stays. Under [manifestLock]. */
    private suspend fun syncGate() {
        val account = gate.account
        if (grantNow != null && grantNow?.account != account) grant(null)
        val url = hosted?.gate?.trimEnd('/')
        if (url == null || account == null) return grant(null)
        // The session was restored after this class read what was saved: from now on it counts, even if the gate does not answer.
        if (grantNow != null && _granted.value == null) {
            adopt(grantNow?.slugs?.keys.orEmpty())
            _granted.value = slugsOfAccount()
        }
        gateAskedAt = now()
        gateAskedFor = account
        when (val reply = gate.catalog(url, grantNow?.etag)) {
            is GateReply.Delivered -> attempt { json.decodeFromString(GateCatalog.serializer(), reply.body.decodeToString()) }.getOrNull()
                // The session may have changed while it answered: that answer is for another account.
                ?.takeIf { gate.account == account }
                ?.let { grant(Granted(account, reply.etag, it.content)) }
            GateReply.Unchanged, GateReply.Unavailable, GateReply.Denied -> Unit
        }
    }

    /** From now on the gate gives [new]; the copies of what it no longer gives are removed. */
    private suspend fun grant(new: Granted?) {
        val old = grantNow
        if (old == new) return
        grantNow = new
        val gone = old?.slugs?.keys.orEmpty() - new?.slugs?.keys.orEmpty()
        gone.forEach { remove(it) }
        val arrived = new?.slugs?.keys.orEmpty() - old?.slugs?.keys.orEmpty()
        // Written last: if the app closes halfway, the next run still knows what was left to remove.
        if (new == null) settings.remove(KEY_GRANTED) else settings.putString(KEY_GRANTED, json.encodeToString(Granted.serializer(), new))
        // Also what arrived: a screen that asked before signing in, or before it was opened to them, asks again.
        adopt(gone + arrived)
        _granted.value = slugsOfAccount()
    }

    /**
     * The manifest changed: announces what is saved and stopped being current, and what [moved] (what this account just
     * got from the gate, or lost).
     */
    private suspend fun adopt(moved: Set<String> = emptySet()) {
        val before = manifest
        val previous = before?.files.orEmpty()
        val fresh = merged() ?: return
        manifest = fresh
        // What is no longer published does not stay on the phone: it may have moved behind the gate.
        // One that only moved to another language keeps its copy until the new one arrives.
        // Also by its saved hash: an older version of the app kept the copy when it stopped being published.
        val kept = settings.keys.filter { it.startsWith(KEY_HASH) }.map { it.removePrefix(KEY_HASH) }
        val gone = (previous.keys + kept - fresh.files.keys).filter { path ->
            saved(path) != null && ContentLanguages.everyPlace(ContentLanguages.withoutLanguage(path)).none { it in fresh.files }
        }
        gone.forEach { remove(it) }
        // What is saved and no longer matches: tell whoever shows it so they request it again.
        // Also what now requires a newer version and was saved by an earlier build: that copy stops being shown
        // and whoever asks for it falls back to the bundled one.
        val stale = fresh.files.filter { (path, hash) ->
            previous[path] != hash && saved(path) != null && (!tooNew(path, fresh) || savedByOlderBuild(path))
        }.keys.mapTo(mutableSetOf(), ContentLanguages::withoutLanguage)
        // And what is now published in the person's language and they were reading in another.
        fresh.files.keys.map(ContentLanguages::withoutLanguage).toSet().filterTo(stale) { path ->
            val old = places(path, before).first()
            old != places(path, fresh).first() && saved(old) != null
        }
        (moved + gone).mapTo(stale, ContentLanguages::withoutLanguage)
        if (stale.isNotEmpty()) _changes.emit(stale)
    }

    override suspend fun gated(): Map<String, GatedContent>? {
        if (hosted == null) sync()
        val url = (hosted ?: return null).gate?.trimEnd('/') ?: return emptyMap()
        val reply = gate.contents(url) as? GateReply.Delivered ?: return null
        return attempt { json.decodeFromString(GateContents.serializer(), reply.body.decodeToString()).content }.getOrNull()
    }

    override suspend fun accountChanged() {
        if (grantNow?.account == gate.account && gate.account == null) return
        manifestLock.withLock { syncGate() }
    }

    /** When the gate was last asked in this run (0 = not yet). */
    private var gateAskedAt = 0L

    /** For which account it was asked. */
    private var gateAskedFor: String? = null

    /** Where the background check runs (tests set their own). */
    internal var background: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var backgroundSync: Job? = null

    private fun syncDue() = checkedAt == 0L || now() - checkedAt >= MANIFEST_TTL.inWholeMilliseconds

    /** What is saved for [path], if it is up to date according to the last known manifest (the previous run's one works). */
    private fun savedUpToDate(path: String): String? {
        val body = saved(path) ?: return null
        if (tooNew(path, manifest)) return body.takeUnless { savedByOlderBuild(path) }
        val expected = manifest?.files?.get(path)
        val fresh = if (expected != null) settings.getStringOrNull(KEY_HASH + path) == expected
        else now() - settings.getLong(KEY_TIME + path, 0L) < UNLISTED_TTL.inWholeMilliseconds
        return body.takeIf { fresh }
    }

    /**
     * Someone just signed in and the gate has not said what they get: it is asked before looking for anything, or everything
     * would seem to be missing. If it does not answer, it is not insisted on for a moment.
     */
    private suspend fun awaitGrant() {
        if (!grantPending()) return
        manifestLock.withLock { if (grantPending()) syncGate() }
    }

    private fun grantPending(): Boolean {
        val account = gate.account ?: return false
        if (hosted?.gate == null || grantNow?.account == account) return false
        return gateAskedFor != account || now() - gateAskedAt >= GRANT_RETRY.inWholeMilliseconds
    }

    override suspend fun paths(folder: String): List<String> {
        if (base == null) return emptyList()
        val known = cachedPaths(folder)
        if (known.isEmpty() || !syncDue()) sync() else checkInBackground()
        awaitGrant()
        return cachedPaths(folder)
    }

    override fun cachedPaths(folder: String): List<String> =
        // What asks for a newer app and was never saved does not count: it cannot be read.
        manifest?.files.orEmpty().keys.filter { !tooNew(it, manifest) || saved(it) != null }
            .map(ContentLanguages::withoutLanguage).filter { it.startsWith(folder) }.distinct()

    override suspend fun source(path: String): FileSource? {
        val url = base ?: return null
        // Whoever pressed play does not wait for the manifest: what is already known serves, and it is checked behind.
        if (syncDue() && manifest != null) checkInBackground() else sync()
        awaitGrant()
        val place = places(path).first()
        val slug = slugOf(place) ?: return if (hosted?.gate == null) FileSource("$url/$place") else null
        val gateUrl = hosted?.gate?.trimEnd('/')?.takeIf { it.startsWith("https://") } ?: return null
        return gate.session()?.let { FileSource("$gateUrl/content/$slug/$place", it) }
    }

    override suspend fun bytes(path: String): ByteArray? {
        val url = base ?: return null
        awaitGrant()
        val place = places(path).first()
        fromGate(place)?.let { return (it as? GateReply.Delivered)?.body }
        return attempt {
            val response = httpClient().get("$url/$place")
            if (response.status.isSuccess()) response.readRawBytes() else null
        }.getOrNull()
    }

    override suspend fun get(path: String): String? {
        val url = base ?: return null
        // It is time to check the manifest (on opening the app, or every [MANIFEST_TTL]) and what is saved matches the
        // last known one: it is returned now and the check continues in the background. If it changed, [changes] announces
        // it and the next `get` downloads it. That way no screen waits on the network to show what it already has.
        if (syncDue()) {
            savedUpToDate(places(path).first())?.let { saved ->
                checkInBackground()
                return saved
            }
        }
        sync()
        awaitGrant()
        return find(url, path) ?: if (askGateAgain(path)) find(url, path) else null
    }

    private fun checkInBackground() {
        if (backgroundSync?.isActive != true) backgroundSync = background.launch { sync() }
    }

    private suspend fun find(url: String, path: String): String? {
        val places = places(path)
        return fetch(url, places.first()) ?: places.drop(1).firstNotNullOfOrNull(::saved)
    }

    /** [path] is nowhere: maybe it was just opened to this person and the catalog is from before. true if it now has it. */
    private suspend fun askGateAgain(path: String): Boolean {
        if (hosted?.gate == null || gate.account == null || now() - gateAskedAt < GATE_RETRY.inWholeMilliseconds) return false
        manifestLock.withLock { syncGate() }
        return slugOf(places(path).first()) != null
    }

    /** The content [place] belongs to, if this account gets it from the gate. */
    private fun slugOf(place: String): String? = grantNow?.takeIf { it.account == gate.account }?.slugs?.get(place)

    /** What the gate says about [place]; null if it is not one of its files. */
    private suspend fun fromGate(place: String): GateReply? {
        val url = hosted?.gate?.trimEnd('/') ?: return null
        val reply = gate.file(url, slugOf(place) ?: return null, place)
        // It is no longer this person's: the next question to the gate updates the rest of the catalog.
        if (reply == GateReply.Denied) checkedAt = 0L
        return reply
    }

    override suspend fun forget(path: String) {
        ContentLanguages.everyPlace(path).forEach { remove(it) }
    }

    /** Removes the copy at [place]. Same lock as the download: one in progress does not write it back afterwards. */
    private suspend fun remove(place: String) = locksLock.withLock { fetchLocks.getOrPut(place) { Mutex() } }.withLock { erase(place) }

    private fun erase(place: String) {
        files.remove(place)
        settings.remove(SettingsContentFiles.KEY + place)
        listOf(KEY_HASH, KEY_TIME, KEY_BUILD).forEach { settings.remove(it + place) }
    }

    /** The file as it is on the server ([path] already with its language): the saved copy if it is up to date; if not, downloaded. */
    private suspend fun fetch(url: String, path: String): String? {
        val lock = locksLock.withLock { fetchLocks.getOrPut(path) { Mutex() } }
        return lock.withLock {
            val body = saved(path)
            if (tooNew(path, manifest)) return@withLock body.takeUnless { savedByOlderBuild(path) }
            val expected = manifest?.files?.get(path)
            val stored = settings.getStringOrNull(KEY_HASH + path)
            val fetchedAt = settings.getLong(KEY_TIME + path, 0L)
            val upToDate = when {
                body == null -> false
                expected != null -> stored == expected
                else -> now() - fetchedAt < UNLISTED_TTL.inWholeMilliseconds
            }
            if (upToDate) return@withLock body
            try {
                val fresh = when (val reply = fromGate(path)) {
                    null -> httpClient().get("$url/$path").bodyAsText()
                    is GateReply.Delivered -> reply.body.decodeToString()
                    GateReply.Denied -> return@withLock null.also { erase(path) }
                    GateReply.Unavailable, GateReply.Unchanged -> return@withLock body
                }
                files.write(path, fresh)
                settings.putLong(KEY_TIME + path, now())
                settings.putInt(KEY_BUILD + path, appBuild)
                if (expected != null) settings.putString(KEY_HASH + path, expected) else settings.remove(KEY_HASH + path)
                fresh
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                body // no network: the last copy, even if it is old
            }
        }
    }

    private fun now() = Clock.System.now().toEpochMilliseconds()

    companion object {
        const val MANIFEST = "manifest.json"

        /**
         * How often the manifest is checked: while the app is open and on returning to it. It is cheap (if nothing
         * changed, Hosting answers 304 with no body), and it decides how fast a fix arrives.
         */
        val MANIFEST_TTL: Duration = 10.minutes

        /** Validity of a file that is not listed in the manifest. */
        val UNLISTED_TTL: Duration = 30.minutes

        /** The minimum between two questions to the gate for something that is nowhere. */
        val GATE_RETRY: Duration = 60.seconds

        /** The minimum between two questions to the gate that did not answer who just signed in. */
        val GRANT_RETRY: Duration = 5.seconds

        private const val KEY_GRANTED = "content.granted"
        private const val KEY_MANIFEST = "content.manifest"
        private const val KEY_ETAG = "content.manifest.etag"
        private const val KEY_HASH = "content.hash."
        private const val KEY_TIME = "content.time."
        private const val KEY_BUILD = "content.build."

        private val json = Json { ignoreUnknownKeys = true }

        internal fun parseManifest(raw: String): Manifest? =
            attempt { json.decodeFromString(Manifest.serializer(), raw) }.getOrNull()
    }
}

/** Where a file that comes in several languages is: `{language}/{path}`. */
internal object ContentLanguages {
    private val fallback: String get() = Texts.languages.first()

    fun places(path: String): List<String> =
        listOf("${Texts.languages[AppLanguage.index(Texts.languages)]}/$path", "$fallback/$path", path).distinct()

    /** Everywhere [path] may have been saved, whatever language it was read in. */
    fun everyPlace(path: String): List<String> = Texts.languages.map { "$it/$path" } + path

    fun isFallback(place: String): Boolean = place.startsWith("$fallback/")

    /** The language of a file on the server; one with no language is in the fallback's. */
    fun of(place: String): String = place.substringBefore('/').takeIf { it in Texts.languages } ?: fallback

    fun withoutLanguage(place: String): String = if (place.substringBefore('/') in Texts.languages) place.substringAfter('/') else place
}

/**
 * Checks the manifest at startup, so each screen already knows whether what is saved is up to date. Short: with no
 * network, it moves on. Afterwards, also when returning to the app and when an urgent-fix push arrives
 * ([ContentSignals], [syncOnSignals]).
 */
@Inject
@ContributesIntoSet(AppScope::class, binding = binding<Initializer>())
class ContentInitializer(
    private val content: HostedContent,
    private val updates: AppUpdates,
    private val languages: LanguageSettings,
    private val gate: ContentGate = NoContentGate,
    // Optional: an app without foundation:analytics carries on the same.
    private val analytics: AnalyticsTracker = NoAnalytics,
    private val crashes: CrashReporter = NoCrashReporter,
) : Initializer {
    override val id = "content"
    override val label: String get() = Texts.Content.initializer
    override val phase = InitPhase.AppLaunch
    override val timeout = 3.seconds

    private var watching = false

    override suspend fun initialize(context: InitContext) {
        // On returning to the app, if [ManifestHostedContent.MANIFEST_TTL] has passed: what was published while it was in
        // the background arrives without waiting for some screen to ask for something.
        if (!watching) {
            watching = true
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
            scope.launch {
                AppVisibility.foreground.drop(1).filter { it }.collect { attempt { content.sync() } }
            }
            scope.launch { languages.chosen.drop(1).collect { content.languageChanged() } }
            scope.launch { gate.accounts.drop(1).collect { content.accountChanged() } }
            // Urgent fix: a silent push asks to check now, without waiting for the return or the 10 minutes.
            scope.launch { syncOnSignals(ContentSignals.events, content) }
        }
        content.sync(force = true)
        // Which backend release this app is on: to tell whether a failure started with a content change or with a version.
        content.release?.let {
            analytics.setUserProperty("content_release", it)
            crashes.setKey("content_release", it)
        }
        updates.refresh()
    }
}

/** The minimum between two notice-triggered checks: if several pushes arrive in a row (or a repeated one), it checks once. */
internal val SIGNAL_MIN_GAP: Duration = 30.seconds

/**
 * Each notice in [signals] (see [ContentSignals]) checks the manifest with `force = true`, unless the previous one
 * that did check was less than [minGap] ago: that way a repeated push does not put the app in a checking loop. It
 * never completes.
 */
internal suspend fun syncOnSignals(
    signals: Flow<Unit>,
    content: HostedContent,
    minGap: Duration = SIGNAL_MIN_GAP,
    now: () -> kotlin.time.Instant = { Clock.System.now() },
) {
    var last: kotlin.time.Instant? = null
    signals.collect {
        val at = now()
        val previous = last
        if (previous != null && at - previous < minGap) return@collect
        last = at
        try {
            content.sync(force = true)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // No network: the next normal check (on returning to the app) tries again.
        }
    }
}
