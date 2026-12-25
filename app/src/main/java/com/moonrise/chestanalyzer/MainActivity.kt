package com.moonrise.chestanalyzer

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.widget.*
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.pow

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("moonrise_data", MODE_PRIVATE) }
    private val rewards = mutableListOf<Pair<String, Double>>()
    private val history = mutableListOf<JSONObject>()
    private val artifactHistory = mutableListOf<JSONObject>()
    private lateinit var summary: TextView
    private lateinit var rewardSpinner: Spinner
    private lateinit var historyBox: LinearLayout
    private lateinit var nameInput: EditText
    private lateinit var rateInput: EditText
    private lateinit var forgingSpinner: Spinner
    private lateinit var attemptsInput: EditText
    private lateinit var artifactSummary: TextView
    private lateinit var artifactHistoryBox: LinearLayout
    private val bg = Color.rgb(16, 18, 31)
    private val panel = Color.rgb(31, 35, 56)
    private val gold = Color.rgb(245, 190, 83)
    private val white = Color.WHITE
    private val muted = Color.rgb(190, 194, 211)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadData()
        if (rewards.isEmpty()) rewards.addAll(listOf("Rare reward" to 3.0, "Reward B" to 9.0, "Reward C" to 11.0, "Reward D" to 33.0, "Other / unlisted" to 44.0))
        buildUi()
        refresh()
    }

    private fun loadData() {
        try {
            val arr = JSONArray(prefs.getString("rewards", "[]"))
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                rewards.add(o.getString("name") to o.getDouble("rate"))
            }
            val h = JSONArray(prefs.getString("history", "[]"))
            for (i in 0 until h.length()) history.add(h.getJSONObject(i))
            val ah = JSONArray(prefs.getString("artifact_history", "[]"))
            for (i in 0 until ah.length()) artifactHistory.add(ah.getJSONObject(i))
        } catch (_: Exception) {}
    }

    private fun saveData() {
        val r = JSONArray()
        rewards.forEach { r.put(JSONObject().put("name", it.first).put("rate", it.second)) }
        val h = JSONArray()
        history.forEach { h.put(it) }
        val ah = JSONArray()
        artifactHistory.forEach { ah.put(it) }
        prefs.edit().putString("rewards", r.toString()).putString("history", h.toString())
            .putString("artifact_history", ah.toString()).apply()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun text(s: String, size: Float, color: Int = white, bold: Boolean = false): TextView =
        TextView(this).apply { text = s; textSize = size; setTextColor(color); if (bold) setTypeface(null, 1) }
    private fun button(s: String, action: () -> Unit) = Button(this).apply {
        text = s
        setTextColor(Color.BLACK)
        setBackgroundColor(gold)
        setOnClickListener { action() }
    }
    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12))
        setBackgroundColor(panel)
        val p = LinearLayout.LayoutParams(-1, -2)
        p.setMargins(0, dp(7), 0, dp(7))
        layoutParams = p
    }

    private fun buildUi() {
        val scroll = ScrollView(this).apply { setBackgroundColor(bg) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(18), dp(16), dp(24))
        }
        scroll.addView(root)
        setContentView(scroll)
        root.addView(text("🌙 MOONRISE", 25f, gold, true))
        root.addView(text("CHEST ANALYZER  •  S-RARITY EDITION", 12f, muted, true))
        root.addView(text("Track real openings. Understand the odds. No game modification.", 13f, muted))

        val stats = card()
        stats.addView(text("YOUR CHEST STATISTICS", 14f, gold, true))
        summary = text("", 15f)
        stats.addView(summary)
        root.addView(stats)

        val add = card()
        add.addView(text("RECORD A CHEST OPENING", 15f, gold, true))
        rewardSpinner = Spinner(this)
        add.addView(rewardSpinner)
        add.addView(button("＋ RECORD REWARD") { recordOpening() })
        root.addView(add)

        val manage = card()
        manage.addView(text("EDIT REWARD TABLE", 15f, gold, true))
        nameInput = EditText(this).apply { hint = "Reward name"; setHintTextColor(muted); setTextColor(white); setSingleLine() }
        rateInput = EditText(this).apply { hint = "Drop rate % (e.g. 3)"; setHintTextColor(muted); setTextColor(white); inputType = 8194 }
        manage.addView(nameInput)
        manage.addView(rateInput)
        manage.addView(button("ADD / UPDATE REWARD") { addReward() })
        manage.addView(text("The supplied chest rates total 56%. The remaining 44% is initially assigned to Other / unlisted.", 12f, muted))
        root.addView(manage)

        val artifacts = card()
        artifacts.addView(text("✦ S-RARITY ARTIFACT HUNTER", 16f, gold, true))
        artifacts.addView(text("Forging probabilities from your in-game reference screenshot.", 12f, muted))
        forgingSpinner = Spinner(this)
        val methods = listOf(
            "Traditional Forging — 0.3% S",
            "Exclusive Forging — 2% S",
            "B+ Parchment Forging — 14.5% S",
            "A+ Parchment Forging — 37.5% S"
        )
        forgingSpinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, methods)
        artifacts.addView(forgingSpinner)
        attemptsInput = EditText(this).apply {
            hint = "Number of forging attempts (e.g. 100)"
            setHintTextColor(muted); setTextColor(white); inputType = 2
        }
        artifacts.addView(attemptsInput)
        artifactSummary = text("Enter attempts to calculate your chance of at least one S artifact.", 14f)
        artifacts.addView(artifactSummary)
        artifacts.addView(button("CALCULATE S-RARITY ODDS") { calculateArtifactOdds() })
        artifacts.addView(button("✦ RECORD S-RARITY ARTIFACT") { recordSArtifact() })
        artifacts.addView(text("S-RARITY FINDS", 14f, gold, true))
        artifactHistoryBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        artifacts.addView(artifactHistoryBox)
        root.addView(artifacts)

        val hist = card()
        hist.addView(text("OPENING HISTORY", 15f, gold, true))
        historyBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        hist.addView(historyBox)
        hist.addView(button("CLEAR HISTORY") {
            history.clear()
            saveData()
            refresh()
        })
        root.addView(hist)
        root.addView(text("Important: this app records and analyses results only. It cannot see inside the game, predict the next server-side random result, or force a rare drop. Probability calculations assume independent attempts.", 12f, muted))
    }

    private fun recordOpening() {
        if (rewards.isEmpty()) return
        val pos = rewardSpinner.selectedItemPosition.coerceIn(0, rewards.lastIndex)
        val selected = rewards[pos]
        history.add(0, JSONObject()
            .put("name", selected.first)
            .put("rate", selected.second)
            .put("time", SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date())))
        saveData()
        refresh()
        Toast.makeText(this, if (isSRarity(selected.first)) "✦ S-RARITY FOUND!" else "Opening recorded: \${selected.first}", Toast.LENGTH_SHORT).show()
    }

    private fun addReward() {
        val name = nameInput.text.toString().trim()
        val rate = rateInput.text.toString().toDoubleOrNull()
        if (name.isBlank() || rate == null || rate < 0.0 || rate > 100.0) {
            Toast.makeText(this, "Enter a name and a rate from 0 to 100", Toast.LENGTH_SHORT).show()
            return
        }
        val idx = rewards.indexOfFirst { it.first.equals(name, true) }
        if (idx >= 0) rewards[idx] = name to rate else rewards.add(name to rate)
        nameInput.text.clear()
        rateInput.text.clear()
        saveData()
        refresh()
    }

    private fun isSRarity(name: String): Boolean {
        val n = name.trim().lowercase(Locale.ROOT)
        return n == "s" || n.contains("s rarity") || n.contains("s-rarity") ||
            n.contains("rarity s") || n.contains("s-rank")
    }

    private fun sRateForMethod(index: Int): Double = when (index) {
        1 -> 2.0
        2 -> 14.5
        3 -> 37.5
        else -> 0.3
    }

    private fun calculateArtifactOdds() {
        val attempts = attemptsInput.text.toString().toIntOrNull()
        if (attempts == null || attempts < 1) {
            Toast.makeText(this, "Enter at least 1 attempt", Toast.LENGTH_SHORT).show()
            return
        }
        val p = sRateForMethod(forgingSpinner.selectedItemPosition) / 100.0
        val chance = (1.0 - (1.0 - p).pow(attempts)) * 100.0
        val expected = attempts * p
        artifactSummary.text = "S-rarity chance in $attempts attempts: \${"%.2f".format(Locale.getDefault(), chance)}%\\nExpected S artifacts: \${"%.2f".format(Locale.getDefault(), expected)}\\nSingle-attempt S chance: \${p * 100}%"
    }

    private fun recordSArtifact() {
        val method = forgingSpinner.selectedItem?.toString()?.substringBefore(" —") ?: "Unknown forging"
        artifactHistory.add(0, JSONObject()
            .put("name", "S rarity artifact")
            .put("method", method)
            .put("time", SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date())))
        saveData()
        refresh()
        Toast.makeText(this, "✦ S-RARITY ARTIFACT RECORDED!", Toast.LENGTH_LONG).show()
    }

    private fun refresh() {
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, rewards.map { "\${it.first}  •  \${it.second}%" })
        rewardSpinner.adapter = adapter
        val total = history.size
        val lines = StringBuilder("Total openings recorded: $total\\n")
        rewards.forEach { (name, rate) ->
            val count = history.count { it.optString("name") == name }
            val actual = if (total == 0) 0.0 else count * 100.0 / total
            lines.append("\\n$name — expected \${"%.1f".format(rate)}% | observed \${"%.1f".format(actual)}% ($count)")
        }
        val rare = rewards.minByOrNull { it.second }
        if (rare != null) {
            val p = rare.second / 100.0
            val chance = if (p <= 0) 0.0 else (1.0 - (1.0 - p).pow(total)) * 100.0
            lines.append("\\n\\nChance of ≥1 \${rare.first} in $total independent openings: \${"%.1f".format(chance)}%")
        }
        summary.text = lines.toString()
        historyBox.removeAllViews()
        if (history.isEmpty()) historyBox.addView(text("No openings recorded yet.", 13f, muted))
        history.take(40).forEach { item ->
            val name = item.optString("name")
            val s = isSRarity(name)
            historyBox.addView(text("\${if (s) "✦ S-RARITY FOUND! " else "• "}$name  (\${item.optDouble("rate")}%)\\n  \${item.optString("time")}", 13f, if (s) gold else white, s))
        }
        artifactHistoryBox.removeAllViews()
        if (artifactHistory.isEmpty()) artifactHistoryBox.addView(text("No S-rarity artifacts recorded yet.", 12f, muted))
        artifactHistory.take(30).forEach { item ->
            artifactHistoryBox.addView(text("✦ S-RARITY FOUND — \${item.optString("method")}\\n  \${item.optString("time")}", 13f, gold, true))
        }
    }
}