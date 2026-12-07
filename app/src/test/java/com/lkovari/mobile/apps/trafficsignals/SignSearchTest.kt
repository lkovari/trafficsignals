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
