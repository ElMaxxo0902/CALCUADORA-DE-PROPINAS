package com.example.tipcalculator

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.widget.ArrayAdapter
import android.widget.AdapterView
import android.widget.Button
import android.widget.EditText
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import java.text.NumberFormat
import java.util.Locale

class MainActivity : AppCompatActivity() {

    // ⚠️ Tasas HARDCODEADAS relativas a 1 MXN.
    // En una app real esto se obtiene de una API (ej. Frankfurter, ExchangeRate-API)
    // porque las tasas cambian a diario. Aquí es aceptable SOLO porque el
    // requisito es un único MainActivity sin capa de red.
    private val exchangeRates = mapOf(
        "MXN" to 1.0,
        "USD" to 0.054,
        "EUR" to 0.047,
        "CAD" to 0.074,
        "GBP" to 0.040,
        "JPY" to 7.85
    )

    // Locales para formatear cada divisa con su símbolo correcto
    private val currencyLocales = mapOf(
        "MXN" to Locale("es", "MX"),
        "USD" to Locale.US,
        "EUR" to Locale.GERMANY,
        "CAD" to Locale.CANADA,
        "GBP" to Locale.UK,
        "JPY" to Locale.JAPAN
    )

    // Vistas
    private lateinit var etBasePrice: EditText
    private lateinit var sbTipPercent: SeekBar
    private lateinit var tvTipPercentLabel: TextView
    private lateinit var spCurrency: Spinner
    private lateinit var tvTipAmount: TextView
    private lateinit var tvGrandTotal: TextView
    private lateinit var btnMinusPerson: Button
    private lateinit var btnPlusPerson: Button
    private lateinit var tvPeopleCount: TextView
    private lateinit var tvPerPerson: TextView

    // Estado (en una app real esto vive en un ViewModel, no en la Activity)
    private var peopleCount = 1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bindViews()
        setupCurrencySpinner()
        setupListeners()

        // Restaurar estado tras rotación de pantalla
        savedInstanceState?.let {
            peopleCount = it.getInt(KEY_PEOPLE, 1)
        }

        recalculate()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_PEOPLE, peopleCount)
    }

    private fun bindViews() {
        etBasePrice = findViewById(R.id.etBasePrice)
        sbTipPercent = findViewById(R.id.sbTipPercent)
        tvTipPercentLabel = findViewById(R.id.tvTipPercentLabel)
        spCurrency = findViewById(R.id.spCurrency)
        tvTipAmount = findViewById(R.id.tvTipAmount)
        tvGrandTotal = findViewById(R.id.tvGrandTotal)
        btnMinusPerson = findViewById(R.id.btnMinusPerson)
        btnPlusPerson = findViewById(R.id.btnPlusPerson)
        tvPeopleCount = findViewById(R.id.tvPeopleCount)
        tvPerPerson = findViewById(R.id.tvPerPerson)
    }

    private fun setupCurrencySpinner() {
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_item,
            exchangeRates.keys.toList()
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spCurrency.adapter = adapter
    }

    private fun setupListeners() {
        // Recalcular cada vez que cambia el precio base
        etBasePrice.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) = recalculate()
        })

        // Slider de propina 0–30%
        sbTipPercent.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                tvTipPercentLabel.text = getString(R.string.tip_percent_label, progress)
                recalculate()
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // Cambio de divisa
        spCurrency.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                recalculate()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        // División de cuenta entre personas (función extra)
        btnMinusPerson.setOnClickListener {
            if (peopleCount > 1) {
                peopleCount--
                recalculate()
            }
        }
        btnPlusPerson.setOnClickListener {
            if (peopleCount < 20) {
                peopleCount++
                recalculate()
            }
        }
    }

    /**
     * Única fuente de verdad del cálculo. Cualquier cambio de input
     * pasa por aquí — evita duplicar lógica en cada listener.
     */
    private fun recalculate() {
        val baseMxn = etBasePrice.text.toString().toDoubleOrNull() ?: 0.0
        val tipPercent = sbTipPercent.progress

        val tipMxn = baseMxn * tipPercent / 100.0
        val totalMxn = baseMxn + tipMxn

        val currencyCode = spCurrency.selectedItem?.toString() ?: "MXN"
        val rate = exchangeRates[currencyCode] ?: 1.0

        val tipConverted = tipMxn * rate
        val totalConverted = totalMxn * rate
        val perPersonConverted = totalConverted / peopleCount

        val formatter = NumberFormat.getCurrencyInstance(
            currencyLocales[currencyCode] ?: Locale.getDefault()
        )

        tvTipAmount.text = getString(R.string.tip_amount_label, formatter.format(tipConverted))
        tvGrandTotal.text = getString(R.string.grand_total_label, formatter.format(totalConverted))
        tvPeopleCount.text = peopleCount.toString()
        tvPerPerson.text = getString(R.string.per_person_label, formatter.format(perPersonConverted))
    }

    companion object {
        private const val KEY_PEOPLE = "people_count"
    }
}
