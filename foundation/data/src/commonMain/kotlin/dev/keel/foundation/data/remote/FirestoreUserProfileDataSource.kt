package dev.keel.foundation.data.remote

import dev.keel.foundation.data.firestore.asInt
import dev.keel.foundation.data.firestore.instant
import dev.keel.foundation.data.firestore.asMap
import dev.keel.foundation.data.firestore.items
import dev.keel.foundation.data.firestore.strings
import dev.keel.foundation.data.firestore.FirestoreValue.list
import dev.keel.foundation.data.firestore.FirestoreValue
import dev.keel.foundation.data.firestore.FirestoreValue.time
import dev.keel.foundation.data.firestore.FirestoreValue.str
import dev.keel.foundation.data.firestore.sub
import dev.keel.foundation.data.firestore.string
import dev.keel.foundation.data.firestore.int
import dev.keel.foundation.data.firestore.bool
import dev.keel.foundation.data.firestore.FirestoreValue.int
import dev.keel.foundation.data.firestore.FirestoreValue.bool
import dev.keel.foundation.data.firestore.FirestoreRest
import kotlinx.serialization.json.add
import dev.keel.foundation.model.Address
import dev.keel.foundation.model.BranchRef
import dev.keel.foundation.model.Consent
import dev.keel.foundation.model.NoticePreference
import dev.keel.foundation.model.Preferences
import dev.keel.foundation.model.ReminderPreference
import kotlin.time.Instant
import dev.keel.foundation.model.UserProfile
import io.ktor.client.call.body
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject

/** Where the profile lives. Currently Firestore. */
internal interface UserProfileRemoteDataSource {
    /** null if the user has no profile yet. */
    suspend fun get(uid: String, token: String): UserProfile?

    /** Creates it only if it does not exist; if it already exists, throws [ProfileAlreadyExistsException]. */
    suspend fun create(profile: UserProfile, token: String)

    /** Changes the name. Only touches `name`. */
    suspend fun setName(uid: String, name: String, token: String) = Unit

    /** Changes the chosen branch (null removes it). Only touches `branch`. */
    suspend fun setBranch(uid: String, branch: BranchRef?, token: String)

    /** The other branches they also visit. Only touches `otherBranches`. */
    suspend fun setOtherBranches(uid: String, branches: List<BranchRef>, token: String) = Unit

    /** Stores the accepted privacy notice. Only touches `consent`. */
    suspend fun setConsent(uid: String, consent: Consent, token: String)

    /** A list of profile strings (`groups` or `onboarding`). Only touches that field. */
    suspend fun setStrings(uid: String, field: String, values: List<String>, token: String)

    /** What they chose for the app. Only touches `preferences`. */
    suspend fun setPreferences(uid: String, preferences: Preferences, token: String) = Unit
}

internal class ProfileAlreadyExistsException : Exception()

/**
 * Firestore through its REST API, with the user's ID token (`Authorization: Bearer`): the security rules
 * see it as `request.auth` and only let them read and create `users/{their uid}`.
 */
internal class FirestoreUserProfileDataSource(
    private val firestore: FirestoreRest,
) : UserProfileRemoteDataSource {

    private val namePrefix = requireNotNull(firestore.names) { "Sin servidor" } + "users/"

    override suspend fun get(uid: String, token: String): UserProfile? = try {
        val document: JsonObject = firestore.get("users/$uid", token).body()
        document.toProfile(uid)
    } catch (e: ClientRequestException) {
        if (e.response.status == HttpStatusCode.NotFound) null else throw e
    }

    /** A `commit` with `exists: false` (does not overwrite an existing profile) and `createdAt` set by the server. */
    override suspend fun create(profile: UserProfile, token: String) {
        val body = buildJsonObject {
            put("writes", buildJsonArray {
                add(buildJsonObject {
                    putJsonObject("update") {
                        put("name", namePrefix + profile.uid)
                        putJsonObject("fields") {
                            put("name", str(profile.name))
                            put("email", str(profile.email))
                        }
                    }
                    putJsonObject("currentDocument") { put("exists", false) }
                    put("updateTransforms", buildJsonArray {
                        add(buildJsonObject {
                            put("fieldPath", "createdAt")
                            put("setToServerValue", "REQUEST_TIME")
                        })
                    })
                })
            })
        }
        try {
            firestore.commitBody(body, token, signalDenied = false)
        } catch (e: ClientRequestException) {
            // Firestore answers 409 ALREADY_EXISTS (or 400 FAILED_PRECONDITION) if it already exists.
            if (e.response.status == HttpStatusCode.Conflict || e.response.status == HttpStatusCode.BadRequest) {
                throw ProfileAlreadyExistsException()
            }
            throw e
        }
    }

    /** PATCH with an `updateMask` of only `branch`: if it is not in the body, Firestore deletes it. */
    override suspend fun setBranch(uid: String, branch: BranchRef?, token: String) {
        val body = buildJsonObject {
            putJsonObject("fields") {
                branch?.let { put("branch", refValue(it)) }
            }
        }
        firestore.patch("users/$uid?updateMask.fieldPaths=branch", body, token, signalDenied = false)
    }

    override suspend fun setOtherBranches(uid: String, branches: List<BranchRef>, token: String) {
        val body = buildJsonObject {
            putJsonObject("fields") {
                put("otherBranches", list(branches.map(::refValue)))
            }
        }
        firestore.patch("users/$uid?updateMask.fieldPaths=otherBranches", body, token, signalDenied = false)
    }

    override suspend fun setConsent(uid: String, consent: Consent, token: String) {
        val body = buildJsonObject {
            putJsonObject("fields") {
                put("consent", FirestoreValue.map(buildJsonObject {
                    put("version", str(consent.version))
                    put("acceptedAt", time(Instant.fromEpochMilliseconds(consent.acceptedAtMillis)))
                    put("sensitive", bool(consent.sensitive))
                }))
            }
        }
        firestore.patch("users/$uid?updateMask.fieldPaths=consent", body, token, signalDenied = false)
    }

    override suspend fun setName(uid: String, name: String, token: String) {
        val body = buildJsonObject { putJsonObject("fields") { put("name", str(name)) } }
        firestore.patch("users/$uid?updateMask.fieldPaths=name", body, token, signalDenied = false)
    }

    override suspend fun setStrings(uid: String, field: String, values: List<String>, token: String) {
        val body = buildJsonObject {
            putJsonObject("fields") {
                put(field, list(values.map { str(it) }))
            }
        }
        firestore.patch("users/$uid?updateMask.fieldPaths=$field", body, token, signalDenied = false)
    }

    override suspend fun setPreferences(uid: String, preferences: Preferences, token: String) {
        fun map(build: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit) = FirestoreValue.map(buildJsonObject(build))
        val body = buildJsonObject {
            putJsonObject("fields") {
                put("preferences", map {
                    preferences.reminder?.let { r ->
                        put("reminder", map {
                            put("enabled", bool(r.enabled))
                            put("minute", int(r.minuteOfDay.coerceIn(0, 1439)))
                            put("days", list(r.days.distinct().sorted().take(7).map { int(it) }))
                        })
                    }
                    put("notices", map {
                        put("general", bool(preferences.notices.general))
                        put("branch", bool(preferences.notices.branch))
                        put("groups", bool(preferences.notices.groups))
                    })
                    preferences.listed?.let { put("listed", bool(it)) }
                })
            }
        }
        firestore.patch("users/$uid?updateMask.fieldPaths=preferences", body, token, signalDenied = false)
    }

    /** A branch as a Firestore value (a map with id, name and organization). */
    private fun refValue(ref: BranchRef): JsonObject = FirestoreValue.map(buildJsonObject {
        put("id", str(ref.id))
        put("name", str(ref.name))
        ref.organization?.let { put("organization", str(it)) }
    })

    private fun JsonObject.toRef(): BranchRef? {
        val id = string("id") ?: return null
        return BranchRef(id = id, name = string("name").orEmpty(), organization = string("organization"))
    }

    /** Firestore sends each value with its type; they are read with the `foundation/data/firestore` codec. */
    private fun JsonObject.toProfile(uid: String): UserProfile {
        val fields = this["fields"]?.jsonObject ?: JsonObject(emptyMap())
        val address = fields.sub("address")
        val branch = fields.sub("branch")
        val consent = fields.sub("consent")
        fun strings(key: String) = fields.strings(key).orEmpty()
        return UserProfile(
            uid = uid,
            name = fields.string("name").orEmpty(),
            email = fields.string("email").orEmpty(),
            address = address?.let { Address(label = it.string("label").orEmpty(), line = it.string("line").orEmpty()) },
            tier = fields.string("tier") ?: UserProfile.STANDARD,
            branch = branch?.toRef(),
            otherBranches = fields.items("otherBranches").mapNotNull { it.asMap()?.toRef() },
            consent = consent?.let {
                val version = it.string("version") ?: return@let null
                Consent(
                    version = version,
                    acceptedAtMillis = it.instant("acceptedAt")?.toEpochMilliseconds() ?: 0L,
                    sensitive = it.bool("sensitive") == true,
                )
            },
            groups = strings("groups"),
            onboarding = strings("onboarding").toSet(),
            preferences = fields.sub("preferences")
                ?.let(::preferencesOf) ?: Preferences(),
        )
    }

    private fun preferencesOf(f: JsonObject): Preferences {
        fun JsonObject.map(key: String) = sub(key)
        val reminder = f.map("reminder")?.let { r ->
            ReminderPreference(
                enabled = r.bool("enabled") ?: false,
                minuteOfDay = r.int("minute") ?: (20 * 60),
                days = r.items("days").mapNotNull { it.asInt() },
            )
        }
        val notices = f.map("notices")
        return Preferences(
            reminder = reminder,
            notices = NoticePreference(
                general = notices?.bool("general") ?: true,
                branch = notices?.bool("branch") ?: true,
                groups = notices?.bool("groups") ?: true,
            ),
            listed = f.bool("listed"),
        )
    }
}
