package ru.university.taskcalendar.data


enum class SortOrder(val key: String) {
    BY_DATE("by_date"),
    BY_TITLE("by_title"),
    UNFINISHED_FIRST("unfinished_first");

    companion object {
        fun fromKey(key: String?): SortOrder =
            entries.firstOrNull { it.key == key } ?: BY_DATE
    }
}