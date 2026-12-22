package mx.com.gourmeet.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager

import android.location.Geocoder
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.Marker
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.material.button.MaterialButton
import java.util.Locale
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.appcompat.app.AlertDialog
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MapaSeleccionActivity : AppCompatActivity(), OnMapReadyCallback {
    private lateinit var mMap: GoogleMap
    private lateinit var buscador: AutoCompleteTextView
    private lateinit var confirmar: MaterialButton
    private var marcador: Marker? = null
    private var direccionSeleccionada: String? = null
    private var busqueda: Job? = null
    private var consultaDireccion: Job? = null
    private var restaurar: LatLng? = null
    private val LOCATION_PERMISSION_CODE = 101

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mapa)
        buscador = findViewById(R.id.autoCompleteDireccion)
        confirmar = findViewById(R.id.btnConfirmarUbicacion)
        confirmar.isEnabled = false
        buscador.isEnabled = false
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main_layout)) { vista, insets ->
            val margen = insets.getInsets(WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            vista.setPadding(margen.left, margen.top, margen.right, margen.bottom)
            insets
        }
        val datos = savedInstanceState ?: intent.extras
        if (datos != null && datos.containsKey("lat") && datos.containsKey("lng")) {
            restaurar = LatLng(datos.getDouble("lat"), datos.getDouble("lng"))
            direccionSeleccionada = datos.getString("direccion")
        }
        confirmar.setOnClickListener { marcador?.position?.let { mostrarConfirmacion(it) } }
        val fragmento = supportFragmentManager.findFragmentById(R.id.map) as SupportMapFragment
        fragmento.getMapAsync(this)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        (marcador?.position ?: restaurar)?.let {
            outState.putDouble("lat", it.latitude)
            outState.putDouble("lng", it.longitude)
            outState.putString("direccion", direccionSeleccionada)
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        mMap.aplicarApariencia(this)
        mMap.uiSettings.isZoomControlsEnabled = true
        mMap.uiSettings.isCompassEnabled = true
        buscador.isEnabled = true
        configurarBuscadorConListaPersonalizada()
        restaurar?.let { seleccionar(it, direccionSeleccionada) }
        mMap.setOnMapClickListener { seleccionar(it, null) }
        mMap.setOnMarkerDragListener(object : GoogleMap.OnMarkerDragListener {
            override fun onMarkerDragStart(marker: Marker) { consultaDireccion?.cancel() }
            override fun onMarkerDrag(marker: Marker) = Unit
            override fun onMarkerDragEnd(marker: Marker) { seleccionar(marker.position, null) }
        })
        if (tienePermiso()) activarUbicacion()
        else if (restaurar == null) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION), LOCATION_PERMISSION_CODE)
        }
    }

    private fun tienePermiso() = listOf(Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION).any {
        ActivityCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    private fun activarUbicacion() {
        if (!tienePermiso()) return
        try {
            mMap.isMyLocationEnabled = true
            LocationServices.getFusedLocationProviderClient(this).lastLocation
                .addOnSuccessListener(this) { ubicacion ->
                    if (ubicacion != null && marcador == null && buscador.text.isNullOrBlank()) {
                        seleccionar(LatLng(ubicacion.latitude, ubicacion.longitude), null)
                    }
                }
                .addOnFailureListener(this) { avisarSeleccionManual() }
        } catch (_: SecurityException) {
            avisarSeleccionManual()
        }
    }

    private fun avisarSeleccionManual() {
        Toast.makeText(this, "Busca una dirección o toca el mapa para elegir tu ubicación.",
            Toast.LENGTH_LONG).show()
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == LOCATION_PERMISSION_CODE && ::mMap.isInitialized) {
            if (tienePermiso()) activarUbicacion() else avisarSeleccionManual()
        }
    }

    private fun seleccionar(posicion: LatLng, direccion: String?) {
        busqueda?.cancel()
        consultaDireccion?.cancel()
        buscador.dismissDropDown()
        buscador.setText(direccion.orEmpty(), false)
        buscador.clearFocus()
        ViewCompat.getWindowInsetsController(buscador)?.hide(WindowInsetsCompat.Type.ime())
        direccionSeleccionada = direccion
        val actual = marcador
        if (actual == null) {
            marcador = mMap.addMarker(MarkerOptions().position(posicion).draggable(true)
                .title("Arrastra para seleccionar")
                .icon(com.google.android.gms.maps.model.BitmapDescriptorFactory.defaultMarker(
                    com.google.android.gms.maps.model.BitmapDescriptorFactory.HUE_BLUE)))
        } else actual.position = posicion
        confirmar.isEnabled = marcador != null
        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(posicion, 17f))
    }

    private fun configurarBuscadorConListaPersonalizada() {
        buscador.threshold = 2
        buscador.doAfterTextChanged {
            if (buscador.isPerformingCompletion) return@doAfterTextChanged
            buscarSugerenciasEnTiempoReal(it.toString().trim())
        }
        buscador.setOnEditorActionListener { _, accion, _ ->
            if (accion != EditorInfo.IME_ACTION_SEARCH) return@setOnEditorActionListener false
            buscarSugerenciasEnTiempoReal(buscador.text.toString().trim(), inmediata = true)
            true
        }
        if (!buscador.text.isNullOrBlank() && restaurar == null) {
            buscarSugerenciasEnTiempoReal(buscador.text.toString().trim())
        }
    }

    @Suppress("DEPRECATION")
    private fun buscarSugerenciasEnTiempoReal(query: String, inmediata: Boolean = false) {
        busqueda?.cancel()
        consultaDireccion?.cancel()
        buscador.error = null
        buscador.dismissDropDown()
        buscador.setAdapter<ArrayAdapter<String>>(null)
        confirmar.isEnabled = query.isEmpty() && marcador != null
        if (query.length < 2) return
        if (!Geocoder.isPresent()) {
            buscador.error = "Búsqueda no disponible. Selecciona un punto en el mapa."
            return
        }
        busqueda = lifecycleScope.launch {
            if (!inmediata) delay(450)
            val lugares = try {
                withContext(Dispatchers.IO) {
                    Geocoder(applicationContext, Locale.getDefault()).getFromLocationName(query, 10)
                        .orEmpty().filter { it.hasLatitude() && it.hasLongitude() &&
                            !it.getAddressLine(0).isNullOrBlank() }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                buscador.error = "No se pudo buscar. Revisa tu conexión o selecciona un punto en el mapa."
                return@launch
            }
            if (buscador.text.toString().trim() != query) return@launch
            if (lugares.isEmpty()) {
                buscador.error = "Sin resultados. Agrega ciudad o código postal."
                return@launch
            }
            // El geocodificador ya filtró los resultados. Mantener texto y coordenadas juntos.
            val opciones = object : ArrayAdapter<String>(this@MapaSeleccionActivity,
                android.R.layout.simple_dropdown_item_1line, lugares.map { it.getAddressLine(0).orEmpty() }) {
                override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View {
                    val fila = super.getView(position, convertView, parent) as android.widget.TextView

                    fila.isSingleLine = false
                    fila.maxLines = 3
                    return fila
                }
            }
            buscador.setAdapter(opciones)
            buscador.setOnItemClickListener { _, _, posicion, _ ->
                val lugar = lugares.getOrNull(posicion) ?: return@setOnItemClickListener
                seleccionar(LatLng(lugar.latitude, lugar.longitude), lugar.getAddressLine(0))
            }
            if (buscador.hasFocus()) buscador.showDropDown()
        }
    }

    @Suppress("DEPRECATION")
    private fun mostrarConfirmacion(latLng: LatLng) {
        if (consultaDireccion?.isActive == true) return
        consultaDireccion = lifecycleScope.launch {
            val direccion = direccionSeleccionada ?: withContext(Dispatchers.IO) {
                try {
                    Geocoder(applicationContext, Locale.getDefault())
                        .getFromLocation(latLng.latitude, latLng.longitude, 1)
                        ?.firstOrNull()?.getAddressLine(0)
                } catch (_: Exception) { null }
            }
            val texto = direccion?.takeIf { it.isNotBlank() }
                ?: String.format(Locale.US, "%.6f, %.6f", latLng.latitude, latLng.longitude)
            if (isFinishing || isDestroyed || marcador?.position != latLng) return@launch
            AlertDialog.Builder(this@MapaSeleccionActivity)
                .setTitle("Confirmar ubicación")
                .setMessage("$texto\n\n¿Deseas seleccionar esta ubicación?")
                .setPositiveButton("Sí") { _, _ ->
                    setResult(RESULT_OK, Intent().putExtra("lat", latLng.latitude)
                        .putExtra("lng", latLng.longitude).putExtra("direccion", texto))
                    finish()
                }
                .setNegativeButton("No", null)
                .show()
        }
    }
}
