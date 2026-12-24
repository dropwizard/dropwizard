package io.dropwizard.auth.principal;

import io.dropwizard.auth.AbstractAuthResourceConfig;
import io.dropwizard.auth.Auth;
import io.dropwizard.auth.PolymorphicAuthDynamicFeature;
import io.dropwizard.auth.PolymorphicAuthValueFactoryProvider;
import io.dropwizard.auth.basic.BasicCredentialAuthFilter;
import io.dropwizard.auth.basic.BasicCredentials;
import io.dropwizard.logging.common.BootstrapLogging;
import jakarta.annotation.security.DenyAll;
import jakarta.annotation.security.PermitAll;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.DynamicFeature;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.glassfish.jersey.internal.inject.AbstractBinder;
import org.glassfish.jersey.servlet.ServletProperties;
import org.glassfish.jersey.test.DeploymentContext;
import org.glassfish.jersey.test.JerseyTest;
import org.glassfish.jersey.test.ServletDeploymentContext;
import org.glassfish.jersey.test.TestProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.security.Principal;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A class-level {@link DenyAll} is also honored when the auth filters are registered through
 * {@link PolymorphicAuthDynamicFeature}.
 */
class PolymorphicClassLevelDenyAllTest extends JerseyTest {
    private static final String VALID_USER = "good-guy";
    private static final String VALID_CREDENTIALS = "Basic Z29vZC1ndXk6c2VjcmV0";

    static {
        BootstrapLogging.bootstrap();
    }

    @DenyAll
    @Path("/denied")
    @Produces(MediaType.TEXT_PLAIN)
    public static class DenyAllResource {
        @GET
        @Path("auth-parameter")
        public String authParameter(@Auth JsonPrincipal principal) {
            return "reached by '" + principal.getName() + "'";
        }

        @PermitAll
        @GET
        @Path("permit-all")
        public String permitAll(@Auth JsonPrincipal principal) {
            return "reached by '" + principal.getName() + "'";
        }
    }

    public static class DenyAllResourceConfig extends AbstractAuthResourceConfig {
        public DenyAllResourceConfig() {
            register(DenyAllResource.class);
        }

        @Override
        protected Class<? extends Principal> getPrincipalClass() {
            return JsonPrincipal.class;
        }

        @Override
        protected ContainerRequestFilter getAuthFilter() {
            return requestContext -> {
                throw new AssertionError("getAuthFilter result must not be invoked");
            };
        }

        @Override
        protected AbstractBinder getAuthBinder() {
            return new PolymorphicAuthValueFactoryProvider.Binder<>(Set.of(JsonPrincipal.class));
        }

        @Override
        protected DynamicFeature getAuthDynamicFeature(ContainerRequestFilter authFilter) {
            final BasicCredentialAuthFilter<JsonPrincipal> jsonAuthFilter =
                new BasicCredentialAuthFilter.Builder<JsonPrincipal>()
                    .setAuthenticator(PolymorphicClassLevelDenyAllTest::authenticate)
                    .buildAuthFilter();
            return new PolymorphicAuthDynamicFeature<>(Map.of(JsonPrincipal.class, jsonAuthFilter));
        }
    }

    private static Optional<JsonPrincipal> authenticate(BasicCredentials credentials) {
        return VALID_USER.equals(credentials.getUsername())
            ? Optional.of(new JsonPrincipal(credentials.getUsername()))
            : Optional.empty();
    }

    @Override
    @BeforeEach
    public void setUp() throws Exception {
        super.setUp();
    }

    @Override
    @AfterEach
    public void tearDown() throws Exception {
        super.tearDown();
    }

    @Override
    protected DeploymentContext configureDeployment() {
        forceSet(TestProperties.CONTAINER_PORT, "0");
        return ServletDeploymentContext.builder(new DenyAllResourceConfig())
            .initParam(ServletProperties.JAXRS_APPLICATION_CLASS, DenyAllResourceConfig.class.getName())
            .build();
    }

    private int anonymous(String path) {
        try (Response response = target(path).request().get()) {
            return response.getStatus();
        }
    }

    private int authenticated(String path) {
        try (Response response = target(path).request()
            .header(HttpHeaders.AUTHORIZATION, VALID_CREDENTIALS).get()) {
            return response.getStatus();
        }
    }

    @Test
    void deniesMethodsWithoutTheirOwnAnnotation() {
        assertThat(anonymous("/denied/auth-parameter")).isEqualTo(401);
        assertThat(authenticated("/denied/auth-parameter")).isEqualTo(403);
    }

    @Test
    void methodAnnotationsOverrideTheClassLevelDenial() {
        assertThat(authenticated("/denied/permit-all")).isEqualTo(200);
    }
}
