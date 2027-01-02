package com.spgrvl.kissos.domain.banknotification

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.time.Duration
import java.time.Instant
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/** A bank app whose notifications the user lets Kissos read, or a card whose emails it reads ([EmailCard]). */
@Suppress("DataClassDefaultValues")
@Serializable
data class BankApp(
    /** For a card read from emails, its [EmailCard.id]. */
    @SerialName("packageName")
    val packageName: String,
    /** The account its payments go to; the user picks one when adding a payment if it's null. */
    @SerialName("accountId")
    val accountId: String? = null,
    /** Adds its payments right away, with Undo, instead of asking first. */
    @SerialName("autoAdd")
    val autoAdd: Boolean = false,
    /** When the user picked it, in epoch millis: its notifications from before aren't read. */
    @SerialName("addedAt")
    val addedAt: Long = 0,
    /** For a card read from emails, the package of the email app that shows them. */
    @SerialName("emailApp")
    val emailApp: String? = null,
) {
    val account: UUID? get() = accountId?.let { runCatching { UUID.fromString(it) }.getOrNull() }
}

/** An email app's notifications, read only when they're from the card's sender, and since [readFrom] (epoch millis). */
@Suppress("DataClassTypedIDs")
data class EmailSource(val emailApp: String, val cardId: String, val readFrom: Long)

/** That a notification with an amount wasn't recognised: only its app and time (epoch millis), nothing it said. */
@Serializable
data class UnreadNotification(
    @SerialName("packageName")
    val packageName: String,
    @SerialName("postedAt")
    val postedAt: Long,
)

/**
 * Bank notification settings. Backups keep only [apps] (BackupDataUseCase reads its key directly), and restore
 * just the installed ones; the on/off switch stays on the device, since it needs notification access.
 */
@Singleton
class BankNotificationPrefs @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private val json = Json { ignoreUnknownKeys = true }

    val enabled: Flow<Boolean> = dataStore.data.map { it[ENABLED] ?: false }.distinctUntilChanged()

    val apps: Flow<List<BankApp>> = dataStore.data.map { decode(it[APPS]) }.distinctUntilChanged()

    /**
     * The apps the listener may read, each with the time (epoch millis) its notifications are read from:
     * when the user picked it or turned the feature on, whichever is later. None while the feature is off.
     */
    val allowedPackages: Flow<Map<String, Long>> = dataStore.data
        .map { prefs ->
            if (prefs[ENABLED] == true) {
                val enabledAt = prefs[ENABLED_AT] ?: 0
                decode(prefs[APPS])
                    .filterNot { EmailCards.isEmailCard(it.packageName) }
                    .associate { it.packageName to maxOf(it.addedAt, enabledAt) }
            } else {
                emptyMap()
            }
        }
        .distinctUntilChanged()

    /** The cards to look for in an email app's notifications. None while the feature is off. */
    val emailSources: Flow<List<EmailSource>> = dataStore.data
        .map { prefs ->
            val enabledAt = prefs[ENABLED_AT] ?: 0
            decode(prefs[APPS]).takeIf { prefs[ENABLED] == true }.orEmpty().mapNotNull { card ->
                card.emailApp
                    ?.takeIf { EmailCards.isEmailCard(card.packageName) }
                    ?.let { EmailSource(it, card.packageName, maxOf(card.addedAt, enabledAt)) }
            }
        }
        .distinctUntilChanged()

    /** Whether to keep the notifications no parser understood, for a week, so the user can report them. */
    val keepUnparsed: Flow<Boolean> = dataStore.data.map { it[KEEP_UNPARSED] ?: false }.distinctUntilChanged()

    /** The notifications with an amount that weren't recognised [since] then, until the user clears them. */
    fun unread(since: Instant): Flow<List<UnreadNotification>> = dataStore.data
        .map { prefs ->
            val apps = decode(prefs[APPS]).map { it.packageName }
            decodeUnread(prefs[UNREAD]).filter { it.postedAt >= since.toEpochMilli() && it.packageName in apps }
        }
        .distinctUntilChanged()

    /** Unless it's there already or was cleared, e.g. read again from the notifications still shown. */
    suspend fun addUnread(packageName: String, postedAt: Instant) {
        dataStore.edit { prefs ->
            val added = UnreadNotification(packageName, postedAt.toEpochMilli())
            val unread = decodeUnread(prefs[UNREAD])
            if (added.postedAt > (prefs[UNREAD_CLEARED_AT] ?: 0) && added !in unread) {
                prefs[UNREAD] = json.encodeToString(unread + added)
            }
        }
    }

    suspend fun clearUnread(now: Instant) {
        dataStore.edit {
            it.remove(UNREAD)
            it[UNREAD_CLEARED_AT] = now.toEpochMilli()
        }
    }

    suspend fun deleteUnreadBefore(before: Instant) {
        dataStore.edit { prefs ->
            val kept = decodeUnread(prefs[UNREAD]).filter { it.postedAt >= before.toEpochMilli() }
            if (kept.isEmpty()) prefs.remove(UNREAD) else prefs[UNREAD] = json.encodeToString(kept)
        }
    }

    /**
     * Whether to remind the user of the interest announced [at] this time, and that they were: once, though a bank's
     * two apps both announce it and a notification can be read again.
     */
    suspend fun remindOfInterest(at: Instant): Boolean {
        var remind = false
        dataStore.edit { prefs ->
            val last = prefs[INTEREST_AT]
            remind = last == null || at.toEpochMilli() > last + SAME_INTEREST.toMillis()
            if (remind) prefs[INTEREST_AT] = at.toEpochMilli()
        }
        return remind
    }

    /** Whether the payments that Curve and its card both announced before Kissos merged them were merged. */
    val curveMerged: Flow<Boolean> = dataStore.data.map { it[CURVE_MERGED] ?: false }.distinctUntilChanged()

    suspend fun setCurveMerged() {
        dataStore.edit { it[CURVE_MERGED] = true }
    }

    /** @param now so that notifications from before turning it on aren't read, e.g. those still shown. */
    suspend fun setEnabled(enabled: Boolean, now: Instant) {
        dataStore.edit {
            it[ENABLED] = enabled
            if (enabled) it[ENABLED_AT] = now.toEpochMilli()
        }
    }

    suspend fun setKeepUnparsed(keep: Boolean) {
        dataStore.edit { it[KEEP_UNPARSED] = keep }
    }

    suspend fun updateApps(transform: (List<BankApp>) -> List<BankApp>) {
        dataStore.edit { prefs ->
            prefs[APPS] = json.encodeToString(transform(decode(prefs[APPS])).distinctBy(BankApp::packageName))
        }
    }

    private fun decode(value: String?): List<BankApp> = try {
        value?.let { json.decodeFromString<List<BankApp>>(it) }.orEmpty()
            // Picked as a bank app before Kissos read emails: all its emails would be read
            .filterNot { it.packageName in EmailApps.packages }
    } catch (e: SerializationException) {
        emptyList()
    } catch (e: IllegalArgumentException) {
        emptyList()
    }

    private fun decodeUnread(value: String?): List<UnreadNotification> = try {
        value?.let { json.decodeFromString<List<UnreadNotification>>(it) }.orEmpty()
    } catch (e: SerializationException) {
        emptyList()
    }

    private companion object {
        val SAME_INTEREST: Duration = Duration.ofDays(1)
        val UNREAD = stringPreferencesKey("bank_notifications_unread")
        val UNREAD_CLEARED_AT = longPreferencesKey("bank_notifications_unread_cleared_at")
        val INTEREST_AT = longPreferencesKey("bank_notifications_interest_at")
        val ENABLED = booleanPreferencesKey("bank_notifications_enabled")
        val APPS = stringPreferencesKey("bank_notifications_apps")
        val KEEP_UNPARSED = booleanPreferencesKey("bank_notifications_keep_unparsed")
        val CURVE_MERGED = booleanPreferencesKey("bank_notifications_curve_merged")
        val ENABLED_AT = longPreferencesKey("bank_notifications_enabled_at")
    }
}
