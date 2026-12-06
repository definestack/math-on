package com.mathtugofwar.app.ui.input

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class AnswerInputBuffer {
    private val _text = MutableStateFlow("")
    val text: StateFlow<String> = _text

    fun digit(d: Int) {
        if (_text.value.length < 5) {
            _text.value += d.toString()
        }
    }

    fun backspace() {
        if (_text.value.isNotEmpty()) {
            _text.value = _text.value.dropLast(1)
        }
    }

    fun clear() {
        _text.value = ""
    }

    fun currentValue(): Int? {
        return _text.value.toIntOrNull()
    }
}
