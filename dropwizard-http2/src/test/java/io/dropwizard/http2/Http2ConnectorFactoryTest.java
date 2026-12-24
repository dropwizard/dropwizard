package io.dropwizard.http2;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNoException;

class Http2ConnectorFactoryTest {

    private final Http2ConnectorFactory http2ConnectorFactory = new Http2ConnectorFactory();

    @Test
    void testSetDefaultHttp2Cipher() {
        http2ConnectorFactory.checkSupportedCipherSuites();

        assertThat(http2ConnectorFactory.getSupportedCipherSuites()).containsExactly(
            "TLS_AES_128_GCM_SHA256", "TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256");
    }

    @Test
    void testCustomCiphersAreSupported() {
        http2ConnectorFactory.setSupportedCipherSuites(Arrays.asList("TLS_ECDHE_RSA_WITH_AES_256_GCM_SHA384",
                "TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256"));

        http2ConnectorFactory.checkSupportedCipherSuites();

        assertThat(http2ConnectorFactory.getSupportedCipherSuites()).containsExactly(
            "TLS_ECDHE_RSA_WITH_AES_256_GCM_SHA384", "TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256");
    }

    @Test
    void testThrowExceptionIfDefaultCipherIsNotSet() {
        http2ConnectorFactory.setSupportedCipherSuites(Collections.singletonList("TLS_ECDHE_RSA_WITH_AES_256_GCM_SHA384"));

        assertThatIllegalArgumentException().isThrownBy(http2ConnectorFactory::checkSupportedCipherSuites)
            .withMessage("HTTP/2 server configuration must include cipher: TLS_ECDHE_RSA_WITH_AES_128_GCM_SHA256");
    }

    @Test
    void testTls12CipherIsNotRequiredForATls13OnlyConnector() {
        http2ConnectorFactory.setSupportedProtocols(Collections.singletonList("TLSv1.3"));
        http2ConnectorFactory.setSupportedCipherSuites(Collections.singletonList("TLS_AES_256_GCM_SHA384"));

        assertThatNoException().isThrownBy(http2ConnectorFactory::checkSupportedCipherSuites);
    }

    @Test
    void testSetDefaultHttp2Protocols() {
        http2ConnectorFactory.checkSupportedProtocols();

        assertThat(http2ConnectorFactory.getSupportedProtocols()).containsExactly("TLSv1.3", "TLSv1.2");
    }

    @Test
    void testCustomProtocolsAreKept() {
        http2ConnectorFactory.setSupportedProtocols(List.of("TLSv1.3"));

        http2ConnectorFactory.checkSupportedProtocols();

        assertThat(http2ConnectorFactory.getSupportedProtocols()).containsExactly("TLSv1.3");
    }
}
