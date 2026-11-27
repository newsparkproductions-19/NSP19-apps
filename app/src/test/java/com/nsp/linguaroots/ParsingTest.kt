package com.nsp.linguaroots

import com.nsp.linguaroots.config.AppConfig
import com.nsp.linguaroots.config.ConfigParser
import com.nsp.linguaroots.config.pick
import com.nsp.linguaroots.content.ContentParser
import com.nsp.linguaroots.content.ContentStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import com.nsp.linguaroots.content.*
import java.io.File

class ParsingTest {

    @Test fun missingConfigGivesDefaults() {
        assertEquals(AppConfig(), ConfigParser.parse(null))
        assertEquals(AppConfig(), ConfigParser.parse(""))
    }

    @Test fun brokenConfigGivesDefaults() {
        assertEquals("Lingua Roots", ConfigParser.parse("{ this is not json").displayName)
    }

    @Test fun invalidValuesAreReplaced() {
        val c = ConfigParser.parse("""{"displayName":"  ","dailyGoalOptions":[0,-2],"feedbackCategories":[]}""")
        assertEquals("Lingua Roots", c.displayName)
        assertEquals(listOf(1, 2, 3), c.dailyGoalOptions)
        assertTrue(c.feedbackCategories.isNotEmpty())
    }

    @Test fun unknownKeysAreIgnored() {
        val c = ConfigParser.parse("""{"displayName":"Test","somethingNew":true}""")
        assertEquals("Test", c.displayName)
    }

    @Test fun textFallsBackToEnglish() {
        val t = mapOf("en" to "Hello")
        assertEquals("Hello", t.pick("sw"))
    }

    @Test fun unknownStatusBecomesDraft() {
        val p = ContentParser.parse(
            """{"isSample":false,"courses":[{"id":"c","units":[{"id":"u","lessons":[{"id":"l","entries":[{"id":"e","term":"x","status":"approved-by-magic"}]}]}]}]}"""
        )
        assertEquals(ContentStatus.DRAFT, p.entry("e")?.status)
        assertFalse(p.isVerified(p.entry("e")!!.status))
    }

    @Test fun bundledDraftContentIsNeverVerified() {
        val pack = bundledPack()
        assertTrue(pack.allLessons().isNotEmpty())
        pack.allLessons().flatMap { it.entries }.forEach {
            assertEquals(ContentStatus.DRAFT, it.status)
            assertFalse(pack.isVerified(it.status))
            assertTrue("every entry needs a source", it.sources.isNotEmpty())
        }
    }

    @Test fun kikuyuDiacriticsSurviveParsing() {
        val pack = bundledPack()
        assertEquals("Gĩkũyũ", pack.language("kik")?.nativeName)
    }

    @Test fun coursesAndVarietiesPointAtRealLanguages() {
        val pack = bundledPack()
        pack.courses.forEach { c ->
            val lang = pack.language(c.languageCode)
            assertTrue("course ${c.id} has unknown language ${c.languageCode}", lang != null)
            c.units.flatMap { it.lessons }.flatMap { it.entries }.forEach { e ->
                val v = e.varietyId
                if (v != null) assertTrue("entry ${e.id} has unknown variety $v", lang!!.varieties.any { it.id == v })
            }
        }
        val ids = pack.allLessons().flatMap { it.entries }.map { it.id }
        assertEquals("entry ids must be unique", ids.size, ids.toSet().size)
    }

    @Test fun ethiopicScriptSurvivesParsing() {
        val pack = bundledPack()
        assertEquals("አማርኛ", pack.language("amh")?.nativeName)
    }

    @Test fun luhyaDialectsAreGrouped() {
        val pack = bundledPack()
        val luhya = pack.languages.filter { it.group == "Luhya" }.map { it.englishName }.toSet()
        assertTrue(luhya.containsAll(setOf("Bukusu", "Wanga", "Samia", "Maragoli", "Tsotso-Kisa-Nyore")))
        luhya.forEach { name -> assertTrue("$name has no lessons", pack.courses.any { c -> pack.language(c.languageCode)?.englishName == name }) }
    }

    @Test fun colourPresetsAreCleaned() {
        val c = ConfigParser.parse("""{"accentPresets":[{"name":{"en":"Bad"},"light":"blue","dark":"#000000"}]}""")
        assertTrue(c.accentPresets.all { it.light.startsWith("#") && it.dark.startsWith("#") })
        assertEquals(6, ConfigParser.parse(File("src/main/assets/config/app_config.json").readText()).accentPresets.size)
    }

    @Test fun regionsAreInTheRequestedOrder() {
        val c = ConfigParser.parse(File("src/main/assets/config/app_config.json").readText())
        assertEquals(listOf("East Africa", "West Africa", "Central Africa", "South Africa", "North Africa"), c.regions.map { it.label["en"] })
        val pack = bundledPack()
        pack.languages.forEach { l -> assertTrue("${l.code} has no region", c.regions.any { it.id == l.region }) }
    }

    @Test fun learningPathsAndThemes() {
        val c = ConfigParser.parse(File("src/main/assets/config/app_config.json").readText())
        assertEquals(listOf("school", "adult", "explore"), c.learningPaths.enabledIds())
        assertEquals((1..12).toList(), c.learningPaths.school.grades)
        assertEquals("Grade 5", c.learningPaths.gradeName(5, "en"))
        assertEquals("g4-6", c.learningPaths.bandFor(5)?.id)
        assertFalse("curriculum must not be marked verified without a supplied curriculum", c.learningPaths.school.curriculumVerified)
        val pack = bundledPack()
        val themeIds = c.themes.map { it.id }.toSet()
        pack.allLessons().forEach { l ->
            assertTrue("${l.id} has no theme", l.themes.isNotEmpty())
            assertTrue("${l.id} has an unknown theme", themeIds.containsAll(l.themes))
        }
    }

    @Test fun missingPathsFallBackToExplore() {
        val c = ConfigParser.parse("""{"learningPaths":{"school":{"enabled":false},"adult":{"enabled":false},"explore":{"enabled":false}}}""")
        assertEquals(listOf("explore"), c.learningPaths.enabledIds())
    }

    @Test fun bundledConfigParses() {
        val c = ConfigParser.parse(File("src/main/assets/config/app_config.json").readText())
        assertEquals("Lingua Roots", c.displayName)
        assertEquals(6, c.feedbackCategories.size)
        assertEquals("nsp2019@protonmail.com", c.contactEmail)
        assertTrue(c.features.flashOnCorrect)
    }

    @Test fun badEmailAndAvatarSettingsAreCleaned() {
        val c = ConfigParser.parse("""{"contactEmail":"not an email","avatarColors":["red","#12345"],"avatarEmojis":[]}""")
        assertEquals("", c.contactEmail)
        assertTrue(c.avatarColors.isNotEmpty())
        assertTrue(c.avatarEmojis.isNotEmpty())
    }

    @Test fun everyCourseHasSeveralLessons() {
        val pack = bundledPack()
        for (c in pack.courses) {
            val n = c.units.sumOf { it.lessons.size }
            assertTrue("${c.languageCode} has only $n lessons", n >= 8)
            c.units.flatMap { it.lessons }.forEach { l ->
                assertTrue("${l.id} is empty", l.entries.isNotEmpty())
                assertTrue("${l.id} has no source", l.sources.isNotEmpty())
            }
        }
    }

    /** The index plus every language's course file, as the app would see them all loaded. */
    private fun bundledPack(): ContentPack {
        val index = ContentParser.parse(File("src/main/assets/content/content_pack.json").readText())
        val courses = File("src/main/assets/content/courses").listFiles().orEmpty()
            .filter { it.name.endsWith(".json") }.flatMap { ContentParser.parseCourses(it.readText()) }
        return index.copy(courses = courses)
    }

    @Test fun everyCourseStartsWithLettersAndSounds() {
        val pack = bundledPack()
        for (c in pack.courses) {
            val first = c.units.first().lessons.first()
            assertEquals("${c.languageCode} should start with an alphabet lesson", "alphabet", first.kind)
            assertTrue(first.themes.contains("alphabet"))
        }
    }

    @Test fun amharicHasTheFidelWithRomanisation() {
        val pack = bundledPack()
        val amh = pack.coursesFor("amh").first().units.first()
        val rows = amh.lessons.flatMap { it.entries }
        assertTrue(rows.size >= 30)
        val la = rows.first { it.term.startsWith("ለ") }
        assertEquals("lä lu li la le lï lo", la.meanings.first())
    }

    @Test fun oromoIsInEastAfrica() {
        val pack = bundledPack()
        val orm = pack.languages.first { it.code == "orm" }
        assertEquals("east", orm.region)
        assertEquals("Afaan Oromoo", orm.nativeName)
        assertTrue(pack.coursesFor("orm").first().units.sumOf { it.lessons.size } >= 8)
    }

    @Test fun sentenceLessonsHoldSentences() {
        val pack = bundledPack()
        val lessons = pack.allLessons().filter { it.kind == "sentences" }
        assertTrue(lessons.size >= 50)
        val entries = lessons.flatMap { it.entries }
        val multi = entries.count { it.term.trim().split(Regex("\\s+")).size >= 2 }
        assertTrue("most sentence entries have several words", multi * 10 >= entries.size * 9)
        entries.forEach { assertTrue("${it.id} has no source", it.sources.isNotEmpty()) }
    }

    @Test fun languagesHaveSoundTips() {
        val pack = bundledPack()
        pack.languages.filter { it.script != "ethiopic" }.forEach {
            assertTrue("${it.code} has no sound tips", it.sounds.isNotEmpty())
        }
    }

    @Test fun syllablesFollowTheSourceRules() {
        // Kiswahili: open syllables, stress on the second-last syllable, initial m before a consonant is a syllable.
        assertEquals("ha·BA·ri", com.nsp.linguaroots.content.Pronunciation.syllabify("habari", true, true, "swh"))
        assertEquals("m·TO·to", com.nsp.linguaroots.content.Pronunciation.syllabify("mtoto", true, true, "swh"))
        assertEquals("gĩ·kũ·yũ", com.nsp.linguaroots.content.Pronunciation.syllabify("gĩkũyũ", true, false, "kik"))
        // Oromo: a doubled consonant is split between syllables.
        assertEquals("sod·daa", com.nsp.linguaroots.content.Pronunciation.syllabify("soddaa", false, false, "orm"))
        // A digraph is never split: nyi·thin·do, not nyit·hin·do.
        assertEquals("nyi·thin·do", com.nsp.linguaroots.content.Pronunciation.syllabify("nyithindo", false, false, "luo"))
    }

    @Test fun ethiopicIsRomanisedLikeTheManual() {
        val p = com.nsp.linguaroots.content.Pronunciation
        assertEquals("sälam", p.romanizeEthiopic("ሰላም"))
        assertEquals("agäre", p.romanizeEthiopic("አገሬ"))
        assertEquals("näw", p.romanizeEthiopic("ነው"))
        assertTrue(p.isEthiopic("አማርኛ"))
    }

    @Test fun pronunciationGuideNeverCrashes() {
        val pack = bundledPack()
        pack.allLessons().take(400).forEach { l ->
            val lang = pack.languageOfLesson(l.id)
            l.entries.forEach { com.nsp.linguaroots.content.Pronunciation.guide(lang, it) }
        }
    }

    // ---------- File safety ----------

    @Test fun badFilesAreRefused() {
        assertEquals(null, ContentParser.parseOrNull("{ not json"))
        assertEquals(null, ContentParser.parseOrNull("""{"languages":[]}"""))
        assertEquals(null, ConfigParser.parseOrNull("[1,2,3]"))
        assertTrue(ConfigParser.parseOrNull("""{"displayName":"Test"}""") != null)
    }

    @Test fun configSurvivesSavingAndLoading() {
        val c = ConfigParser.parse(File("src/main/assets/config/app_config.json").readText())
        val again = ConfigParser.parseOrNull(ConfigParser.encode(c))
        assertEquals(c, again)
    }

    @Test fun articleLinksAreChecked() {
        val c = ConfigParser.parse("""{"articles":[
            {"id":"a","title":"Good","url":"https://example.org/a"},
            {"id":"b","title":"No scheme","url":"example.org"},
            {"id":"c","title":"","url":"https://example.org/c"},
            {"id":"a","title":"Duplicate id","url":"https://example.org/d"},
            {"id":"e","title":"Bad","url":"javascript:alert(1)"}]}""")
        assertEquals(listOf("a"), c.articles.map { it.id })
        val bundled = ConfigParser.parse(File("src/main/assets/config/app_config.json").readText())
        assertTrue(bundled.articles.isNotEmpty())
        assertTrue(bundled.features.articles)
    }

    @Test fun unitAndLessonIdsAreUnique() {
        val pack = bundledPack()
        val units = pack.courses.flatMap { c -> c.units.map { it.id } }
        assertEquals(units.size, units.toSet().size)
        val lessons = pack.allLessons().map { it.id }
        assertEquals(lessons.size, lessons.toSet().size)
    }


    @Test fun everyLanguageHasItsOwnSmallCourseFile() {
        val index = ContentParser.parse(File("src/main/assets/content/content_pack.json").readText())
        assertTrue("the index must stay small", File("src/main/assets/content/content_pack.json").length() < 200_000)
        assertTrue(index.courses.isEmpty())
        index.languages.forEach { l ->
            val f = File("src/main/assets/content/courses/${l.code}.json")
            assertTrue("${l.code} has no course file", f.exists())
            assertTrue("${l.code} course file is too big", f.length() < 1_000_000)
            val cs = ContentParser.parseCourses(f.readText())
            assertTrue("${l.code} course file is empty", cs.isNotEmpty())
            assertTrue(cs.all { it.languageCode == l.code })
        }
    }

    @Test fun idsLeadBackToTheirLanguage() {
        val pack = bundledPack()
        assertEquals("ewe", pack.codeForId(pack.coursesFor("ewe").first().units.first().lessons.first().id))
        assertEquals(null, pack.codeForId("nothing-here"))
        assertTrue(ContentParser.parseCourses("not json").isEmpty())
        val one = pack.keepOnly(setOf("swh"))
        assertEquals(setOf("swh"), one.loadedCodes())
        assertEquals(setOf("swh", "ewe"), one.withCourses("ewe", pack.coursesFor("ewe")).loadedCodes())
    }
}
