package com.umutk.pulse.features

import java.io.File
import java.nio.file.Files
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExplorerArchiveTest {
    @Test
    fun selected_archives_extract_into_separate_folders_and_keep_sources_by_default() {
        val root = Files.createTempDirectory("pulse-archives").toFile()
        try {
            val first = zip(root, "first.zip", "inside.txt", "one")
            val second = zip(root, "second.zip", "inside.txt", "two")

            archiveExtractEach(listOf(first, second))

            assertEquals("one", File(root, "first/inside.txt").readText())
            assertEquals("two", File(root, "second/inside.txt").readText())
            assertTrue(first.exists())
            assertTrue(second.exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun source_is_deleted_only_when_requested_and_extraction_succeeds() {
        val root = Files.createTempDirectory("pulse-archive-delete").toFile()
        try {
            val good = zip(root, "good.zip", "inside.txt", "content")
            archiveExtractEach(listOf(good), deletePolicy = ArchiveDeletePolicy.EACH_SUCCESS)
            assertFalse(good.exists())
            assertEquals("content", File(root, "good/inside.txt").readText())

            val broken = File(root, "broken.zip").apply { writeText("not a zip") }
            archiveExtractEach(listOf(broken), deletePolicy = ArchiveDeletePolicy.EACH_SUCCESS)
            assertTrue(broken.exists())
        } finally {
            root.deleteRecursively()
        }
    }

    private fun zip(dir: File, name: String, entry: String, contents: String): File =
        File(dir, name).also { file ->
            ZipOutputStream(file.outputStream()).use { zip ->
                zip.putNextEntry(ZipEntry(entry))
                zip.write(contents.toByteArray())
                zip.closeEntry()
            }
        }
}
