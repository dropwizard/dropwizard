package io.dropwizard.http2;

import io.dropwizard.configuration.ResourceConfigurationSourceProvider;
import io.dropwizard.core.Configuration;
import io.dropwizard.logging.common.BootstrapLogging;
import io.dropwizard.testing.ConfigOverride;
import io.dropwizard.testing.junit5.DropwizardAppExtension;
import io.dropwizard.testing.junit5.DropwizardExtensionsSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.TrustManagerFactory;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.KeyStore;

import static io.dropwizard.testing.ResourceHelpers.resourceFilePath;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(DropwizardExtensionsSupport.class)
class Http2TlsVersionTest {

    static {
        BootstrapLogging.bootstrap();
    }

    private static final String PREFIX = "tls_version_http2";

    final DropwizardAppExtension<Configuration> appRule = new DropwizardAppExtension<>(
        FakeApplication.class, "test-http2.yml",
        new ResourceConfigurationSourceProvider(),
        PREFIX,
        ConfigOverride.config(PREFIX, "server.connector.keyStorePath",
            resourceFilePath("stores/http2_server.jks")),
        ConfigOverride.config(PREFIX, "server.connector.trustStorePath",
            resourceFilePath("stores/http2_client.jts"))
    );

    @Test
    void negotiatesTls13WhenTheClientSupportsIt() throws Exception {
        final SSLContext sslContext = clientSslContext();
        try (SSLSocket socket = (SSLSocket) sslContext.getSocketFactory()
                .createSocket("localhost", appRule.getLocalPort())) {
            socket.startHandshake();

            assertThat(socket.getSession().getProtocol()).isEqualTo("TLSv1.3");
        }
    }

    private static SSLContext clientSslContext() throws Exception {
        final KeyStore trustStore = KeyStore.getInstance("JKS");
        try (InputStream in = Files.newInputStream(Paths.get(resourceFilePath("stores/http2_client.jts")))) {
            trustStore.load(in, "http2_client".toCharArray());
        }
        final TrustManagerFactory trustManagerFactory =
            TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        trustManagerFactory.init(trustStore);

        final SSLContext sslContext = SSLContext.getInstance("TLS");
        sslContext.init(null, trustManagerFactory.getTrustManagers(), null);
        return sslContext;
    }
}
