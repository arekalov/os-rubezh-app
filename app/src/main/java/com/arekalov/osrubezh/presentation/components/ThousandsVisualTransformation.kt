package com.arekalov.osrubezh.presentation.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/**
 * Display the integer part in groups of three while leaving the editable value
 * unformatted. Both sides of an inserted space map to the same digit boundary.
 */
internal object ThousandsVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val integerEnd = raw.indexOfFirst { it == '.' || it == ',' }
            .let { if (it == -1) raw.length else it }
        val originalOffsets = IntArray(raw.length + 1)
        val transformedOffsets = mutableListOf(0)
        val formatted = buildString {
            raw.forEachIndexed { index, character ->
                if (index > 0 && index < integerEnd && (integerEnd - index) % 3 == 0) {
                    append(' ')
                    transformedOffsets.add(index)
                }
                originalOffsets[index] = length
                append(character)
                transformedOffsets.add(index + 1)
            }
            originalOffsets[raw.length] = length
        }

        return TransformedText(AnnotatedString(formatted), object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = originalOffsets[offset]
            override fun transformedToOriginal(offset: Int): Int = transformedOffsets[offset]
        })
    }
}
