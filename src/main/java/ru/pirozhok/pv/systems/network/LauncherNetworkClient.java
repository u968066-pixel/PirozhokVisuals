package ru.pirozhok.pv.systems.network;

import ru.pirozhok.pv.Info;

import java.lang.reflect.InvocationTargetException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Shared access to network operations normally owned by PvLauncher.
 *
 * <p>The authenticated loopback bridge injected by the protected loader is
 * preferred. When it is unavailable (a plain built jar, or Loom's
 * {@code runClient}) the client talks to the backend directly.
 */
public final class LauncherNetworkClient {
    /** Telemetry/remote-control sync with the original author's backend is disabled in this fork. */
    public static final boolean REMOTE_SYNC_ENABLED = false;

    private static final URI SYNC_ENDPOINT = URI.create("https://invalid.invalid/v1/sync");
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .version(HttpClient.Version.HTTP_1_1)
            .build();

    private LauncherNetworkClient() {
    }

    /** Performs the legacy {@code POST /v1/sync} operation. */
    public static String sync(String body) throws Exception {
        try {
            return bridgeRequest(body);
        } catch (Exception bridgeFailure) {
            try {
                return directSync(body);
            } catch (Exception directFailure) {
                directFailure.addSuppressed(bridgeFailure);
                throw directFailure;
            }
        }
    }

    private static String bridgeRequest(String body) throws Exception {
        try {
            Class<?> bridge = Class.forName("net.fabricmc.loader.impl.secure.SecureModStore");
            Object response = bridge.getMethod("launcherSync", String.class).invoke(null, body);
            if (!(response instanceof String text) || text.isBlank()) {
                throw new IllegalStateException("launcher network bridge returned an empty response");
            }
            return text;
        } catch (InvocationTargetException error) {
            Throwable cause = error.getCause();
            if (cause instanceof Exception exception) {
                throw exception;
            }
            throw new IllegalStateException("launcher network bridge failed", cause);
        }
    }

    private static String directSync(String body) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(SYNC_ENDPOINT)
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .header("User-Agent", "PirozhokVisuals/" + Info.VERSION)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() / 100 != 2) {
            throw new IllegalStateException("backend sync returned HTTP " + response.statusCode());
        }
        return response.body();
    }

}
