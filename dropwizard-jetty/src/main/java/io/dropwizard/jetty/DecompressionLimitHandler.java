package io.dropwizard.jetty;

import org.eclipse.jetty.http.HttpStatus;
import org.eclipse.jetty.io.Content;
import org.eclipse.jetty.server.Handler;
import org.eclipse.jetty.server.Request;
import org.eclipse.jetty.server.Response;
import org.eclipse.jetty.util.Callback;

import java.io.IOException;

/**
 * Stops a request body from expanding past a number of bytes. It belongs below the gzip handler, so it counts the
 * bytes after decompression and not the compressed ones a client sends. A request that goes over the limit is
 * answered with 413 and its body is not read any further.
 */
class DecompressionLimitHandler extends Handler.Wrapper {

    private final long maxBytes;

    DecompressionLimitHandler(Handler handler, long maxBytes) {
        super(handler);
        this.maxBytes = maxBytes;
    }

    @Override
    public boolean handle(Request request, Response response, Callback callback) throws Exception {
        LimitedRequest limited = new LimitedRequest(request, maxBytes);
        boolean handled;
        try {
            handled = super.handle(limited, response, callback);
        } catch (Exception e) {
            if (limited.isExceeded() && !response.isCommitted()) {
                return tooLarge(limited, response, callback);
            }
            throw e;
        }
        if (limited.isExceeded() && !response.isCommitted()) {
            return tooLarge(limited, response, callback);
        }
        return handled;
    }

    private boolean tooLarge(Request request, Response response, Callback callback) {
        Response.writeError(request, response, callback, HttpStatus.PAYLOAD_TOO_LARGE_413,
                "The decompressed request body is larger than " + maxBytes + " bytes.");
        return true;
    }

    private static class LimitedRequest extends Request.Wrapper {

        private final long maxBytes;
        private long read;
        private boolean exceeded;

        LimitedRequest(Request wrapped, long maxBytes) {
            super(wrapped);
            this.maxBytes = maxBytes;
        }

        @Override
        public Content.Chunk read() {
            Content.Chunk chunk = super.read();
            if (chunk != null && !chunk.isLast()) {
                read += chunk.remaining();
                if (read > maxBytes) {
                    exceeded = true;
                    chunk.release();
                    return Content.Chunk.from(new IOException(
                            "The decompressed request body is larger than " + maxBytes + " bytes."), true);
                }
            }
            return chunk;
        }

        boolean isExceeded() {
            return exceeded;
        }
    }
}
