# PortScanner — Java TCP Port Scanner

A multi-threaded TCP port scanner built in pure Java (no external dependencies).  
CLI tool with configurable thread pool, timeout, and HTML/TXT report export.

---

## Features

- **Multi-threaded** — configurable thread pool (default: 100 threads)
- **Flexible port selection** — common ports, custom list, or range
- **Service detection** — maps 30 well-known ports to service names
- **Port states** — OPEN, CLOSED, FILTERED
- **ANSI terminal output** — colored live results
- **HTML report** — styled report with summary cards
- **TXT report** — plain text export

---

## Architecture

```
src/main/java/rt/portscanner/
├── cli/
│   └── Main.java             # CLI entry point (argparse, banner, summary)
├── core/
│   ├── PortScanner.java      # Multi-threaded TCP scanner
│   ├── ScanResult.java       # Result record (port, state, latency)
│   └── ServiceRegistry.java  # Port → service name mapping
└── report/
    └── ReportExporter.java   # TXT + HTML export
```

---

## Build

```bash
mvn package
# Produces: target/portscanner.jar
```

Requires: **Java 17+**, **Maven 3.6+**

---

## Usage

```bash
# Scan common ports (default)
java -jar portscanner.jar 192.168.1.1

# Scan port range
java -jar portscanner.jar 192.168.1.1 --range 1-1024

# Specific ports
java -jar portscanner.jar 192.168.1.1 --ports 22,80,443,3306

# Custom timeout and threads
java -jar portscanner.jar 10.0.0.1 --timeout 500 --threads 200

# Export HTML report
java -jar portscanner.jar 192.168.1.1 --report html

# Export both TXT and HTML
java -jar portscanner.jar 192.168.1.1 --range 1-65535 --report both

# Quiet mode (no live output)
java -jar portscanner.jar 192.168.1.1 --no-verbose
```

---

## Options

| Option | Description | Default |
|--------|-------------|---------|
| `--common` | Scan 30 common ports | ✔ default |
| `--ports x,y,z` | Specific ports | — |
| `--range x-y` | Port range | — |
| `--timeout ms` | Socket timeout | 1000ms |
| `--threads n` | Thread pool size | 100 |
| `--report txt\|html\|both` | Export report | none |
| `--no-verbose` | Suppress live output | — |

---

## Skills demonstrated (BUT R&T)

- TCP socket programming in Java
- Multi-threading (`ExecutorService`, `Future`, `AtomicInteger`)
- Network concepts (port states, service identification)
- Java records (Java 17)
- CLI argument parsing
- HTML report generation

---

## Author

Rayan — BUT Réseaux & Télécommunications, IUT de Rouen
