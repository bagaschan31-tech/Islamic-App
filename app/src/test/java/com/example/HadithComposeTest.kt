package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.example.core.designsystem.IslamicAppTheme
import com.example.core.model.ArabicFontChoice
import com.example.core.model.HadithGrade
import com.example.core.model.HadithItem
import com.example.core.model.ThemeMode
import com.example.ui.screens.hadis.HadithDetailContent
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HadithComposeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `hadith detail renders arabic text, indonesian translation, grade, and source attribution`() {
        val sample = HadithItem(
            bookKey = "bukhari",
            bookName = "Sahih al-Bukhari",
            sectionNumber = 1,
            sectionTitle = "Wahyu",
            hadithNumber = "1",
            arabicNumber = "1",
            arabicText = "إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ",
            indonesianText = "Sesungguhnya setiap amal tergantung pada niatnya.",
            englishText = "Actions are judged by intentions.",
            arabicSource = "ara-bukhari",
            indonesianSource = "ind-bukhari",
            englishSource = "eng-bukhari",
            grades = listOf(HadithGrade(scholarName = "Al-Albani", grade = "Sahih")),
            referenceBook = 1,
            referenceHadith = 1,
            sourceLabel = "fawazahmed0/hadith-api"
        )

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                HadithDetailContent(
                    hadith = sample,
                    arabicFont = ArabicFontChoice.AMIRI,
                    arabicFontSizeSp = 24f,
                    translationFontSizeSp = 15f
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Sahih al-Bukhari • Hadis #1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hadith_detail_arabic_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("hadith_detail_translation_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Sesungguhnya setiap amal tergantung pada niatnya.").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Al-Albani: Sahih").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Sumber Data: fawazahmed0/hadith-api (jsDelivr CDN)").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `hadith detail shows explicit notice and english fallback when indonesian is unavailable`() {
        val sampleNoId = HadithItem(
            bookKey = "abudawud",
            bookName = "Sunan Abi Dawud",
            sectionNumber = 1,
            sectionTitle = "Purification",
            hadithNumber = "1",
            arabicNumber = "1",
            arabicText = "بِسْمِ اللَّهِ",
            indonesianText = "",
            englishText = "Narrated Al-Mughirah ibn Shu'bah.",
            arabicSource = "ara-abudawud",
            indonesianSource = null,
            englishSource = "eng-abudawud",
            grades = emptyList(),
            referenceBook = 1,
            referenceHadith = 1,
            sourceLabel = "fawazahmed0/hadith-api"
        )

        composeTestRule.setContent {
            IslamicAppTheme(themeMode = ThemeMode.LIGHT) {
                HadithDetailContent(
                    hadith = sampleNoId,
                    arabicFont = ArabicFontChoice.AMIRI,
                    arabicFontSizeSp = 24f,
                    translationFontSizeSp = 15f
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Bahasa Indonesia Belum Tersedia").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Narrated Al-Mughirah ibn Shu'bah.").performScrollTo().assertIsDisplayed()
    }
}
