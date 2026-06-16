package rt.portscanner.cli;

import rt.portscanner.core.PortScanner;
import rt.portscanner.core.ScanResult;
import rt.portscanner.core.ServiceRegistry;
import rt.portscanner.report.ReportExporter;

import java.net.InetAddress;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * PortScanner CLI entry point.
 *
 * Usage:
 *   java -jar portscanner.jar <host> [options]
 *
 * Options:
 *   --ports 22,80,443        Specific ports (comma-separated)
 *   --range 1-1024           Port range
 *   --common                 Scan common ports only (default)
 *   --timeout 1000           Socket timeout in ms (default: 1000)
 *   --threads 100            Thread pool size (default: 100)
 *   --report txt|html|both   Export report
 *   --no-verbose             Suppress live output
 */
public class Main {

    // ANSI
    static final String RESET  = "\033[0m";
    static final String BOLD   = "\033[1m";
    static final String GREEN  = "\033[32m";
    static final String YELLOW = "\033[33m";
    static final String BLUE   = "\033[34m";
    static final String RED    = "\033[31m";
    static final String CYAN   = "\033[36m";

    public static void main(String[] args) {
        if (args.length == 0 || args[0].equals("--help") || args[0].equals("-h")) {
            printUsage();
            return;
        }

        String host      = args[0];
        int    timeout   = getIntArg(args, "--timeout",  1000);
        int    threads   = getIntArg(args, "--threads",  100);
        boolean verbose  = !hasFlag(args, "--no-verbose");
        String report    = getArg(args, "--report", null);

        // Resolve ports
        List<Integer> ports;
        if (hasFlag(args, "--range")) {
            String range = getArg(args, "--range", "1-1024");
            String[] parts = range.split("-");
            int start = Integer.parseInt(parts[0]);
            int end   = Integer.parseInt(parts[1]);
            ports = java.util.stream.IntStream.rangeClosed(start, end)
                    .boxed().collect(Collectors.toList());
        } else if (hasFlag(args, "--ports")) {
            String raw = getArg(args, "--ports", "");
            ports = Arrays.stream(raw.split(","))
                    .map(String::trim).map(Integer::parseInt)
                    .collect(Collectors.toList());
        } else {
            // Default: common ports
            ports = Arrays.stream(ServiceRegistry.commonPorts())
                    .boxed().collect(Collectors.toList());
        }

        // Print banner
        printBanner(host, ports.size(), timeout, threads);

        // Resolve hostname
        try {
            InetAddress addr = InetAddress.getByName(host);
            System.out.printf("  Resolved  : %s%n%n", addr.getHostAddress());
        } catch (Exception e) {
            System.out.println(RED + "  [!] Cannot resolve host: " + host + RESET);
            System.exit(1);
        }

        long start = System.currentTimeMillis();

        PortScanner scanner = new PortScanner(timeout, threads);
        List<ScanResult> results = scanner.scanPorts(host, ports, verbose);

        long elapsed = System.currentTimeMillis() - start;

        // Summary
        printSummary(results, elapsed);

        // Export
        if (report != null) {
            try {
                if (report.equals("txt") || report.equals("both"))
                    ReportExporter.exportTxt(host, results);
                if (report.equals("html") || report.equals("both"))
                    ReportExporter.exportHtml(host, results);
            } catch (Exception e) {
                System.out.println(RED + "[!] Export error: " + e.getMessage() + RESET);
            }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    static void printBanner(String host, int portCount, int timeout, int threads) {
        System.out.println();
        System.out.println(BOLD + BLUE +
            "╔══════════════════════════════════════════════╗" + RESET);
        System.out.println(BOLD + BLUE +
            "║         PortScanner — BUT RT Java            ║" + RESET);
        System.out.println(BOLD + BLUE +
            "╚══════════════════════════════════════════════╝" + RESET);
        System.out.printf("  Target   : %s%s%s%n", CYAN, host, RESET);
        System.out.printf("  Ports    : %d%n", portCount);
        System.out.printf("  Timeout  : %dms  |  Threads: %d%n", timeout, threads);
        System.out.printf("  Started  : %s%n%n",
            LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
    }

    static void printSummary(List<ScanResult> results, long elapsed) {
        long open     = results.stream().filter(r -> r.state() == ScanResult.PortState.OPEN).count();
        long filtered = results.stream().filter(r -> r.state() == ScanResult.PortState.FILTERED).count();
        long closed   = results.size() - open - filtered;

        System.out.println();
        System.out.println("─".repeat(50));
        System.out.printf("  Total  : %d ports in %.2fs%n", results.size(), elapsed / 1000.0);
        System.out.printf("  %sOpen%s     : %d%n", GREEN, RESET, open);
        System.out.printf("  %sFiltered%s : %d%n", YELLOW, RESET, filtered);
        System.out.printf("  %sClosed%s   : %d%n", RED, RESET, closed);
        System.out.println("─".repeat(50));

        if (open > 0) {
            System.out.println();
            System.out.println(BOLD + "  OPEN PORTS:" + RESET);
            System.out.printf("  %-6s %-14s %-10s %s%n", "PORT", "SERVICE", "STATE", "LATENCY");
            System.out.println("  " + "─".repeat(42));
            results.stream()
                .filter(r -> r.state() == ScanResult.PortState.OPEN)
                .forEach(r -> System.out.printf("  %-6d %-14s %s%-10s%s %dms%n",
                    r.port(), r.service(), GREEN, r.state(), RESET, r.latencyMs()));
        }
        System.out.println();
    }

    static void printUsage() {
        System.out.println("""
            PortScanner — TCP Port Scanner (BUT RT)
            
            Usage:
              java -jar portscanner.jar <host> [options]
            
            Options:
              --common             Scan common ports (default)
              --ports 22,80,443   Specific comma-separated ports
              --range 1-1024      Port range to scan
              --timeout <ms>      Socket timeout (default: 1000)
              --threads <n>       Thread pool size (default: 100)
              --report txt|html|both   Export report file
              --no-verbose        Suppress live output
              --help              Show this help
            
            Examples:
              java -jar portscanner.jar 192.168.1.1
              java -jar portscanner.jar google.com --range 1-1024 --threads 200
              java -jar portscanner.jar 10.0.0.1 --ports 22,80,443 --report html
            """);
    }

    static boolean hasFlag(String[] args, String flag) {
        for (String a : args) if (a.equals(flag)) return true;
        return false;
    }

    static String getArg(String[] args, String key, String def) {
        for (int i = 0; i < args.length - 1; i++)
            if (args[i].equals(key)) return args[i + 1];
        return def;
    }

    static int getIntArg(String[] args, String key, int def) {
        String val = getArg(args, key, null);
        return val != null ? Integer.parseInt(val) : def;
    }
}
