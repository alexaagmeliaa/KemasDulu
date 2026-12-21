package com.example.kemasdulu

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
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.kemasdulu.models.AddressModel
import com.example.kemasdulu.utils.AddressStore
import com.example.kemasdulu.utils.AppPreferences
import com.example.kemasdulu.utils.Labels
import java.util.Locale

/** Buku alamat akun: daftar alamat (Rumah/Kantor), alamat utama, tambah/edit/hapus. */
class AddressActivity : BaseActivity() {

    private lateinit var adapter: AddressAdapter

    /** Callback ke form yang sedang terbuka saat lokasi GPS ditemukan. */
    private var onLokasiDitemukan: ((Double, Double, String?) -> Unit)? = null

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            ambilLokasiGps()
        } else {
            Toast.makeText(this, getString(R.string.x_addr_perm_denied), Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!requireLogin()) return
        setContentView(R.layout.activity_address)

        findViewById<ImageView>(R.id.btnBackAddress).setOnClickListener { finish() }
        findViewById<View>(R.id.btnAddAddress).setOnClickListener { tampilkanForm(null) }

        adapter = AddressAdapter(emptyList()) { alamat -> tampilkanAksi(alamat) }
        findViewById<RecyclerView>(R.id.rvAddressBook).apply {
            layoutManager = LinearLayoutManager(this@AddressActivity)
            adapter = this@AddressActivity.adapter
        }
    }

    override fun onResume() {
        super.onResume()
        muat()
    }

    private fun muat() {
        val data = AddressStore.semua(this)
        adapter.updateData(data)
        findViewById<TextView>(R.id.tvAddressEmpty).visibility =
            if (data.isEmpty()) View.VISIBLE else View.GONE
        findViewById<RecyclerView>(R.id.rvAddressBook).visibility =
            if (data.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun tampilkanAksi(alamat: AddressModel) {
        val opsi = mutableListOf<Pair<String, () -> Unit>>()
        opsi.add(getString(R.string.address_edit) to { tampilkanForm(alamat) })
        if (!alamat.isDefault) {
            opsi.add(getString(R.string.address_set_main) to {
                AddressStore.setDefault(this, alamat.id)
                muat()
            })
        }
        opsi.add(getString(R.string.address_delete) to { konfirmasiHapus(alamat) })

        AlertDialog.Builder(this)
            .setTitle(alamat.label)
            .setItems(opsi.map { it.first }.toTypedArray()) { _, which ->
                opsi[which].second()
            }
            .setNegativeButton(R.string.admin_close, null)
            .show()
    }

    private fun tampilkanForm(alamat: AddressModel?) {
        val isi = layoutInflater.inflate(R.layout.dialog_address_form, null)
        val etLabel = isi.findViewById<EditText>(R.id.etAddressLabel)
        val etRecipient = isi.findViewById<EditText>(R.id.etAddressRecipient)
        val etPhone = isi.findViewById<EditText>(R.id.etAddressPhone)
        val etFull = isi.findViewById<EditText>(R.id.etAddressFull)
        val etCity = isi.findViewById<EditText>(R.id.etAddressCity)
        val etPostal = isi.findViewById<EditText>(R.id.etAddressPostal)
        val tvGps = isi.findViewById<TextView>(R.id.tvAddressGpsStatus)
        val btnGps = isi.findViewById<Button>(R.id.btnAddressGetGps)
        val switchDefault = isi.findViewById<Switch>(R.id.switchAddressDefault)
        val tvError = isi.findViewById<TextView>(R.id.tvAddressError)

        var lat: Double? = alamat?.lat
        var lng: Double? = alamat?.lng

        etLabel.setText(alamat?.label.orEmpty())
        etRecipient.setText(alamat?.recipient ?: AppPreferences.getProfileName(this))
        etPhone.setText(alamat?.phone ?: AppPreferences.getProfilePhone(this))
        etFull.setText(alamat?.fullAddress.orEmpty())
        etCity.setText(alamat?.city.orEmpty())
        etPostal.setText(alamat?.postalCode.orEmpty())
        switchDefault.isChecked = alamat?.isDefault ?: AddressStore.semua(this).isEmpty()

        fun renderGps() {
            val la = lat
            val ln = lng
            tvGps.text = if (la == null || ln == null) {
                getString(R.string.x_addr_gps_unset)
            } else {
                String.format(Locale.US, getString(R.string.x_addr_gps_active), la, ln)
            }
        }
        renderGps()

        btnGps.setOnClickListener {
            onLokasiDitemukan = { la, ln, alamatGeo ->
                lat = la
                lng = ln
                if (!alamatGeo.isNullOrBlank()) {
                    etFull.setText(alamatGeo)
                    etFull.setSelection(alamatGeo.length)
                }
                renderGps()
            }
            cekIzinDanAmbilLokasi()
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle(if (alamat == null) R.string.address_form_add_title else R.string.address_form_edit_title)
            .setView(isi)
            .setNegativeButton(R.string.admin_cancel, null)
            .setPositiveButton(R.string.admin_save, null)
            .create()

        dialog.setOnDismissListener { onLokasiDitemukan = null }

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val label = etLabel.text.toString().trim()
                val recipient = etRecipient.text.toString().trim()
                val full = etFull.text.toString().trim()

                if (label.isEmpty() || recipient.isEmpty() || full.isEmpty()) {
                    tvError.text = getString(R.string.address_invalid)
                    tvError.visibility = View.VISIBLE
                    return@setOnClickListener
                }

                val data = AddressModel(
                    id = alamat?.id.orEmpty(),
                    label = label,
                    recipient = recipient,
                    phone = etPhone.text.toString().trim(),
                    fullAddress = full,
                    city = etCity.text.toString().trim(),
                    postalCode = etPostal.text.toString().trim(),
                    lat = lat,
                    lng = lng,
                    isDefault = switchDefault.isChecked
                )

                if (alamat == null) AddressStore.tambah(this, data) else AddressStore.update(this, data)
                Toast.makeText(this, getString(R.string.address_saved), Toast.LENGTH_SHORT).show()
                dialog.dismiss()
                muat()
            }
        }
        dialog.show()
    }

    private fun konfirmasiHapus(alamat: AddressModel) {
        AlertDialog.Builder(this)
            .setTitle(R.string.address_delete_title)
            .setMessage(getString(R.string.address_delete_msg, alamat.label))
            .setNegativeButton(R.string.admin_cancel, null)
            .setPositiveButton(R.string.admin_delete) { _, _ ->
                AddressStore.hapus(this, alamat.id)
                Toast.makeText(this, getString(R.string.address_deleted), Toast.LENGTH_SHORT).show()
                muat()
            }
            .show()
    }

    // ================= LOKASI GPS =================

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
        if (onLokasiDitemukan == null) return

        val lm = getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (lm == null) {
            Toast.makeText(this, getString(R.string.x_addr_loc_unavailable), Toast.LENGTH_SHORT).show()
            return
        }

        val gpsEnabled = runCatching { lm.isProviderEnabled(LocationManager.GPS_PROVIDER) }
            .getOrDefault(false)
        val netEnabled = runCatching { lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }
            .getOrDefault(false)
        if (!gpsEnabled && !netEnabled) {
            Toast.makeText(this, getString(R.string.x_addr_enable_gps), Toast.LENGTH_SHORT).show()
            return
        }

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
            if (bestLast != null) {
                terapkanLokasi(bestLast)
            } else {
                Toast.makeText(this, getString(R.string.x_addr_gps_failed), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun terapkanLokasi(location: Location) {
        onLokasiDitemukan?.invoke(location.latitude, location.longitude, null)

        Thread {
            val alamatGeo = runCatching {
                val geocoder = Geocoder(this, Labels.locale(this))
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(location.latitude, location.longitude, 1)
                    ?.firstOrNull()?.getAddressLine(0)
            }.getOrNull()

            runOnUiThread {
                onLokasiDitemukan?.invoke(location.latitude, location.longitude, alamatGeo)
            }
        }.start()
    }
}
