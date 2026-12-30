package com.jarvis.assistant.persona

import java.util.Locale

/**
 * Controls the language requested from the assistant. Hindi mode accepts Hindi and Hinglish input
 * and asks the model to reply in natural Hindi using Devanagari script.
 */
object ReplyLanguage {

    /** One line for the model, given with every request. [speechLanguage] is "en" or "hi" (see Settings). */
    fun instruction(speechLanguage: String): String =
        if (speechLanguage == "hi") {
            "समझो कि उपयोगकर्ता हिंदी या Hinglish में बात कर सकता है। स्वाभाविक, स्पष्ट और संक्षिप्त हिंदी में देवनागरी लिपि में जवाब दो। " +
                "ज़रूरी तकनीकी नाम, ऐप के नाम और कमांड उनके प्रचलित रूप में रखो। केवल तभी अंग्रेज़ी में जवाब दो जब उपयोगकर्ता स्पष्ट रूप से अंग्रेज़ी माँगे।"
        } else {
            "Always answer in English, even when the request, the screen or earlier messages contain Hindi or another language."
        }

    /**
     * The language Google's recognizer listens for. English is asked for by name: left unset, the recognizer uses the
     * phone's language, so a phone set to Hindi heard English commands as Hindi.
     */
    fun recognizerTag(speechLanguage: String, phone: Locale = Locale.getDefault()): String = when {
        speechLanguage == "hi" -> "hi-IN"
        else -> englishTag(phone)
    }

    /** English for the phone's region where that is a common variant (India, UK...), otherwise US English. */
    fun englishTag(phone: Locale = Locale.getDefault()): String = when {
        phone.language == "en" && phone.country.isNotEmpty() -> "en-${phone.country}"
        phone.country == "IN" -> "en-IN"
        else -> "en-US"
    }
}
