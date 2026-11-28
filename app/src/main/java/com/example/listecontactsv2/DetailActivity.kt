package com.example.listecontactsv2
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import java.io.File

class DetailActivity : AppCompatActivity() {

    companion object {
        const val RESULT_DELETE = 100
    }

    private var contact: Contact? = null

    private lateinit var txtTitle: TextView
    private lateinit var btnDelete: ImageView
    private lateinit var imgPhoto: ImageView
    private lateinit var edtNom: EditText
    private lateinit var edtPrenom: EditText
    private lateinit var edtTelephone: EditText
    private lateinit var edtEmail: EditText

    private lateinit var btnAppeler: Button
    private lateinit var btnEmail: Button

    private var index: Int = -1
    private var photoUri: String? = null
    private var cameraUri: Uri? = null
    private var existingPhones = ArrayList<String>()

    private val galerieLauncher =
        registerForActivityResult(
            ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                try {
                    contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                    photoUri = uri.toString()
                    afficherPhoto()
                } catch (_: Exception) {
                    Toast.makeText(
                        this,
                        "Impossible d'utiliser cette photo",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

    private val cameraLauncher =
        registerForActivityResult(
            ActivityResultContracts.TakePicture()
        ) { success ->
            if (success && cameraUri != null) {
                photoUri = cameraUri.toString()
                afficherPhoto()
                Toast.makeText(
                    this,
                    "Photo prise avec succès",
                    Toast.LENGTH_SHORT
                ).show()
            } else {
                Toast.makeText(
                    this,
                    "Photo non prise",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)
        index = intent.getIntExtra("index", -1)
        existingPhones = intent.getStringArrayListExtra("existingPhones") ?: arrayListOf()

        val receivedContact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getSerializableExtra("contact", Contact::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getSerializableExtra("contact") as? Contact
        }

        contact = receivedContact?.copy()
        val btnBackHeader = findViewById<View>(R.id.btnBackHeader)
        txtTitle = findViewById(R.id.txtTitle)
        btnDelete = findViewById(R.id.btnDelete)

        imgPhoto = findViewById(R.id.imgPhoto)
        edtNom = findViewById(R.id.edtNom)
        edtPrenom = findViewById(R.id.edtPrenom)
        edtTelephone = findViewById(R.id.edtTelephone)
        edtEmail = findViewById(R.id.edtEmail)

        btnAppeler = findViewById(R.id.btnAppeler)
        btnEmail = findViewById(R.id.btnEmail)
        val btnGalerie = findViewById<Button>(R.id.btnGalerie)
        val btnCamera = findViewById<Button>(R.id.btnCamera)
        val btnEnregistrer = findViewById<Button>(R.id.btnEnregistrer)
        val btnAnnuler = findViewById<Button>(R.id.btnAnnuler)

        btnBackHeader.setOnClickListener {
            setResult(RESULT_CANCELED)
            finish()
        }

        if (index == -1 || contact == null) {
            txtTitle.text = "Nouveau contact"
            btnDelete.visibility = View.GONE
            btnAppeler.visibility = View.GONE
            btnEmail.visibility = View.GONE
            photoUri = null
        } else {
            txtTitle.text = "Détail du contact"
            btnDelete.visibility = View.VISIBLE
            btnAppeler.visibility = View.VISIBLE
            btnEmail.visibility = View.VISIBLE

            contact?.let { c ->
                edtNom.setText(c.nom)
                edtPrenom.setText(c.prenom)
                edtTelephone.setText(c.telephone)
                edtEmail.setText(c.email)
                photoUri = c.photoUri
            }
        }

        afficherPhoto()

        btnDelete.setOnClickListener {
            confirmerSuppression()
        }

        btnAppeler.setOnClickListener {
            val numero = edtTelephone.text.toString().trim()
            if (numero.isEmpty()) {
                edtTelephone.error = "Téléphone obligatoire"
            } else {
                try {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$numero"))
                    startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(
                        this,
                        "Aucune application téléphonique disponible",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        btnEmail.setOnClickListener {
            val email = edtEmail.text.toString().trim()
            if (email.isEmpty()) {
                edtEmail.error = "E-mail obligatoire"
            } else if (!email.contains("@") || !email.contains(".") ||
                !Patterns.EMAIL_ADDRESS.matcher(email).matches()
            ) {
                edtEmail.error = "Adresse e-mail invalide"
            } else {
                try {
                    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$email"))
                    startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(
                        this,
                        "Aucune application de messagerie disponible",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

        btnGalerie.setOnClickListener {
            galerieLauncher.launch(arrayOf("image/*"))
        }

        btnCamera.setOnClickListener {
            ouvrirCamera()
        }


        btnEnregistrer.setOnClickListener {
            enregistrerContact()
        }

        btnAnnuler.setOnClickListener {
            setResult(RESULT_CANCELED)
            finish()
        }
    }

    private fun afficherPhoto() {
        imgPhoto.setImageResource(R.drawable.ic_person)
        if (!photoUri.isNullOrEmpty()) {
            try {
                imgPhoto.setImageURI(Uri.parse(photoUri))
            } catch (_: Exception) {
                imgPhoto.setImageResource(R.drawable.ic_person)
            }
        }
    }

    private fun ouvrirCamera() {
        try {
            val fichier = File.createTempFile("contact_", ".jpg", cacheDir)
            cameraUri = FileProvider.getUriForFile(
                this,
                "$packageName.fileprovider",
                fichier
            )
            cameraLauncher.launch(cameraUri!!)
        } catch (_: Exception) {
            Toast.makeText(this, "Caméra indisponible", Toast.LENGTH_SHORT).show()
        }
    }

    private fun confirmerSuppression() {
        AlertDialog.Builder(this)
            .setTitle("Confirmation de suppression")
            .setMessage("Voulez-vous vraiment supprimer ce contact ?")
            .setPositiveButton("Oui") { _, _ ->
                val resultIntent = Intent()
                resultIntent.putExtra("index", index)
                resultIntent.putExtra("action", "delete")
                setResult(RESULT_DELETE, resultIntent)
                Toast.makeText(this, "Contact supprimé", Toast.LENGTH_SHORT).show()
                finish()
            }
            .setNegativeButton("Non", null)
            .show()
    }

    private fun enregistrerContact() {
        val nom = edtNom.text.toString().trim()
        val prenom = edtPrenom.text.toString().trim()
        val telephone = edtTelephone.text.toString().trim()
        val email = edtEmail.text.toString().trim()

        if (nom.isEmpty()) {
            edtNom.error = "Nom obligatoire"
            edtNom.requestFocus()
            return
        }
        if (!nom.matches(Regex("^[a-zA-ZÀ-ÿ\\s'-]+$"))) {
            edtNom.error = "Le nom doit contenir uniquement des lettres"
            edtNom.requestFocus()
            return
        }

        if (prenom.isEmpty()) {
            edtPrenom.error = "Prénom obligatoire"
            edtPrenom.requestFocus()
            return
        }
        if (!prenom.matches(Regex("^[a-zA-ZÀ-ÿ\\s'-]+$"))) {
            edtPrenom.error = "Le prénom doit contenir uniquement des lettres"
            edtPrenom.requestFocus()
            return
        }

        if (telephone.isEmpty()) {
            edtTelephone.error = "Téléphone obligatoire"
            edtTelephone.requestFocus()
            return
        }
        val cleanPhone = telephone.replace(Regex("[\\s.-]"), "")
        if (cleanPhone.length != 10 || !cleanPhone.matches(Regex("^[0-9]{10}$"))) {
            edtTelephone.error = "Le téléphone doit contenir exactement 10 chiffres"
            edtTelephone.requestFocus()
            return
        }
        val isDuplicate = existingPhones.indices.any { i ->
            i != index && existingPhones[i] == cleanPhone
        }
        if (isDuplicate) {
            edtTelephone.error = "Ce numéro de téléphone existe déjà"
            edtTelephone.requestFocus()
            return
        }

        if (email.isEmpty()) {
            edtEmail.error = "E-mail obligatoire"
            edtEmail.requestFocus()
            return
        }
        if (!email.contains("@") || !email.contains(".") ||
            !Patterns.EMAIL_ADDRESS.matcher(email).matches()
        ) {
            edtEmail.error = "Adresse e-mail invalide (doit contenir @ et .)"
            edtEmail.requestFocus()
            return
        }

        val nouveauContact = Contact(
            nom = nom,
            prenom = prenom,
            telephone = telephone,
            email = email,
            photoUri = photoUri
        )

        val resultat = Intent()
        resultat.putExtra("contact", nouveauContact)
        resultat.putExtra("index", index)

        setResult(RESULT_OK, resultat)

        if (index == -1) {
            Toast.makeText(this, "Contact ajouté avec succès", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Contact enregistré", Toast.LENGTH_SHORT).show()
        }

        finish()
    }
}