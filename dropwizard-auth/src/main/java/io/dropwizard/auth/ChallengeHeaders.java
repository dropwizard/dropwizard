package io.dropwizard.auth;

/**
 * Builds the value of the {@code WWW-Authenticate} response header that a challenge carries.
 */
final class ChallengeHeaders {
    private ChallengeHeaders() {
    }

    /**
     * Builds the header value for the given authentication scheme and realm.
     *
     * @param prefix the authentication scheme, for example {@code Basic} or {@code Bearer}
     * @param realm  the realm to advertise to the client
     * @return the header value, for example {@code Basic realm="realm"}
     */
    static String value(String prefix, String realm) {
        return String.format("%s realm=\"%s\"", prefix, realm);
    }
}
