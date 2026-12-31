/*
The MIT License

Copyright (c) 2016-2027 kong <congcoi123@gmail.com>

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
THE SOFTWARE.
*/

package com.tenio.examples.example19;

import com.tenio.core.ApplicationLauncher;
import com.tenio.core.bootstrap.annotation.EventHandler;
import com.tenio.core.cluster.ClusterClient;
import com.tenio.core.cluster.ClusterPayload;
import com.tenio.core.cluster.ClusterRequest;
import com.tenio.core.handler.event.EventClusterLifecycle;
import com.tenio.core.handler.event.EventClusterRequest;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Two-peer console example for authenticated server-to-server chat and presence.
 *
 * @since 2.0.0
 */
public final class ClusterMessagingExample {

    /** Application route for cross-server chat. */
    private static final String CHAT = "chat/announce";
    /** Read-only complete presence snapshot route. */
    private static final String PRESENCE = "presence/view";
    /** Demonstration route deliberately waiting longer than the caller deadline. */
    private static final String WAIT = "diagnostics/wait";
    /** This route is intentionally absent from each peer's allowlist. */
    private static final String DENIED = "private/denied";
    /** Maximum chat text length for the teaching protocol. */
    private static final int MAX_CHAT_LENGTH = 256;
    /** Maximum ordinary request lifetime. */
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(3);
    /** Short deadline for the timeout demonstration. */
    private static final Duration SHORT_TIMEOUT = Duration.ofMillis(250);
    /** Number of complete snapshots to request sequentially. */
    private static final int SNAPSHOT_COUNT = 2;

    private ClusterMessagingExample() {
    }

    /**
     * Starts one explicitly configured peer and accepts local console commands.
     *
     * @param args configuration path, local peer ID, remote peer ID
     * @throws Exception if startup or shutdown fails
     */
    public static void main(String[] args) throws Exception {
        if (args.length != 3 || !List.of("alpha", "beta").contains(args[1])
                || !List.of("alpha", "beta").contains(args[2]) || args[1].equals(args[2])) {
            throw new IllegalArgumentException("Usage: ClusterMessagingExample <xml> <alpha|beta> <other>");
        }
        var handler = new Handler(args[1], args[2]);
        var server = ApplicationLauncher.startEmbedded(args[0], List.of(handler));
        try (var console = new Scanner(System.in, StandardCharsets.UTF_8)) {
            System.out.println("COMMANDS chat <text> | presence <name> | snapshots | timeout | denied | stats | stop");
            while (console.hasNextLine()) {
                String line = console.nextLine().strip();
                if (line.equals("stop")) {
                    break;
                }
                handler.execute(line);
            }
        } finally {
            server.shutdown();
        }
    }

    /**
     * Registers exactly one request handler and receives the local lifecycle client.
     */
    @EventHandler
    public static final class Handler implements EventClusterRequest, EventClusterLifecycle {

        private final String local;
        private final String remote;
        private final AtomicReference<String> presence;
        private volatile ClusterClient client;

        /**
         * Creates the explicitly supplied peer handler.
         *
         * @param local local peer ID
         * @param remote remote peer ID
         */
        public Handler(String local, String remote) {
            this.local = local;
            this.remote = remote;
            presence = new AtomicReference<>(local + "-visitor");
        }

        /** {@inheritDoc} */
        @Override
        public void onClusterReady(ClusterClient messaging) {
            client = messaging;
            System.out.println("READY " + local);
        }

        /** {@inheritDoc} */
        @Override
        public void onClusterFailure() {
            client = null;
            System.out.println("CLUSTER_FAILURE " + local);
        }

        /** {@inheritDoc} */
        @Override
        public void onClusterShutdown() {
            client = null;
            System.out.println("CLUSTER_SHUTDOWN " + local);
        }

        /** {@inheritDoc} */
        @Override
        public CompletionStage<ClusterPayload> onClusterRequest(String peer, ClusterRequest request) {
            return switch (request.route()) {
                case CHAT -> {
                    String text = decode(request.payload());
                    if (text.isBlank() || text.length() > MAX_CHAT_LENGTH || text.chars().anyMatch(Character::isISOControl)) {
                        yield CompletableFuture.failedFuture(new IllegalArgumentException("Invalid chat"));
                    }
                    // Sender is the authenticated peer, never a caller-provided identity.
                    System.out.println("CHAT " + peer + " -> " + local + ": " + text);
                    yield CompletableFuture.completedFuture(payload("ACK " + local));
                }
                case PRESENCE -> CompletableFuture.completedFuture(payload(local + ":" + presence.get()));
                // No application thread blocks; provider deadline retires the exchange.
                case WAIT -> new CompletableFuture<>();
                default -> CompletableFuture.failedFuture(new IllegalArgumentException("Unknown route"));
            };
        }

        private void execute(String line) {
            if (line.startsWith("presence ")) {
                String name = line.substring("presence ".length()).strip();
                if (!name.isBlank() && name.length() <= MAX_CHAT_LENGTH
                        && name.chars().noneMatch(Character::isISOControl)) {
                    presence.set(name);
                    System.out.println("PRESENCE " + local + ":" + name);
                } else {
                    System.out.println("INVALID presence name");
                }
                return;
            }
            ClusterClient messaging = client;
            if (messaging == null) {
                System.out.println("UNAVAILABLE local Cluster");
                return;
            }
            if (line.startsWith("chat ")) {
                request(messaging, CHAT, line.substring("chat ".length()), REQUEST_TIMEOUT);
            } else if (line.equals("snapshots")) {
                snapshots(messaging);
            } else if (line.equals("timeout")) {
                request(messaging, WAIT, "", SHORT_TIMEOUT);
            } else if (line.equals("denied")) {
                request(messaging, DENIED, "", REQUEST_TIMEOUT);
            } else if (line.equals("stats")) {
                var statistics = messaging.statistics(remote);
                System.out.printf("STATS %s completed=%d failed=%d rejected=%d pending=%d sentBytes=%d receivedBytes=%d%n",
                        remote, statistics.completed(), statistics.failed(), statistics.rejected(),
                        statistics.pending(), statistics.sentBytes(), statistics.receivedBytes());
            } else {
                System.out.println("UNKNOWN command");
            }
        }

        private void request(ClusterClient messaging, String route, String value, Duration timeout) {
            messaging.request(remote, new ClusterRequest(route, payload(value)), timeout)
                    .whenComplete((result, failure) -> {
                        if (failure == null) {
                            System.out.println("RESULT " + route + " " + decode(result));
                        } else {
                            System.out.println("FAILED " + route + " " + failure.getClass().getSimpleName());
                        }
                    });
        }

        private void snapshots(ClusterClient messaging) {
            messaging.snapshots(remote, new ClusterRequest(PRESENCE, payload("")), REQUEST_TIMEOUT)
                    .subscribe(new Flow.Subscriber<ClusterPayload>() {
                        private Flow.Subscription subscription;
                        private int count;

                        @Override
                        public void onSubscribe(Flow.Subscription value) {
                            subscription = value;
                            value.request(1);
                        }

                        @Override
                        public void onNext(ClusterPayload value) {
                            System.out.println("SNAPSHOT " + decode(value));
                            if (++count == SNAPSHOT_COUNT) {
                                subscription.cancel();
                                System.out.println("SNAPSHOTS_DONE");
                            } else {
                                subscription.request(1);
                            }
                        }

                        @Override
                        public void onError(Throwable error) {
                            System.out.println("SNAPSHOT_FAILED " + error.getClass().getSimpleName());
                        }

                        @Override
                        public void onComplete() {
                            System.out.println("SNAPSHOTS_COMPLETE");
                        }
                    });
        }
    }

    private static ClusterPayload payload(String value) {
        return new ClusterPayload(StandardCharsets.UTF_8.encode(value));
    }

    private static String decode(ClusterPayload value) {
        return StandardCharsets.UTF_8.decode(value.bytes()).toString();
    }
}
