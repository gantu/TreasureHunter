package org.example.service

import com.fasterxml.jackson.core.type.TypeReference
import com.fasterxml.jackson.databind.ObjectMapper
import org.example.model.Treasure
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class GeminiGameMaster(private val geminiClient: GeminiClient) {

    private val logger = LoggerFactory.getLogger(GeminiGameMaster::class.java)
    private val objectMapper = ObjectMapper()

    fun generateQuest(lat: Double, lng: Double): List<Treasure> {
        val systemPrompt = """
            You are a Game Engine.
            I will give you a location. Find 3 landmarks within 500m.
            Return a JSON array of objects with fields: id, name, riddle (in Kyrgyz), latitude, longitude.
        """.trimIndent()

        val userPrompt = "Location: $lat, $lng"

        logger.info("Generating quest with system prompt: $systemPrompt")
        logger.info("User prompt: $userPrompt")

        // 1. Get the raw JSON string from Gemini
        val jsonString = geminiClient.sendRequest(systemPrompt, userPrompt)

        // 2. Convert string -> List<Treasure> objects
        val typeRef = object : TypeReference<List<Treasure>>() {}
        val treasures = objectMapper.readValue(jsonString, typeRef)
        logger.info("Successfully parsed ${treasures.size} treasures from Gemini response.")
        return treasures
    }
}