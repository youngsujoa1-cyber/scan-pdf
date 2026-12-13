package com.youngsu.scanpdf.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.graphics.Insets as CInsets
import androidx.core.view.WindowInsetsCompat
import com.youngsu.scanpdf.R
import com.youngsu.scanpdf.data.AppPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.io.FileOutputStream

/**
 * 상태바·내비게이션 바 겹침 회귀 테스트 (v1.1.4).
 *
 * v1.1.3 까지는 [MainActivity] 가 `hide(navigationBars())` 로 시스템 바를 숨겼다.
 * 그러면 창 인셋이 0 이 되어, 상태바(KT 5:09·배터리)가 홈 히어로 카드의 `시작` 버튼을 덮고
 * 3버튼 내비게이션 바가 하단 탭 바·배너 광고를 가렸다 (사용자 스크린샷 `52780`).
 *
 * 지금은 시스템 바를 숨기지 않고, 콘텐츠 루트([MainActivity.insetsRootForTest])의 패딩으로
 * 상태바·내비게이션 바·컷아웃만큼 비켜 준다. 이 테스트가 그 값을 지킨다:
 *  - 화면(스캔·내 PDF·설정)의 첫 글자는 상태바 아래에서 시작한다
 *  - 하단 탭 바·배너 광고는 내비게이션 바 위에서 끝난다
 *  - 가로 화면 컷아웃은 좌우 패딩으로 비켜 준다
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], qualifiers = "ko-rKR-w360dp-h760dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EdgeToEdgeInsetsTest {

    private val widthPx = 1080
    private val heightPx = 2280

    /** 상태바 24dp (72px @ xxhdpi) */
    private val statusBarPx = 72

    /** 3버튼 내비게이션 바 48dp (144px) */
    private val navBarPx = 144

    // ------------------------------------------------------------ 세로 화면

    @Test
    fun contentRootIsPaddedForStatusAndNavigationBars() {
        val activity = launch()
        val root = activity.insetsRootForTest()

        assertEquals("상태바만큼 위를 비켜야 한다", statusBarPx, root.paddingTop)
        assertEquals("내비게이션 바만큼 아래를 비켜야 한다", navBarPx, root.paddingBottom)
        assertEquals("옆 컷아웃이 없으면 좌우 여백은 0", 0, root.paddingLeft)
        assertEquals("옆 컷아웃이 없으면 좌우 여백은 0", 0, root.paddingRight)
    }

    @Test
    fun systemBarsAreNotHidden() {
        // 바를 숨기면 인셋이 0 으로 보고되어 겹침이 다시 생긴다 (v1.1.3 의 원인)
        val activity = launch()
        @Suppress("DEPRECATION")
        val flags = activity.window.decorView.systemUiVisibility
        assertEquals(
            "상태바를 숨기면 안 된다", 0, flags and View.SYSTEM_UI_FLAG_FULLSCREEN
        )
        assertEquals(
            "내비게이션 바를 숨기면 안 된다", 0, flags and View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
        )
    }

    @Test
    fun homeFirstTextStartsBelowStatusBar() {
        val activity = launch()
        layout(activity)

        val screen = activity.contentAreaForTest().getChildAt(0)
        assertNotNull("탭 화면이 붙어 있어야 한다", screen)
        val first = firstText(screen)
        assertNotNull("홈 화면에 글자가 있어야 한다", first)
        val top = absTop(first!!, activity.insetsRootForTest())
        assertTrue(
            "홈 화면 첫 글자가 상태바(${statusBarPx}px) 아래에서 시작해야 한다 (실제 top=${top}px)",
            top >= statusBarPx
        )
        assertTrue(
            "홈 화면이 내비게이션 바 위에서 끝나야 한다",
            absBottom(screen, activity.window.decorView) <= heightPx - navBarPx
        )
    }

    @Test
    fun heroStartButtonClearsStatusBar() {
        // 스크린샷 52780 에서 상태바('KT 5:09')에 가려지던 파란 `시작` 버튼
        val activity = launch()
        layout(activity)

        val start = findText(activity.insetsRootForTest(), activity.getString(R.string.hero_action))
        assertNotNull("홈 히어로 카드에 시작 버튼 글자가 있어야 한다", start)
        val top = absTop(start!!, activity.insetsRootForTest())
        assertTrue(
            "`시작` 버튼이 상태바(${statusBarPx}px) 아래에 있어야 한다 (실제 top=${top}px)",
            top >= statusBarPx
        )
    }

    @Test
    fun tabBarAndBannerStayAboveNavigationBar() {
        val activity = launch()
        layout(activity)

        val tabBar = activity.tabBarForTest()
        val ad = activity.adContainerForTest()
        val bottomLimit = heightPx - navBarPx

        assertTrue(
            "하단 탭 바는 내비게이션 바 위에서 끝나야 한다 (탭 바 bottom=${absBottom(tabBar, activity.window.decorView)}, 한계=${bottomLimit}px)",
            absBottom(tabBar, activity.window.decorView) <= bottomLimit
        )
        assertTrue(
            "배너 광고 자리도 내비게이션 바 위에서 끝나야 한다",
            absBottom(ad, activity.window.decorView) <= bottomLimit
        )
        // 배너가 없는 테스트 환경에서는 탭 바가 여백 바로 위에 붙는다
        assertEquals(
            "탭 바는 화면 아래 여백 바로 위에 붙는다",
            bottomLimit,
            absBottom(tabBar, activity.window.decorView)
        )
    }

    @Test
    fun everyTabKeepsItsFirstTextBelowStatusBar() {
        val activity = launch()
        for (tab in listOf(R.id.nav_scan, R.id.nav_docs, R.id.nav_settings)) {
            activity.openTab(tab)
            ShadowLooper.idleMainLooper()
            layout(activity)

            val screen = activity.contentAreaForTest().getChildAt(0)
            assertNotNull("탭 화면이 붙어 있어야 한다 (tab=$tab)", screen)
            val first = firstText(screen)
            assertNotNull("탭 화면에 글자가 있어야 한다 (tab=$tab)", first)
            val top = absTop(first!!, activity.insetsRootForTest())
            assertTrue(
                "탭 $tab 의 첫 글자가 상태바(${statusBarPx}px) 아래에서 시작해야 한다 (실제 top=${top}px)",
                top >= statusBarPx
            )
            assertTrue(
                "탭 $tab 의 화면이 내비게이션 바 위에서 끝나야 한다",
                absBottom(screen, activity.window.decorView) <= heightPx - navBarPx
            )
        }
    }

    // ------------------------------------------------------- 가로 + 컷아웃

    @Test
    fun landscapeCutoutPadsLeftAndRight() {
        val activity = launch(
            systemBars = CInsets.of(66, 0, 66, 96),
            cutout = CInsets.of(66, 0, 66, 0),
            width = 2280,
            height = 1080
        )
        val root = activity.insetsRootForTest()

        assertEquals("가로 컷아웃만큼 왼쪽을 비켜야 한다", 66, root.paddingLeft)
        assertEquals("가로 컷아웃만큼 오른쪽을 비켜야 한다", 66, root.paddingRight)
        assertEquals("가로에서는 상태바가 위를 덮지 않는다", 0, root.paddingTop)
        assertEquals("제스처 내비게이션 높이만큼 아래를 비켜야 한다", 96, root.paddingBottom)
    }

    // ------------------------------------------------------------ 스크린샷

    /** 눈으로 확인할 그림 — 상태바·내비게이션 바 자리를 빨간 띠로 칠해 겹침을 보이게 한다 */
    @Test
    fun captureAllScreensWithSystemBarGuides() {
        val activity = launch()
        val dir = File("build/screenshots").apply { mkdirs() }

        val tabs = linkedMapOf(
            R.id.nav_scan to "scan",
            R.id.nav_docs to "docs",
            R.id.nav_settings to "settings"
        )
        for ((id, name) in tabs) {
            activity.openTab(id)
            ShadowLooper.idleMainLooper()
            layout(activity)
            val c = activity.contentAreaForTest()
            val t = activity.tabBarForTest()
            val ad = activity.adContainerForTest()
            val decor = activity.window.decorView
            println(
                "GEOM $name content=${absTop(c, decor)}-${absBottom(c, decor)} " +
                    "tab=${absTop(t, decor)}-${absBottom(t, decor)} " +
                    "ad=${absTop(ad, decor)}-${absBottom(ad, decor)} vis=${ad.visibility}"
            )
            save(activity, File(dir, "v114-$name.png"))
        }
    }

    private fun save(activity: MainActivity, file: File, width: Int = widthPx, height: Int = heightPx) {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.BLACK)
        activity.window.decorView.draw(canvas)
        // 상태바·내비게이션 바 자리 (반투명 빨강) — 이 띠 안에 앱 글자가 들어오면 겹칩
        val paint = android.graphics.Paint().apply { color = 0x55FF3B30 }
        canvas.drawRect(0f, 0f, width.toFloat(), statusBarPx.toFloat(), paint)
        canvas.drawRect(0f, (height - navBarPx).toFloat(), width.toFloat(), height.toFloat(), paint)
        FileOutputStream(file).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        println("screenshot: ${file.absolutePath} (${file.length()} bytes)")
        assertTrue(file.length() > 0)
    }

    // ---------------------------------------------------------------- 도움

    private fun launch(
        systemBars: CInsets = CInsets.of(0, statusBarPx, 0, navBarPx),
        cutout: CInsets? = null,
        width: Int = widthPx,
        height: Int = heightPx
    ): MainActivity {
        // 첫 실행 언어 카드(다이얼로그)가 화면을 가리지 않게 한다
        AppPrefs.get(RuntimeEnvironment.getApplication()).languageOnboarded = true
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        ShadowLooper.idleMainLooper()

        val builder = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.systemBars(), systemBars)
        if (cutout != null) builder.setInsets(WindowInsetsCompat.Type.displayCutout(), cutout)
        activity.window.decorView.dispatchApplyWindowInsets(builder.build().toWindowInsets()!!)
        ShadowLooper.idleMainLooper()

        layout(activity, width, height)
        return activity
    }

    private fun layout(activity: MainActivity, width: Int = widthPx, height: Int = heightPx) {
        val decor = activity.window.decorView
        repeat(3) {
            decor.measure(
                View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY)
            )
            decor.layout(0, 0, width, height)
            ShadowLooper.idleMainLooper()
        }
    }

    private fun absTop(view: View, root: View): Int {
        var y = 0
        var cur: View? = view
        while (cur != null && cur !== root) {
            y += cur.top
            cur = cur.parent as? View
        }
        return y
    }

    private fun absBottom(view: View, root: View): Int = absTop(view, root) + view.height

    private fun firstText(root: View): TextView? {
        if (root is TextView && root.visibility == View.VISIBLE && root.text.isNotEmpty()) return root
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                val child = root.getChildAt(i)
                if (child.visibility == View.GONE) continue
                firstText(child)?.let { return it }
            }
        }
        return null
    }

    private fun findText(root: View, text: String): TextView? {
        if (root is TextView && root.text.toString() == text) return root
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                findText(root.getChildAt(i), text)?.let { return it }
            }
        }
        return null
    }
}
