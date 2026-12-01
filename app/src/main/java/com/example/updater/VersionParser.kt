package com.example.updater

/**
 * Parses semantic version tags (e.g. "v1.5.0", "1.0.1") into integer versionCodes
 * using the formula: major * 10000 + minor * 100 + patch.
 */
object VersionParser {

    private val SEMVER_TAG_REGEX = Regex("^[vV]?(\\d+)\\.(\\d+)\\.(\\d+)(?:[-+].*)?$")

    fun tagToVersionCode(tag: String): Int? {
        val match = SEMVER_TAG_REGEX.matchEntire(tag.trim()) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: return null
        val patch = match.groupValues[3].toIntOrNull() ?: return null
        if (major < 0 || minor !in 0..99 || patch !in 0..99) return null
        return major * 10_000 + minor * 100 + patch
    }

    /**
     * Returns true when [remoteTag] represents a strictly higher versionCode than
     * [installedVersionCode], allowing direct jumps across any number of intermediate versions.
     */
    fun isNewerVersion(remoteTag: String, installedVersionCode: Int): Boolean {
        val remoteCode = tagToVersionCode(remoteTag) ?: return false
        return remoteCode > installedVersionCode
    }
}
