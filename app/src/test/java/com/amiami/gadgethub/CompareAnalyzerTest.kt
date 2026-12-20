package com.amiami.gadgethub

import com.amiami.gadgethub.data.CompareSpecDraft
import com.amiami.gadgethub.util.CompareAnalyzer
import com.amiami.gadgethub.util.CompareWeights
import com.amiami.gadgethub.util.ScoreAxis
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CompareAnalyzerTest {
    @Test
    fun felicaAndSpeakerEquivalentValuesAreNotMarkedDifferent() {
        assertFalse(
            CompareAnalyzer.hasMeaningfulDifference(
                "felica",
                listOf("対応（Apple Pay）", "対応"),
            ),
        )
        assertTrue(
            CompareAnalyzer.hasMeaningfulDifference(
                "felica",
                listOf("対応（Apple Pay）", "非対応"),
            ),
        )
        assertFalse(
            CompareAnalyzer.hasMeaningfulDifference(
                "speaker",
                listOf("ステレオ", "ステレオスピーカー"),
            ),
        )
        assertTrue(
            CompareAnalyzer.hasMeaningfulDifference(
                "speaker",
                listOf("ステレオ", "Bose 2.1chスピーカー"),
            ),
        )
    }

    @Test
    fun weightedScoreReactsToFelicaPriority() {
        val felicaPhone = CompareSpecDraft(
            name = "Sample Phone A",
            displaySpec = "6.7型 120Hz フラット",
            soc = "Sample SoC A",
            battery = "5500mAh",
            charging = "80W有線 + ワイヤレス",
            weight = "約198g",
            felicaSupport = "対応",
            speaker = "ステレオスピーカー",
            osRom = "Android 15",
            referencePrice = "目安 110,000円",
        )
        val noFelicaPhone = CompareSpecDraft(
            name = "Sample Phone B",
            displaySpec = "6.8型 144Hz",
            soc = "Sample SoC B",
            battery = "6500mAh",
            charging = "90W有線 + ワイヤレス",
            weight = "約220g",
            felicaSupport = "非対応",
            speaker = "ステレオスピーカー",
            osRom = "Android 15",
            referencePrice = "目安 120,000円",
        )

        val felicaHeavy = CompareWeights(
            ScoreAxis.entries.associateWith { if (it == ScoreAxis.FELICA) 5f else 1f },
        )
        val scoreA = CompareAnalyzer.computeScore(felicaPhone, felicaHeavy).totalScore
        val scoreB = CompareAnalyzer.computeScore(noFelicaPhone, felicaHeavy).totalScore
        assertTrue("Expected FeliCa phone ($scoreA) to outscore non-FeliCa ($scoreB)", scoreA > scoreB)
    }
}
