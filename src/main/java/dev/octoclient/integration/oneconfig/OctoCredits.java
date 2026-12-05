package dev.octoclient.integration.oneconfig;

import org.polyfrost.oneconfig.api.ui.v1.page.OneConfigPages;

/**
 * Registers OctoClient's own Credits page in the OneConfig sidebar.
 *
 * <p>OneConfig's built-in Credits screen is compiled from private, hard-coded Polyfrost data
 * ({@code internal.ui.screens.CreditsKt} plus {@code TranslationCredits}) and exposes no API to
 * contribute entries, so the client supplies its own page instead of rewriting OneConfig
 * internals.</p>
 */
public final class OctoCredits {
    private static boolean installed;

    private OctoCredits() {
    }

    /** Registers the page once; safe to call repeatedly and never throws. */
    public static synchronized void install() {
        if (installed) {
            return;
        }
        installed = true;
        try {
            OneConfigPages.registerIfAbsent(CreditsPageKt.octoCreditsPage());
            System.out.println("[OctoClient] OctoClient credits page registered");
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not register the OctoClient credits page: " + t);
        }
    }
}
