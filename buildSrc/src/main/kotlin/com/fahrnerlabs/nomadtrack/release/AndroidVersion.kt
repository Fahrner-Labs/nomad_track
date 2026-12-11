package com.fahrnerlabs.nomadtrack.release

/**
 * The version a NomadTrack Android release tag denotes.
 *
 * Modelled on DiveHub ADR 0077 D4/D5: the tag `android-vX.Y.Z` names a final
 * release, `android-vX.Y.Z-rcN` a release candidate. The version is never read
 * from a field in the repository; the tag is the single source of truth.
 */
data class AndroidRelease(
    val tag: String,
    val versionName: String,
    val versionCode: Int,
    val prerelease: Boolean,
)

/**
 * Parses Android release tags and derives the `versionName` / `versionCode` the
 * APK and AAB report.
 *
 * Grammar: `^android-v[0-9]+\.[0-9]+\.[0-9]+(-rc[1-9][0-9]*)?$`.
 * Formula: `major*100000 + minor*1000 + patch*10 + (rc ? rcN : 9)`.
 *
 * The final release's sentinel `9` is above every rc (`rc1`..`rc8`), so rc ->
 * final always raises the code. Each component keeps a fixed number of decimal
 * digits (`minor <= 99`, `patch <= 9`, `rc <= 8`), which is what makes that
 * arithmetic monotonic; a tag outside those bounds is rejected rather than
 * silently colliding.
 */
object AndroidVersion {
    /** Version reported by a local build that is not derived from a release tag. */
    const val DEV_VERSION_NAME = "0.1.0-dev"

    /** Version code reported by a local build that is not derived from a release tag. */
    const val DEV_VERSION_CODE = 1

    private val TAG_GRAMMAR = Regex("""^android-v([0-9]+)\.([0-9]+)\.([0-9]+)(?:-rc([1-9][0-9]*))?$""")

    /**
     * Parses [tag], or throws [IllegalArgumentException] when it is not an
     * Android release tag or its components cannot be encoded monotonically.
     */
    fun parseTag(tag: String): AndroidRelease {
        val match = TAG_GRAMMAR.matchEntire(tag)
            ?: throw IllegalArgumentException(
                "'$tag' is not an Android release tag of the form android-vX.Y.Z or android-vX.Y.Z-rcN",
            )
        val major = match.groupValues[1].toInt()
        val minor = match.groupValues[2].toInt()
        val patch = match.groupValues[3].toInt()
        val rc = match.groupValues[4].takeIf(String::isNotEmpty)?.toInt()
        return AndroidRelease(
            tag = tag,
            versionName = tag.removePrefix("android-v"),
            versionCode = versionCode(major, minor, patch, rc),
            prerelease = rc != null,
        )
    }

    /** The versionCode formula, including the component bounds that keep it monotonic. */
    fun versionCode(major: Int, minor: Int, patch: Int, rc: Int?): Int {
        require(minor <= 99) { "minor must be <= 99 (versionCode formula, ADR 0077 D5)" }
        require(patch <= 9) { "patch must be <= 9 (versionCode formula, ADR 0077 D5)" }
        require(rc == null || rc in 1..8) { "rc must be between 1 and 8 (9 is the final-release sentinel)" }
        return major * 100_000 + minor * 1_000 + patch * 10 + (rc ?: 9)
    }
}
