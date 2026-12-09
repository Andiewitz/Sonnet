package com.example

import com.example.presentation.screen.settings.ROUTE_PATCH_NOTES
import com.example.presentation.screen.settings.ReleaseNotesCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseNotesAndPatchNotesTest {

    private val semverPattern = Regex("^(\\d+)\\.(\\d+)\\.(\\d+)$")

    private fun parseSemver(version: String): Triple<Int, Int, Int> {
        val match = semverPattern.matchEntire(version)
            ?: throw AssertionError("Invalid MAJOR.MINOR.PATCH version: $version")
        return Triple(
            match.groupValues[1].toInt(),
            match.groupValues[2].toInt(),
            match.groupValues[3].toInt()
        )
    }

    @Test
    fun `release catalog follows MAJOR_MINOR_PATCH convention with non-empty entries`() {
        val releases = ReleaseNotesCatalog.releases
        assertTrue("Expected at least 1.0.1 and 1.0.0 entries", releases.size >= 2)

        val seenVersions = mutableSetOf<String>()
        releases.forEach { release ->
            assertTrue("Invalid version format: ${release.version}", semverPattern.matches(release.version))
            assertTrue("Duplicate version entry: ${release.version}", seenVersions.add(release.version))
            assertTrue("Release ${release.version} must have a date", release.date.isNotBlank())
            assertTrue("Release ${release.version} must include changes", release.changes.isNotEmpty())
            release.changes.forEach { change ->
                assertTrue("Change item must not be blank", change.isNotBlank())
            }
        }
    }

    @Test
    fun `release catalog is ordered strictly newest-first and matches BuildConfig version`() {
        val releases = ReleaseNotesCatalog.releases
        assertEquals("1.2.0", releases.first().version)
        assertEquals(BuildConfig.VERSION_NAME, releases.first().version)
        assertEquals(1, releases.count { it.isCurrent })
        assertTrue(releases.first().isCurrent)

        for (i in 0 until releases.lastIndex) {
            val newer = parseSemver(releases[i].version)
            val older = parseSemver(releases[i + 1].version)
            val cmp = compareValuesBy(newer, older, { it.first }, { it.second }, { it.third })
            assertTrue(
                "Expected ${releases[i].version} > ${releases[i + 1].version}",
                cmp > 0
            )
        }
    }

    @Test
    fun `patch notes route constant is valid and contains both initial releases`() {
        assertEquals("patch_notes", ROUTE_PATCH_NOTES)
        val versions = ReleaseNotesCatalog.releases.map { it.version }
        assertTrue(versions.containsAll(listOf("1.2.0", "1.1.1", "1.1.0", "1.0.1", "1.0.0")))
    }
}
