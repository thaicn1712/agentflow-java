package io.github.thaicn1712.agentflow;

/** The same shape every package in the ecosystem wraps. */
@FunctionalInterface
public interface Handler {
    String run(String input) throws Exception;
}
