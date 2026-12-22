package mx.com.gourmeet.app

import android.app.Application
import mx.com.gourmeet.app.data.api.ApiClient

class GourMeetProduccion : Application() {
    override fun onCreate() {
        super.onCreate()
        ApiClient.configurar(this)
    }
}
