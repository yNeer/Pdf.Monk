package com.example

import com.example.data.storage.MonkExternalStorageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MonkExternalStorageManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun maintainRecentAndTrash_movesOlderThan30DaysToTrash_andDeletesAfter10Days() {
        val recentDir = tempFolder.newFolder("recent")
        val trashDir = tempFolder.newFolder("trash")
        val now = 1_800_000_000_000L
        val dayMs = 24L * 60L * 60L * 1000L

        val freshRecent = File(recentDir, "fresh.pdf").apply {
            writeText("fresh")
            setLastModified(now - 5L * dayMs)
        }
        val expiredRecent = File(recentDir, "expired.pdf").apply {
            writeText("expired")
            setLastModified(now - 31L * dayMs)
        }
        val freshTrash = File(trashDir, "keep_in_trash.pdf").apply {
            writeText("keep")
            setLastModified(now - 4L * dayMs)
        }
        val expiredTrash = File(trashDir, "delete_me.pdf").apply {
            writeText("bye")
            setLastModified(now - 11L * dayMs)
        }

        val (moved, purged) = MonkExternalStorageManager.maintainRecentAndTrash(recentDir, trashDir, now)

        assertEquals(1, moved)
        assertEquals(1, purged)
        assertTrue(freshRecent.exists())
        assertFalse(expiredRecent.exists())
        assertTrue(File(trashDir, "expired.pdf").exists())
        assertEquals(now, File(trashDir, "expired.pdf").lastModified())
        assertTrue(freshTrash.exists())
        assertFalse(expiredTrash.exists())
    }
}
