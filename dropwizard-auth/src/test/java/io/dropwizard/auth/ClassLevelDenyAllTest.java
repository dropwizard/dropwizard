package io.dropwizard.auth;

import io.dropwizard.auth.basic.BasicCredentialAuthFilter;
import io.dropwizard.auth.util.AuthUtil;
import io.dropwizard.logging.common.BootstrapLogging;
import jakarta.annotation.security.DenyAll;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.glassfish.jersey.servlet.ServletProperties;
import org.glassfish.jersey.test.DeploymentContext;
import org.glassfish.jersey.test.JerseyTest;
import org.glassfish.jersey.test.ServletDeploymentContext;
import org.glassfish.jersey.test.TestProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.security.Principal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A class-level {@link DenyAll} denies the methods of the annotated class, unless the method
 * carries an authorization annotation of its own.
 */
class ClassLevelDenyAllTest extends JerseyTest {
    private static final String ADMIN_ROLE = "ADMIN";
    private static final String ADMIN_USER = "good-guy";
    private static final String ADMIN_CREDENTIALS = "Basic Z29vZC1ndXk6c2VjcmV0";

    static {
        BootstrapLogging.bootstrap();
    }

    @DenyAll
    @Path("/denied")
    @Produces(MediaType.TEXT_PLAIN)
    public static class DenyAllResource {
        @GET
        @Path("no-annotation")
        public String noAnnotation() {
            return "reached";
        }

        @GET
        @Path("auth-parameter")
        public String authParameter(@Auth Principal principal) {
            return "reached by '" + principal.getName() + "'";
        }

        @PermitAll
        @GET
        @Path("permit-all")
        public String permitAll(@Auth Principal principal) {
            return "reached by '" + principal.getName() + "'";
        }

        @RolesAllowed(ADMIN_ROLE)
        @GET
        @Path("roles-allowed")
        public String rolesAllowed(@Auth Principal principal) {
            return "reached by '" + principal.getName() + "'";
        }
    }

    public static class DenyAllResourceConfig extends AbstractAuthResourceConfig {
        public DenyAllResourceConfig() {
            register(DenyAllResource.class);
        }

        @Override
        protected ContainerRequestFilter getAuthFilter() {
            final BasicCredentialAuthFilter.Builder<Principal> builder = new BasicCredentialAuthFilter.Builder<>();
            builder.setAuthorizer(AuthUtil.getTestAuthorizer(ADMIN_USER, ADMIN_ROLE));
            builder.setAuthenticator(AuthUtil.getBasicAuthenticator(List.of(ADMIN_USER)));
            return builder.buildAuthFilter();
        }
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
            .header(HttpHeaders.AUTHORIZATION, ADMIN_CREDENTIALS).get()) {
            return response.getStatus();
        }
    }

    @Test
    void deniesMethodsWithoutTheirOwnAnnotation() {
        assertThat(anonymous("/denied/no-annotation")).isEqualTo(401);
        assertThat(authenticated("/denied/no-annotation")).isEqualTo(403);
    }

    @Test
    void deniesMethodsWithAnAuthParameter() {
        assertThat(anonymous("/denied/auth-parameter")).isEqualTo(401);
        assertThat(authenticated("/denied/auth-parameter")).isEqualTo(403);
    }

    @Test
    void methodAnnotationsOverrideTheClassLevelDenial() {
        assertThat(anonymous("/denied/permit-all")).isEqualTo(401);
        assertThat(authenticated("/denied/permit-all")).isEqualTo(200);
        assertThat(authenticated("/denied/roles-allowed")).isEqualTo(200);
    }
}
