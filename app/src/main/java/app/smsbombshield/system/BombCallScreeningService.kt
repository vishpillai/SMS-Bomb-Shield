package app.smsbombshield.system

import android.telecom.Call
import android.telecom.CallScreeningService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

class BombCallScreeningService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }
        val number = callDetails.handle?.schemeSpecificPart.orEmpty()
        val engine = ShieldEngine(applicationContext)

        // The system gives the screening service only a few seconds; fail open on timeout.
        val reject = runBlocking(Dispatchers.IO) {
            withTimeoutOrNull(3_000L) { engine.onCall(number) } ?: false
        }

        val response = CallResponse.Builder()
            .setDisallowCall(reject)
            .setRejectCall(reject)
            .setSkipNotification(reject)
            .build()
        respondToCall(callDetails, response)
    }
}
