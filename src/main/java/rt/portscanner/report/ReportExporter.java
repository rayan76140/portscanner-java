package rt.portscanner.report;

import rt.portscanner.core.ScanResult;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Exports scan results to TXT and HTML formats.
 */
public class ReportExporter {

    private static final String TS_FORMAT = "yyyyMMdd_HHmmss";
    private static final String DIR = "reports";

    public static String exportTxt(String host, List<ScanResult> results) throws IOException {
        Files.createDirectories(Path.of(DIR));
        String ts   = LocalDateTime.now().format(DateTimeFormatter.ofPattern(TS_FORMAT));
        String path = DIR + "/scan_" + ts + ".txt";

        long open     = results.stream().filter(r -> r.state() == ScanResult.PortState.OPEN).count();
        long filtered = results.stream().filter(r -> r.state() == ScanResult.PortState.FILTERED).count();

        try (PrintWriter w = new PrintWriter(path)) {
            w.println("=".repeat(60));
            w.println("  PortScanner Report");
            w.println("=".repeat(60));
            w.printf("  Target  : %s%n", host);
            w.printf("  Date    : %s%n", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
            w.printf("  Total   : %d ports  |  Open: %d  |  Filtered: %d  |  Closed: %d%n",
                    results.size(), open, filtered, results.size() - open - filtered);
            w.println("=".repeat(60));
            w.println();
            w.printf("%-6s %-12s %-10s %s%n", "PORT", "SERVICE", "STATE", "LATENCY");
            w.println("-".repeat(45));

            for (ScanResult r : results) {
                if (r.state() != ScanResult.PortState.CLOSED) {
                    w.printf("%-6d %-12s %-10s %dms%n",
                            r.port(), r.service(), r.state(), r.latencyMs());
                }
            }
            w.println();
            w.println("-- END OF REPORT --");
        }

        System.out.println("[+] TXT report: " + path);
        return path;
    }

    public static String exportHtml(String host, List<ScanResult> results) throws IOException {
        Files.createDirectories(Path.of(DIR));
        String ts   = LocalDateTime.now().format(DateTimeFormatter.ofPattern(TS_FORMAT));
        String path = DIR + "/scan_" + ts + ".html";

        long open     = results.stream().filter(r -> r.state() == ScanResult.PortState.OPEN).count();
        long filtered = results.stream().filter(r -> r.state() == ScanResult.PortState.FILTERED).count();
        long closed   = results.size() - open - filtered;

        StringBuilder rows = new StringBuilder();
        for (ScanResult r : results) {
            if (r.state() == ScanResult.PortState.CLOSED) continue;
            String cls = r.state() == ScanResult.PortState.OPEN ? "open" : "filtered";
            rows.append(String.format(
                "<tr><td>%d</td><td>%s</td><td><span class='badge %s'>%s</span></td><td>%dms</td><td>%s</td></tr>%n",
                r.port(), r.service(), cls, r.state(), r.latencyMs(), r.timestamp()));
        }

        String html = """
            <!DOCTYPE html>
            <html lang="en">
            <head>
            <meta charset="UTF-8">
            <title>PortScanner Report — %s</title>
            <style>
              *, *::before, *::after { box-sizing: border-box; margin: 0; padding: 0; }
              body { font-family: Arial, sans-serif; background: #f4f7fa; color: #1a1a2e; font-size: 14px; }
              header { background: #1F3864; color: #fff; padding: 20px 32px; }
              header h1 { font-size: 20px; } header p { font-size: 13px; opacity: .75; margin-top: 4px; }
              .container { max-width: 900px; margin: 0 auto; padding: 28px 20px; }
              h2 { font-size: 16px; color: #1F3864; margin: 24px 0 12px; }
              .cards { display: grid; grid-template-columns: repeat(4,1fr); gap: 12px; margin-bottom: 24px; }
              .card { background: #fff; border-radius: 8px; padding: 16px; box-shadow: 0 1px 4px rgba(0,0,0,.08); border-top: 4px solid #2E75B6; text-align: center; }
              .card.green { border-color: #16a34a; } .card.red { border-color: #dc2626; } .card.yellow { border-color: #d97706; }
              .card-val { font-size: 28px; font-weight: bold; } .card-lbl { font-size: 11px; color: #6b7280; text-transform: uppercase; margin-top: 4px; }
              table { width: 100%%; border-collapse: collapse; background: #fff; border-radius: 8px; box-shadow: 0 1px 4px rgba(0,0,0,.08); overflow: hidden; }
              th { background: #1F3864; color: #fff; padding: 10px 14px; text-align: left; font-size: 12px; text-transform: uppercase; }
              td { padding: 9px 14px; border-bottom: 1px solid #e5e7eb; }
              tr:last-child td { border-bottom: none; } tbody tr:hover { background: #f0f7ff; }
              .badge { display: inline-block; padding: 2px 10px; border-radius: 20px; font-size: 11px; font-weight: bold; }
              .badge.open { background: #dcfce7; color: #16a34a; } .badge.filtered { background: #fef9c3; color: #d97706; }
              footer { text-align: center; color: #9ca3af; font-size: 12px; padding: 24px; }
            </style>
            </head>
            <body>
            <header>
              <h1>PortScanner Report</h1>
              <p>Target: %s &nbsp;|&nbsp; %s</p>
            </header>
            <div class="container">
              <h2>Summary</h2>
              <div class="cards">
                <div class="card"><div class="card-val">%d</div><div class="card-lbl">Total</div></div>
                <div class="card green"><div class="card-val">%d</div><div class="card-lbl">Open</div></div>
                <div class="card yellow"><div class="card-val">%d</div><div class="card-lbl">Filtered</div></div>
                <div class="card red"><div class="card-val">%d</div><div class="card-lbl">Closed</div></div>
              </div>
              <h2>Open / Filtered Ports</h2>
              <table>
                <thead><tr><th>Port</th><th>Service</th><th>State</th><th>Latency</th><th>Time</th></tr></thead>
                <tbody>%s</tbody>
              </table>
            </div>
            <footer>PortScanner &copy; %d — Rayan, BUT R&T IUT de Rouen</footer>
            </body>
            </html>
            """.formatted(
                host, host,
                LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                results.size(), open, filtered, closed,
                rows.toString(),
                LocalDateTime.now().getYear()
        );

        Files.writeString(Path.of(path), html);
        System.out.println("[+] HTML report: " + path);
        return path;
    }
}
