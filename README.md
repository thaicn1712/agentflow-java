# agentflow-java

[![CI](https://github.com/thaicn1712/agentflow-java/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/thaicn1712/agentflow-java/actions/workflows/ci.yml)
[![license](https://img.shields.io/github/license/thaicn1712/agentflow-java.svg?style=flat)](LICENSE)

AgentOps for Java: the guard-then-evaluate half of the AgentOps lifecycle in one `AgentOpsTask`, built on [`guardflow-java`](https://github.com/thaicn1712/guardflow-java) and [`evalflow-java`](https://github.com/thaicn1712/evalflow-java). The Java counterpart to the Rust [`agentflow`](https://crates.io/crates/agentflow) umbrella crate / [`agentflow-go`](https://github.com/thaicn1712/agentflow-go) — but not a mechanical re-export of either.

## Why this isn't just a re-export package

Rust's `agentflow` bundles nine sibling crates behind one dependency via `pub use`. Java (like Go) has no equivalent of re-exporting another package's full API under a new name, and mechanically wrapping every exported type from eight independent libraries would be both unidiomatic and a maintenance trap. Java code composes small libraries by depending on them directly:

| Stage | Java library |
|---|---|
| Orchestrate | [graphflow-stream-java](https://github.com/thaicn1712/graphflow-stream-java) |
| Guard | [guardflow-java](https://github.com/thaicn1712/guardflow-java) |
| Act-guard | [actionguard-java](https://github.com/thaicn1712/actionguard-java) |
| Validate | [schemaflow-java](https://github.com/thaicn1712/schemaflow-java) |
| Evaluate | [evalflow-java](https://github.com/thaicn1712/evalflow-java) |
| Checkpoint | [rollbackflow-java](https://github.com/thaicn1712/rollbackflow-java) |
| Trace | [traceflow-java](https://github.com/thaicn1712/traceflow-java) |
| Cache | [cacheflow-java](https://github.com/thaicn1712/cacheflow-java) |
| Remember | [memoryflow-java](https://github.com/thaicn1712/memoryflow-java) |

Add whichever stages you need and nest their `Handler` decorators — the same way Servlet Filters compose:

```java
Handler handler = TraceFlow.withTrace("call_llm",
    CacheFlow.withCache(myLlmHandler, cache, keyFn, ttl),
    tracer
);
```

What `agentflow-java` actually provides is the one piece of the Rust crate that's real glue code, not re-export: `AgentOpsTask`.

## Install

Not published to Maven Central. Build the two dependencies locally, then this repo:

```bash
git clone https://github.com/thaicn1712/guardflow-java && (cd guardflow-java && mvn -q install -DskipTests)
git clone https://github.com/thaicn1712/evalflow-java && (cd evalflow-java && mvn -q install -DskipTests)
```

```xml
<dependency>
    <groupId>io.github.thaicn1712</groupId>
    <artifactId>agentflow-java</artifactId>
    <version>0.1.0</version>
</dependency>
```

## Usage

```java
AgentOpsTask task = AgentOpsTask.wrap(myLlmHandler)
    .withGuard(Guard.create().with(new MinLength(15)))
    .withMaxAttempts(3)
    .withMetric(new F1Score());

AgentOpsResult result = task.run(input, "the quick brown fox jumps over a lazy dog");
// result.output()               -- the accepted (possibly retried) response
// result.scores().get("f1_score") -- an evalflow.MetricResult
```

`myLlmHandler` is any `Handler` — `String run(String input) throws Exception`.

## The guard is soft, not a hard failure

If a `Guard` is set and never passes within `maxAttempts`, `run` does **not** throw — it falls back to the last (still-invalid) attempt, the same as the Rust and Go originals. This is easy to get wrong: check `result.scores()` yourself, or inspect `result.output()` against your own validity check, if you need to detect and act on "the guard never actually passed." Don't assume a normal return from `run` means the output was valid.

## Examples

```bash
mvn -q compile exec:java -Dexec.mainClass=io.github.thaicn1712.agentflow.examples.FullLifecycleExample
```

## License

MIT
