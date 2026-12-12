package io.dropwizard.request.logging.layout;

import org.jspecify.annotations.Nullable;

import java.util.HexFormat;

/**
 * Neutralizes the characters that let a value written to the access log restructure the log record.
 * <p>
 * The combined log format wraps several free-form fields in double quotes, and every record is terminated by a
 * line separator, so a value that contains {@code "} forges extra fields and one that contains a line break
 * forges whole records. The escaping is the same one httpd applies to those fields: {@code \"}, {@code \\},
 * {@code \n}, {@code \r}, {@code \t}, and {@code \xHH} for any other control character.
 */
final class AccessLogEscaping {

    private AccessLogEscaping() { /* singleton */ }

    @Nullable
    static String escapeNullable(@Nullable String value) {
        return value == null ? null : escape(value);
    }

    static String escape(String value) {
        int start = 0;
        while (start < value.length() && !mustEscape(value.charAt(start))) {
            start++;
        }
        if (start == value.length()) {
            return value;
        }

        final StringBuilder escaped = new StringBuilder(value.length() + 8).append(value, 0, start);
        for (int i = start; i < value.length(); i++) {
            final char c = value.charAt(i);
            switch (c) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (mustEscape(c)) {
                        escaped.append("\\x").append(HexFormat.of().toHexDigits((byte) c));
                    } else {
                        escaped.append(c);
                    }
                }
            }
        }
        return escaped.toString();
    }

    private static boolean mustEscape(char c) {
        return c == '"' || c == '\\' || c < ' ' || c == 0x7f;
    }
}
