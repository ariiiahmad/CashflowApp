package com.example.keuangan.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

/** Shows a digit string with '.' as thousands separator: "1500000" -> "1.500.000". */
object ThousandsTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        val len = raw.length
        val out = StringBuilder()
        raw.forEachIndexed { i, c ->
            if (i > 0 && (len - i) % 3 == 0) out.append('.')
            out.append(c)
        }

        // Number of separators placed before original offset [offset].
        fun separatorsBefore(offset: Int): Int =
            (1 until offset.coerceAtMost(len)).count { (len - it) % 3 == 0 }

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                offset + separatorsBefore(offset)

            override fun transformedToOriginal(offset: Int): Int {
                var original = 0
                for (o in 0..len) {
                    if (originalToTransformed(o) <= offset) original = o else break
                }
                return original
            }
        }
        return TransformedText(AnnotatedString(out.toString()), mapping)
    }
}
