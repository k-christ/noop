package com.noop.ui

import com.noop.R
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.ui.graphics.vector.ImageVector

// MARK: - AppChangelog (ported byte-for-byte from Strand/System/AppChangelog.swift)
//
// Single source of truth for the in-app "What's New" sheet and the expectation-setting
// copy used in onboarding. Mirrored from the macOS `AppChangelog` enum so every surface
// — macOS, Android, the repo CHANGELOG.md — tells the exact same story.
//
// Icon mapping (SF Symbol → Material, all verified to resolve in material-icons-extended):
//   flask           → Icons.Outlined.Science        (independent / experimental)
//   checkmark.seal  → Icons.Outlined.VerifiedUser   (the supported path)
//   hourglass       → Icons.Outlined.HourglassEmpty (scores build over time)
//   lock.shield     → Icons.Outlined.Shield         (everything stays on-device)

object AppChangelog {

    /**
     * Bump this when you add a release below. The "What's New" sheet shows automatically when the
     * stored last-seen version is behind this. (Decoupled from the bundle version on purpose.)
     */
    const val CURRENT_VERSION = "1.5.0"

    data class Release(
        val version: String,
        val title: String,
        val date: String,
        val items: List<String>,
    )

    /** Newest first. */
    val releases: List<Release> = listOf(
        Release(
            version = "1.5.0",
            title = uiString(R.string.l10n_app_changelog_home_screen_widgets_that_follow_you_e98714ab),
            date = "December 2026",
            items = listOf(
                "**Appearance that follows the app.** Score, heart-rate and stress widgets now honour Light, Dark and System. With System selected they update when your phone switches, and the error card uses the same palette instead of black.",
                "**Heart rate from your history.** The heart-rate widget fills in from banked data every fifteen minutes and as soon as it is placed, merging stored history with live samples across the three-hour trace. When the live link is quiet, the latest banked reading stays visible, dimmed with the time it was measured, until it leaves the window.",
                "**No heart rate yet.** A newly placed heart-rate widget now says so instead of showing an empty dash.",
                "**Roomier score cards.** The standard score widget is a 4x2 card with heart rate, strap battery and status; the compact widget is a 3x1 card with just Rest, Charge and Effort. Labels stay on one line and secondary detail hides when a card is resized small.",
                "**One chart family.** Heart rate and stress share the same header, stat chip, footer, responsive hiding and layout decisions, so both chart cards behave alike at any size.",
                "**Clear descriptions.** Widget-picker descriptions now match the new footprints and empty states in every shipped language.",
            ),
        ),
        Release(
            version = "1.4.0",
            title = uiString(R.string.l10n_app_changelog_home_screen_scores_that_fill_in_b7682040),
            date = "December 2026",
            items = listOf(
                "**Scores without a recovery score.** Rest and Effort now appear on the home-screen widgets even when no recovery score exists.",
                "**Widgets that keep up.** Score widgets refresh in the background every fifteen minutes and fill in as soon as they are placed.",
                "**A clear empty state.** A widget with no scores yet says so once instead of showing three dashes.",
                "**Correct German labels.** The German widget now reads Schlaf, Erholung and Belastung.",
                "**Widget diagnostics.** The Test Centre export now shows the stored widget snapshot, the resolved scores with their source days, and how many score widgets are placed.",
            ),
        ),
        Release(
            version = "1.3.0",
            title = uiString(R.string.l10n_app_changelog_widgets_in_the_app_s_language_c0dea144),
            date = "December 2026",
            items = listOf(
                "**Widgets that match the app.** Home-screen widgets now use the same palette, hairline frame, mono numbers and square segmented meters as the screens.",
                "**One source of colour.** Widget colours come from the app's design tokens, so a theme or accent change cannot leave them on yesterday's palette.",
                "**Your accent, everywhere.** Score meters and the heart-rate and stress traces follow the accent preset.",
                "**No emoji.** The heart, bolt, mood faces and check marks are replaced by the app's own vector icons and square meters.",
                "**Mood check-ins as levels.** The five faces are now a five-step square level meter, in the button and in the collapsed row.",
            ),
        ),
        Release(
            version = "1.2.1",
            title = uiString(R.string.l10n_app_changelog_widgets_and_settings_that_keep_up_18de8c44),
            date = "December 2026",
            items = listOf(
                "**Widgets follow your accent.** Changing the accent preset or Light/Dark now refreshes the home-screen widgets immediately instead of waiting for the next data sync.",
                "**Settings keep their place.** The open Settings page and its search field survive rotation, and so does the search on the More page.",
                "**No empty detail page.** More from today only appears when the Today detail page actually has something to show.",
            ),
        ),
        Release(
            version = "1.2.0",
            title = uiString(R.string.l10n_app_changelog_a_simpler_map_of_the_app_6cf8b391),
            date = "December 2026",
            items = listOf(
                "**A More page you can search.** Four groups (Body, Insights, Data, App) and a search field; developer tools stay hidden until you turn on Developer mode in Settings → About.",
                "**Health and Insights have hubs.** Health gathers the monitor, vitals, heart rhythm and hydration. Insights gathers What Moves You, Explore, Compare and Behaviour effects.",
                "**Today, split in two.** The dashboard keeps the scores, the synthesis and your key metrics; More from today opens a detail page with workouts, heart rate, recovery vitals, your cards, cycle, journal and added cards.",
                "**One place to customize Today.** Arrange, Your Cards, Key Metrics and Added Cards are four panes of one sheet, opened on the pane matching what you tapped.",
                "**Settings that fit on one screen.** A searchable index with one page per group: Profile, Appearance, Units, Strap, Charge, Health & Wellness, Data, Advanced and About.",
                "**Plain names.** Intelligence is now Scores explained, Rhythm is Heart rhythm, Your Data Fused is Metric sources, and Coupled view is Day overview.",
                "**A shorter start.** Expectations moved into What poop does, and notifications plus appearance now share one onboarding page.",
            ),
        ),
        Release(
            version = "1.1.0",
            title = uiString(R.string.l10n_app_changelog_a_hard_edged_new_look_in_2d0fba61),
            date = "December 2026",
            items = listOf(
                "**Industrial Monochrome.** Every screen is rebuilt on hard edges, hairline borders and a single accent colour. The circular gauges are gone: a hero score is a large number over a square segmented meter.",
                "**Light, Dark or System.** Choose System and poop follows your phone; choose Light or Dark and it stays there.",
                "**Four accent presets.** Signal Orange, Cobalt, Teal and Violet. Signals follow your accent; everything else stays monochrome.",
                "**IBM Plex, bundled.** IBM Plex Sans for text and IBM Plex Mono for numbers and labels, shipped inside the app.",
                "**Squared controls.** Switches, checkboxes, sliders, buttons, dialogs, menus, sheets, text fields and icon buttons all have square corners now.",
                "**A body clock you can read.** The Sleep body-clock dial is a 24-hour timeline with reference and actual lanes.",
                "**Widgets follow.** Home-screen widgets use the same monochrome palette, your accent and your appearance choice.",
            ),
        ),
        Release(
            version = "1.0.0",
            title = "Android-only, WHOOP-only",
            date = "December 2026",
            items = listOf(
                "**Android only.** This fork drops the Apple apps and keeps the WHOOP companion for Android.",
                "**WHOOP only.** WHOOP 4.0 and 5.0/MG are the only supported straps; the other device and import paths are gone.",
                "**Your data stays on the phone.** WHOOP CSV import/export is the only import left, next to the manual journal, lifting, hydration, caffeine and mood logs.",
            ),
        ),
    )

    data class Expectation(
        val icon: ImageVector,
        val title: String,
        val body: String,
    )

    val expectations: List<Expectation> = listOf(
        Expectation(
            icon = Icons.Outlined.Science,
            title = uiString(R.string.l10n_app_changelog_independent_and_experimental_f9b65317),
            body = uiString(R.string.onboarding_expectation_independent_body),
        ),
        Expectation(
            icon = Icons.Outlined.VerifiedUser,
            title = uiString(R.string.l10n_app_changelog_whoop_4_0_is_the_supported_16893d9d),
            body = uiString(R.string.onboarding_expectation_whoop_support_body),
        ),
        Expectation(
            icon = Icons.Outlined.HourglassEmpty,
            title = uiString(R.string.l10n_app_changelog_your_scores_build_over_a_few_41388c54),
            body = uiString(R.string.onboarding_expectation_scores_body),
        ),
        Expectation(
            icon = Icons.Outlined.Shield,
            title = uiString(R.string.l10n_app_changelog_everything_stays_on_your_device_575125e9),
            body = uiString(R.string.onboarding_expectation_local_body),
        ),
    )
}
