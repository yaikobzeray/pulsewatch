
package tech.yaikob.pulsewatch.monitor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;

@Component
public class MonitorTargetValidator {

    private final HostResolver hostResolver;
    private final boolean allowPrivateTargets;

    public MonitorTargetValidator(
            HostResolver hostResolver,
            @Value("${pulsewatch.checks.allow-private-targets:false}")
            boolean allowPrivateTargets
    ) {
        this.hostResolver = hostResolver;
        this.allowPrivateTargets = allowPrivateTargets;
    }

    public URI validate(String url) {

        if (url == null || url.isBlank()) {
            throw new InvalidMonitorTargetException(
                    "Monitor URL must not be null or blank."
            );
        }

        URI uri;

        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException exception) {
            throw new InvalidMonitorTargetException("Invalid monitor URL.");
        }

        String scheme = uri.getScheme();

        if (scheme == null ||
                !(scheme.equalsIgnoreCase("http")
                        || scheme.equalsIgnoreCase("https"))) {
            throw new InvalidMonitorTargetException(
                    "Only HTTP and HTTPS URLs are allowed."
            );
        }

        if (!uri.isAbsolute() || uri.isOpaque()) {
            throw new InvalidMonitorTargetException("Invalid monitor URL.");
        }

        String host = uri.getHost();

        if (host == null || host.isBlank()) {
            throw new InvalidMonitorTargetException(
                    "Monitor URL must contain a valid host."
            );
        }

        if (uri.getUserInfo() != null) {
            throw new InvalidMonitorTargetException(
                    "Credentials in monitor URLs are not allowed."
            );
        }

        int port = uri.getPort();

        if (port != -1 && (port < 1 || port > 65535)) {
            throw new InvalidMonitorTargetException("Invalid URL port.");
        }

        if (allowPrivateTargets) {
            return uri;
        }

        if (host.startsWith("[") && host.endsWith("]")) {
            host = host.substring(1, host.length() - 1);
        }

        try {
            InetAddress[] addresses = hostResolver.resolve(host);

            if (addresses == null || addresses.length == 0) {
                throw new InvalidMonitorTargetException(
                        "Monitor hostname did not resolve to an address."
                );
            }

            for (InetAddress address : addresses) {
                if (isBlockedAddress(address)) {
                    throw new InvalidMonitorTargetException(
                            "Monitor URL must point to a public internet address."
                    );
                }
            }

        } catch (UnknownHostException ignored) {
            // Unresolved DNS names can be saved.
            // Their health checks will fail if they cannot resolve.
        }

        return uri;
    }

    private boolean isBlockedAddress(InetAddress address) {

        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return true;
        }

        byte[] bytes = address.getAddress();

        if (bytes.length == 4) {
            return isBlockedIpv4(bytes);
        }

        if (bytes.length == 16) {

            // IPv4-mapped IPv6: ::ffff:127.0.0.1
            if (isIpv4MappedAddress(bytes)) {
                byte[] ipv4 = new byte[4];
                System.arraycopy(bytes, 12, ipv4, 0, 4);
                return isBlockedIpv4(ipv4);
            }

            return isBlockedIpv6(bytes);
        }

        return true;
    }

    private boolean isIpv4MappedAddress(byte[] ip) {
        for (int i = 0; i < 10; i++) {
            if (ip[i] != 0) {
                return false;
            }
        }

        return (ip[10] & 0xFF) == 0xFF
                && (ip[11] & 0xFF) == 0xFF;
    }

    private boolean isBlockedIpv4(byte[] ip) {

        int a = ip[0] & 0xFF;
        int b = ip[1] & 0xFF;
        int c = ip[2] & 0xFF;

        return a == 0
                || a == 10
                || (a == 100 && b >= 64 && b <= 127)
                || (a == 172 && b >= 16 && b <= 31)
                || (a == 192 && b == 168)
                || (a == 169 && b == 254)
                || a >= 224

                // Documentation ranges.
                || (a == 192 && b == 0 && c == 2)
                || (a == 198 && b == 51 && c == 100)
                || (a == 203 && b == 0 && c == 113)

                // Benchmarking range: 198.18.0.0/15
                || (a == 198 && (b == 18 || b == 19));
    }

    private boolean isBlockedIpv6(byte[] ip) {

        int first = ip[0] & 0xFF;
        int second = ip[1] & 0xFF;

        // Unique-local: fc00::/7
        boolean uniqueLocal = (first & 0xFE) == 0xFC;

        // Link-local: fe80::/10
        boolean linkLocal = first == 0xFE
                && (second & 0xC0) == 0x80;

        // 6to4: 2002::/16
        boolean sixToFour = first == 0x20
                && second == 0x02;

        // NAT64: 64:ff9b::/96
        boolean nat64 = first == 0x00
                && second == 0x64
                && (ip[2] & 0xFF) == 0xFF
                && (ip[3] & 0xFF) == 0x9B
                && isZeroRange(ip, 4, 11);

        return uniqueLocal || linkLocal || sixToFour || nat64;
    }

    private boolean isZeroRange(byte[] bytes, int start, int end) {
        for (int i = start; i <= end; i++) {
            if (bytes[i] != 0) {
                return false;
            }
        }
        return true;
    }
}
