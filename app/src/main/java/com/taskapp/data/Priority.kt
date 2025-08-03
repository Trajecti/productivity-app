package com.taskapp.data

enum class Priority(val value: Int, val displayName: String) {
    LOW(1, "Low"),
    MEDIUM(2, "Medium"),
    HIGH(3, "High");

    companion object {
        fun fromValue(value: Int): Priority = values().find { it.value == value } ?: MEDIUM
    }
}