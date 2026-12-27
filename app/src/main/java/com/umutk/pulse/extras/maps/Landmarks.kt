package com.umutk.pulse.extras.maps

/** A famous building: a tap on it opens it as a place. */
class Landmark(val id: String, val en: String, val trName: String, val lat: Double, val lon: Double)

object Landmarks {
    val all = listOf(
        Landmark("anitkabir", "Anıtkabir", "Anıtkabir", 39.9250, 32.8369),
        Landmark("galata", "Galata Tower", "Galata Kulesi", 41.0256, 28.9742),
        Landmark("hagia", "Hagia Sophia", "Ayasofya", 41.0086, 28.9802),
        Landmark("atakule", "Atakule", "Atakule", 39.8856, 32.8556),
        Landmark("maiden", "Maiden's Tower", "Kız Kulesi", 41.0211, 29.0041),
        Landmark("eiffel", "Eiffel Tower", "Eyfel Kulesi", 48.8584, 2.2945),
        Landmark("empire", "Empire State", "Empire State", 40.7484, -73.9857),
        Landmark("burj", "Burj Khalifa", "Burç Halife", 25.1972, 55.2744),
        Landmark("pisa", "Leaning Tower", "Pisa Kulesi", 43.7230, 10.3966),
    )
}
