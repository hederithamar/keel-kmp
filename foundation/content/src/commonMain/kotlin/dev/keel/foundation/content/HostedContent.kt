package dev.keel.foundation.content

import dev.keel.foundation.common.AppLanguage
import dev.keel.foundation.common.Texts
import dev.keel.foundation.common.attempt
import dev.keel.foundation.common.AppConfig
import dev.keel.foundation.common.AppVersion
import dev.keel.foundation.domain.NoCrashReporter
import dev.keel.foundation.domain.AppVisibility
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
import io.ktor.http.isSuccess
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

    /** The language [path] comes in for this person ("es"): the app's, or the fallback's when it is not translated yet. */
    fun language(path: String): String = AppLanguage.code

    /** The person changed the app's language: what comes in another file now is announced in [changes]. */
    suspend fun languageChanged() {}

    /** Checks the manifest if it has expired (or always, with [force]). */
    suspend fun sync(force: Boolean = false)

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
     * `prueba.2026.11.26.<commit>`). null if there is no manifest yet.
     */
    val release: String? get() = null
}

/**
 * [release]: the release number. [files]: each file's hash. [minApp]: the minimum app version that each file that
 * declares one requires.
 */
@Serializable
internal data class Manifest(
    val schemaVersion: Int = 1,
    val release: String? = null,
    val files: Map<String, String> = emptyMap(),
    val minApp: Map<String, String> = emptyMap(),
)

@Inject
@SingleIn(AppScope::class)
@ContributesBinding(AppScope::class, binding = binding<HostedContent>())
class ManifestHostedContent(
    config: AppConfig,
    private val settings: Settings,
    private val files: ContentFiles = SettingsContentFiles(settings),
    private val httpClient: Provider<HttpClient>,
) : HostedContent {
    private val base = config.layoutsBaseUrl?.trimEnd('/')
    private val manifestLock = Mutex()
    private val fetchLocks = mutableMapOf<String, Mutex>()
    private val locksLock = Mutex()
    private var manifest: Manifest? = settings.getStringOrNull(KEY_MANIFEST)?.let(::parseManifest)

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
        files.read(path)?.let { return it }
        if (files is SettingsContentFiles) return null
        val old = settings.getStringOrNull(SettingsContentFiles.KEY + path) ?: return null
        files.write(path, old)
        settings.remove(SettingsContentFiles.KEY + path)
        return old
    }

    override suspend fun sync(force: Boolean) {
        val url = base ?: return
        manifestLock.withLock {
            if (!force && checkedAt != 0L && now() - checkedAt < MANIFEST_TTL.inWholeMilliseconds) return
            // "Only if changed": with the previous response's hash (ETag), Hosting answers 304 with no body if it is unchanged.
            val etag = settings.getStringOrNull(KEY_ETAG)?.takeIf { manifest != null }
            val response = try {
                httpClient().get("$url/$MANIFEST") {
                    expectSuccess = false
                    etag?.let { header(HttpHeaders.IfNoneMatch, it) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            } ?: return
            if (response.status == HttpStatusCode.NotModified) {
                checkedAt = now()
                return
            }
            if (!response.status.isSuccess()) return
            val fresh = try {
                parseManifest(response.bodyAsText())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            } ?: return
            checkedAt = now()
            response.headers[HttpHeaders.ETag]?.let { settings.putString(KEY_ETAG, it) } ?: settings.remove(KEY_ETAG)
            val before = manifest
            val previous = before?.files.orEmpty()
            manifest = fresh
            settings.putString(KEY_MANIFEST, json.encodeToString(Manifest.serializer(), fresh))
            // What is saved and no longer matches: tell whoever shows it so they request it again.
            // Also what now requires a newer version and was saved by an earlier build: that copy stops being shown
            // and whoever asks for it falls back to the bundled one.
            val stale = fresh.files.filter { (path, hash) ->
                saved(path) != null && if (tooNew(path, fresh)) previous[path] != hash && savedByOlderBuild(path) else previous[path] != hash
            }.keys.mapTo(mutableSetOf(), ContentLanguages::withoutLanguage)
            // And what is now published in the person's language and they were reading in another.
            fresh.files.keys.map(ContentLanguages::withoutLanguage).toSet().filterTo(stale) { path ->
                val old = places(path, before).first()
                old != places(path, fresh).first() && saved(old) != null
            }
            if (stale.isNotEmpty()) _changes.emit(stale)
        }
    }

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

    override suspend fun bytes(path: String): ByteArray? {
        val url = base ?: return null
        return attempt {
            val response = httpClient().get("$url/${places(path).first()}")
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
                if (backgroundSync?.isActive != true) backgroundSync = background.launch { sync() }
                return saved
            }
        }
        sync()
        val places = places(path)
        return fetch(url, places.first()) ?: places.drop(1).firstNotNullOfOrNull(::saved)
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
                val fresh = httpClient().get("$url/$path").bodyAsText()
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
