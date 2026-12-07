package com.lkovari.mobile.apps.trafficsignals

import com.lkovari.mobile.apps.trafficsignals.data.KreszCitation
import com.lkovari.mobile.apps.trafficsignals.data.LicensePreferences
import com.lkovari.mobile.apps.trafficsignals.data.SignCatalog
import com.lkovari.mobile.apps.trafficsignals.data.SignCategory
import com.lkovari.mobile.apps.trafficsignals.data.matchesSignQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SignCatalogTest {
    @Test
    fun tenCategories() {
        assertEquals(10, SignCatalog.categories.size)
    }

    @Test
    fun uniqueSignIds() {
        val ids = SignCatalog.signs.map { sign -> sign.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun categoryCountsMatchLegacyCatalog() {
        assertEquals(10, SignCatalog.signsIn(SignCategory.Police).size)
        assertEquals(8, SignCatalog.signsIn(SignCategory.RouteType).size)
        assertEquals(9, SignCatalog.signsIn(SignCategory.Priority).size)
        assertEquals(45, SignCatalog.signsIn(SignCategory.Mandatory).size)
        assertEquals(50, SignCatalog.signsIn(SignCategory.Prohibitory).size)
        assertEquals(70, SignCatalog.signsIn(SignCategory.Warning).size)
        assertEquals(123, SignCatalog.signsIn(SignCategory.Information).size)
        assertEquals(63, SignCatalog.signsIn(SignCategory.Additional).size)
        assertEquals(29, SignCatalog.signsIn(SignCategory.RoadMarking).size)
        assertEquals(20, SignCatalog.signsIn(SignCategory.TrafficLight).size)
        assertEquals(427, SignCatalog.signs.size)
    }

    @Test
    fun everySignHasEnglishAndHungarianStrings() {
        val english = parseStringNames(File("src/main/res/values/strings.xml"))
        val hungarian = parseStringNames(File("src/main/res/values-hu/strings.xml"))
        SignCatalog.signs.forEach { sign ->
            assertTrue(sign.id, english.contains(sign.id))
            assertTrue(sign.id, hungarian.contains(sign.id))
        }
        SignCatalog.categories.forEach { category ->
            val key = stringNameFor(category)
            assertTrue(key, english.contains(key))
            assertTrue(key, hungarian.contains(key))
        }
        SignCatalog.signs.forEach { sign ->
            val nameRes = sign.nameRes
            if (nameRes != null) {
                val key = "${sign.id}_name"
                assertTrue(key, english.contains(key))
                assertTrue(key, hungarian.contains(key))
            }
        }
        listOf(
            "kresz_paragraph",
            "kresz_in_force_from",
            "about_kresz_label",
            "license",
            "license_short",
            "license_read_full"
        ).forEach { key ->
            assertTrue(key, english.contains(key))
            assertTrue(key, hungarian.contains(key))
        }
    }

    @Test
    fun everySignHasKreszParagraph() {
        SignCatalog.signs.forEach { sign ->
            val citation = sign.kreszParagraph
            assertTrue(sign.id, citation.contains("§"))
            assertEquals(citation, KreszCitation.forId(sign.id))
        }
    }

    @Test
    fun kreszParagraphsMatchStatute() {
        assertEquals("6. § (1) a)", SignCatalog.signById("rendori_karokoldalra")?.kreszParagraph)
        assertEquals("7. § (1)", SignCatalog.signById("rendori_jelzoor")?.kreszParagraph)
        assertEquals("8. § (2) a)", SignCatalog.signById("fenyjelzo_gyalogos_zold")?.kreszParagraph)
        assertEquals("9. § (4) d)", SignCatalog.signById("fenyjelzo_piros")?.kreszParagraph)
        assertEquals("11. § (1) a)", SignCatalog.signById("utvonaltipus_autopalyakezdete")?.kreszParagraph)
        assertEquals("12. § (1) b)", SignCatalog.signById("elsobseg_alljelsobsegadaskotelezo")?.kreszParagraph)
        assertEquals("13. § (1) c)", SignCatalog.signById("utasitastado_korforgalom")?.kreszParagraph)
        assertEquals("14. § (1) z)", SignCatalog.signById("tilalmi_behajtanitilos")?.kreszParagraph)
        assertEquals("14. § (1) v/1.", SignCatalog.signById("tilalmi_motorosrollerrelbehajtanitilos")?.kreszParagraph)
        assertEquals("15. § (1) a)", SignCatalog.signById("tilalmi_megallnitilos")?.kreszParagraph)
        assertEquals("16. § (1) p)", SignCatalog.signById("veszely_gyalogosatkeles")?.kreszParagraph)
        assertEquals("17. § (1) a)", SignCatalog.signById("kulonleges_gyalogosatkelohely")?.kreszParagraph)
        assertEquals("18. § (1) c)", SignCatalog.signById("utburkolat_zarovonal")?.kreszParagraph)
        assertEquals("19. § (6) a)", SignCatalog.signById("veszely_fenysorompo_tilos")?.kreszParagraph)
        assertEquals("10. § (2)", SignCatalog.signById("kiegeszito_idoszak")?.kreszParagraph)
    }

    @Test
    fun motorScooterSignFollowsCycleBan() {
        val ids = SignCatalog.signsIn(SignCategory.Prohibitory).map { sign -> sign.id }
        val cycle = ids.indexOf("tilalmi_kerekparralbehajtanitilos")
        assertEquals("tilalmi_motorosrollerrelbehajtanitilos", ids[cycle + 1])
        val sign = SignCatalog.signById("tilalmi_motorosrollerrelbehajtanitilos")
        assertTrue(sign != null && sign.inForceFrom2027)
        assertEquals(SignCategory.Prohibitory, sign?.category)
    }

    @Test
    fun inForceSentenceIsOneStaticPair() {
        val english = parseStringValues(File("src/main/res/values/strings.xml"))
        val hungarian = parseStringValues(File("src/main/res/values-hu/strings.xml"))
        assertEquals("In force from 1 January 2027.", english["kresz_in_force_from"])
        assertEquals("2027. január 1-jétől hatályos.", hungarian["kresz_in_force_from"])
        assertFalse(english.values.any { value -> value.contains("In force since") })
        assertFalse(hungarian.values.any { value -> value.contains("óta hatályos") })
        val flagged = SignCatalog.signs.filter { sign -> sign.inForceFrom2027 }.map { sign -> sign.id }.toSet()
        assertEquals(
            setOf(
                "tilalmi_motorosrollerrelbehajtanitilos",
                "tilalmi_eloznitilos",
                "tilalmi_tehergepkocsivaleloznitilos",
                "tilalmi_tehergepkocsivaleloznitilos75",
                "veszely_kerekparosok"
            ),
            flagged
        )
    }

    @Test
    fun amendedTextsNameMotorScooterInBothLanguages() {
        val english = parseStringValues(File("src/main/res/values/strings.xml"))
        val hungarian = parseStringValues(File("src/main/res/values-hu/strings.xml"))
        listOf(
            "tilalmi_motorosrollerrelbehajtanitilos",
            "tilalmi_eloznitilos",
            "tilalmi_tehergepkocsivaleloznitilos",
            "tilalmi_tehergepkocsivaleloznitilos75",
            "veszely_kerekparosok"
        ).forEach { id ->
            assertTrue(id, english.getValue(id).contains("motor scooter"))
            assertTrue(id, hungarian.getValue(id).contains("motoros roller"))
        }
        assertTrue(hungarian.getValue("veszely_kerekparosok").startsWith("Kerékpárosok!"))
        assertTrue(english.getValue("veszely_kerekparosok").startsWith("Pedal cycle"))
        assertTrue(hungarian.getValue("tilalmi_motorosrollerrelbehajtanitilos").contains("49/a"))
        assertTrue(english.getValue("tilalmi_motorosrollerrelbehajtanitilos").contains("49/a"))
        assertTrue(hungarian.getValue("tilalmi_motorosrollerrelbehajtanitilos").contains("kizárólag állva"))
        assertTrue(english.getValue("tilalmi_motorosrollerrelbehajtanitilos").contains("only while standing"))
        assertTrue(hungarian.getValue("tilalmi_motorosrollerrelbehajtanitilos").contains("nem gépjármű"))
        assertTrue(english.getValue("tilalmi_motorosrollerrelbehajtanitilos").contains("not a motor vehicle"))
        assertTrue(hungarian.getValue("tilalmi_motorosrollerrelbehajtanitilos").contains("M kategória"))
        assertTrue(english.getValue("tilalmi_motorosrollerrelbehajtanitilos").contains("Category M"))
        assertTrue(hungarian.getValue("tilalmi_motorosrollerrelbehajtanitilos").contains("40 km/h"))
        assertTrue(english.getValue("tilalmi_motorosrollerrelbehajtanitilos").contains("40 km/h"))
        assertTrue(english.getValue("about_description").contains("682/2026"))
        assertTrue(hungarian.getValue("about_description").contains("682/2026"))
        assertTrue(english.getValue("about_artwork").contains("Magyar Közút"))
        assertTrue(hungarian.getValue("about_artwork").contains("Magyar Közút"))
    }

    @Test
    fun draftOnlyFiguresStayOutOfTheCatalog() {
        val ids = SignCatalog.signs.map { sign -> sign.id }
        listOf("suliovezet", "mikromobilit", "kivevemotorosroller", "gyalogosatvezet", "csaladiparkolo").forEach { token ->
            assertTrue(token, ids.none { id -> id.contains(token) })
        }
        assertNull(SignCatalog.signById("kiegeszito_kivevemotorosroller"))
    }

    @Test
    fun searchFindsScooterSignAndNotPoliceOrRoadMarkings() {
        val english = parseStringValues(File("src/main/res/values/strings.xml"))
        val hungarian = parseStringValues(File("src/main/res/values-hu/strings.xml"))
        val sign = SignCatalog.signById("tilalmi_motorosrollerrelbehajtanitilos")
        assertTrue(sign != null)
        if (sign != null) {
            assertTrue(
                matchesSignQuery(
                    query = "roller",
                    title = hungarian.getValue(sign.id),
                    name = null,
                    paragraph = sign.kreszParagraph,
                    paragraphLabel = "KRESZ ${sign.kreszParagraph}",
                    inForceFrom = hungarian.getValue("kresz_in_force_from")
                )
            )
            assertTrue(
                matchesSignQuery(
                    query = "motor scooter",
                    title = english.getValue(sign.id),
                    name = null,
                    paragraph = sign.kreszParagraph,
                    paragraphLabel = "KRESZ ${sign.kreszParagraph}",
                    inForceFrom = english.getValue("kresz_in_force_from")
                )
            )
            assertTrue(
                matchesSignQuery(
                    query = "v/1",
                    title = english.getValue(sign.id),
                    name = null,
                    paragraph = sign.kreszParagraph,
                    paragraphLabel = "KRESZ ${sign.kreszParagraph}",
                    inForceFrom = null
                )
            )
            assertTrue(
                matchesSignQuery(
                    query = "49",
                    title = english.getValue(sign.id),
                    name = null,
                    paragraph = sign.kreszParagraph,
                    paragraphLabel = "KRESZ ${sign.kreszParagraph}",
                    inForceFrom = null
                )
            )
        }
        listOf(SignCategory.Police, SignCategory.RoadMarking).forEach { category ->
            SignCatalog.signsIn(category).forEach { other ->
                listOf("roller", "motor scooter", "v/1", "49").forEach { query ->
                    assertFalse(
                        other.id + " " + query,
                        matchesSignQuery(
                            query = query,
                            title = english.getValue(other.id),
                            name = null,
                            paragraph = other.kreszParagraph,
                            paragraphLabel = "KRESZ ${other.kreszParagraph}",
                            inForceFrom = null
                        )
                    )
                }
            }
        }
    }

    @Test
    fun missingCitationThrows() {
        try {
            KreszCitation.forId("nincs_ilyen_tabla")
            throw AssertionError("expected a missing citation")
        } catch (error: IllegalStateException) {
            val message = error.message
            assertTrue(message != null && message.contains("nincs_ilyen_tabla"))
        }
    }

    @Test
    fun licenseDefaultsToNotAccepted() {
        assertFalse(LicensePreferences.DEFAULT_ACCEPTED)
        assertEquals("islicenseaccepted", LicensePreferences.ACCEPTED_KEY.name)
    }

    private fun stringNameFor(category: SignCategory): String {
        return when (category) {
            SignCategory.Police -> "kategoria_rendori"
            SignCategory.RouteType -> "kategoria_utvonaltipus"
            SignCategory.Priority -> "kategoria_elsobsegetszabalyozo"
            SignCategory.Mandatory -> "kategoria_utasitastado"
            SignCategory.Prohibitory -> "kategoria_tilalmi"
            SignCategory.Warning -> "kategoria_veszelytjelzo"
            SignCategory.Information -> "kategoria_tajekoztatastado"
            SignCategory.Additional -> "kategoria_kiegeszito"
            SignCategory.RoadMarking -> "kategoria_utburkolatijelek"
            SignCategory.TrafficLight -> "kategoria_fenyjelzokeszulekek"
        }
    }

    private fun parseStringNames(file: File): Set<String> {
        return parseStringValues(file).keys
    }

    private fun parseStringValues(file: File): Map<String, String> {
        val values = linkedMapOf<String, String>()
        val regex = Regex("""<string name="([^"]+)">([\s\S]*?)</string>""")
        regex.findAll(file.readText(Charsets.UTF_8)).forEach { match ->
            values[match.groupValues[1]] = match.groupValues[2]
        }
        return values
    }
}
