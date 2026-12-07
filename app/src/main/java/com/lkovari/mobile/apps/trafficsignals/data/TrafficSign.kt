package com.lkovari.mobile.apps.trafficsignals.data

enum class SignCategory {
    Police,
    RouteType,
    Priority,
    Mandatory,
    Prohibitory,
    Warning,
    Information,
    Additional,
    RoadMarking,
    TrafficLight
}

data class TrafficSign(
    val id: String,
    val category: SignCategory,
    val imageRes: Int,
    val titleRes: Int,
    val nameRes: Int? = null,
    val inForceFrom2027: Boolean = false,
    val relatedIds: List<String> = emptyList(),
    val confusedIds: List<String> = emptyList()
) {
    val kreszParagraph: String
        get() = KreszCitation.forId(id)

    val kreszCode: String?
        get() = KreszCode.forId(id)
}
