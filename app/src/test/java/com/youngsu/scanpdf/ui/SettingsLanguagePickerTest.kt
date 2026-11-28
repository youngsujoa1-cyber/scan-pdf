package com.youngsu.scanpdf.ui

import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.youngsu.scanpdf.R
import com.youngsu.scanpdf.data.AppLanguage
import com.youngsu.scanpdf.data.AppPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

/**
 * 설정 → 앱 언어 카드를 눌렀을 때의 화면.
 *
 * 1.1.0 에서는 언어 목록의 배경색을 칠할 때 투명 색(0)을 색 리소스 ID 로 넘겨
 * `Resources$NotFoundException: Resource ID #0x0` 로 즉시 크래시했다 (실기기 제보).
 * 여기서는 카드를 실제로 눌러 다이얼로그가 열리고 13개 항목이 그려지는지 확인한다.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SettingsLanguagePickerTest {

    private fun openSettings(): SettingsScreen {
        // 첫 실행 언어 카드가 먼저 뜨지 않게 한다 (테스트는 설정 화면만 본다)
        AppPrefs.get(RuntimeEnvironment.getApplication()).languageOnboarded = true
        val activity = Robolectric.buildActivity(MainActivity::class.java).create().get()
        return SettingsScreen(activity)
    }

    private fun allViews(root: View): List<View> {
        val out = ArrayList<View>()
        fun walk(view: View) {
            out.add(view)
            if (view is ViewGroup) for (index in 0 until view.childCount) walk(view.getChildAt(index))
        }
        walk(root)
        return out
    }

    private fun textsIn(view: View): List<String> =
        allViews(view).filterIsInstance<TextView>().map { it.text?.toString().orEmpty() }

    /** 설정 화면의 '앱 언어' 카드 — 제목 글자를 품은 누를 수 있는 줄 */
    private fun languageCard(screen: SettingsScreen): View {
        val title = screen.view.context.getString(R.string.language_title)
        val card = allViews(screen.view).firstOrNull { view ->
            view is ViewGroup && view.isClickable && title in textsIn(view)
        }
        assertNotNull("설정 화면에서 앱 언어 카드를 찾지 못했습니다", card)
        return card!!
    }

    private fun latestDialog(): AlertDialog {
        val dialog = ShadowDialog.getLatestDialog()
        assertNotNull("언어 고르기 다이얼로그가 열리지 않았습니다", dialog)
        assertTrue("언어 고르기 다이얼로그가 화면에 없습니다", dialog.isShowing)
        assertTrue("언어 고르기 다이얼로그가 AlertDialog 가 아닙니다: $dialog", dialog is AlertDialog)
        return dialog as AlertDialog
    }

    /** 다이얼로그 안의 언어 목록 (세로 LinearLayout) */
    private fun languageList(dialog: AlertDialog): LinearLayout {
        val decor = dialog.window?.decorView
        assertNotNull("다이얼로그 창이 없습니다", decor)
        val scroll = allViews(decor!!).filterIsInstance<ScrollView>().firstOrNull()
        assertNotNull("언어 목록 스크롤이 없습니다", scroll)
        val list = scroll!!.getChildAt(0)
        assertTrue("언어 목록이 세로 상자가 아닙니다: $list", list is LinearLayout)
        return list as LinearLayout
    }

    @Test
    fun `앱 언어 카드를 누르면 크래시 없이 언어 목록이 열린다`() {
        val screen = openSettings()
        languageCard(screen).performClick()

        val list = languageList(latestDialog())
        assertEquals("기기 언어 따르기 + 12개 언어 = 13개", 13, list.childCount)

        val names = (0 until list.childCount).map { index ->
            textsIn(list.getChildAt(index)).first()
        }
        assertEquals(
            listOf(
                "Follow phone language",
                "한국어", "English", "日本語", "中文", "Español", "Português",
                "Français", "Deutsch", "Bahasa Indonesia", "Tiếng Việt", "हिन्दी", "العربية"
            ),
            names
        )
        assertEquals(13, AppLanguage.TAGS.size)

        // 모든 줄을 누를 수 있고, 국기(또는 기기 언어 아이콘)가 함께 그려진다
        (0 until list.childCount).forEach { index ->
            val row = list.getChildAt(index)
            assertTrue("$index 번째 줄을 누를 수 없습니다", row.isClickable)
            assertTrue("$index 번째 줄에 그림이 없습니다", allViews(row).any { it is ImageView })
        }
    }

    @Test
    fun `지금 고른 언어에만 강조 배경과 체크 표시가 붙는다`() {
        val screen = openSettings()
        assertEquals("테스트 시작 시에는 기기 언어 따르기", "", AppLanguage.currentTag())
        languageCard(screen).performClick()

        val list = languageList(latestDialog())
        // 선택된 줄은 국기 + 체크 = 그림 2개, 나머지는 그림 1개
        (0 until list.childCount).forEach { index ->
            val icons = allViews(list.getChildAt(index)).count { it is ImageView }
            if (index == 0) assertEquals("선택된 줄에 체크 표시가 없습니다", 2, icons)
            else assertEquals("선택되지 않은 줄에 체크 표시가 붙었습니다 ($index)", 1, icons)
        }
        // 강조 배경은 색을 칠할 수 있는 그리기 객체여야 한다 (0x0 색 ID 를 넘기면 여기서 터졌다)
        (0 until list.childCount).forEach { index ->
            assertNotNull("$index 번째 줄 배경이 없습니다", list.getChildAt(index).background)
        }
    }

    @Test
    fun `언어 목록을 닫았다 다시 열어도 그대로 뜬다`() {
        val screen = openSettings()
        languageCard(screen).performClick()
        val first = latestDialog()
        assertEquals(13, languageList(first).childCount)

        // 지금 고른 줄(기기 언어 따르기)을 누르면 목록이 닫힌다
        languageList(first).getChildAt(0).performClick()
        assertFalse("줄을 누른 뒤에도 다이얼로그가 남아 있습니다", first.isShowing)

        languageCard(screen).performClick()
        val second = latestDialog()
        assertTrue(second !== first)
        assertEquals(13, languageList(second).childCount)
    }
}
