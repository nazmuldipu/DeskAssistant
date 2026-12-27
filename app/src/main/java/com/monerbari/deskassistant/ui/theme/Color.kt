package com.monerbari.deskassistant.ui.theme

import androidx.compose.ui.graphics.Color

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)

// Desk Assistant palette, from design/focus-timer.excalidraw
object DeskColors {
    // Surfaces
    val Background = Color(0xFF0E0E11)
    val Card = Color(0xFF1A1A1F)
    val CardRaised = Color(0xFF26262D)
    val Border = Color(0xFF2C2C33)

    // Text
    val Text = Color(0xFFF2F2F2)
    // Raised a step so secondary text stays readable on the dimmed LCD at night
    val TextDim = Color(0xFFB0B0B8)
    val TextFaint = Color(0xFF70707A)

    // Card labels and accents
    val Pink = Color(0xFFF472B6)
    val Purple = Color(0xFFA78BFA)
    val Amber = Color(0xFFFBBF24)
    val Orange = Color(0xFFFB923C)
    val Rain = Color(0xFF64B5F6)
    val Weekend = Color(0xFFF87171)
    val Charging = Color(0xFF4ADE80)
    // Prayer times: a calm teal, so the next prayer doesn't look like the pink focus buttons
    val Prayer = Color(0xFF2DD4BF)
    val PrayerTint = Color(0xFF112725)

    // Night view: warm and muted on pure black, easy on the eyes in a dark room
    val NightBackground = Color(0xFF000000)
    val Night = Color(0xFFC8925A)
    val NightDim = Color(0xFF8A6A4A)

    // Projects: accent for borders and text, tint for tile fills
    val Office = Color(0xFF60A5FA)
    val OfficeTint = Color(0xFF16233A)
    val Monerbari = Color(0xFF4ADE80)
    val MonerbariTint = Color(0xFF14271B)
    val Arduino = Color(0xFF2DD4BF)
    val ArduinoTint = Color(0xFF112725)
}
