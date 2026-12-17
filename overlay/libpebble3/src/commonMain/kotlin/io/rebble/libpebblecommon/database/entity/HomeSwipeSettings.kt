package io.rebble.libpebblecommon.database.entity

import androidx.compose.runtime.Immutable
import io.rebble.libpebblecommon.util.DataBuffer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.uuid.Uuid

public enum class HomeSwipeDirection(public val label: String) {
    Up("Watchface: Swipe up"), Down("Watchface: Swipe down"),
    Left("Watchface: Swipe left"), Right("Watchface: Swipe right"),
}

private val homeSwipeJson = Json { ignoreUnknownKeys = true }
private val noApp = Uuid.parse("ffffffff-ffff-ffff-ffff-ffffffffffff")
public val APP_LIST_UUID: Uuid = Uuid.parse("dec0424c-0625-4878-b1f2-147e57e83688")

@Immutable
@Serializable
public data class HomeSwipeSettings(
    val up: QuickLaunchSetting = QuickLaunchSetting(false, null),
    val down: QuickLaunchSetting = QuickLaunchSetting(false, null),
    val left: QuickLaunchSetting = QuickLaunchSetting(false, null),
    val right: QuickLaunchSetting = QuickLaunchSetting(true, APP_LIST_UUID),
) {
    public operator fun get(direction: HomeSwipeDirection): QuickLaunchSetting = when (direction) {
        HomeSwipeDirection.Up -> up
        HomeSwipeDirection.Down -> down
        HomeSwipeDirection.Left -> left
        HomeSwipeDirection.Right -> right
    }

    public fun updated(direction: HomeSwipeDirection, action: QuickLaunchSetting): HomeSwipeSettings = when (direction) {
        HomeSwipeDirection.Up -> copy(up = action)
        HomeSwipeDirection.Down -> copy(down = action)
        HomeSwipeDirection.Left -> copy(left = action)
        HomeSwipeDirection.Right -> copy(right = action)
    }

    public fun toJson(): String = homeSwipeJson.encodeToString(this)

    public fun toBytes(): UByteArray = HomeSwipeDirection.entries.fold(ubyteArrayOf()) { bytes, direction ->
        val action = this[direction]
        bytes + QLMappable(action.enabled, action.uuid).toBytes()
    }

    public companion object {
        public fun fromJson(value: String): HomeSwipeSettings = homeSwipeJson.decodeFromString(value)

        public fun fromBytes(value: UByteArray): HomeSwipeSettings {
            require(value.size == 4 * 17) { "Invalid home swipe settings length" }
            var result = HomeSwipeSettings()
            HomeSwipeDirection.entries.forEachIndexed { index, direction ->
                val record = QLMappable().apply { fromBytes(DataBuffer(value.copyOfRange(index * 17, (index + 1) * 17))) }
                result = result.updated(direction, QuickLaunchSetting(record.enabled.get(), record.uuid.get().takeUnless { it == noApp }))
            }
            return result
        }
    }
}

public enum class HomeSwipeWatchPref : WatchPref<HomeSwipeSettings> {
    HomeSwipes;

    override val id: String = "homeSwipes"
    override val displayName: String = "Watchface swipe actions"
    override val isDebugSetting: Boolean = false
    override val type: WatchPrefType = WatchPrefType.TypeHomeSwipes
    override val defaultValue: HomeSwipeSettings = HomeSwipeSettings()
    override fun decodeValue(value: String): HomeSwipeSettings = HomeSwipeSettings.fromJson(value)
    override fun encodeValue(value: HomeSwipeSettings): String = value.toJson()
}

@Serializable
public data class HomeSwipeSettingsSyncState(val refreshedIdentifiers: Set<String> = emptySet()) {
    public fun needsRefresh(identifier: String): Boolean = identifier !in refreshedIdentifiers
}
