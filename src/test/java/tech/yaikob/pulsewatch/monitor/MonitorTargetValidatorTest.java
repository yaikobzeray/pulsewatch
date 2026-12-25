
package tech.yaikob.pulsewatch.monitor;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.net.InetAddress;
import java.net.UnknownHostException;

import static org.junit.jupiter.api.Assertions.*;

class MonitorTargetValidatorTest {

    private MonitorTargetValidator validatorResolvingTo(String... addresses)
            throws UnknownHostException {

        InetAddress[] resolved = new InetAddress[addresses.length];

        for (int i = 0; i < addresses.length; i++) {
            resolved[i] = InetAddress.getByName(addresses[i]);
        }

        HostResolver resolver = host -> resolved;

        return new MonitorTargetValidator(resolver, false);
    }

    private MonitorTargetValidator validatorAllowingPrivateTargets() {
        return new MonitorTargetValidator(
                host -> {
                    throw new AssertionError("DNS should not be called");
                },
                true
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://localhost",
            "http://127.0.0.1",
            "http://10.0.0.5",
            "http://172.16.0.1",
            "http://192.168.1.1",
            "http://169.254.169.254",
            "http://100.64.0.1",
            "http://0.0.0.0",
            "http://224.0.0.1",
            "http://[::1]",
            "http://[fc00::1]",
            "http://[fe80::1]"
    })
    void shouldRejectPrivateOrInternalAddresses(String url)
            throws UnknownHostException {

        MonitorTargetValidator validator =
                validatorResolvingTo(extractHostAddress(url));

        assertThrows(
                InvalidMonitorTargetException.class,
                () -> validator.validate(url)
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://example.com",
            "https://example.com",
            "http://8.8.8.8",
            "https://1.1.1.1",
            "https://[2606:4700:4700::1111]"
    })
    void shouldAllowPublicAddresses(String url)
            throws UnknownHostException {

        MonitorTargetValidator validator =
                validatorResolvingTo(extractHostAddress(url));

        assertDoesNotThrow(() -> validator.validate(url));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "ftp://example.com",
            "file:///etc/passwd",
            "javascript:alert(1)",
            "example.com",
            "http:///missing-host",
            "http://",
            "http://user:pass@example.com",
            "http://example.com:0",
            "http://example.com:65536",
            "not a url"
    })
    void shouldRejectInvalidUrls(String url) {
        MonitorTargetValidator validator =
                new MonitorTargetValidator(host -> new InetAddress[0], false);

        assertThrows(
                InvalidMonitorTargetException.class,
                () -> validator.validate(url)
        );
    }

    @Test
    void shouldRejectHostWhenOneDnsAddressIsPrivate()
            throws UnknownHostException {

        MonitorTargetValidator validator = validatorResolvingTo(
                "8.8.8.8",
                "192.168.1.10"
        );

        assertThrows(
                InvalidMonitorTargetException.class,
                () -> validator.validate("https://example.com")
        );
    }

    @Test
    void shouldAllowHostWhenAllDnsAddressesArePublic()
            throws UnknownHostException {

        MonitorTargetValidator validator = validatorResolvingTo(
                "8.8.8.8",
                "1.1.1.1"
        );

        assertDoesNotThrow(
                () -> validator.validate("https://example.com")
        );
    }

    @Test
    void shouldAllowUnresolvedHostname() {
        HostResolver resolver = host -> {
            throw new UnknownHostException(host);
        };

        MonitorTargetValidator validator =
                new MonitorTargetValidator(resolver, false);

        assertDoesNotThrow(
                () -> validator.validate("https://unknown.example")
        );
    }

    @Test
    void shouldSkipDnsWhenPrivateTargetsAreAllowed() {
        MonitorTargetValidator validator =
                validatorAllowingPrivateTargets();

        assertDoesNotThrow(
                () -> validator.validate("http://localhost:8080")
        );
    }

    private String extractHostAddress(String url) {
        String host = url.substring(url.indexOf("://") + 3);

        if (host.startsWith("[")) {
            return host.substring(1, host.indexOf("]"));
        }
        return host;
    }
}
