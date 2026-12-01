package app.smsbombshield.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class EventType { SMS, CALL }

@Entity(tableName = "events", indices = [Index("timestamp")])
data class BombEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long,
    val type: EventType,
    val sender: String,
    /** SMS text kept on-device only (OTP vault); never included in exports. */
    val body: String?,
    /** SMS looked like a bank/UPI/login message. */
    val sensitive: Boolean,
    /** Call was rejected or notification was silenced by Bomb Mode. */
    val suppressed: Boolean,
)
