package com.example

/**
 * Central app configuration constants.
 *
 * Fill in [UPDATE_REPO] when your GitHub repository is ready and customize [FEEDBACK_EMAIL]
 * for your support inbox — no other files need to be changed.
 */
object AppConfig {
    /**
     * GitHub repository for checking and downloading app updates, in "owner/repo" format.
     * Example: "samfoundsus/calculator"
     *
     * Leave empty ("") until the repository exists. When empty, auto-check and the
     * "Check for updates" button remain safely inactive and display "Updates aren't set up yet".
     */
    const val UPDATE_REPO: String = "samfoundsus/Calculator-"

    /**
     * Destination email address opened by the "Send feedback" row in Settings.
     */
    const val FEEDBACK_EMAIL: String = "aryaveer0verma@gmail.com"
}
