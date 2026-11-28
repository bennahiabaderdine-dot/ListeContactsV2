package com.example.listecontactsv2

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.EditText
import android.widget.ImageView
import android.widget.ListView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var listContacts: ListView
    private lateinit var edtSearch: EditText
    private lateinit var btnAddContact: ImageView
    private lateinit var adapter: ContactAdapter

    private val contacts = mutableListOf<Contact>()
    private val displayedContacts = mutableListOf<Contact>()

    private val detailLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->
            val data = result.data

            if (result.resultCode == DetailActivity.RESULT_DELETE ||
                data?.getStringExtra("action") == "delete"
            ) {
                val index = data?.getIntExtra("index", -1) ?: -1
                if (index in 0 until contacts.size) {
                    contacts.removeAt(index)
                    appliquerFiltre(edtSearch.text.toString())
                }
            } else if (result.resultCode == RESULT_OK && data != null) {
                val index = data.getIntExtra("index", -1)

                val contact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    data.getSerializableExtra("contact", Contact::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    data.getSerializableExtra("contact") as? Contact
                }

                if (contact != null) {
                    if (index == -1) {
                        contacts.add(contact)
                    } else if (index in 0 until contacts.size) {
                        contacts[index] = contact
                    }
                    appliquerFiltre(edtSearch.text.toString())
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        listContacts = findViewById(R.id.listContacts)
        edtSearch = findViewById(R.id.edtSearch)
        btnAddContact = findViewById(R.id.btnAddContact)

        contacts.add(
            Contact(
                "Dupont", "Claire", "0612345678",
                "claire.dupont@example.com"
            )
        )
        contacts.add(
            Contact(
                "Martin", "Thomas", "0723456789",
                "thomas.martin@example.com"
            )
        )
        contacts.add(
            Contact(
                "Bernard", "Sophie", "0698765432",
                "sophie.bernard@example.com"
            )
        )
        contacts.add(
            Contact(
                "Petit", "Lucas", "0711223344",
                "lucas.petit@example.com"
            )
        )
        contacts.add(
            Contact(
                "Moreau", "Julien", "0655443322",
                "julien.moreau@example.com"
            )
        )

        displayedContacts.addAll(contacts)

        adapter = ContactAdapter(this, displayedContacts)
        listContacts.adapter = adapter

        btnAddContact.setOnClickListener {
            val intent = Intent(this, DetailActivity::class.java)
            intent.putExtra("index", -1)
            val existingPhones = ArrayList(contacts.map { it.telephone.replace(Regex("[\\s.-]"), "") })
            intent.putStringArrayListExtra("existingPhones", existingPhones)
            detailLauncher.launch(intent)
        }

        edtSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                appliquerFiltre(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        listContacts.setOnItemClickListener { _, _, position, _ ->
            if (position in 0 until displayedContacts.size) {
                val contactSelectionne = displayedContacts[position]
                val indexReel = contacts.indexOf(contactSelectionne)

                if (indexReel != -1) {
                    val intent = Intent(this, DetailActivity::class.java)
                    intent.putExtra("contact", contactSelectionne)
                    intent.putExtra("index", indexReel)
                    val existingPhones = ArrayList(contacts.map { it.telephone.replace(Regex("[\\s.-]"), "") })
                    intent.putStringArrayListExtra("existingPhones", existingPhones)
                    detailLauncher.launch(intent)
                }
            }
        }
    }

    private fun appliquerFiltre(query: String) {
        displayedContacts.clear()
        if (query.isBlank()) {
            displayedContacts.addAll(contacts)
        } else {
            val lowerQuery = query.lowercase().trim()
            for (contact in contacts) {
                if (contact.nom.lowercase().contains(lowerQuery) ||
                    contact.prenom.lowercase().contains(lowerQuery)
                ) {
                    displayedContacts.add(contact)
                }
            }
        }
        adapter.notifyDataSetChanged()
    }
}