package com.example.ui

import android.app.Application
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.JournalEntry
import com.example.data.JournalRepository
import com.example.data.api.Content
import com.example.data.api.GenerateContentRequest
import com.example.data.api.GeminiRetrofitClient
import com.example.data.api.Part
import com.example.data.audio.WorshipSynthManager
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Locale

data class DevotionUiState(
    val currentTheme: String = "Peace",
    val title: String = "Peace & Rest",
    val scripture: String = "Peace I leave with you; my peace I give to you. Not as the world gives do I give to you. Let not your hearts be troubled, neither let them be afraid. — John 14:27",
    val reflection: String = "Welcome this quiet morning as an invitation to rest in divine love. You do not need to hurry or achieve anything in this moment. Realize that your worth is already secure. Take slow, steady breaths, exhaling tension and inhaling grace.",
    val prayer: String = "Gracious Lord, quiet my busy thoughts as I rise today. May Your peace guard my heart from the noise of the day ahead. Let me walk in tranquil assurance. Amen.",
    val isTtsPlaying: Boolean = false,
    val isSynthPlaying: Boolean = false,
    val synthVolume: Float = 0.5f,
    val isGenerating: Boolean = false,
    val journalEntries: List<JournalEntry> = emptyList(),
    val isShowingJournalEditor: Boolean = false,
    val journalInputText: String = "",
    val errorMessage: String? = null,
    val isCustomNameEditing: Boolean = false,
    val userName: String = "Seeker",
    
    // Customizable alarm configuration
    val isAlarmEnabled: Boolean = false,
    val alarmHour: Int = 7,
    val alarmMinute: Int = 0,
    val alarmPeriod: String = "AM", // AM or PM
    val alarmSoundTheme: String = "Peace",
    val snoozeDurationMinutes: Int = 10,
    val isAlarmRinging: Boolean = false
)

class DevotionViewModel(application: Application) : AndroidViewModel(application), TextToSpeech.OnInitListener {
    private val TAG = "DevotionViewModel"

    // Sound manager and Database handles
    val synthManager = WorshipSynthManager()
    private val database = AppDatabase.getDatabase(application)
    private val repository = JournalRepository(database.journalDao())

    // TextToSpeech core
    private var tts: TextToSpeech? = null
    private var isTtsInitialized = false

    // UI state flow
    private val _uiState = MutableStateFlow(DevotionUiState())
    val uiState: StateFlow<DevotionUiState> = _uiState.asStateFlow()

    // Curator Database of premium fallbacks if offline or no API Key
    private val presetPool = mapOf(
        "Peace" to listOf(
            Triple(
                "You keep him in perfect peace whose mind is stayed on you, because he trusts in you. — Isaiah 26:3",
                "As the sunrise chases away early shadows, remember that true stability comes from placing your focus on the Eternal. Grounding your mind in hope brings a security the circumstances of today cannot shake. Exhale anxiety; inhale confidence.",
                "Heavenly Father, I fix my eyes and trust on You this morning. Calm the waves of worry before they rise today. Speak stillness into my spirit. Amen."
            ),
            Triple(
                "Peace I leave with you; my peace I give to you. Not as the world gives do I give to you. Let not your hearts be troubled. — John 14:27",
                "The world offers temporary comforts, but divine peace is an unshakable state of being. It is an inheritance already placed inside you. Allow this serene morning to restore your soul and establish a protective canopy over your day.",
                "Compassionate Lord, as the morning light breaks, I welcome Your tranquil peace. Guard my steps and steady my mind. Amen."
            )
        ),
        "Gratitude" to listOf(
            Triple(
                "Give thanks to the Lord, for he is good, for his steadfast love endures forever. — Psalm 136:1",
                "Look around at the gentle grace of a brand new morning. Every breath is a testament to the persistent love keeping you today. When we train our hearts to notice tiny mercies, our visual horizon opens to joy.",
                "Loving Creator, thank You for the simple gift of waking up today. My eyes are open to notice Your blessings. Fill me with cheerful gratitude. Amen."
            ),
            Triple(
                "This is the day that the Lord has made; let us rejoice and be glad in it. — Psalm 118:24",
                "Yesterday has passed into memory, and tomorrow remains unwritten. This day is a fresh, clean canvas handed to you by Grace. Approach it with open hands, recognizing that every hour holds opportunities for simple joy.",
                "Lord, I rejoice in the miracle of custom-made mercies today. I set aside my demands and accept the present moment with immediate joy. Amen."
            )
        ),
        "Strength" to listOf(
            Triple(
                "The Lord is my strength and my shield; in him my heart trusts, and I am helped. — Psalm 28:7",
                "Strength is not about having zero doubts; it is about knowing where your shield lies. You do not have to conquer the day alone. Lean back into the safety of an Almighty support that upholds you even when your own energy fades.",
                "Almighty God, be my fortress today. When tasks feel larger than my energy, rise in me as strong faith. Uphold my spirit today. Amen."
            ),
            Triple(
                "Fear not, for I am with you; be not dismayed, for I am your God; I will strengthen you, I will help you. — Isaiah 41:10",
                "Silence the voices of insecurity whispering in the dawn. There is an active, restorative presence holding your hand through every unknown crossroad. Step forward with courageous posture, for you are fully accompanied.",
                "Ever-present Father, break the grip of dismay from my heart. Fill me with divine courage, steady my knees, and make me a conduit of Your power today. Amen."
            )
        ),
        "Wisdom" to listOf(
            Triple(
                "If any of you lacks wisdom, let him ask God, who gives generously to all without reproach, and it will be given him. — James 1:5",
                "Life is a tapestry of micro-decisions. Rather than relying on rushed impulses, pause in this golden morning light to request clarity. Wisdom is always nearby, waiting to be poured out without judgment upon an open, humble spirit.",
                "O Fountain of Wisdom, clarify my perspective this morning. Give me a quiet, discerning mind. Guide my conversations and my secret thoughts. Amen."
            ),
            Triple(
                "Your word is a lamp to my feet and a light to my path. — Psalm 119:105",
                "Uncertainty can make the map ahead feel blurry. But we rarely need the entire map at once; we only need light for the immediate next step. Move forward in faith, trusting that your path is being lit step-by-step.",
                "Lord of Light, direct my steps safely today. Dispel the fog of confusion. May my life be a clear reflection of Your loving guidance and truth. Amen."
            )
        )
    )

    init {
        // Init TTS engine
        try {
            tts = TextToSpeech(application, this)
        } catch (e: Exception) {
            Log.e(TAG, "TTS initialization failed: ${e.message}")
        }

        // Initialize synth manager default settings
        synthManager.setVolume(_uiState.value.synthVolume)

        // Listen for database journal changes & keep UI synchronized
        viewModelScope.launch {
            repository.allEntries.collect { entries ->
                _uiState.update { it.copy(journalEntries = entries) }
            }
        }

        // Continuous clock monitoring job matching user's scheduled local wake up time
        viewModelScope.launch {
            while (true) {
                delay(2000) // check background clock every 2 seconds
                val state = _uiState.value
                if (state.isAlarmEnabled && !state.isAlarmRinging) {
                    val calendar = java.util.Calendar.getInstance()
                    val sysHour24 = calendar.get(java.util.Calendar.HOUR_OF_DAY)
                    val sysMinute = calendar.get(java.util.Calendar.MINUTE)
                    
                    // Convert sysHour24 to 12-hour AM/PM matching user state
                    val sysPeriod = if (sysHour24 >= 12) "PM" else "AM"
                    val sysHour12Raw = sysHour24 % 12
                    val sysHour12 = if (sysHour12Raw == 0) 12 else sysHour12Raw
                    
                    if (sysHour12 == state.alarmHour && sysMinute == state.alarmMinute && sysPeriod == state.alarmPeriod) {
                        triggerAlarmRinging()
                    }
                }
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.US)
            if (result != TextToSpeech.LANG_MISSING_DATA && result != TextToSpeech.LANG_NOT_SUPPORTED) {
                isTtsInitialized = true
                // Create highly meditative spoken tempo (slower pacing for peaceful listening)
                tts?.setSpeechRate(0.82f)
                tts?.setPitch(0.95f)
            } else {
                Log.e(TAG, "US Locale not supported for TTS")
            }
        } else {
            Log.e(TAG, "TTS Initialization failed with code $status")
        }
    }

    fun setUserName(name: String) {
        _uiState.update { it.copy(userName = name) }
    }

    fun toggleCustomNameEditing(edit: Boolean) {
        _uiState.update { it.copy(isCustomNameEditing = edit) }
    }

    fun selectTheme(themeName: String) {
        val titleMapped = when (themeName) {
            "Peace" -> "Peace & Rest"
            "Gratitude" -> "Gratitude & Joy"
            "Strength" -> "Strength & Hope"
            "Wisdom" -> "Wisdom & Direct"
            else -> themeName
        }

        _uiState.update { it.copy(currentTheme = themeName, title = titleMapped) }
        synthManager.changeTheme(themeName)

        // Set initial preset immediately for responsive feel when navigating themes
        val pool = presetPool[themeName] ?: emptyList()
        if (pool.isNotEmpty()) {
            val element = pool.first()
            _uiState.update {
                it.copy(
                    scripture = element.first,
                    reflection = element.second,
                    prayer = element.third
                )
            }
        }

        // Auto-refresh text with AI (or dynamic fallback) if desired
        generateDevotionContent()
    }

    fun toggleSynthPlayback() {
        if (_uiState.value.isSynthPlaying) {
            synthManager.stop()
            _uiState.update { it.copy(isSynthPlaying = false) }
        } else {
            synthManager.start()
            _uiState.update { it.copy(isSynthPlaying = true) }
        }
    }

    fun setSynthVolume(vol: Float) {
        synthManager.setVolume(vol)
        _uiState.update { it.copy(synthVolume = vol) }
    }

    fun toggleTtsPlayback() {
        if (!isTtsInitialized || tts == null) {
            _uiState.update { it.copy(errorMessage = "Text-to-Speech is loading. Please try again in a moment.") }
            return
        }

        if (_uiState.value.isTtsPlaying) {
            tts?.stop()
            _uiState.update { it.copy(isTtsPlaying = false) }
        } else {
            _uiState.update { it.copy(isTtsPlaying = true) }
            val state = _uiState.value
            val textToSpeak = "Guided Scripture. ${state.scripture}. Morning Reflection. ${state.reflection}. Let us pray. ${state.prayer}"

            // Setup finished listener
            tts?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    _uiState.update { it.copy(isTtsPlaying = false) }
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _uiState.update { it.copy(isTtsPlaying = false) }
                }
            })

            val params = android.os.Bundle()
            params.putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, "DevotionSpeechID")
            tts?.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, params, "DevotionSpeechID")
        }
    }

    fun generateDevotionContent() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isGenerating = true, errorMessage = null) }
            val theme = _uiState.value.currentTheme
            val key = BuildConfig.GEMINI_API_KEY

            // Safety check for empty or placeholder API key
            val isKeyMissing = key.isBlank() || key == "MY_GEMINI_API_KEY"

            if (isKeyMissing) {
                // Generous simulated offline generator
                delay(1200)
                val pool = presetPool[theme] ?: emptyList()
                if (pool.isNotEmpty()) {
                    // Pull random indices to simulate "different times of devotion"
                    val item = pool.random()
                    _uiState.update {
                        it.copy(
                            scripture = item.first,
                            reflection = item.second,
                            prayer = item.third,
                            isGenerating = false
                        )
                    }
                } else {
                    _uiState.update { it.copy(isGenerating = false) }
                }
            } else {
                try {
                    val systemInstruction = """
                        You are a calm, peaceful Morning Devotion Guide. 
                        The user wants to wake up and start their morning with focus, seeking faith, hope, and peace.
                        Generate a beautiful morning devotion in plain text based on their selected theme: $theme.
                        The response MUST follow this EXACT structure using the raw labels. Do not use any introductory conversational text:
                        SCRIPTURE: [Insert one relevant Biblical scripture verse and its citation here]
                        REFLECTION: [Insert a restorative, gentle 3-to-4 sentence morning insight tailored to their selected theme]
                        PRAYER: [Insert a warm, comforting 2-to-3 sentence prayer to begin the day]
                    """.trimIndent()

                    val prompt = "Create a unique devotional on morning theme: $theme. Make it deep, serene, and focusing."

                    val request = GenerateContentRequest(
                        contents = listOf(Content(parts = listOf(Part(text = prompt)))),
                        systemInstruction = Content(parts = listOf(Part(text = systemInstruction)))
                    )

                    val response = GeminiRetrofitClient.service.generateContent(key, request)
                    val textOutput = response.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text

                    if (textOutput != null) {
                        // Extract using robust regex patterns
                        val scriptureRegex = "SCRIPTURE:\\s*([\\s\\S]*?)(?=REFLECTION:|\$)".toRegex(RegexOption.IGNORE_CASE)
                        val reflectionRegex = "REFLECTION:\\s*([\\s\\S]*?)(?=PRAYER:|\$)".toRegex(RegexOption.IGNORE_CASE)
                        val prayerRegex = "PRAYER:\\s*([\\s\\S]*?)$".toRegex(RegexOption.IGNORE_CASE)

                        val extScripture = scriptureRegex.find(textOutput)?.groups?.get(1)?.value?.trim()
                        val extReflection = reflectionRegex.find(textOutput)?.groups?.get(1)?.value?.trim()
                        val extPrayer = prayerRegex.find(textOutput)?.groups?.get(1)?.value?.trim()

                        if (extScripture != null && extReflection != null && extPrayer != null) {
                            _uiState.update {
                                it.copy(
                                    scripture = extScripture,
                                    reflection = extReflection,
                                    prayer = extPrayer,
                                    isGenerating = false
                                )
                            }
                        } else {
                            // Backup parser in case system outputs labels differently
                            Log.w(TAG, "Regex match incomplete, falling back to clean text separation.")
                            fallbackParse(textOutput)
                        }
                    } else {
                        throw Exception("Empty response payload received.")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error generating devotion via AI, triggering preset: ${e.message}")
                    // Silent fallback to standard presets with error message in status tag
                    val pool = presetPool[theme] ?: emptyList()
                    val item = pool.first()
                    _uiState.update {
                        it.copy(
                            scripture = item.first,
                            reflection = item.second,
                            prayer = item.third,
                            isGenerating = false,
                            errorMessage = "Connecting to devotion server failed. Displaying offline preset."
                        )
                    }
                }
            }
        }
    }

    private fun fallbackParse(text: String) {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        var scripturePart = ""
        var reflectionPart = ""
        var prayerPart = ""

        try {
            var currentSection = 0 // 1: Scripture, 2: Reflection, 3: Prayer
            for (line in lines) {
                when {
                    line.startsWith("SCRIPTURE", ignoreCase = true) -> {
                        currentSection = 1
                        scripturePart += line.substringAfter(":").trim() + " "
                    }
                    line.startsWith("REFLECTION", ignoreCase = true) -> {
                        currentSection = 2
                        reflectionPart += line.substringAfter(":").trim() + " "
                    }
                    line.startsWith("PRAYER", ignoreCase = true) -> {
                        currentSection = 3
                        prayerPart += line.substringAfter(":").trim() + " "
                    }
                    else -> {
                        val cleaned = line.trim()
                        when (currentSection) {
                            1 -> scripturePart += "$cleaned "
                            2 -> reflectionPart += "$cleaned "
                            3 -> prayerPart += "$cleaned "
                        }
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Fallback parsing crashed: ${e.message}")
        }

        _uiState.update {
            it.copy(
                scripture = scripturePart.trim().ifEmpty { _uiState.value.scripture },
                reflection = reflectionPart.trim().ifEmpty { _uiState.value.reflection },
                prayer = prayerPart.trim().ifEmpty { _uiState.value.prayer },
                isGenerating = false
            )
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    // --- Journal Operations ---

    fun toggleJournalEditor(show: Boolean) {
        _uiState.update { it.copy(isShowingJournalEditor = show, journalInputText = "") }
    }

    fun updateJournalInput(text: String) {
        _uiState.update { it.copy(journalInputText = text) }
    }

    fun saveJournalEntry() {
        val text = _uiState.value.journalInputText.trim()
        val category = _uiState.value.currentTheme
        if (text.isEmpty()) return

        viewModelScope.launch(Dispatchers.IO) {
            val entry = JournalEntry(text = text, category = category)
            repository.insert(entry)
            _uiState.update { it.copy(isShowingJournalEditor = false, journalInputText = "") }
        }
    }

    fun deleteJournalEntry(entry: JournalEntry) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.delete(entry)
        }
    }

    // --- Alarm Operations ---

    fun toggleAlarmEnabled(enabled: Boolean) {
        _uiState.update { it.copy(isAlarmEnabled = enabled) }
    }

    fun setAlarmTime(hour: Int, minute: Int, period: String) {
        _uiState.update {
            it.copy(
                alarmHour = hour.coerceIn(1, 12),
                alarmMinute = minute.coerceIn(0, 59),
                alarmPeriod = if (period == "PM") "PM" else "AM"
            )
        }
    }

    fun setAlarmSoundTheme(theme: String) {
        _uiState.update { it.copy(alarmSoundTheme = theme) }
    }

    fun setSnoozeDuration(minutes: Int) {
        _uiState.update { it.copy(snoozeDurationMinutes = minutes.coerceIn(1, 60)) }
    }

    fun triggerAlarmRinging() {
        val theme = _uiState.value.alarmSoundTheme
        _uiState.update { it.copy(isAlarmRinging = true) }
        
        // Auto-play the slow worship chord pad
        synthManager.changeTheme(theme)
        synthManager.start()
        _uiState.update { it.copy(isSynthPlaying = true, currentTheme = theme) }
    }

    fun snoozeAlarm() {
        val currentMinutes = _uiState.value.alarmMinute
        val currentHour = _uiState.value.alarmHour
        val currentPeriod = _uiState.value.alarmPeriod
        val snoozeMins = _uiState.value.snoozeDurationMinutes
        
        var newMinute = currentMinutes + snoozeMins
        var newHour = currentHour
        var newPeriod = currentPeriod
        
        if (newMinute >= 60) {
            newMinute -= 60
            newHour += 1
            if (newHour > 12) {
                newHour = 1
            } else if (newHour == 12) {
                newPeriod = if (currentPeriod == "AM") "PM" else "AM"
            }
        }
        
        // Stop playing alarm sound temporarily during snooze
        synthManager.stop()
        
        _uiState.update {
            it.copy(
                isAlarmRinging = false,
                isSynthPlaying = false,
                alarmHour = newHour,
                alarmMinute = newMinute,
                alarmPeriod = newPeriod,
                isAlarmEnabled = true // Stay armed for the snoozed time!
            )
        }
    }

    fun dismissAlarm() {
        // Stop the alarm sound
        synthManager.stop()
        
        _uiState.update {
            it.copy(
                isAlarmRinging = false,
                isSynthPlaying = false,
                isAlarmEnabled = true // Keep armed for tomorrow
            )
        }
        
        // Select the theme focus in Sanctuary screen
        selectTheme(_uiState.value.alarmSoundTheme)
    }

    override fun onCleared() {
        super.onCleared()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (e: Exception) {
            Log.e(TAG, "TTS shutdown error: ${e.message}")
        }
        synthManager.release()
    }
}
