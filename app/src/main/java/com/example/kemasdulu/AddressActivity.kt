package com.example.kemasdulu

import com.example.kemasdulu.utils.Labels
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.kemasdulu.utils.AppPreferences
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class AddressActivity : BaseActivity() {

    companion object {
        private const val STORE_LAT = -6.89806
        private const val STORE_LNG = 107.63739
    }

    private lateinit var etAddressFull: EditText
    private lateinit var tvAddressGpsStatus: TextView
    private lateinit var tvAddressDistanceInfo: TextView
    private lateinit var btnGetGpsLocation: Button
    private lateinit var btnSaveAddress: Button

    private var savedLat: Double? = null
    private var savedLng: Double? = null

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            ambilLokasiGps()
        } else {
            Toast.makeText(
                this,
                getString(R.string.x_addr_perm_denied),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_address)

        findViewById<ImageView>(R.id.btnBackAddress).setOnClickListener { finish() }

        etAddressFull = findViewById(R.id.etAddressFull)
        tvAddressGpsStatus = findViewById(R.id.tvAddressGpsStatus)
        tvAddressDistanceInfo = findViewById(R.id.tvAddressDistanceInfo)
        btnGetGpsLocation = findViewById(R.id.btnGetGpsLocation)
        btnSaveAddress = findViewById(R.id.btnSaveAddress)

        // Muat alamat & koordinat khusus akun yang sedang login
        val alamatTersimpan = AppPreferences.getProfileAddress(this)
        savedLat = AppPreferences.getSavedCoord(this, AppPreferences.KEY_PROFILE_LAT)
        savedLng = AppPreferences.getSavedCoord(this, AppPreferences.KEY_PROFILE_LNG)

        etAddressFull.setText(alamatTersimpan)
        perbaruiInfoGps()

        btnGetGpsLocation.setOnClickListener {
            cekIzinDanAmbilLokasi()
        }

        btnSaveAddress.setOnClickListener {
            val alamat = etAddressFull.text.toString().trim()
            if (alamat.isEmpty()) {
                etAddressFull.error = getString(R.string.x_addr_required)
                etAddressFull.requestFocus()
                return@setOnClickListener
            }
            AppPreferences.saveProfileAddress(this, alamat, savedLat, savedLng)
            Toast.makeText(this, getString(R.string.x_addr_saved), Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun cekIzinDanAmbilLokasi() {
        val fineGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (fineGranted || coarseGranted) {
            ambilLokasiGps()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    private fun ambilLokasiGps() {
        val lm = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            Toast.makeText(this, getString(R.string.x_addr_loc_unavailable), Toast.LENGTH_SHORT).show()
            return
        }

        val gpsEnabled = runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)
        val netEnabled = runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)
        if (!gpsEnabled && !netEnabled) {
            Toast.makeText(this, getString(R.string.x_addr_enable_gps), Toast.LENGTH_SHORT).show()
            return
        }

        tvAddressGpsStatus.text = getString(R.string.x_addr_gps_searching)
        btnGetGpsLocation.isEnabled = false

        val bestLast = listOfNotNull(
            runCatching { lm.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull(),
            runCatching { lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
        ).maxByOrNull { it.time }

        if (bestLast != null && System.currentTimeMillis() - bestLast.time < 5 * 60 * 1000L) {
            terapkanLokasi(bestLast)
            return
        }

        val provider = if (gpsEnabled) LocationManager.GPS_PROVIDER else LocationManager.NETWORK_PROVIDER
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                lm.removeUpdates(this)
                terapkanLokasi(location)
            }
            override fun onProviderDisabled(provider: String) {}
            override fun onProviderEnabled(provider: String) {}
        }

        runCatching {
            lm.requestSingleUpdate(provider, listener, Looper.getMainLooper())
        }.onFailure {
            btnGetGpsLocation.isEnabled = true
            if (bestLast != null) {
                terapkanLokasi(bestLast)
            } else {
                tvAddressGpsStatus.text = getString(R.string.x_addr_gps_failed)
            }
        }
    }

    private fun terapkanLokasi(location: Location) {
        savedLat = location.latitude
        savedLng = location.longitude
        btnGetGpsLocation.isEnabled = true
        perbaruiInfoGps()

        // Isi otomatis kolom alamat dari koordinat jika masih kosong atau ingin diperbarui
        Thread {
            val alamatGeo = runCatching {
                val geocoder = Geocoder(this, Labels.locale(this))
                @Suppress("DEPRECATION")
                val list = geocoder.getFromLocation(location.latitude, location.longitude, 1)
                list?.firstOrNull()?.getAddressLine(0)
            }.getOrNull()

            runOnUiThread {
                if (!alamatGeo.isNullOrBlank()) {
                    etAddressFull.setText(alamatGeo)
                    etAddressFull.setSelection(alamatGeo.length)
                }
            }
        }.start()
    }

    private fun perbaruiInfoGps() {
        val lat = savedLat
        val lng = savedLng
        if (lat == null || lng == null) {
            tvAddressGpsStatus.text = getString(R.string.x_addr_gps_unset)
            tvAddressDistanceInfo.text = getString(R.string.x_addr_gps_hint)
            return
        }

        tvAddressGpsStatus.text = String.format(Locale.US, getString(R.string.x_addr_gps_active), lat, lng)
        val jarakKm = hitungJarakKm(STORE_LAT, STORE_LNG, lat, lng)
        val kmEkstra = ceil((jarakKm - 4.0).coerceAtLeast(0.0)).toInt()
        val estGoSend = 12000 + kmEkstra * 2500
        val estGrab = 11000 + kmEkstra * 2500

        tvAddressDistanceInfo.text = String.format(
            Locale("id", "ID"),
            getString(R.string.x_addr_distance),
            jarakKm,
            estGoSend,
            estGrab
        ).replace(',', '.')
    }

    private fun hitungJarakKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }
}