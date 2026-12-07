package com.lkovari.mobile.apps.trafficsignals.data

object SignLinks {
    private val confusedGroups = listOf(
        setOf(
            "elsobseg_elsobsegadaskotelezo",
            "elsobseg_alljelsobsegadaskotelezo"
        ),
        setOf(
            "tilalmi_eloznitilos",
            "tilalmi_tehergepkocsivaleloznitilos",
            "tilalmi_tehergepkocsivaleloznitilos75"
        ),
        setOf(
            "tilalmi_kerekparralbehajtanitilos",
            "tilalmi_motorosrollerrelbehajtanitilos"
        )
    )

    private val entryPlates = listOf(
        "kiegeszito_idoszak",
        "kiegeszito_idotartam",
        "kiegeszito_kivevecelforgalom",
        "kiegeszito_kivevetaxi",
        "kiegeszito_kivevekerekpar",
        "kiegeszito_kivevebusz",
        "kiegeszito_kiveveengedely",
        "kiegeszito_kiveveszemelygepkocsi",
        "kiegeszito_kivevemozgaskorlatozott",
        "kiegeszito_kivevearuszallitas",
        "kiegeszito_szemelgepkocsikreszere",
        "kiegeszito_tehergepkocsikreszere",
        "kiegeszito_buszokreszere",
        "kiegeszito_motorkerekparreszere",
        "kiegeszito_segedmotorosreszere",
        "kiegeszito_mgvontatoreszere",
        "kiegeszito_kornyezetvedelmimatricaszine"
    )

    private val waitingPlates = listOf(
        "kiegeszito_idoszak",
        "kiegeszito_idotartam",
        "kiegeszito_kivevearuszallitas",
        "kiegeszito_kivevemozgaskorlatozott",
        "kiegeszito_tilalomkezdete",
        "kiegeszito_tilalomvege",
        "kiegeszito_kerekbilincs",
        "kiegeszito_elszallitas"
    )

    private val mainRoadPlates = listOf("kiegeszito_foutvonalvonalvezetese") +
        (2..10).map { index -> "kiegeszito_foutvonalvonalvezetese$index" }

    private val relatedPairs = buildList {
        add(setOf("kulonleges_gyalogosatkelohely", "utburkolat_gyalogosatkelohely"))
        add(setOf("tajekoztato_nyitottkerekparsav", "tajekoztato_nyitottkerekparsavvege"))
        add(setOf("tajekoztato_kerekparosutiranyjelzo", "tajekoztato_kerekparosutiranyjelzobicikli"))
        add(setOf("tajekoztato_neheztehergepkocsivarakozohely", "tajekoztato_neheztehergepkocsivarakozohelytavolsag"))
        add(setOf("tajekoztato_kozutiforgalomellenorzese", "tajekoztato_kozutiforgalomellenorzesenekvege"))
        addAll(star("veszely_gyermekek", listOf("kiegeszito_veszelyhossza")))
        addAll(star("tilalmi_mindketiranybolbehajtanitilos", listOf("kiegeszito_kivevetomegkozlekedes")))
        addAll(
            star(
                "kulonleges_gyalogosatkelohely",
                listOf(
                    "kiegeszito_gyalogosathaladasbalra",
                    "kiegeszito_gyalogosathaladasjobbra"
                )
            )
        )
        addAll(star("utvonaltipus_foutvonalkezdete", mainRoadPlates))
        addAll(star("tilalmi_behajtanitilos", entryPlates))
        addAll(star("tilalmi_megallnitilos", waitingPlates))
        addAll(star("tilalmi_varakoznitilos", waitingPlates))
        addAll(star("tilalmi_sebessegkorlatozas30", listOf("kiegeszito_idoszak")))
    }

    private val confused = linkMap(confusedGroups)
    private val related = linkMap(relatedPairs)

    fun relatedIds(id: String): List<String> = related[id].orEmpty()

    fun confusedIds(id: String): List<String> = confused[id].orEmpty()

    private fun star(center: String, leaves: List<String>): List<Set<String>> {
        return leaves.map { leaf -> setOf(center, leaf) }
    }

    private fun linkMap(groups: List<Set<String>>): Map<String, List<String>> {
        val links = linkedMapOf<String, LinkedHashSet<String>>()
        for (group in groups) {
            for (id in group) {
                val others = links.getOrPut(id) { linkedSetOf() }
                for (other in group) {
                    if (other != id) {
                        others.add(other)
                    }
                }
            }
        }
        return links.mapValues { (_, ids) -> ids.toList() }
    }
}
