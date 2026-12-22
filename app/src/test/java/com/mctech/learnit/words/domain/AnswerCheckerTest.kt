package com.mctech.learnit.words.domain

import com.mctech.learnit.words.domain.AnswerChecker.Verdict.ALMOST
import com.mctech.learnit.words.domain.AnswerChecker.Verdict.CORRECT
import com.mctech.learnit.words.domain.AnswerChecker.Verdict.WRONG
import org.junit.Assert.assertEquals
import org.junit.Test

class AnswerCheckerTest {
    private fun check(input: String, meaning: String) = AnswerChecker.check(input, meaning)

    @Test fun exactMatch() = assertEquals(CORRECT, check("elma", "elma"))
    @Test fun caseAndSpaces() = assertEquals(CORRECT, check("  ELMA ", "elma"))
    @Test fun turkishLettersOptional() = assertEquals(CORRECT, check("kosmak", "koşmak"))
    @Test fun turkishCapitalI() = assertEquals(CORRECT, check("IŞIK", "ışık"))
    @Test fun dottedCapitalI() = assertEquals(CORRECT, check("İnce", "ince"))
    @Test fun oneOfSeveralMeanings() = assertEquals(CORRECT, check("defter", "kitap, defter"))
    @Test fun allMeaningsTyped() = assertEquals(CORRECT, check("defter, kitap", "kitap, defter"))
    @Test fun parenthesesOptional() = assertEquals(CORRECT, check("elma", "elma (meyve)"))
    @Test fun punctuationIgnored() = assertEquals(CORRECT, check("güzel!", "güzel"))
    @Test fun multiWord() = assertEquals(CORRECT, check("göz atmak", "göz atmak"))
    @Test fun smallTypoAccepted() = assertEquals(ALMOST, check("guzelik", "güzellik"))
    @Test fun typoOnShortWordRejected() = assertEquals(WRONG, check("al", "el"))
    @Test fun differentWord() = assertEquals(WRONG, check("armut", "elma"))
    @Test fun emptyIsWrong() = assertEquals(WRONG, check("   ", "elma"))
    @Test fun twoTyposOnMediumWordRejected() = assertEquals(WRONG, check("kalan", "kalem"))
}
