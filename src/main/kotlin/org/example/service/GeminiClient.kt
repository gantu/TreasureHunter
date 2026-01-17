package org.example.service

import com.fasterxml.jackson.databind.ObjectMapper // Standard in Spring Boot
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse

@Service
class GeminiClient {

    private val logger = LoggerFactory.getLogger(GeminiClient::class.java)

    private val apiKey: String = System.getenv("GEMINI_API_KEY") ?: "YOUR_API_KEY"
    private val model = "gemini-2.5-flash"   // Fast and cheap for games
    private val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"

    private val httpClient = HttpClient.newHttpClient()
    private val objectMapper = ObjectMapper() // Uses Jackson (default in Spring)

    fun sendRequest(systemInstruction: String, userPrompt: String): String {
        // 1. Construct the Payload
        // We use "response_mime_type": "application/json" to force structured data
        val jsonPayload = """
        {
            "system_instruction": {
                "parts": { "text": "${escapeJson(systemInstruction)}" }
            },
            "contents": [{
                "parts": [{ "text": "${escapeJson(userPrompt)}" }]
            }],
            "generationConfig": {
                "response_mime_type": "application/json"
            }
        }
        """.trimIndent()

        logger.info("Sending request to Gemini: $jsonPayload")

        // 2. Build the POST Request
        val request = HttpRequest.newBuilder()
            .uri(URI.create(url))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
            .build()

        // 3. Send and Parse
        val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())

        if (response.statusCode() != 200) {
            logger.error("Gemini Error: ${response.statusCode()} - ${response.body()}")
            throw RuntimeException("Gemini Error: ${response.statusCode()} - ${response.body()}")
        }

        logger.info("Received response from Gemini: ${response.body()}")

        // 4. Extract the JSON text from the nested Gemini response structure
        return extractTextFromGeminiResponse(response.body())
    }

    // Helper: Digs through the { candidates: [ { content: { parts: [ { text: "..." } ] } } ] }
    private fun extractTextFromGeminiResponse(rawJson: String): String {
        val rootNode = objectMapper.readTree(rawJson)
        val textContent = rootNode
            .path("candidates")
            .get(0)
            .path("content")
            .path("parts")
            .get(0)
            .path("text")
            .asText()
        logger.info("Extracted text from Gemini response: $textContent")
        return textContent
    }

    // Helper: Simple escape to prevent breaking JSON with quotes in the prompt
    private fun escapeJson(text: String): String {
        return text.replace("\"", "\\\"").replace("\n", "\\n")
    }
}