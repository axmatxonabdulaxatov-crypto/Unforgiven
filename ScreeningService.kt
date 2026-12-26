package uz.toxta.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.telecom.Call
import android.telecom.CallScreeningService

class ScreeningService : CallScreeningService() {
    override fun onScreenCall(details: Call.Details) {
        if (details.callDirection != Call.Details.DIRECTION_INCOMING) return
        val number = details.handle?.schemeSpecificPart.orEmpty()
        val blocked = BlockList(this).contains(number)

        val response = CallResponse.Builder()
        if (blocked) response.setDisallowCall(true).setRejectCall(true)
        respondToCall(details, response.build())

        if (blocked) warn("Firibgar raqam rad etildi", number)
        else warn("Ehtiyot bo'ling!", "SMS kod va karta ma'lumotini HECH KIMGA aytmang.")
    }

    private fun warn(title: String, text: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel("warn", "Ogohlantirishlar", NotificationManager.IMPORTANCE_HIGH)
        )
        val notification = Notification.Builder(this, "warn")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .build()
        manager.notify(1, notification)
    }
}
