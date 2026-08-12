package io.github.thaicn1712.agentflow;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import io.github.thaicn1712.evalflow.ExactMatch;
import io.github.thaicn1712.evalflow.F1Score;
import io.github.thaicn1712.guardflow.Guard;
import io.github.thaicn1712.guardflow.validators.MinLength;
import io.github.thaicn1712.guardflow.validators.NotEmpty;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class AgentOpsTaskTest {

    @Test
    void guardRetriesThenMetricsScoreTheAcceptedResponse() throws Exception {
        AtomicInteger attempts = new AtomicInteger();
        Handler flakyLlm = input ->
                attempts.incrementAndGet() < 2 ? "not sure" : "the quick brown fox jumps over the lazy dog";

        AgentOpsTask task = AgentOpsTask.wrap(flakyLlm)
                .withGuard(Guard.create().with(new MinLength(15)))
                .withMaxAttempts(3)
                .withMetric(new F1Score());

        AgentOpsResult result = task.run("", "the quick brown fox jumps over a lazy dog");

        assertEquals("the quick brown fox jumps over the lazy dog", result.output());
        assertEquals(2, attempts.get());
        double f1 = result.scores().get("f1_score").score();
        assertTrue(f1 > 0.0 && f1 < 1.0, "expected partial credit, got " + f1);
    }

    @Test
    void withoutAGuardTheTaskRunsOnceAndIsStillScored() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        Handler handler = input -> {
            calls.incrementAndGet();
            return "42";
        };

        AgentOpsTask task = AgentOpsTask.wrap(handler).withMetric(new ExactMatch());
        AgentOpsResult result = task.run("", "42");

        assertEquals(1, calls.get());
        assertTrue(result.scores().get("exact_match").passed());
    }

    @Test
    void guardExhaustingEveryAttemptStillReturnsInsteadOfThrowing() throws Exception {
        Handler alwaysEmpty = input -> "";

        AgentOpsTask task = AgentOpsTask.wrap(alwaysEmpty)
                .withGuard(Guard.create().with(new NotEmpty()))
                .withMaxAttempts(3);

        AgentOpsResult result = assertDoesNotThrow(() -> task.run("", null));
        assertEquals("", result.output());
    }

    @Test
    void withoutAnExpectedOutputSetMetricsStillRunButScoreLow() throws Exception {
        Handler handler = input -> "anything";
        AgentOpsTask task = AgentOpsTask.wrap(handler).withMetric(new F1Score());

        AgentOpsResult result = task.run("", null);
        assertEquals(0.0, result.scores().get("f1_score").score());
    }

    @Test
    void handlerExceptionPropagatesAndSkipsScoring() {
        RuntimeException boom = new RuntimeException("boom");
        Handler handler = input -> {
            throw boom;
        };
        AgentOpsTask task = AgentOpsTask.wrap(handler).withMetric(new ExactMatch());

        Exception thrown = assertThrows(RuntimeException.class, () -> task.run("", null));
        assertEquals(boom, thrown);
    }

    @Test
    void multipleMetricsAllScoreTheSameAcceptedOutput() throws Exception {
        Handler handler = input -> "yes";
        AgentOpsTask task = AgentOpsTask.wrap(handler)
                .withMetric(new ExactMatch())
                .withMetric(new F1Score());

        AgentOpsResult result = task.run("", "yes");

        assertEquals(2, result.scores().size());
        assertTrue(result.scores().get("exact_match").passed());
        assertTrue(result.scores().get("f1_score").passed());
    }
}
