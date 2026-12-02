package mx.com.gourmeet.app

import android.content.Context
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.MapStyleOptions

internal fun GoogleMap.aplicarApariencia(context: Context) {
    setMapStyle(MapStyleOptions.loadRawResourceStyle(context, R.raw.estilo_mapa))
}
