package com.independentapps.qrscanner.domain.generator

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

data class ContrastAssessment(
    val contrastRatio: Double,
    val isInverted: Boolean,
    val isReadable: Boolean,
    val warningMessage: String?
)

object QrContrastValidator {

    const val MIN_RECOMMENDED_CONTRAST = 3.5

    /**
     * Evaluates WCAG relative luminance contrast between ARGB foreground and background colors
     * and checks for inverted polarity (dark background with light modules).
     */
    fun evaluate(foregroundArgb: Int, backgroundArgb: Int): ContrastAssessment {
        val fgLum = relativeLuminance(foregroundArgb)
        val bgLum = relativeLuminance(backgroundArgb)
        val lighter = max(fgLum, bgLum)
        val darker = min(fgLum, bgLum)
        val ratio = (lighter + 0.05) / (darker + 0.05)
        val isInverted = fgLum > bgLum

        val warning = when {
            ratio < MIN_RECOMMENDED_CONTRAST ->
                "Contraste demasiado bajo (${"%.1f".format(ratio)}:1). Es posible que algunos lectores no puedan escanear este QR. Usa colores más contrastados."
            isInverted ->
                "Los colores están invertidos (código claro sobre fondo oscuro). Algunos escáneres antiguos pueden tener problemas de lectura."
            else -> null
        }

        return ContrastAssessment(
            contrastRatio = ratio,
            isInverted = isInverted,
            isReadable = ratio >= MIN_RECOMMENDED_CONTRAST,
            warningMessage = warning
        )
    }

    fun relativeLuminance(argb: Int): Double {
        val r = linearize(((argb ushr 16) and 0xFF) / 255.0)
        val g = linearize(((argb ushr 8) and 0xFF) / 255.0)
        val b = linearize((argb and 0xFF) / 255.0)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private fun linearize(channel: Double): Double =
        if (channel <= 0.03928) channel / 12.92 else ((channel + 0.055) / 1.055).pow(2.4)
}
