package com.youngsu.scanpdf.review

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 인앱 리뷰를 물어도 되는 순간의 규칙 (v1.1.2).
 *
 * 별점 팝업은 같은 버전에서 한 번만, 앱을 실제로 써 봤을 때(문서 1개 이상)만 묻는다.
 */
class ReviewPromptTest {

    @Test
    fun asksOncePerVersionAfterFirstDocument() {
        assertTrue(
            ReviewPrompt.shouldAsk(
                askedVersion = 0,
                currentVersion = 8,
                documentCount = 1,
                onboarded = true
            )
        )
        // 같은 버전에서는 두 번 묻지 않는다
        assertFalse(
            ReviewPrompt.shouldAsk(
                askedVersion = 8,
                currentVersion = 8,
                documentCount = 3,
                onboarded = true
            )
        )
        // 다음 버전에서는 다시 한 번
        assertTrue(
            ReviewPrompt.shouldAsk(
                askedVersion = 8,
                currentVersion = 9,
                documentCount = 1,
                onboarded = true
            )
        )
    }

    @Test
    fun staysQuietBeforeOnboardingOrWithoutDocuments() {
        assertFalse(
            ReviewPrompt.shouldAsk(
                askedVersion = 0,
                currentVersion = 8,
                documentCount = 1,
                onboarded = false
            )
        )
        assertFalse(
            ReviewPrompt.shouldAsk(
                askedVersion = 0,
                currentVersion = 8,
                documentCount = 0,
                onboarded = true
            )
        )
        // 잘못된 버전 값으로는 묻지 않는다
        assertFalse(
            ReviewPrompt.shouldAsk(
                askedVersion = 0,
                currentVersion = 0,
                documentCount = 2,
                onboarded = true
            )
        )
    }
}
