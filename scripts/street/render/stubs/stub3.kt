package com.umutk.pulse.extras.maps
object MapSky { enum class Kind { NONE, DRIZZLE, RAIN, SNOW, STORM, FOG }
    class Now(val kind: Kind, val power: Float, val wind: Float, val low: Float = 0f, val mid: Float = 0f, val high: Float = 0f, val windKmh: Float = 0f, val windFrom: Double = 0.0, val sight: Float = 0f, val snowDepth: Float = 0f) }
