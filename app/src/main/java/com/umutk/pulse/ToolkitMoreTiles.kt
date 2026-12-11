package com.umutk.pulse

/* Quick Settings tiles for the Toolkit tools that had none: each opens its tool. */

@androidx.annotation.RequiresApi(24)
class MealMenuTile : ToolkitTile() { override val start: String get() = "toolkit:mealmenu"; override val trName: String get() = "Yemek menüsü" }
@androidx.annotation.RequiresApi(24)
class PerformanceTile : ToolkitTile() { override val start: String get() = "toolkit:performance"; override val trName: String get() = "Performans" }
@androidx.annotation.RequiresApi(24)
class SystemOverviewTile : ToolkitTile() { override val start: String get() = "toolkit:systemoverview"; override val trName: String get() = "Sistem özeti" }
@androidx.annotation.RequiresApi(24)
class ScreenTestTile : ToolkitTile() { override val start: String get() = "toolkit:screentest"; override val trName: String get() = "Ekran testi" }
@androidx.annotation.RequiresApi(24)
class ResolutionTile : ToolkitTile() { override val start: String get() = "toolkit:resolution"; override val trName: String get() = "Çözünürlük" }
@androidx.annotation.RequiresApi(24)
class ChanceGamesTile : ToolkitTile() { override val start: String get() = "toolkit:chancegames"; override val trName: String get() = "Şans oyunları" }
