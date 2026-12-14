
package com.query_builder.observability;

import org.springframework.ai.chat.client.ResponseEntity;
import org.springframework.ai.chat.model.ChatResponse;

import java.time.Instant;
import java.util.*;
import java.util.function.Supplier;

/**
 * Thread-safe, process-local LLM token consumption tracker.
 * No prompts, SQL or customer data are retained.
 */
public final class TokenUsageTracker {

    private TokenUsageTracker() {
    }

    private static final int MAX_RECENT_CALLS = 100;

    private static final Instant STARTED = Instant.now();

    private static final Map<String, Counters> STAGES =
            new TreeMap<>();

    private static final ArrayDeque<Call> RECENT =
            new ArrayDeque<>();

    private static final Counters ALL = new Counters();

    public record Call(
            String stage,
            String model,
            Long inputTokens,
            Long outputTokens,
            Long totalTokens,
            long durationMs,
            boolean success,
            String timestamp
    ) {
    }

    public record Totals(
            long calls,
            long failedCalls,
            long measuredCalls,
            long inputTokens,
            long outputTokens,
            long totalTokens,
            long durationMs
    ) {
    }

    public record Snapshot(
            String since,
            Totals totals,
            Map<String, Totals> stages,
            List<Call> recentCalls
    ) {
    }

    private static final class Counters {

        private long calls;
        private long failed;
        private long measured;
        private long input;
        private long output;
        private long total;
        private long duration;

        void add(Call call) {

            calls++;

            if (!call.success()) {
                failed++;
            }

            duration += call.durationMs();

            if (call.totalTokens() != null) {
                measured++;
                total += call.totalTokens();
            }

            if (call.inputTokens() != null) {
                input += call.inputTokens();
            }

            if (call.outputTokens() != null) {
                output += call.outputTokens();
            }
        }

        Totals snapshot() {

            return new Totals(
                    calls,
                    failed,
                    measured,
                    input,
                    output,
                    total,
                    duration
            );
        }
    }

    public static <T> T track(
            String stage,
            Supplier<ResponseEntity<ChatResponse, T>> action
    ) {

        long start = System.nanoTime();

        try {

            var result = action.get();

            if (result == null) {

                record(new Call(
                        stage,
                        "unknown",
                        null,
                        null,
                        null,
                        elapsed(start),
                        false,
                        Instant.now().toString()
                ));

                return null;
            }

            T entity = result.entity();

            Long input = null;
            Long output = null;
            Long total = null;

            String model = "unknown";

            try {

                ChatResponse response = result.response();

                if (response != null) {

                    var metadata = response.getMetadata();

                    if (metadata != null) {

                        if (metadata.getModel() != null
                                && !metadata.getModel().isBlank()) {

                            model = metadata.getModel();
                        }

                        var usage = metadata.getUsage();

                        if (usage != null) {

                            input = number(
                                    usage.getPromptTokens()
                            );

                            output = number(
                                    usage.getCompletionTokens()
                            );

                            total = number(
                                    usage.getTotalTokens()
                            );

                            if (total == null
                                    && input != null
                                    && output != null) {

                                total = input + output;
                            }

                            // Treat zero-only usage metadata
                            // as unavailable.

                            if (Objects.equals(total, 0L)
                                    && (input == null || input == 0)
                                    && (output == null || output == 0)) {

                                input = null;
                                output = null;
                                total = null;
                            }
                        }
                    }
                }

            } catch (RuntimeException ignored) {

                // Telemetry must not interrupt
                // normal query generation.
            }

            record(new Call(
                    stage,
                    model,
                    input,
                    output,
                    total,
                    elapsed(start),
                    entity != null,
                    Instant.now().toString()
            ));

            return entity;

        } catch (RuntimeException exception) {

            record(new Call(
                    stage,
                    "unknown",
                    null,
                    null,
                    null,
                    elapsed(start),
                    false,
                    Instant.now().toString()
            ));

            throw exception;
        }
    }

    private static Long number(Number number) {

        if (number == null || number.longValue() < 0) {
            return null;
        }

        return number.longValue();
    }

    private static long elapsed(long start) {

        return (System.nanoTime() - start) / 1_000_000;
    }

    private static synchronized void record(Call call) {

        ALL.add(call);

        STAGES.computeIfAbsent(
                call.stage(),
                key -> new Counters()
        ).add(call);

        RECENT.addFirst(call);

        while (RECENT.size() > MAX_RECENT_CALLS) {
            RECENT.removeLast();
        }
    }

    public static synchronized Snapshot snapshot() {

        Map<String, Totals> stages = new TreeMap<>();

        STAGES.forEach(
                (key, value) ->
                        stages.put(key, value.snapshot())
        );

        return new Snapshot(
                STARTED.toString(),
                ALL.snapshot(),
                stages,
                List.copyOf(RECENT)
        );
    }
}
