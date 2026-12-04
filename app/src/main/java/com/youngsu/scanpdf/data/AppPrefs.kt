package com.youngsu.scanpdf.data

import android.content.Context
import com.youngsu.scanpdf.pdf.PdfQuality

/** 앱 설정 — PDF 화질과 첫 실행 언어 선택 완료 여부 */
class AppPrefs private constructor(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("scan_pdf_prefs", Context.MODE_PRIVATE)

    var quality: PdfQuality
        get() = PdfQuality.fromId(prefs.getString(KEY_QUALITY, null))
        set(value) = prefs.edit().putString(KEY_QUALITY, value.name).apply()

    /** 첫 실행 언어 선택을 마쳤는지 — false 면 앱을 열 때 언어 카드가 먼저 뜬다 */
    var languageOnboarded: Boolean
        get() = prefs.getBoolean(KEY_LANGUAGE_ONBOARDED, false)
        set(value) = prefs.edit().putBoolean(KEY_LANGUAGE_ONBOARDED, value).apply()

    /** 인앱 리뷰(별점 팝업)를 마지막으로 요청한 versionCode — 버전마다 한 번만 조용히 묻는다 (v1.1.2) */
    var reviewAskedVersion: Int
        get() = prefs.getInt(KEY_REVIEW_ASKED_VERSION, 0)
        set(value) = prefs.edit().putInt(KEY_REVIEW_ASKED_VERSION, value).apply()

    companion object {
        private const val KEY_QUALITY = "pdf_quality"
        private const val KEY_LANGUAGE_ONBOARDED = "language_onboarded"
        private const val KEY_REVIEW_ASKED_VERSION = "review_asked_version"
        @Volatile private var instance: AppPrefs? = null

        fun get(context: Context): AppPrefs =
            instance ?: synchronized(this) {
                instance ?: AppPrefs(context).also { instance = it }
            }
    }
}
