package rt.portscanner.core;

/**
 * Holds the result of a single port scan attempt.
 */
public record ScanResult(
        String host,
        int port,
        PortState state,
        String service,
        long latencyMs,
        String timestamp
) {
    public enum PortState { OPEN, CLOSED, FILTERED }

    @Override
    public String toString() {
        return String.format("%-6d %-12s %-10s %dms", port, service, state, latencyMs);
    }
}
