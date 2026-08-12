package io.github.thaicn1712.agentflow;

import io.github.thaicn1712.evalflow.MetricResult;
import java.util.Map;

/** What an {@link AgentOpsTask} produced: the (possibly retried) output, and every metric's score against it, keyed by metric name. */
public record AgentOpsResult(String output, Map<String, MetricResult> scores) {}
