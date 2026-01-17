package org.example

import com.flowingcode.vaadin.addons.googlemaps.GoogleMap
import com.flowingcode.vaadin.addons.googlemaps.GoogleMap.MapType
import com.flowingcode.vaadin.addons.googlemaps.LatLon
import com.vaadin.flow.component.html.H3
import com.vaadin.flow.component.messages.MessageList
import com.vaadin.flow.component.messages.MessageListItem
import com.vaadin.flow.component.notification.Notification
import com.vaadin.flow.component.orderedlayout.VerticalLayout
import com.vaadin.flow.router.PreserveOnRefresh
import com.vaadin.flow.router.Route
import org.example.model.Treasure
import org.example.service.GeminiGameMaster
import org.slf4j.LoggerFactory
import java.time.Instant

@Route("")
@PreserveOnRefresh
class GameView(private val gameMaster: GeminiGameMaster) : VerticalLayout() {

    private val logger = LoggerFactory.getLogger(GameView::class.java)

    // UI Components
    private val map: GoogleMap
    private val statusLabel = H3("Жаңы оюн башталууда...")
    private val riddleCard = MessageList()

    // Game State
    private var treasures = mutableListOf<Treasure>()
    private var currentTargetIndex = 0

    // Static location for quest generation
    private val staticLatitude = 42.875547659831895
    private val staticLongitude = 74.60371251251858

    init {
        logger.info("GameView initializing.")
        val googleMapsApiKey: String = System.getenv("GOOGLE_MAPS_API_KEY") ?: "YOUR_API_KEY"
        map = GoogleMap(googleMapsApiKey, null, null)
        map.setSizeFull()
        setSizeFull()
        configureMap()

        // Layout configuration
        add(statusLabel, map, riddleCard)

        // Start game automatically on load
        startGame()
    }

    private fun startGame() {
        logger.info("Starting new game.")
        // 1. Call AI to generate the quest from a fixed point
        statusLabel.text = "Gemini тапшырма түзүп жатат..."
        treasures = gameMaster.generateQuest(staticLatitude, staticLongitude).toMutableList()

        // 2. Display landmarks on map
        displayLandmarksOnMap()

        // 3. Load the first level
        loadLevel(0)
    }

    private fun displayLandmarksOnMap() {
        logger.info("Displaying ${treasures.size} landmarks on the map.")
        treasures.forEach { treasure ->
            val marker = map.addMarker(treasure.name, LatLon(treasure.latitude, treasure.longitude), false, "")
            marker.addClickListener {
                handleMarkerClick(treasure)
            }
        }
    }

    private fun handleMarkerClick(clickedTreasure: Treasure) {
        val target = treasures.getOrNull(currentTargetIndex)

        if (target == null) {
            logger.warn("Marker clicked after game was already won. Ignoring.")
            return
        }

        if (clickedTreasure.id == target.id) {
            logger.info("Correct marker clicked: ${clickedTreasure.name}")
            Notification.show("🎉 Туура! Сиз ${target.name} таптыңыз")
            currentTargetIndex++
            loadLevel(currentTargetIndex)
        } else {
            logger.info("Incorrect marker clicked: ${clickedTreasure.name}. Target was ${target.name}")
            Notification.show("❌ Туура эмес жер! Кайра аракет кылыңыз.")
        }
    }


    private fun loadLevel(index: Int) {
        if (index >= treasures.size) {
            logger.info("All treasures found! VICTORY!")
            statusLabel.text = "🏆 ЖЕҢИШ! Сиз бардык кенчти таптыңыз!"
            // You could perhaps highlight the final found marker or show a summary
            return
        }

        val target = treasures[index]
        logger.info("Loading level ${index + 1}. Target: ${target.name}")
        statusLabel.text = "Тапшырма ${index + 1}/${treasures.size}"

        // Show the riddle for the current target
        riddleCard.setItems(
            MessageListItem(target.riddle, Instant.now(), "Game Master")
        )
    }



    private fun configureMap() {
        // Center the map on our static location
        map.setCenter(LatLon(staticLatitude, staticLongitude))
        map.setZoom(15)
        map.setMapType(MapType.SATELLITE)
    }
}
