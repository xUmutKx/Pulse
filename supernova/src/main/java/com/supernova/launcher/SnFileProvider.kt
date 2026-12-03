package com.supernova.launcher

/** Supernova's own file provider class: Pulse already declares androidx's FileProvider, and two providers of one class cannot be merged. */
class SnFileProvider : androidx.core.content.FileProvider()
