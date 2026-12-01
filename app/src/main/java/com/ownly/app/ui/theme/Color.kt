package com.ownly.app.ui.theme

import androidx.compose.ui.graphics.Color

// ---- Brand palette, taken from the Ownly logo ----
val BrandNavy = Color(0xFF002444)
val BrandTeal = Color(0xFF00D5C5)
val BrandTealDeep = Color(0xFF00998D)
val BrandMist = Color(0xFFE6F8F6)
val BrandWhite = Color(0xFFFFFFFF)

// ---- Light surfaces ----
val Cloud = Color(0xFFF4F7FA)
val Ink = Color(0xFF0A1C2B)
val Slate = Color(0xFF5A6B7A)
val OutlineSoft = Color(0xFFDCE5EC)

// ---- Warranty status (used consistently everywhere) ----
val WarrantyHealthy = Color(0xFF00897B)   // > 30 days left
val WarrantyExpiring = Color(0xFFB26A00)  // <= 30 days left
val WarrantyExpired = Color(0xFFB3261E)   // expired / issue open

// ---- Legacy aliases kept for existing screens ----
val Green = BrandNavy
val GreenContainer = BrandMist
val Leaf = BrandTealDeep
val SurfaceSoft = Cloud
