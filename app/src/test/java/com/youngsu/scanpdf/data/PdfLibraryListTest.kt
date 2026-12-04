package com.youngsu.scanpdf.data

import com.youngsu.scanpdf.pdf.PdfEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/**
 * 보관함 목록 (v1.1.2 안정화).
 *
 * - 대문자 `.PDF` 로 들어온 파일도 표시 이름에서 확장자가 빠진다.
 * - 읽을 수 없는 파일(깨졌거나 다른 앱이 지운 파일)이 섞여도 목록은 비지 않고 나머지를 보여 준다.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PdfLibraryListTest {

    private fun libraryWith(vararg names: String): Pair<PdfLibrary, List<File>> {
        val context = RuntimeEnvironment.getApplication()
        val library = PdfLibrary(context)
        library.directory.listFiles()?.forEach { it.delete() }
        val files = names.map { name ->
            File(library.directory, name).apply { writeBytes(ByteArray(16) { 1 }) }
        }
        return library to files
    }

    @Test
    fun upperCaseExtensionIsTrimmedFromDisplayName() {
        val (library, files) = libraryWith("영수증.PDF")
        val item = library.item(files[0])
        assertEquals("영수증", item.name)
    }

    @Test
    fun listKeepsEveryReadablePdfAndSortsNewestFirst() {
        val context = RuntimeEnvironment.getApplication()
        val library = PdfLibrary(context)
        library.directory.listFiles()?.forEach { it.delete() }
        val old = File(library.directory, "old.pdf").apply { writeBytes(ByteArray(8)) }
        val fresh = File(library.directory, "fresh.pdf").apply { writeBytes(ByteArray(8)) }
        old.setLastModified(1_000_000_000_000L)
        fresh.setLastModified(1_700_000_000_000L)

        val items = library.list()

        // 열 수 없는 가짜 PDF 라도 목록에서 사라지지 않는다 (페이지 수만 0)
        assertEquals(listOf("fresh", "old"), items.map { it.name })
        assertEquals(0, items.first().pages)
    }

    @Test
    fun pageCountOfBrokenFileIsZeroNotCrash() {
        val (library, files) = libraryWith("broken.pdf")
        assertEquals(0, PdfEngine.pageCount(files[0]))
        assertTrue(library.list().isNotEmpty())
    }
}
