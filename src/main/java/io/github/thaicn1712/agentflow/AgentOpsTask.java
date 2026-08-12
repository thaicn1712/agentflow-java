package io.github.thaicn1712.agentflow;

import io.github.thaicn1712.evalflow.Metric;
import io.github.thaicn1712.evalflow.MetricResult;
import io.github.thaicn1712.evalflow.TestCase;
import io.github.thaicn1712.guardflow.Guard;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Wraps a {@link Handler} with the guard-then-evaluate half of the AgentOps
 * lifecycle.
 *
 * <p>If a {@link Guard} is set, the handler is retried (up to {@code
 * maxAttempts}) until its output passes; the last attempt is used if none
 * do — this is a <b>soft</b> guard, not a hard failure: {@link #run} never
 * throws just because every attempt failed its guard, the same as the Rust
 * and Go originals. Check {@link AgentOpsResult#scores()} yourself if you
 * need to detect and act on that case; don't assume a successful {@link
 * #run} means the output was actually valid.
 *
 * <p>Every {@link Metric} then scores the (possibly retried) output —
 * against {@code expectedOutput}, if {@link #run} was called with one — and
 * the score lands in {@link AgentOpsResult#scores()}, so a caller can log
 * it, gate a deploy on it, or feed it to the next step.
 */
public final class AgentOpsTask {
    private final Handler inner;
    private Guard guard;
    private int maxAttempts = 3;
    private final List<Metric> metrics = new ArrayList<>();

    private AgentOpsTask(Handler inner) {
        this.inner = inner;
    }

    /** Wraps inner with no guard and no metrics — add both before calling {@link #run}. */
    public static AgentOpsTask wrap(Handler inner) {
        return new AgentOpsTask(inner);
    }

    /** Sets the guard inner's output is retried against. */
    public AgentOpsTask withGuard(Guard guard) {
        this.guard = guard;
        return this;
    }

    /** Caps how many times inner is retried against the guard (minimum 1). Defaults to 3. */
    public AgentOpsTask withMaxAttempts(int maxAttempts) {
        this.maxAttempts = Math.max(maxAttempts, 1);
        return this;
    }

    /** Adds a Metric scored against the accepted output on every {@link #run}. */
    public AgentOpsTask withMetric(Metric metric) {
        this.metrics.add(metric);
        return this;
    }

    /**
     * Executes inner (guarded and retried per {@link #withGuard}/{@link
     * #withMaxAttempts}, if set), then scores the result against every
     * configured Metric. {@code expectedOutput} is optional — pass {@code
     * null} for metrics that don't need one (ExactMatch and F1Score both
     * score 0 without it); pass a non-null value for metrics that compare
     * against a known-good reference.
     */
    public AgentOpsResult run(String input, String expectedOutput) throws Exception {
        String output;

        if (guard != null) {
            String last = null;
            for (int i = 0; i < maxAttempts; i++) {
                last = inner.run(input);
                if (guard.check(last).passed()) {
                    break;
                }
            }
            output = last;
        } else {
            output = inner.run(input);
        }

        TestCase testCase = expectedOutput != null
                ? TestCase.of(input, output).withExpected(expectedOutput)
                : TestCase.of(input, output);

        Map<String, MetricResult> scores = new LinkedHashMap<>();
        for (Metric metric : metrics) {
            MetricResult result = metric.evaluate(testCase);
            scores.put(result.metric(), result);
        }

        return new AgentOpsResult(output, scores);
    }
}
