package io.dropwizard.jetty;

import io.dropwizard.util.DataSize;
import org.eclipse.jetty.http.HttpHeader;
import org.eclipse.jetty.http.HttpTester;
import org.eclipse.jetty.io.Content;
import org.eclipse.jetty.server.Handler;
import org.eclipse.jetty.server.LocalConnector;
import org.eclipse.jetty.server.Request;
import org.eclipse.jetty.server.Response;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.handler.gzip.GzipHandler;
import org.eclipse.jetty.util.Callback;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.zip.GZIPOutputStream;

import static org.assertj.core.api.Assertions.assertThat;

class DecompressionLimitHandlerTest {

    private final Server server = new Server();
    private final LocalConnector connector = new LocalConnector(server);

    @BeforeEach
    void setUp() throws Exception {
        final GzipHandlerFactory factory = new GzipHandlerFactory();
        factory.setMinimumEntitySize(DataSize.bytes(0L));
        factory.setMaxRequestDecompressSize(DataSize.kibibytes(4L));
        final GzipHandler gzipHandler = factory.build(new BodySizeHandler());
        gzipHandler.addIncludedMethods("POST");
        server.addConnector(connector);
        server.setHandler(gzipHandler);
        server.start();
    }

    @AfterEach
    void tearDown() throws Exception {
        server.stop();
    }

    @Test
    void aCompressedBodyThatExpandsPastTheLimitIsRefused() throws Exception {
        final HttpTester.Response response =
                HttpTester.parseResponse(connector.getResponse(request(gzip(new byte[1024 * 1024])).generate()));

        assertThat(response.getStatus()).isEqualTo(413);
    }

    @Test
    void aCompressedBodyUnderTheLimitIsRead() throws Exception {
        final HttpTester.Response response =
                HttpTester.parseResponse(connector.getResponse(request(gzip(new byte[2048])).generate()));

        assertThat(response.getStatus()).isEqualTo(200);
        assertThat(response.getContent()).isEqualTo("read 2048");
    }

    private static HttpTester.Request request(byte[] body) {
        final HttpTester.Request request = HttpTester.newRequest();
        request.setMethod("POST");
        request.setURI("/upload");
        request.setHeader(HttpHeader.HOST.asString(), "localhost");
        request.setHeader("Connection", "close");
        request.setHeader(HttpHeader.CONTENT_ENCODING.asString(), "gzip");
        request.setHeader(HttpHeader.CONTENT_TYPE.asString(), "application/octet-stream");
        request.setContent(ByteBuffer.wrap(body));
        return request;
    }

    private static byte[] gzip(byte[] plain) throws Exception {
        final ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(compressed)) {
            gzip.write(plain);
        }
        return compressed.toByteArray();
    }

    static class BodySizeHandler extends Handler.Abstract {
        @Override
        public boolean handle(Request request, Response response, Callback callback) throws Exception {
            long size = 0;
            try (InputStream inputStream = Request.asInputStream(request)) {
                final byte[] buffer = new byte[8192];
                int read;
                while ((read = inputStream.read(buffer)) >= 0) {
                    size += read;
                }
            }
            response.setStatus(200);
            response.getHeaders().put(HttpHeader.CONTENT_TYPE, "text/plain");
            Content.Sink.write(response, true, "read " + size, callback);
            return true;
        }
    }
}
