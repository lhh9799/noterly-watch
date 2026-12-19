package uk.co.tdsstudios.noterly.wearshared

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Mirrors the phone's `Repetition` enum. Stored by index, like the phone's data.json. */
enum class Repetition { HOURLY, DAILY, WEEKLY, MONTHLY, YEARLY }

/** Mirrors the phone's `RepetitionData` (lib/models/repetition_data.dart). */
@Serializable
data class RepetitionData(
    val type: Int,
    val number: Int,
    /** 1 = Monday … 7 = Sunday. Only used by weekly repeats; empty means every [number] weeks on the same weekday. */
    val weekdays: List<Int> = emptyList(),
) {
    val repetition: Repetition get() = Repetition.entries[type]

    val hasWeekdays: Boolean get() = repetition == Repetition.WEEKLY && weekdays.isNotEmpty()

    companion object {
        fun of(repetition: Repetition, number: Int, weekdays: List<Int> = emptyList()) =
            RepetitionData(repetition.ordinal, number, if (repetition == Repetition.WEEKLY) weekdays.sorted() else emptyList())
    }
}

/**
 * One reminder. The fields up to [dismissible] are `NotificationItem.toJson()` from the phone as is; the rest are
 * added by the phone when it builds a snapshot.
 *
 * Times are Dart `toIso8601String()` strings in the phone's local time zone without an offset, see [DartTime].
 */
@Serializable
data class NoteItem(
    val id: String,
    val title: String,
    val body: String = "",
    /** ARGB. A Long because Dart writes it as an unsigned 32-bit value. */
    val colour: Long = 0xFF2196F3,
    val dateTime: String? = null,
    val repetitionData: RepetitionData? = null,
    val archived: Boolean = false,
    val archivedDateTime: String? = null,
    val snoozeDateTime: String? = null,
    val dismissible: Boolean = false,
    val updatedAt: String? = null,
    /**
     * The on/off switch on the reminder in the phone's list (phone app 1.19.0 and newer). Off: listed, dimmed, but no
     * notification. Only takes effect while [SnapshotSettings.reminderSwitches] is on.
     */
    val enabled: Boolean = true,
    /** For repeating items, the next send times worked out by the phone. */
    val upcoming: List<String> = emptyList(),
    /** The repeat description in the phone's language, e.g. "weekly (Mon, Wed, Fri)". */
    val repeatLabel: String? = null,
) {
    val isImmediate: Boolean get() = dateTime == null
    val isRepeating: Boolean get() = repetitionData != null
    val isSnoozed: Boolean get() = snoozeDateTime != null
}

@Serializable
data class SnapshotSettings(
    val snoozeSeconds: Long = 3600,
    val dismissibleEnabled: Boolean = true,
    val dismissibleByDefault: Boolean = false,
    /**
     * The language picked for the phone app in Android's settings, as a BCP 47 tag such as "ko" or "en-GB", which the
     * watch app then shows too. Null when the phone app follows the phone's language (or is too old to send it): the
     * watch app then follows the watch's language, which a Galaxy Watch takes from the phone.
     */
    val language: String? = null,
    /** Whether the phone's list shows an on/off switch on each reminder. Off (or an older phone app): every reminder notifies. */
    val reminderSwitches: Boolean = false,
)

@Serializable
data class Snapshot(
    val schema: Int = SCHEMA,
    val rev: Long = 0,
    val generatedAt: String? = null,
    val settings: SnapshotSettings = SnapshotSettings(),
    val items: List<NoteItem> = emptyList(),
    /**
     * Active reminders switched off in the phone's list. They are kept out of [items], so a watch app too old to know the
     * switch never rings for them; this one lists them, dimmed, and lets them be switched on again.
     */
    val switchedOff: List<NoteItem> = emptyList(),
    /** IDs of the most recent commands the phone has applied (or ignored), so the watch can drop them from its queue. */
    val appliedCommands: List<String> = emptyList(),
) {
    companion object {
        const val SCHEMA = 1
    }
}

object CommandType {
    const val DONE = "done"
    const val SNOOZE = "snooze"
    const val CREATE = "create"
    const val UPDATE = "update"
    const val DELETE = "delete"
    const val RESTORE = "restore"
    const val ENABLE = "enable"
}

/**
 * Values a command carries. Which fields are read depends on the type:
 * - done: [seenDateTime], the item's dateTime as the watch saw it, so a repeat is not advanced twice.
 * - create, update: [title], [body], [dateTime] (null = immediately), [repetitionData] (null = no repeat), [colour].
 * - enable: [enabled], the reminder's on/off switch.
 */
@Serializable
data class CommandPayload(
    val seenDateTime: String? = null,
    val title: String? = null,
    val body: String? = null,
    val dateTime: String? = null,
    val repetitionData: RepetitionData? = null,
    val colour: Long? = null,
    val enabled: Boolean? = null,
)

@Serializable
data class Command(
    val commandId: String,
    val type: String,
    val itemId: String,
    val baseRev: Long,
    val issuedAt: String,
    val payload: CommandPayload = CommandPayload(),
)

@OptIn(ExperimentalSerializationApi::class)
val WearJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = true
    coerceInputValues = true
}
