package com.lkovari.mobile.apps.trafficsignals

import com.lkovari.mobile.apps.trafficsignals.data.SignCatalog
import com.lkovari.mobile.apps.trafficsignals.data.SignCategory
import com.lkovari.mobile.apps.trafficsignals.data.TrafficSign
import com.lkovari.mobile.apps.trafficsignals.data.matchesSignQuery
import com.lkovari.mobile.apps.trafficsignals.data.queryIsBlank
import com.lkovari.mobile.apps.trafficsignals.data.resolveRelatedIds
import com.lkovari.mobile.apps.trafficsignals.data.signBody
import com.lkovari.mobile.apps.trafficsignals.data.signIndex
import com.lkovari.mobile.apps.trafficsignals.data.signLead
import com.lkovari.mobile.apps.trafficsignals.data.signShareText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SignSearchTest {
    @Test
    fun accentFoldFindsGiveWayAndOncomingTraffic() {
        val hungarian = parseStringValues(File("src/main/res/values-hu/strings.xml"))
        assertTrue(catalogHit("elsobbseg", hungarian, "elsobseg_elsobsegadaskotelezo"))
        assertTrue(catalogHit("elsőbbség", hungarian, "elsobseg_elsobsegadaskotelezo"))
        assertTrue(catalogHit("szembol", hungarian, "elsobseg_szembejovoforgalomelsobsege"))
    }

    @Test
    fun codeMatchIsExactAndDoesNotUseShortNumbers() {
        val english = parseStringValues(File("src/main/res/values/strings.xml"))
        assertEquals(
            setOf("elsobseg_elsobsegadaskotelezo"),
            catalogIds("B-001", english)
        )
        assertEquals(
            setOf("elsobseg_elsobsegadaskotelezo"),
            catalogIds("b001", english)
        )
        assertTrue("49", catalogIds("49", english).contains("tilalmi_motorosrollerrelbehajtanitilos"))
        assertFalse(catalogIds("49", english).contains("kiegeszito_mozgaskorlatozottakreszere"))
        assertTrue(catalogIds("C-005", english).contains("tilalmi_kerekparralbehajtanitilos"))
        assertFalse(catalogIds("C-005", english).contains("tilalmi_motorosrollerrelbehajtanitilos"))
        assertNull(SignCatalog.signById("tilalmi_motorosrollerrelbehajtanitilos")?.kreszCode)
    }

    @Test
    fun inForcePhraseMatchesOnlyWhenTheLabelIsPassed() {
        val english = parseStringValues(File("src/main/res/values/strings.xml"))
        val phrase = "January 2027"
        assertTrue(catalogHit(phrase, english, "tilalmi_eloznitilos"))
        assertFalse(catalogHit(phrase, english, "tilalmi_elozesitilalomvege"))
    }

    @Test
    fun blankQueryMatchesEverySignAndStaysOffTheResultList() {
        assertTrue(queryIsBlank("   "))
        assertFalse(queryIsBlank("a"))
        val english = parseStringValues(File("src/main/res/values/strings.xml"))
        SignCatalog.signs.forEach { sign ->
            assertTrue(sign.id, catalogHit("  ", english, sign.id))
        }
    }

    @Test
    fun paragraphSlashSurvivesFolding() {
        val english = parseStringValues(File("src/main/res/values/strings.xml"))
        assertTrue(catalogHit("v/1", english, "tilalmi_motorosrollerrelbehajtanitilos"))
    }

    @Test
    fun leadAndBodyKeepTheRuleOnce() {
        val english = parseStringValues(File("src/main/res/values/strings.xml"))
        val hungarian = parseStringValues(File("src/main/res/values-hu/strings.xml"))
        val policeName = english.getValue("rendori_karokoldalra_name")
        val policeTitle = english.getValue("rendori_karokoldalra")
        assertEquals(policeName, signLead(policeName, policeTitle))
        assertEquals(policeTitle, signBody(policeName, policeTitle))
        val giveWay = hungarian.getValue("elsobseg_elsobsegadaskotelezo")
        assertEquals(giveWay, signLead(null, giveWay))
        assertNull(signBody(null, giveWay))
        val scooter = hungarian.getValue("tilalmi_motorosrollerrelbehajtanitilos")
        val lead = signLead(null, scooter)
        val body = signBody(null, scooter)
        assertTrue(lead.startsWith("Motoros rollerrel behajtani tilos"))
        assertTrue(body != null && !body.contains(lead))
    }

    @Test
    fun shareTextOmitsMissingParts() {
        val without = signShareText(
            lead = "No entry",
            body = "Stop.",
            code = null,
            paragraphLabel = "KRESZ 14. § (1) z)",
            inForceFrom = null
        )
        assertEquals("No entry\n\nStop.\n\nKRESZ 14. § (1) z)", without)
        assertFalse(without.contains("null"))
        assertFalse(without.contains("\n\n\n"))
        val with = signShareText(
            lead = "Give way",
            body = null,
            code = "B-001",
            paragraphLabel = "KRESZ 12. § (1) a)",
            inForceFrom = "In force from 1 January 2027."
        )
        assertEquals(1, with.split("B-001").size - 1)
        assertEquals(1, with.split("In force from 1 January 2027.").size - 1)
        assertFalse(with.contains("\n\n\n"))
    }

    @Test
    fun signIndexRejectsUnknownAndEmpty() {
        val signs = listOf(
            TrafficSign(id = "one", category = SignCategory.Priority, imageRes = 0, titleRes = 0),
            TrafficSign(id = "two", category = SignCategory.Priority, imageRes = 0, titleRes = 0)
        )
        assertEquals(1, signIndex(signs, "two"))
        assertNull(signIndex(signs, "missing"))
        assertNull(signIndex(emptyList(), "one"))
    }

    @Test
    fun relationsDropUnknownSelfAndDuplicates() {
        val known = setOf("a", "b")
        assertEquals(
            listOf("b"),
            resolveRelatedIds("a", listOf("a", "missing", "b", "b"), known)
        )
        val ids = SignCatalog.signs.map { sign -> sign.id }.toSet()
        SignCatalog.signs.forEach { sign ->
            (sign.relatedIds + sign.confusedIds).forEach { related ->
                assertTrue(sign.id + " " + related, related in ids && related != sign.id)
            }
        }
    }

    @Test
    fun kreszCodesMatchTheArtworkMap() {
        val mapFile = File("../tools/sign-art/kresz_map.py")
        val pairs = Regex("""\"([a-z0-9_]+)\":\s*\"([^\"]+)\"""").findAll(mapFile.readText()).map { match ->
            match.groupValues[1] to match.groupValues[2]
        }.toList()
        assertEquals(292, pairs.size)
        pairs.forEach { (id, code) ->
            assertEquals(id, code, SignCatalog.signById(id)?.kreszCode)
        }
        assertNull(SignCatalog.signById("tilalmi_motorosrollerrelbehajtanitilos")?.kreszCode)
    }

    @Test
    fun namedPairsPointBothWaysAndLeaveTheRestEmpty() {
        assertMutualConfused(
            "elsobseg_elsobsegadaskotelezo",
            "elsobseg_alljelsobsegadaskotelezo"
        )
        assertMutualConfused(
            "tilalmi_eloznitilos",
            "tilalmi_tehergepkocsivaleloznitilos",
            "tilalmi_tehergepkocsivaleloznitilos75"
        )
        assertMutualConfused(
            "tilalmi_kerekparralbehajtanitilos",
            "tilalmi_motorosrollerrelbehajtanitilos"
        )
        val crossing = SignCatalog.signById("kulonleges_gyalogosatkelohely")
        assertTrue(crossing?.relatedIds?.contains("utburkolat_gyalogosatkelohely") == true)
        assertTrue(crossing?.relatedIds?.contains("kiegeszito_gyalogosathaladasbalra") == true)
        assertTrue(crossing?.relatedIds?.contains("kiegeszito_gyalogosathaladasjobbra") == true)
        assertEquals(
            listOf("kulonleges_gyalogosatkelohely"),
            SignCatalog.signById("utburkolat_gyalogosatkelohely")?.relatedIds
        )
        assertEquals(
            listOf("kulonleges_gyalogosatkelohely"),
            SignCatalog.signById("kiegeszito_gyalogosathaladasbalra")?.relatedIds
        )
        val giveWay = SignCatalog.signById("elsobseg_elsobsegadaskotelezo")
        assertFalse(giveWay?.relatedIds?.contains("elsobseg_elsobsegadaskotelezovastag") == true)
        assertFalse(giveWay?.confusedIds?.contains("elsobseg_elsobsegadaskotelezovastag") == true)
        assertFalse(giveWay?.confusedIds?.contains("elsobseg_elsobsegadaskotelezoelorejelzes") == true)
        val entry = SignCatalog.signById("tilalmi_behajtanitilos")
        assertTrue(entry?.relatedIds?.contains("kiegeszito_kivevetaxi") == true)
        assertTrue(entry?.relatedIds?.contains("kiegeszito_idoszak") == true)
        assertTrue(entry?.relatedIds?.contains("kiegeszito_mgvontatoreszere") == true)
        assertTrue(entry?.relatedIds?.contains("kiegeszito_kornyezetvedelmimatricaszine") == true)
        val period = SignCatalog.signById("kiegeszito_idoszak")
        assertTrue(period?.relatedIds?.contains("tilalmi_behajtanitilos") == true)
        assertTrue(period?.relatedIds?.contains("tilalmi_megallnitilos") == true)
        assertTrue(period?.relatedIds?.contains("tilalmi_varakoznitilos") == true)
        assertTrue(period?.relatedIds?.contains("tilalmi_sebessegkorlatozas30") == true)
        assertFalse(period?.relatedIds?.contains("kiegeszito_idotartam") == true)
        val stopping = SignCatalog.signById("tilalmi_megallnitilos")
        assertTrue(stopping?.relatedIds?.contains("kiegeszito_idotartam") == true)
        assertTrue(stopping?.relatedIds?.contains("kiegeszito_kivevemozgaskorlatozott") == true)
        assertTrue(stopping?.relatedIds?.contains("kiegeszito_tilalomkezdete") == true)
        assertTrue(stopping?.relatedIds?.contains("kiegeszito_tilalomvege") == true)
        assertTrue(stopping?.relatedIds?.contains("kiegeszito_kerekbilincs") == true)
        assertTrue(stopping?.relatedIds?.contains("kiegeszito_elszallitas") == true)
        assertFalse(stopping?.relatedIds?.contains("kiegeszito_kivevetaxi") == true)
        assertEquals(
            listOf("tilalmi_megallnitilos", "tilalmi_varakoznitilos"),
            SignCatalog.signById("kiegeszito_kerekbilincs")?.relatedIds
        )
        val mainRoad = SignCatalog.signById("utvonaltipus_foutvonalkezdete")
        assertEquals(10, mainRoad?.relatedIds?.size)
        assertTrue(mainRoad?.relatedIds?.contains("kiegeszito_foutvonalvonalvezetese") == true)
        assertTrue(mainRoad?.relatedIds?.contains("kiegeszito_foutvonalvonalvezetese10") == true)
        assertEquals(
            listOf("utvonaltipus_foutvonalkezdete"),
            SignCatalog.signById("kiegeszito_foutvonalvonalvezetese2")?.relatedIds
        )
        assertEquals(
            listOf("tajekoztato_nyitottkerekparsavvege"),
            SignCatalog.signById("tajekoztato_nyitottkerekparsav")?.relatedIds
        )
        assertEquals(
            listOf("tajekoztato_nyitottkerekparsav"),
            SignCatalog.signById("tajekoztato_nyitottkerekparsavvege")?.relatedIds
        )
        assertEquals(
            listOf("tajekoztato_kozutiforgalomellenorzesenekvege"),
            SignCatalog.signById("tajekoztato_kozutiforgalomellenorzese")?.relatedIds
        )
        assertEquals(
            listOf("kiegeszito_veszelyhossza"),
            SignCatalog.signById("veszely_gyermekek")?.relatedIds
        )
        assertEquals(
            listOf("veszely_gyermekek"),
            SignCatalog.signById("kiegeszito_veszelyhossza")?.relatedIds
        )
        assertEquals(
            listOf("kiegeszito_kivevetomegkozlekedes"),
            SignCatalog.signById("tilalmi_mindketiranybolbehajtanitilos")?.relatedIds
        )
        assertTrue(SignCatalog.signById("kiegeszito_tavolsag")?.relatedIds?.isEmpty() == true)
        assertEquals(
            listOf("tajekoztato_kerekparosutiranyjelzobicikli"),
            SignCatalog.signById("tajekoztato_kerekparosutiranyjelzo")?.relatedIds
        )
        assertEquals(
            listOf("tajekoztato_neheztehergepkocsivarakozohely"),
            SignCatalog.signById("tajekoztato_neheztehergepkocsivarakozohelytavolsag")?.relatedIds
        )
        assertTrue(SignCatalog.signById("tajekoztato_lovaglas")?.relatedIds?.isEmpty() == true)
        assertEquals(
            listOf("kiegeszito_idoszak"),
            SignCatalog.signById("tilalmi_sebessegkorlatozas30")?.relatedIds
        )
        val speedEnd = SignCatalog.signById("tilalmi_sebessegkorlatozasvege")
        assertTrue(speedEnd?.relatedIds?.isEmpty() == true)
        assertTrue(speedEnd?.confusedIds?.isEmpty() == true)
        val linked = setOf(
            "elsobseg_elsobsegadaskotelezo",
            "elsobseg_alljelsobsegadaskotelezo",
            "tilalmi_eloznitilos",
            "tilalmi_tehergepkocsivaleloznitilos",
            "tilalmi_tehergepkocsivaleloznitilos75",
            "tilalmi_kerekparralbehajtanitilos",
            "tilalmi_motorosrollerrelbehajtanitilos",
            "kulonleges_gyalogosatkelohely",
            "utburkolat_gyalogosatkelohely",
            "tilalmi_behajtanitilos",
            "tilalmi_megallnitilos",
            "tilalmi_varakoznitilos",
            "tilalmi_sebessegkorlatozas30",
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
            "kiegeszito_kornyezetvedelmimatricaszine",
            "kiegeszito_tilalomkezdete",
            "kiegeszito_tilalomvege",
            "kiegeszito_kerekbilincs",
            "kiegeszito_elszallitas",
            "kiegeszito_gyalogosathaladasbalra",
            "kiegeszito_gyalogosathaladasjobbra",
            "utvonaltipus_foutvonalkezdete",
            "kiegeszito_foutvonalvonalvezetese",
            "kiegeszito_foutvonalvonalvezetese2",
            "kiegeszito_foutvonalvonalvezetese3",
            "kiegeszito_foutvonalvonalvezetese4",
            "kiegeszito_foutvonalvonalvezetese5",
            "kiegeszito_foutvonalvonalvezetese6",
            "kiegeszito_foutvonalvonalvezetese7",
            "kiegeszito_foutvonalvonalvezetese8",
            "kiegeszito_foutvonalvonalvezetese9",
            "kiegeszito_foutvonalvonalvezetese10",
            "tajekoztato_nyitottkerekparsav",
            "tajekoztato_nyitottkerekparsavvege",
            "tajekoztato_kozutiforgalomellenorzese",
            "tajekoztato_kozutiforgalomellenorzesenekvege",
            "veszely_gyermekek",
            "kiegeszito_veszelyhossza",
            "tilalmi_mindketiranybolbehajtanitilos",
            "kiegeszito_kivevetomegkozlekedes",
            "tajekoztato_kerekparosutiranyjelzo",
            "tajekoztato_kerekparosutiranyjelzobicikli",
            "tajekoztato_neheztehergepkocsivarakozohely",
            "tajekoztato_neheztehergepkocsivarakozohelytavolsag"
        )
        SignCatalog.signs.filter { sign -> sign.id !in linked }.forEach { sign ->
            assertTrue(sign.id, sign.relatedIds.isEmpty() && sign.confusedIds.isEmpty())
        }
    }

    @Test
    fun stackOnlyJoinsAMainSignWithItsSupplementaryPlate() {
        val taxi = SignCatalog.stackOf("tilalmi_behajtanitilos", "kiegeszito_kivevetaxi")
        assertEquals("tilalmi_behajtanitilos", taxi?.first?.id)
        assertEquals("kiegeszito_kivevetaxi", taxi?.second?.id)
        val reversed = SignCatalog.stackOf("kiegeszito_kivevetaxi", "tilalmi_behajtanitilos")
        assertEquals("tilalmi_behajtanitilos", reversed?.first?.id)
        assertNull(SignCatalog.stackOf("tilalmi_sebessegkorlatozasvege", "kiegeszito_idoszak"))
        assertNull(SignCatalog.stackOf("tilalmi_sebessegkorlatozas30", "kiegeszito_idotartam"))
        val waiting = SignCatalog.stackOf("kiegeszito_idotartam", "tilalmi_varakoznitilos")
        assertEquals("tilalmi_varakoznitilos", waiting?.first?.id)
        assertEquals("kiegeszito_idotartam", waiting?.second?.id)
        val clamp = SignCatalog.stackOf("kiegeszito_kerekbilincs", "tilalmi_megallnitilos")
        assertEquals("tilalmi_megallnitilos", clamp?.first?.id)
        assertEquals("kiegeszito_kerekbilincs", clamp?.second?.id)
        val alignment = SignCatalog.stackOf(
            "kiegeszito_foutvonalvonalvezetese",
            "utvonaltipus_foutvonalkezdete"
        )
        assertEquals("utvonaltipus_foutvonalkezdete", alignment?.first?.id)
        assertEquals("kiegeszito_foutvonalvonalvezetese", alignment?.second?.id)
        assertNull(SignCatalog.stackOf("utvonaltipus_foutvonalvege", "kiegeszito_foutvonalvonalvezetese"))
        val length = SignCatalog.stackOf("veszely_gyermekek", "kiegeszito_veszelyhossza")
        assertEquals("veszely_gyermekek", length?.first?.id)
        assertEquals("kiegeszito_veszelyhossza", length?.second?.id)
        val transit = SignCatalog.stackOf("kiegeszito_kivevetomegkozlekedes", "tilalmi_mindketiranybolbehajtanitilos")
        assertEquals("tilalmi_mindketiranybolbehajtanitilos", transit?.first?.id)
        assertNull(SignCatalog.stackOf("tajekoztato_nyitottkerekparsav", "tajekoztato_nyitottkerekparsavvege"))
        val passLeft = SignCatalog.stackOf(
            "kulonleges_gyalogosatkelohely",
            "kiegeszito_gyalogosathaladasbalra"
        )
        assertEquals("kulonleges_gyalogosatkelohely", passLeft?.first?.id)
        assertEquals("kiegeszito_gyalogosathaladasbalra", passLeft?.second?.id)
        assertNull(SignCatalog.stackOf("kulonleges_gyalogosatkelohely", "utburkolat_gyalogosatkelohely"))
        assertNull(SignCatalog.stackOf("elsobseg_elsobsegadaskotelezo", "elsobseg_alljelsobsegadaskotelezo"))
        assertNull(SignCatalog.stackOf("tilalmi_behajtanitilos", "missing"))
    }

    private fun assertMutualConfused(vararg ids: String) {
        ids.forEach { id ->
            val sign = SignCatalog.signById(id)
            val others = ids.filter { other -> other != id }
            assertEquals(id, others.sorted(), sign?.confusedIds?.sorted())
        }
    }

    private fun catalogIds(query: String, strings: Map<String, String>): Set<String> {
        return SignCatalog.signs.filter { sign -> catalogHit(query, strings, sign.id) }.map { sign -> sign.id }.toSet()
    }

    private fun catalogHit(query: String, strings: Map<String, String>, id: String): Boolean {
        val sign = SignCatalog.signById(id)
        if (sign == null) {
            return false
        }
        val nameKey = "${sign.id}_name"
        val name = strings[nameKey]
        val inForce = if (sign.inForceFrom2027) strings.getValue("kresz_in_force_from") else null
        return matchesSignQuery(
            query = query,
            title = strings.getValue(sign.id),
            name = name,
            paragraph = sign.kreszParagraph,
            paragraphLabel = "KRESZ ${sign.kreszParagraph}",
            inForceFrom = inForce,
            code = sign.kreszCode
        )
    }

    private fun parseStringValues(file: File): Map<String, String> {
        val values = linkedMapOf<String, String>()
        val regex = Regex("""<string name="([^"]+)">([\s\S]*?)</string>""")
        regex.findAll(file.readText(Charsets.UTF_8)).forEach { match ->
            values[match.groupValues[1]] = unescape(match.groupValues[2])
        }
        return values
    }

    private fun unescape(value: String): String {
        return value
            .replace("\\n", "\n")
            .replace("\\'", "'")
            .replace("\\\"", "\"")
    }
}
