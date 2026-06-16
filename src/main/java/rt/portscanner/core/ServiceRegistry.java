package rt.portscanner.core;

import java.util.Map;

/**
 * Maps well-known TCP port numbers to service names.
 */
public final class ServiceRegistry {

    private static final Map<Integer, String> SERVICES = Map.ofEntries(
        Map.entry(20,   "FTP-data"),
        Map.entry(21,   "FTP"),
        Map.entry(22,   "SSH"),
        Map.entry(23,   "Telnet"),
        Map.entry(25,   "SMTP"),
        Map.entry(53,   "DNS"),
        Map.entry(67,   "DHCP"),
        Map.entry(68,   "DHCP"),
        Map.entry(80,   "HTTP"),
        Map.entry(110,  "POP3"),
        Map.entry(143,  "IMAP"),
        Map.entry(161,  "SNMP"),
        Map.entry(389,  "LDAP"),
        Map.entry(443,  "HTTPS"),
        Map.entry(445,  "SMB"),
        Map.entry(465,  "SMTPS"),
        Map.entry(587,  "SMTP"),
        Map.entry(636,  "LDAPS"),
        Map.entry(993,  "IMAPS"),
        Map.entry(995,  "POP3S"),
        Map.entry(1433, "MSSQL"),
        Map.entry(1521, "Oracle"),
        Map.entry(3306, "MySQL"),
        Map.entry(3389, "RDP"),
        Map.entry(5432, "PostgreSQL"),
        Map.entry(5900, "VNC"),
        Map.entry(6379, "Redis"),
        Map.entry(8080, "HTTP-alt"),
        Map.entry(8443, "HTTPS-alt"),
        Map.entry(27017,"MongoDB")
    );

    private ServiceRegistry() {}

    public static String resolve(int port) {
        return SERVICES.getOrDefault(port, "unknown");
    }

    public static int[] commonPorts() {
        return SERVICES.keySet().stream().mapToInt(Integer::intValue).sorted().toArray();
    }
}
