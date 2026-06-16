package rt.portscanner.core;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Multi-threaded TCP port scanner.
 * Uses a thread pool to scan ports concurrently.
 */
public class PortScanner {

    private final int timeoutMs;
    private final int threads;
    private final AtomicInteger scanned = new AtomicInteger(0);
    private int totalPorts = 0;

    public PortScanner(int timeoutMs, int threads) {
        this.timeoutMs = timeoutMs;
        this.threads   = threads;
    }

    /**
     * Scan a range of ports on a given host.
     * @param host     target hostname or IP
     * @param startPort first port (inclusive)
     * @param endPort   last port (inclusive)
     * @param verbose   print progress to stdout
     */
    public List<ScanResult> scan(String host, int startPort, int endPort, boolean verbose) {
        List<Integer> ports = new ArrayList<>();
        for (int p = startPort; p <= endPort; p++) ports.add(p);
        return scanPorts(host, ports, verbose);
    }

    /**
     * Scan a specific list of ports on a given host.
     */
    public List<ScanResult> scanPorts(String host, List<Integer> ports, boolean verbose) {
        totalPorts = ports.size();
        scanned.set(0);

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Future<ScanResult>> futures = new ArrayList<>();

        for (int port : ports) {
            futures.add(pool.submit(() -> probePort(host, port, verbose)));
        }

        pool.shutdown();
        try {
            pool.awaitTermination(10, TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        List<ScanResult> results = new ArrayList<>();
        for (Future<ScanResult> f : futures) {
            try {
                results.add(f.get());
            } catch (InterruptedException | ExecutionException e) {
                // Skip failed futures
            }
        }

        results.sort(Comparator.comparingInt(ScanResult::port));
        return results;
    }

    /**
     * Probe a single TCP port. Returns OPEN, CLOSED, or FILTERED.
     */
    private ScanResult probePort(String host, int port, boolean verbose) {
        String ts = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_TIME);
        long start = System.currentTimeMillis();
        ScanResult.PortState state;

        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            state = ScanResult.PortState.OPEN;
        } catch (IOException e) {
            String msg = e.getMessage() != null ? e.getMessage().toLowerCase() : "";
            state = msg.contains("timed out") || msg.contains("timeout")
                    ? ScanResult.PortState.FILTERED
                    : ScanResult.PortState.CLOSED;
        }

        long latency = System.currentTimeMillis() - start;
        int done = scanned.incrementAndGet();

        if (verbose && state == ScanResult.PortState.OPEN) {
            System.out.printf("  [OPEN] %d/tcp  %-12s  %dms%n",
                    port, ServiceRegistry.resolve(port), latency);
        } else if (verbose && done % 100 == 0) {
            System.out.printf("  Progress: %d/%d ports scanned...%n", done, totalPorts);
        }

        return new ScanResult(host, port, state, ServiceRegistry.resolve(port), latency, ts);
    }
}
