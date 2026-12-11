package io.dropwizard.auth.oauth;

import io.dropwizard.auth.AuthFilter;
import io.dropwizard.auth.Authenticator;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.SecurityContext;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.security.Principal;

@Priority(Priorities.AUTHENTICATION)
public class OAuthCredentialAuthFilter<P extends Principal> extends AuthFilter<String, P> {

    /**
     * Query parameter used to pass Bearer token. Only consulted when
     * {@link Builder#setAcceptTokenInQueryParameter(boolean)} has enabled it.
     *
     * @see <a href="https://tools.ietf.org/html/rfc6750#section-2.3">The OAuth 2.0 Authorization Framework: Bearer Token Usage</a>
     */
    public static final String OAUTH_ACCESS_TOKEN_PARAM = "access_token";

    private boolean acceptTokenInQueryParameter;

    private OAuthCredentialAuthFilter() {
    }

    @Override
    public void filter(final ContainerRequestContext requestContext) throws IOException {
        String credentials = getCredentials(requestContext.getHeaders().getFirst(HttpHeaders.AUTHORIZATION));

        // A token in the query string is written verbatim to the request log, sent on in Referer headers
        // and kept in browser history and proxy logs, so RFC 6750 section 2.3 restricts the query
        // parameter to clients that cannot use the Authorization header. Read it only when the
        // application has asked for it.
        if (credentials == null && acceptTokenInQueryParameter) {
            credentials = requestContext.getUriInfo().getQueryParameters().getFirst(OAUTH_ACCESS_TOKEN_PARAM);
        }

        if (!authenticate(requestContext, credentials, SecurityContext.BASIC_AUTH)) {
            throw unauthorizedHandler.buildException(prefix, realm);
        }
    }

    /**
     * Parses a value of the `Authorization` header in the form of `Bearer a892bf3e284da9bb40648ab10`.
     *
     * @param header the value of the `Authorization` header
     * @return a token
     */
    @Nullable
    private String getCredentials(String header) {
        if (header == null) {
            return null;
        }

        final int space = header.indexOf(' ');
        if (space <= 0) {
            return null;
        }

        final String method = header.substring(0, space);
        if (!prefix.equalsIgnoreCase(method)) {
            return null;
        }

        return header.substring(space + 1);
    }

    /**
     * Builder for {@link OAuthCredentialAuthFilter}.
     * <p>An {@link Authenticator} must be provided during the building process.</p>
     *
     * @param <P> the type of the principal
     */
    public static class Builder<P extends Principal>
            extends AuthFilterBuilder<String, P, OAuthCredentialAuthFilter<P>> {

        private boolean acceptTokenInQueryParameter;

        /**
         * Allows the bearer token to be read from the
         * {@value OAuthCredentialAuthFilter#OAUTH_ACCESS_TOKEN_PARAM} query parameter when the
         * {@code Authorization} header is absent. Disabled by default, because a token in the request URI is
         * recorded by the request log and leaks through {@code Referer} headers, browser history and proxy logs.
         *
         * <p>Call this before the inherited setters, which return the base builder type.</p>
         *
         * @param acceptTokenInQueryParameter whether to accept the token as a query parameter
         * @return the current builder
         * @see <a href="https://tools.ietf.org/html/rfc6750#section-2.3">RFC 6750: URI Query Parameter</a>
         * @since 5.0.3
         */
        public Builder<P> setAcceptTokenInQueryParameter(boolean acceptTokenInQueryParameter) {
            this.acceptTokenInQueryParameter = acceptTokenInQueryParameter;
            return this;
        }

        @Override
        protected OAuthCredentialAuthFilter<P> newInstance() {
            final OAuthCredentialAuthFilter<P> filter = new OAuthCredentialAuthFilter<>();
            filter.acceptTokenInQueryParameter = acceptTokenInQueryParameter;
            return filter;
        }
    }
}
