package com.nothing.glassdock.widgets.speeddial

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.ContactsContract
import android.view.View
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.nothing.glassdock.R

class SpeedDialConfigActivity : AppCompatActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
    private var isConfigureLaunch = false
    private var pickingSlotIndex = 0

    private lateinit var chipBlood: ChipGroup
    private lateinit var inputIce: EditText
    private lateinit var nameInputs: List<EditText>
    private lateinit var phoneInputs: List<EditText>

    private val pickContactLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uri = result.data?.data ?: return@registerForActivityResult
        runCatching {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name = cursor.getString(0).orEmpty()
                    val number = cursor.getString(1).orEmpty()
                    nameInputs[pickingSlotIndex].setText(name)
                    phoneInputs[pickingSlotIndex].setText(number)
                }
            }
        }.onFailure {
            Toast.makeText(this, "Could not read contact", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setResult(RESULT_CANCELED)
        setContentView(R.layout.activity_speed_dial_config)

        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        val rootScroll = findViewById<View>(R.id.sd_root_scroll)
        val baseTop = rootScroll.paddingTop
        val baseBottom = rootScroll.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(rootScroll) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(view.paddingLeft, baseTop + bars.top, view.paddingRight, baseBottom + bars.bottom)
            insets
        }

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        isConfigureLaunch = appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID
        if (!isConfigureLaunch) {
            val mgr = AppWidgetManager.getInstance(this)
            val ids = mgr.getAppWidgetIds(ComponentName(this, SpeedDialWidgetProvider::class.java))
            appWidgetId = if (ids.isNotEmpty()) ids[0] else 0
        }

        bindViews()
        loadExisting()
        setupListeners()
    }

    private fun bindViews() {
        chipBlood = findViewById(R.id.sd_chip_blood)
        inputIce = findViewById(R.id.sd_input_ice)
        nameInputs = listOf(
            findViewById(R.id.sd_input_name_1),
            findViewById(R.id.sd_input_name_2),
            findViewById(R.id.sd_input_name_3)
        )
        phoneInputs = listOf(
            findViewById(R.id.sd_input_phone_1),
            findViewById(R.id.sd_input_phone_2),
            findViewById(R.id.sd_input_phone_3)
        )
    }

    private fun loadExisting() {
        val cfg = SpeedDialPrefs.load(this, appWidgetId)
        inputIce.setText(cfg.emergencyNumber)

        val chipId = when (cfg.bloodGroup) {
            "O-" -> R.id.blood_o_neg
            "A+" -> R.id.blood_a_pos
            "A-" -> R.id.blood_a_neg
            "B+" -> R.id.blood_b_pos
            "B-" -> R.id.blood_b_neg
            "AB+" -> R.id.blood_ab_pos
            "AB-" -> R.id.blood_ab_neg
            else -> R.id.blood_o_pos
        }
        chipBlood.check(chipId)

        cfg.contacts.take(SpeedDialPrefs.CONTACT_COUNT).forEachIndexed { i, contact ->
            nameInputs[i].setText(contact.name)
            phoneInputs[i].setText(contact.phone)
        }
    }

    private fun setupListeners() {
        findViewById<View>(R.id.sd_btn_back).setOnClickListener { finish() }

        val pickButtons = listOf(
            findViewById<MaterialButton>(R.id.sd_btn_pick_1),
            findViewById<MaterialButton>(R.id.sd_btn_pick_2),
            findViewById<MaterialButton>(R.id.sd_btn_pick_3)
        )
        pickButtons.forEachIndexed { idx, btn ->
            btn.setOnClickListener {
                pickingSlotIndex = idx
                val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                pickContactLauncher.launch(intent)
            }
        }

        findViewById<MaterialButton>(R.id.sd_btn_save).setOnClickListener {
            saveAndApply()
        }
    }

    private fun saveAndApply() {
        val selectedBlood = findViewById<Chip>(chipBlood.checkedChipId)?.text?.toString() ?: "O+"
        val ice = inputIce.text.toString().trim().ifBlank { "999" }
        val contacts = (0 until SpeedDialPrefs.CONTACT_COUNT).map { i ->
            SpeedDialContact(
                name = nameInputs[i].text.toString().trim().ifBlank { "Contact ${i + 1}" },
                phone = phoneInputs[i].text.toString().trim()
            )
        }

        val existing = SpeedDialPrefs.load(this, appWidgetId)
        val updated = existing.copy(
            bloodGroup = selectedBlood,
            emergencyNumber = ice,
            contacts = contacts
        )
        SpeedDialPrefs.save(this, appWidgetId, updated)

        val mgr = AppWidgetManager.getInstance(this)
        if (isConfigureLaunch) {
            SpeedDialWidgetProvider.updateWidget(this, mgr, appWidgetId)
            val resultValue = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            setResult(RESULT_OK, resultValue)
            finish()
            return
        }

        val existingIds = mgr.getAppWidgetIds(ComponentName(this, SpeedDialWidgetProvider::class.java))
        if (existingIds.isNotEmpty()) {
            existingIds.forEach { id ->
                SpeedDialPrefs.save(this, id, updated)
                SpeedDialWidgetProvider.updateWidget(this, mgr, id)
            }
            Toast.makeText(this, "Speed Dial & ICE updated!", Toast.LENGTH_SHORT).show()
            finish()
        } else if (mgr.isRequestPinAppWidgetSupported) {
            mgr.requestPinAppWidget(
                ComponentName(this, SpeedDialWidgetProvider::class.java),
                null,
                null
            )
        } else {
            Toast.makeText(
                this,
                "Saved! Long-press home screen -> Widgets -> DotSuite -> Speed Dial & ICE",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
