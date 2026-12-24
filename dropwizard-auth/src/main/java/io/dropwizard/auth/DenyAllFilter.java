package io.dropwizard.auth;

import jakarta.annotation.Priority;
import jakarta.annotation.security.DenyAll;
import jakarta.annotation.security.PermitAll;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.FeatureContext;
import org.glassfish.jersey.server.model.AnnotatedMethod;

/**
 * Rejects every request to the resource methods it is bound to, enforcing a class-level
 * {@link DenyAll}. It runs at {@link Priorities#AUTHORIZATION}, after the auth filter, so a request
 * without credentials is answered with a 401 and one with valid credentials with a 403, the same as
 * for a method-level {@link DenyAll}.
 */
@Priority(Priorities.AUTHORIZATION)
final class DenyAllFilter implements ContainerRequestFilter {

    private static final DenyAllFilter INSTANCE = new DenyAllFilter();

    /**
     * Binds this filter to {@code method} if {@code resourceClass} carries a class-level
     * {@link DenyAll} that the method has no authorization annotation of its own to override, and
     * reports whether it did. {@code RolesAllowedDynamicFeature} only reads {@link DenyAll} off
     * methods, so a class-level one is otherwise ignored and leaves the methods reachable.
     *
     * @param context       the feature context of the resource method
     * @param resourceClass the class declaring the resource method
     * @param method        the resource method
     * @return {@code true}, if the method is denied by a class-level {@link DenyAll}
     */
    static boolean registerIfDeniedByClass(FeatureContext context, Class<?> resourceClass, AnnotatedMethod method) {
        if (resourceClass.getAnnotation(DenyAll.class) == null
            || method.isAnnotationPresent(RolesAllowed.class)
            || method.isAnnotationPresent(PermitAll.class)
            || method.isAnnotationPresent(DenyAll.class)) {
            return false;
        }
        context.register(INSTANCE);
        return true;
    }

    private DenyAllFilter() {
    }

    @Override
    public void filter(ContainerRequestContext requestContext) {
        throw new ForbiddenException();
    }
}
