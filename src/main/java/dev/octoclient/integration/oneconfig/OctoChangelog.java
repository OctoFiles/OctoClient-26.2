package dev.octoclient.integration.oneconfig;

import dev.octoclient.OctoClient;
import org.polyfrost.oneconfig.api.ui.v1.ChangelogSource;
import org.polyfrost.oneconfig.api.ui.v1.ChangelogSources;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

/**
 * Points OneConfig's Changelog page at OctoClient's own release notes.
 *
 * <p>The page reads whatever source {@link ChangelogSources#active()} returns (the most recently
 * registered one) and falls back to OneConfig's bundled {@code assets/oneconfig/CHANGELOG.md}
 * otherwise. Registering our source replaces that bundled text with the changelog shipped in
 * {@code assets/octoclient/CHANGELOG.md}, so the page lists OctoClient releases instead of
 * OneConfig's.</p>
 */
public final class OctoChangelog {
    /** Keep-a-Changelog markdown bundled with the mod. */
    private static final String RESOURCE = "assets/octoclient/CHANGELOG.md";

    private static ChangelogSource source;
    private static boolean installed;

    private OctoChangelog() {
    }

    /** Registers the source once; safe to call repeatedly and never throws. */
    public static synchronized void install() {
        if (installed) {
            return;
        }
        installed = true;
        try {
            ChangelogSources.register(source());
            System.out.println("[OctoClient] OctoClient changelog registered for OneConfig's Changelog page");
        } catch (Throwable t) {
            System.err.println("[OctoClient] could not register the OctoClient changelog: " + t);
        }
    }

    private static ChangelogSource source() {
        if (source == null) {
            source = new ChangelogSource() {
                @Override
                public CompletableFuture<String> load() {
                    return CompletableFuture.supplyAsync(OctoChangelog::read);
                }

                /** Marks the running build's release in OneConfig's version list. */
                @Override
                public String installedVersion() {
                    return OctoClient.VERSION;
                }
            };
        }
        return source;
    }

    /** Reads the bundled changelog; a failed read still yields valid markdown, never OneConfig's. */
    private static String read() {
        try (InputStream stream = OctoChangelog.class.getClassLoader().getResourceAsStream(RESOURCE)) {
            if (stream != null) {
                return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (Throwable ignored) {
            // Fall through to the generated entry.
        }
        return "## " + OctoClient.VERSION + "\n\n### Added\n\n- OctoClient.\n";
    }
}
