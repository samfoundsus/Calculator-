package com.example

import com.example.math.ExpressionFormatter
import com.example.updater.GitHubReleaseClient
import com.example.updater.VersionParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterAndCursorTest {

    @Test
    fun versionParserConvertsTagsUsingMajorMinorPatchFormula() {
        assertEquals(10000, VersionParser.tagToVersionCode("v1.0.0"))
        assertEquals(10001, VersionParser.tagToVersionCode("v1.0.1"))
        assertEquals(10500, VersionParser.tagToVersionCode("v1.5.0"))
        assertEquals(20304, VersionParser.tagToVersionCode("2.3.4"))
        assertEquals(10203, VersionParser.tagToVersionCode("V1.2.3-rc1"))
        assertNull(VersionParser.tagToVersionCode("invalid"))
        assertNull(VersionParser.tagToVersionCode("v1.100.0"))
    }

    @Test
    fun olderVersionsJumpDirectlyToLatestRelease() {
        assertTrue(VersionParser.isNewerVersion("v1.5.0", installedVersionCode = 10000))
        assertTrue(VersionParser.isNewerVersion("v1.5.0", installedVersionCode = 10001))
        assertFalse(VersionParser.isNewerVersion("v1.0.1", installedVersionCode = 10001))
        assertFalse(VersionParser.isNewerVersion("v1.0.0", installedVersionCode = 10001))
    }

    @Test
    fun trustedDownloadUrlValidationEnforcesHttpsAndGitHubHosts() {
        assertTrue(
            GitHubReleaseClient.isTrustedHttpsUrl(
                "https://github.com/samfoundsus/calculator/releases/download/v1.5.0/app-release.apk"
            )
        )
        assertTrue(
            GitHubReleaseClient.isTrustedHttpsUrl(
                "https://objects.githubusercontent.com/github-production-release-asset/app.apk"
            )
        )
        assertFalse(
            GitHubReleaseClient.isTrustedHttpsUrl(
                "http://github.com/samfoundsus/calculator/releases/download/v1.5.0/app.apk"
            )
        )
        assertFalse(
            GitHubReleaseClient.isTrustedHttpsUrl(
                "https://evil.example.com/app.apk"
            )
        )
    }

    @Test
    fun cursorIndexMappingHandlesThousandsCommasAccurately() {
        val raw = "12345+6789"
        // Formatted: "12,345+6,789"
        assertEquals("12,345+6,789", ExpressionFormatter.formatExpressionForDisplay(raw))
        assertEquals(0, ExpressionFormatter.rawToFormattedIndex(raw, 0))
        assertEquals(2, ExpressionFormatter.rawToFormattedIndex(raw, 2))   // 12|,345+6,789
        assertEquals(4, ExpressionFormatter.rawToFormattedIndex(raw, 3))   // 12,3|45+6,789
        assertEquals(6, ExpressionFormatter.rawToFormattedIndex(raw, 5))   // 12,345|+6,789
        assertEquals(12, ExpressionFormatter.rawToFormattedIndex(raw, 10)) // 12,345+6,789|

        // Round-trip formatted -> raw
        assertEquals(0, ExpressionFormatter.formattedToRawIndex(raw, 0))
        assertEquals(2, ExpressionFormatter.formattedToRawIndex(raw, 2))
        assertEquals(2, ExpressionFormatter.formattedToRawIndex(raw, 3)) // tapping right of comma
        assertEquals(3, ExpressionFormatter.formattedToRawIndex(raw, 4))
        assertEquals(10, ExpressionFormatter.formattedToRawIndex(raw, 12))
    }

    @Test
    fun cursorSnapsOutsideAtomicFunctionTokens() {
        val raw = "2+sin(30)"
        // "sin(" starts at 2 and ends at 6 (after '(')
        assertEquals(2, ExpressionFormatter.snapCursorOutsideAtomicTokens(raw, 2))
        assertEquals(2, ExpressionFormatter.snapCursorOutsideAtomicTokens(raw, 3)) // 's|in(' -> snaps to '|sin('
        assertEquals(6, ExpressionFormatter.snapCursorOutsideAtomicTokens(raw, 4)) // 'si|n(' -> snaps to 'sin(|'
        assertEquals(6, ExpressionFormatter.snapCursorOutsideAtomicTokens(raw, 5)) // 'sin|(' -> snaps to 'sin(|'
        assertEquals(6, ExpressionFormatter.snapCursorOutsideAtomicTokens(raw, 6))
        assertEquals(7, ExpressionFormatter.snapCursorOutsideAtomicTokens(raw, 7)) // inside '3|0' stays
    }
}
