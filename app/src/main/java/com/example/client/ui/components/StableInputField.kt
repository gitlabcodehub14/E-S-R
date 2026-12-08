package com.example.client.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Strict time-based character deduplication guard for text inputs.
 * Rejects accidental duplicate character commits fired within [windowMs]
 * when a single character identical to the preceding character is inserted.
 */
class RapidDuplicateCharGuard(
    private val windowMs: Long = 60L,
    private val nowMs: () -> Long = { System.currentTimeMillis() }
) {
    private var lastAcceptedChangeAtMs: Long = 0L

    fun filterChange(previous: String, next: String): String {
        val now = nowMs()
        val elapsed = now - lastAcceptedChangeAtMs
        if (next.length == previous.length + 1 && previous.isNotEmpty() && elapsed in 0L until windowMs) {
            val insertedIndex = findInsertedCharIndex(previous, next)
            val addedChar = next[insertedIndex]
            val precedingChar = if (insertedIndex > 0) previous[insertedIndex - 1] else null
            if (precedingChar != null && addedChar == precedingChar) {
                return previous
            }
        }
        if (next != previous) {
            lastAcceptedChangeAtMs = now
        }
        return next
    }

    private fun findInsertedCharIndex(previous: String, next: String): Int {
        for (i in previous.indices) {
            if (next[i] != previous[i]) return i
        }
        return previous.length
    }
}

/**
 * Standard, unmodified Jetpack Compose [OutlinedTextField] with predictive composing disabled
 * and a strict <60ms duplicate-character guard in `onValueChange`.
 */
@Composable
fun EldergenOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = if (isPassword) KeyboardType.Password else KeyboardType.Ascii,
    imeAction: ImeAction = ImeAction.Done,
    onSubmit: (() -> Unit)? = null,
    accentColor: Color = Color(0xFFFFD54F),
    containerColor: Color = Color(0xCC15110D),
    textColor: Color = Color.White,
    fontSizeSp: Int = 14
) {
    val dedupGuard = remember { RapidDuplicateCharGuard() }
    var textFieldValue by remember {
        mutableStateOf(TextFieldValue(text = value, selection = TextRange(value.length)))
    }
    if (textFieldValue.text != value) {
        textFieldValue = TextFieldValue(text = value, selection = TextRange(value.length))
    }

    OutlinedTextField(
        value = textFieldValue,
        onValueChange = { incoming ->
            val previousText = textFieldValue.text
            val sanitizedText = dedupGuard.filterChange(
                previous = previousText,
                next = incoming.text
            )
            if (sanitizedText != incoming.text) {
                // Reject duplicate character and revert cleanly to previous string & cursor
                textFieldValue = textFieldValue.copy(composition = null)
            } else {
                textFieldValue = incoming.copy(composition = null)
                if (sanitizedText != value) {
                    onValueChange(sanitizedText)
                }
            }
        },
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        textStyle = TextStyle(color = textColor, fontSize = fontSizeSp.sp),
        label = label?.let { text ->
            { Text(text = text, fontSize = 11.sp) }
        },
        placeholder = placeholder?.let { text ->
            { Text(text = text, color = Color.Gray, fontSize = fontSizeSp.sp) }
        },
        leadingIcon = leadingIcon,
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            autoCorrectEnabled = false,
            keyboardType = keyboardType,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onDone = { onSubmit?.invoke() },
            onSend = { onSubmit?.invoke() },
            onGo = { onSubmit?.invoke() }
        ),
        shape = RoundedCornerShape(8.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = textColor,
            unfocusedTextColor = textColor,
            focusedContainerColor = containerColor,
            unfocusedContainerColor = containerColor,
            focusedBorderColor = accentColor,
            unfocusedBorderColor = Color(0xFF8D6E63),
            focusedLabelColor = accentColor,
            unfocusedLabelColor = Color.LightGray,
            cursorColor = accentColor
        )
    )
}
