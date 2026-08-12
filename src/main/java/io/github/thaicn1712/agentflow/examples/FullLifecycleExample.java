package io.github.thaicn1712.agentflow.examples;

import io.github.thaicn1712.agentflow.AgentOpsResult;
import io.github.thaicn1712.agentflow.AgentOpsTask;
import io.github.thaicn1712.agentflow.Handler;
import io.github.thaicn1712.evalflow.F1Score;
import io.github.thaicn1712.guardflow.Guard;
import io.github.thaicn1712.guardflow.validators.MinLength;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The AgentOps lifecycle in one task: a flaky "LLM" that sometimes answers
 * too short to be useful, guarded (retried until long enough), then scored
 * against a reference answer — the score lands in the returned {@link
 * AgentOpsResult}, not just stdout, so a real pipeline could log it, gate a
 * deploy on it, or feed it to the next task.
 */
public final class FullLifecycleExample {
    public static void main(String[] args) throws Exception {
        AtomicInteger attempts = new AtomicInteger();
        Handler flakyLlm = input ->
                attempts.incrementAndGet() < 2 ? "not sure" : "the quick brown fox jumps over the lazy dog";

        AgentOpsTask task = AgentOpsTask.wrap(flakyLlm)
                .withGuard(Guard.create().with(new MinLength(15)))
                .withMaxAttempts(3)
                .withMetric(new F1Score());

        AgentOpsResult result = task.run("", "the quick brown fox jumps over a lazy dog");

        System.out.println("accepted response: " + result.output());
        System.out.printf(
                "f1 vs. reference (one word differs: \"the\" vs \"a\"): %.4f%n",
                result.scores().get("f1_score").score());
    }
}
