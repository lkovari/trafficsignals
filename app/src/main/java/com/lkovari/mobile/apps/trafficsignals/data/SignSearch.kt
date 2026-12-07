package com.lkovari.mobile.apps.trafficsignals.data

fun queryIsBlank(query: String): Boolean = query.trim().isEmpty()

fun foldHu(text: String): String = buildString(text.length) {
    for (character in text) {
        append(
            when (character) {
                'á', 'Á' -> 'a'
                'é', 'É' -> 'e'
                'í', 'Í' -> 'i'
                'ó', 'Ó', 'ö', 'Ö', 'ő', 'Ő' -> 'o'
                'ú', 'Ú', 'ü', 'Ü', 'ű', 'Ű' -> 'u'
                else -> character.lowercaseChar()
            }
        )
    }
}

fun matchesSignQuery(
    query: String,
    title: String,
    name: String?,
    paragraph: String,
    paragraphLabel: String,
    inForceFrom: String?,
    code: String? = null
): Boolean {
    if (queryIsBlank(query)) {
        return true
    }
    val folded = foldHu(query.trim())
    if (foldHu(title).contains(folded)) {
        return true
    }
    if (name != null && foldHu(name).contains(folded)) {
        return true
    }
    if (foldHu(paragraph).contains(folded)) {
        return true
    }
    if (foldHu(paragraphLabel).contains(folded)) {
        return true
    }
    if (inForceFrom != null && foldHu(inForceFrom).contains(folded)) {
        return true
    }
    val signCode = code ?: return false
    val needleKey = codeKey(query)
    val signKey = codeKey(signCode)
    if (needleKey.isEmpty() || signKey.isEmpty()) {
        return false
    }
    if (needleKey == signKey) {
        return true
    }
    return needleKey.length >= 3 && signKey.contains(needleKey)
}

fun signLead(name: String?, title: String): String {
    val trimmedName = name?.trim()
    if (!trimmedName.isNullOrEmpty()) {
        return trimmedName
    }
    return title
        .trim()
        .lineSequence()
        .firstOrNull { line -> line.isNotBlank() }
        ?.trim()
        .orEmpty()
}

fun signBody(name: String?, title: String): String? {
    val trimmedTitle = title.trim()
    if (trimmedTitle.isEmpty()) {
        return null
    }
    val trimmedName = name?.trim()
    if (!trimmedName.isNullOrEmpty()) {
        return trimmedTitle
    }
    val lines = trimmedTitle.lines()
    if (lines.size <= 1) {
        return null
    }
    val rest = lines.drop(1).joinToString("\n").trim()
    return rest.ifEmpty { null }
}

fun signShareText(
    lead: String,
    body: String?,
    code: String?,
    paragraphLabel: String,
    inForceFrom: String?
): String {
    return listOf(lead, body, code, paragraphLabel, inForceFrom)
        .mapNotNull { part ->
            val trimmed = part?.trim()
            if (trimmed.isNullOrEmpty()) null else trimmed
        }
        .joinToString("\n\n")
}

fun signIndex(signs: List<TrafficSign>, id: String): Int? {
    val index = signs.indexOfFirst { sign -> sign.id == id }
    return if (index >= 0) index else null
}

fun resolveRelatedIds(selfId: String, ids: List<String>, knownIds: Set<String>): List<String> {
    val resolved = LinkedHashSet<String>()
    for (id in ids) {
        if (id == selfId || id !in knownIds) {
            continue
        }
        resolved.add(id)
    }
    return resolved.toList()
}

private fun codeKey(text: String): String = buildString {
    for (character in foldHu(text)) {
        if (character != '-' && !character.isWhitespace()) {
            append(character)
        }
    }
}
