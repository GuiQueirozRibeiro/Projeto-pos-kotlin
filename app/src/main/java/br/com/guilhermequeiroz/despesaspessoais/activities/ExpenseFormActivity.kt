package br.com.guilhermequeiroz.despesaspessoais.activities

import android.Manifest
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import br.com.guilhermequeiroz.despesaspessoais.databinding.ActivityExpenseFormBinding
import br.com.guilhermequeiroz.despesaspessoais.firebase.FirebaseHelper
import br.com.guilhermequeiroz.despesaspessoais.models.Expense
import br.com.guilhermequeiroz.despesaspessoais.utils.SessionManager
import com.bumptech.glide.Glide
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

class ExpenseFormActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ID = "expense_id"
        const val EXTRA_TITLE = "expense_title"
        const val EXTRA_VALUE = "expense_value"
        const val EXTRA_DATE = "expense_date"
        const val EXTRA_DESC = "expense_desc"
        const val EXTRA_URL = "expense_url"
        const val EXTRA_LAT = "expense_lat"
        const val EXTRA_LON = "expense_lon"
    }

    private lateinit var binding: ActivityExpenseFormBinding
    private lateinit var session: SessionManager
    private var selectedImageUri: Uri? = null
    private var editingId: String? = null
    private var isEditMode = false
    private var lat = 0.0
    private var lon = 0.0
    private var imageUrl = ""

    private val ptBR = Locale.Builder().setLanguage("pt").setRegion("BR").build()
    private val dateFmt = SimpleDateFormat("dd/MM/yyyy", ptBR)
    private val calendar = Calendar.getInstance()

    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            selectedImageUri = it
            binding.ivExpense.setImageURI(it)
        }
    }

    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        bitmap?.let {
            val uri = getImageUriFromBitmap(it)
            selectedImageUri = uri
            binding.ivExpense.setImageURI(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityExpenseFormBinding.inflate(layoutInflater)
        setContentView(binding.root)
        session = SessionManager(this)

        checkIfEditing()
        setupDatePicker()

        binding.btnSelectImage.setOnClickListener { showImageSourceDialog() }
        binding.btnGetLocation.setOnClickListener { fetchLocation() }
        binding.btnSave.setOnClickListener { handleSave() }
        binding.btnDelete.setOnClickListener { handleDelete() }

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    override fun onSupportNavigateUp(): Boolean { finish(); return true }

    private fun checkIfEditing() {
        editingId = intent.getStringExtra(EXTRA_ID)
        isEditMode = !editingId.isNullOrEmpty()

        if (isEditMode) {
            supportActionBar?.title = "Editar Despesa"
            binding.etTitle.setText(intent.getStringExtra(EXTRA_TITLE) ?: "")
            val v = intent.getDoubleExtra(EXTRA_VALUE, 0.0)
            if (v > 0) binding.etValue.setText(String.format(Locale.US, "%.2f", v))
            
            val d = intent.getLongExtra(EXTRA_DATE, 0L)
            if (d > 0) { calendar.timeInMillis = d; binding.etDate.setText(dateFmt.format(calendar.time)) }
            
            binding.etDescription.setText(intent.getStringExtra(EXTRA_DESC) ?: "")
            imageUrl = intent.getStringExtra(EXTRA_URL) ?: ""
            lat = intent.getDoubleExtra(EXTRA_LAT, 0.0)
            lon = intent.getDoubleExtra(EXTRA_LON, 0.0)

            if (imageUrl.isNotEmpty()) {
                Glide.with(this).load(imageUrl).into(binding.ivExpense)
            }
            if (lat != 0.0 && lon != 0.0) {
                showMapPreview()
            }
            binding.btnDelete.visibility = View.VISIBLE
        } else {
            supportActionBar?.title = "Nova Despesa"
            binding.etDate.setText(dateFmt.format(calendar.time))
        }
    }

    private fun setupDatePicker() {
        binding.etDate.setOnClickListener {
            DatePickerDialog(this, { _, y, m, d ->
                calendar.set(y, m, d)
                binding.etDate.setText(dateFmt.format(calendar.time))
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
        }
    }

    private fun showImageSourceDialog() {
        val options = arrayOf("Tirar Foto", "Escolher da Galeria")
        AlertDialog.Builder(this)
            .setTitle("Foto da Despesa")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> cameraLauncher.launch(null)
                    1 -> galleryLauncher.launch("image/*")
                }
            }
            .show()
    }

    private fun getImageUriFromBitmap(bitmap: Bitmap): Uri {
        val file = File(cacheDir, "temp_expense_${System.currentTimeMillis()}.jpg")
        file.outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 100, it)
        }
        return Uri.fromFile(file)
    }

    private fun fetchLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            LocationServices.getFusedLocationProviderClient(this).lastLocation.addOnSuccessListener { location ->
                if (location != null) {
                    lat = location.latitude
                    lon = location.longitude
                    showMapPreview()
                }
            }
        } else {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 1)
        }
    }

    private fun showMapPreview() {
        binding.mapView.visibility = View.VISIBLE
        binding.mapView.onCreate(null)
        binding.mapView.getMapAsync { googleMap ->
            val position = LatLng(lat, lon)
            googleMap.addMarker(MarkerOptions().position(position).title("Local da Despesa"))
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(position, 15f))
            binding.mapView.onResume()
        }
    }

    private fun handleSave() {
        binding.btnSave.isEnabled = false
        binding.btnSave.text = "Salvando..."
        
        if (selectedImageUri != null) {
            FirebaseHelper.uploadExpenseImage(selectedImageUri!!) { url ->
                imageUrl = url
                saveData()
            }
        } else {
            saveData()
        }
    }

    private fun saveData() {
        val title = binding.etTitle.text.toString().trim()
        val valueStr = binding.etValue.text.toString().trim().replace(",", ".")
        val value = valueStr.toDoubleOrNull() ?: 0.0

        if (title.isEmpty() || value <= 0) {
            Toast.makeText(this, "Preencha título e valor válido", Toast.LENGTH_SHORT).show()
            binding.btnSave.isEnabled = true
            binding.btnSave.text = "Salvar Despesa"
            return
        }

        val expense = Expense(
            id = editingId ?: UUID.randomUUID().toString(),
            title = title,
            value = value,
            date = calendar.timeInMillis,
            description = binding.etDescription.text.toString(),
            imageUrl = imageUrl,
            latitude = lat,
            longitude = lon,
            sync = false
        )

        session.saveExpense(expense)

        FirebaseHelper.saveExpense(expense) { ok ->
            if (ok) { expense.sync = true; session.saveExpense(expense) }
        }

        finish()
    }

    private fun handleDelete() {
        AlertDialog.Builder(this)
            .setMessage("Deseja excluir esta despesa?")
            .setPositiveButton("Sim") { _, _ ->
                editingId?.let { id ->
                    session.deleteExpense(id)
                    FirebaseHelper.deleteExpense(id)
                    finish()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}