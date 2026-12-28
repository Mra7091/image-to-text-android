package com.mra7091.imagetotext

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.text.DateFormat
import java.util.Date

class MainActivity : AppCompatActivity() {

    private lateinit var apiKeyInput: EditText
    private lateinit var modelSpinner: Spinner
    private lateinit var limitInput: EditText
    private lateinit var normalizeSwitch: Switch
    private lateinit var notesContainer: LinearLayout
    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.layoutDirection = View.LAYOUT_DIRECTION_RTL
        buildUi()
        loadValues()
    }

    override fun onResume() {
        super.onResume()
        renderNotes()
    }

    private fun buildUi() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#F4F6FB"))
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 48, 40, 64)
        }

        val title = TextView(this).apply {
            text = "متن از تصویر (نسخهٔ اندروید)"
            textSize = 22f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
        }
        val subtitle = TextView(this).apply {
            text = "کاشی «متن از تصویر» را به نوار Quick Settings گوشی اضافه کنید؛ هنگام خواندن PDF روی آن بزنید، دور متن کادر بکشید و متن خودکار کپی می‌شود."
            textSize = 13.5f
            setTextColor(Color.parseColor("#475569"))
            setPadding(0, 12, 0, 28)
        }
        root.addView(title)
        root.addView(subtitle)

        val captureBtn = Button(this).apply {
            text = "انتخاب ناحیه از صفحه (تست سریع)"
            setOnClickListener {
                startActivity(Intent(this@MainActivity, CaptureActivity::class.java))
            }
        }
        root.addView(captureBtn, matchWrap(0, 24))

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
            setPadding(32, 32, 32, 32)
        }

        card.addView(sectionLabel("کلید API رایگان Gemini (ذخیرهٔ رمزنگاری‌شده)"))
        apiKeyInput = EditText(this).apply {
            hint = "برای ذخیره یا تغییر، کلید را وارد کنید"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            textDirection = View.TEXT_DIRECTION_LTR
        }
        card.addView(apiKeyInput, matchWrap(8, 20))

        card.addView(sectionLabel("مدل"))
        modelSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                GeminiClient.MODELS,
            )
        }
        card.addView(modelSpinner, matchWrap(8, 20))

        card.addView(sectionLabel("سقف تاریخچه (۰ = غیرفعال)"))
        limitInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            textDirection = View.TEXT_DIRECTION_LTR
        }
        card.addView(limitInput, matchWrap(8, 20))

        normalizeSwitch = Switch(this).apply {
            text = "تبدیل حروف عربی (ي/ك) به فارسی"
        }
        card.addView(normalizeSwitch, matchWrap(4, 20))

        statusText = TextView(this).apply {
            textSize = 12.5f
            setTextColor(Color.parseColor("#2563EB"))
            setPadding(0, 0, 0, 12)
        }
        card.addView(statusText)

        val saveBtn = Button(this).apply {
            text = "ذخیره تنظیمات"
            setOnClickListener { saveSettings() }
        }
        card.addView(saveBtn, matchWrap(0, 0))

        root.addView(card, matchWrap(0, 32))

        val notesHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val notesTitle = TextView(this).apply {
            text = "یادداشت‌های ذخیره‌شده"
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#0F172A"))
        }
        notesHeader.addView(
            notesTitle,
            LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        )
        val clearBtn = Button(this).apply {
            text = "پاک‌کردن همه"
            setOnClickListener {
                HistoryStore.clear(this@MainActivity)
                renderNotes()
                Toast.makeText(this@MainActivity, "همهٔ یادداشت‌ها پاک شد.", Toast.LENGTH_SHORT).show()
            }
        }
        notesHeader.addView(clearBtn)
        root.addView(notesHeader, matchWrap(0, 12))

        notesContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        root.addView(notesContainer, matchWrap(0, 0))

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun sectionLabel(text: String) = TextView(this).apply {
        this.text = text
        textSize = 13f
        setTypeface(null, Typeface.BOLD)
        setTextColor(Color.parseColor("#334155"))
    }

    private fun matchWrap(top: Int, bottom: Int) =
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
        ).apply {
            topMargin = top
            bottomMargin = bottom
        }

    private fun loadValues() {
        val s = SettingsStore.load(this)
        apiKeyInput.setText("")
        apiKeyInput.hint = if (s.apiKey.isNotEmpty()) {
            "ذخیره‌شده — برای تغییر، کلید جدید وارد کنید"
        } else {
            "کلید API را وارد کنید"
        }
        val idx = GeminiClient.MODELS.indexOf(s.model).coerceAtLeast(0)
        modelSpinner.setSelection(idx)
        limitInput.setText(s.historyLimit.toString())
        normalizeSwitch.isChecked = s.normalizePersian
        statusText.text = if (s.apiKey.isNotEmpty()) "کلید API ذخیره شده است." else "هنوز کلید API وارد نشده است."
    }

    private fun saveSettings() {
        val current = SettingsStore.load(this)
        val typed = apiKeyInput.text.toString().trim()
        val key = typed.ifEmpty { current.apiKey }
        if (key.isEmpty()) {
            Toast.makeText(this, "لطفاً کلید API را وارد کنید.", Toast.LENGTH_SHORT).show()
            return
        }
        val model = modelSpinner.selectedItem?.toString() ?: SettingsStore.DEFAULT_MODEL
        val limit = limitInput.text.toString().toIntOrNull()?.coerceIn(0, 1000)
            ?: SettingsStore.DEFAULT_LIMIT
        SettingsStore.save(
            this,
            AppSettings(
                apiKey = key,
                model = model,
                historyLimit = limit,
                normalizePersian = normalizeSwitch.isChecked,
            )
        )
        HistoryStore.trim(this, limit)
        loadValues()
        renderNotes()
        Toast.makeText(this, "تنظیمات ذخیره شد ✓", Toast.LENGTH_SHORT).show()
    }

    private fun renderNotes() {
        notesContainer.removeAllViews()
        val notes = HistoryStore.loadAll(this)
        if (notes.isEmpty()) {
            val empty = TextView(this).apply {
                text = "هنوز یادداشتی ثبت نشده است."
                setTextColor(Color.parseColor("#64748B"))
                setPadding(16, 24, 16, 24)
            }
            notesContainer.addView(empty)
            return
        }
        val df = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
        for (note in notes) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setBackgroundColor(Color.WHITE)
                setPadding(28, 24, 28, 20)
            }
            val body = TextView(this).apply {
                text = note.text
                textSize = 14f
                setTextColor(Color.parseColor("#0F172A"))
                setOnClickListener {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Note", note.text))
                    Toast.makeText(this@MainActivity, "متن کپی شد.", Toast.LENGTH_SHORT).show()
                }
            }
            val meta = TextView(this).apply {
                text = "${df.format(Date(note.createdAt))} · برای کپی روی متن بزنید"
                textSize = 11.5f
                setTextColor(Color.parseColor("#64748B"))
                setPadding(0, 8, 0, 8)
            }
            val delBtn = Button(this).apply {
                text = "حذف"
                setOnClickListener {
                    HistoryStore.delete(this@MainActivity, note.id)
                    renderNotes()
                }
            }
            row.addView(body)
            row.addView(meta)
            row.addView(delBtn)
            notesContainer.addView(row, matchWrap(0, 14))
        }
    }
}
