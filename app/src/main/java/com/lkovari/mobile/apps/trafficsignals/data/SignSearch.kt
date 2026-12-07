package com.lkovari.mobile.apps.trafficsignals.data

fun matchesSignQuery(
    query: String,
    title: String,
    name: String?,
    paragraph: String,
    paragraphLabel: String,
    inForceFrom: String?
): Boolean {
    val needle = query.trim().lowercase()
    if (needle.isEmpty()) {
        return true
    }
    if (title.lowercase().contains(needle)) {
        return true
    }
    if (name != null && name.lowercase().contains(needle)) {
        return true
    }
    if (paragraph.lowercase().contains(needle)) {
        return true
    }
    if (paragraphLabel.lowercase().contains(needle)) {
        return true
    }
    return inForceFrom != null && inForceFrom.lowercase().contains(needle)
}
