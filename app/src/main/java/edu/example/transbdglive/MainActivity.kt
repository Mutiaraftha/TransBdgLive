package edu.example.transbdglive

import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.Locale

class MainActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private lateinit var searchEditText: EditText
    private lateinit var searchButton: Button

    private var allHalteList = mutableListOf<Halte>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        searchEditText = findViewById(R.id.search_edit_text)
        searchButton = findViewById(R.id.search_button)

        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)

        searchButton.setOnClickListener {
            performSearch()
        }
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap

        val bandung = LatLng(-6.9175, 107.6191)
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(bandung, 12f))

        loadAllHalteData()
        displayHalteOnMap(allHalteList)
    }

    private fun loadAllHalteData() {
        allHalteList.clear()
        var lineNumber = 0
        try {
            val inputStream = resources.openRawResource(R.raw.halte_bandung)
            val reader = BufferedReader(InputStreamReader(inputStream))

            reader.readLine() // Lewati header
            lineNumber++

            reader.forEachLine { currentLine ->
                lineNumber++
                val line = currentLine.trim()
                if (line.isNotEmpty()) {
                    val tokens = line.split(",")

                    if (tokens.size >= 7) {
                        try {
                            val nama = tokens[3].trim()
                            val rute = tokens[4].trim()
                            val latitude = tokens[5].trim().toDouble()
                            val longitude = tokens[6].trim().toDouble()

                            // DEBUGGING: Cetak nilai Latitude dan Longitude yang di-parse
                            println("DEBUG_PARSING: Baris $lineNumber - Nama: '$nama', Lat_Str: '${tokens[5].trim()}', Lon_Str: '${tokens[6].trim()}', Lat_Double: $latitude, Lon_Double: $longitude")

                            if (latitude >= -90.0 && latitude <= 90.0 && longitude >= -180.0 && longitude <= 180.0) {
                                allHalteList.add(Halte(nama, latitude, longitude, rute))
                            } else {
                                println("ERROR_COORDINATE: Koordinat tidak valid (Baris $lineNumber): Lat=$latitude, Lon=$longitude - Baris: $line")
                            }

                        } catch (e: NumberFormatException) {
                            println("ERROR_PARSING: Kesalahan parsing angka (Baris $lineNumber): '${e.message}' - Baris: $line")
                        } catch (e: IndexOutOfBoundsException) {
                            println("ERROR_INDEX: Kolom tidak cukup (Baris $lineNumber): '${e.message}' - Baris: $line")
                        }
                    } else {
                        println("WARN_FORMAT: Baris tidak lengkap (kurang dari 7 kolom) (Baris $lineNumber): $line")
                    }
                } else {
                    println("WARN_EMPTY: Baris kosong ditemukan (Baris $lineNumber).")
                }
            }
            reader.close()
            println("INFO: Total halte yang dimuat: ${allHalteList.size}")
        } catch (e: Exception) {
            e.printStackTrace()
            println("FATAL_ERROR_LOADING: Kesalahan saat memuat data halte secara keseluruhan: ${e.message}")
        }
    }

    private fun displayHalteOnMap(haltersToDisplay: List<Halte>) {
        mMap.clear()

        if (haltersToDisplay.isEmpty()) {
            Toast.makeText(this, "Tidak ada halte ditemukan.", Toast.LENGTH_SHORT).show()
            return
        }

        for (halte in haltersToDisplay) {
            val position = LatLng(halte.latitude, halte.longitude)
            mMap.addMarker(
                MarkerOptions()
                    .position(position)
                    .title(halte.nama)
                    .snippet("Rute: ${halte.rute}")
            )
        }

        val firstHalte = haltersToDisplay.firstOrNull()
        if (firstHalte != null) {
            mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(
                LatLng(firstHalte.latitude, firstHalte.longitude), 14f
            ))
        }
    }

    private fun performSearch() {
        val query = searchEditText.text.toString().trim()
        if (query.isEmpty()) {
            displayHalteOnMap(allHalteList)
            Toast.makeText(this, "Menampilkan semua halte.", Toast.LENGTH_SHORT).show()
            return
        }

        val filteredHalte = allHalteList.filter {
            it.nama.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))
        }

        displayHalteOnMap(filteredHalte)
    }
}