package com.orcaconfort.app.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import com.orcaconfort.app.core.util.Formatadores

/**
 * Máscara progressiva para telefone brasileiro no padrão `(XX)XXXXX-XXXX`.
 *
 * O estado do campo armazena apenas os dígitos (máximo 11), evitando conflitos
 * de cursor ao digitar ou apagar caracteres.
 */
class TelefoneVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digitos = Formatadores.somenteDigitos(text.text).take(11)
        val formatado = Formatadores.formatarTelefone(digitos)

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val o = offset.coerceIn(0, digitos.length)
                val transformado = when {
                    o == 0 -> 0
                    o <= 2 -> o + 1
                    o <= 7 -> o + 2
                    else -> o + 3
                }
                return transformado.coerceIn(0, formatado.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val o = offset.coerceIn(0, formatado.length)
                val original = when {
                    o <= 1 -> 0
                    o <= 3 -> o - 1
                    o == 4 -> 2
                    o <= 9 -> o - 2
                    o == 10 -> 7
                    else -> o - 3
                }
                return original.coerceIn(0, digitos.length)
            }
        }

        return TransformedText(AnnotatedString(formatado), offsetMapping)
    }
}

/**
 * Máscara progressiva para data no padrão `dd/MM/yyyy`.
 *
 * O estado do campo armazena apenas os dígitos (máximo 8), mantendo as barras
 * sempre consistentes durante a digitação ou ao selecionar no calendário do Android.
 */
class DataVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digitos = Formatadores.somenteDigitos(text.text).take(8)
        val formatado = Formatadores.formatarDataEntrada(digitos)

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val o = offset.coerceIn(0, digitos.length)
                val transformado = when {
                    o <= 2 -> o
                    o <= 4 -> o + 1
                    else -> o + 2
                }
                return transformado.coerceIn(0, formatado.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val o = offset.coerceIn(0, formatado.length)
                val original = when {
                    o <= 2 -> o
                    o == 3 -> 2
                    o <= 5 -> o - 1
                    o == 6 -> 4
                    else -> o - 2
                }
                return original.coerceIn(0, digitos.length)
            }
        }

        return TransformedText(AnnotatedString(formatado), offsetMapping)
    }
}
