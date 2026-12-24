package io.dropwizard.request.logging.layout;

import ch.qos.logback.access.common.PatternLayout;
import ch.qos.logback.access.common.pattern.AccessConverter;
import ch.qos.logback.access.common.pattern.RemoteUserConverter;
import ch.qos.logback.access.common.pattern.RequestCookieConverter;
import ch.qos.logback.access.common.pattern.RequestHeaderConverter;
import ch.qos.logback.access.common.pattern.ResponseHeaderConverter;
import ch.qos.logback.core.Context;

import java.util.TimeZone;
import java.util.function.Supplier;

/**
 * A base layout for Logback Access request logs.
 * <ul>
 *     <li>Extends {@link PatternLayout}.</li>
 *     <li>Disables pattern headers.</li>
 *     <li>Sets the pattern to the given timezone.</li>
 *     <li>Escapes the client-supplied fields, so a request cannot forge log fields or records.</li>
 * </ul>
 */
public class LogbackAccessRequestLayout extends PatternLayout {

    static  {
        // Replace the buggy default converter which don't work async appenders
        PatternLayout.ACCESS_DEFAULT_CONVERTER_SUPPLIER_MAP.put("requestParameter", SafeRequestParameterConverter::new);
        PatternLayout.ACCESS_DEFAULT_CONVERTER_SUPPLIER_MAP.put("reqParameter", SafeRequestParameterConverter::new);

        // Every conversion word that renders a single field whose text the client chose. The pattern below
        // quotes two of them and every record ends at a line separator, so the value is escaped before it
        // reaches the log. The body dumps (%requestContent, %responseContent, %fullRequest, %fullResponse)
        // are left verbatim, since capturing the bytes as they were is what they are for.
        registerEscaping(RequestHeaderConverter::new, "i", "header");
        registerEscaping(RemoteUserConverter::new, "u", "user");
        registerEscaping(RequestCookieConverter::new, "reqCookie", "requestCookie");
        registerEscaping(ResponseHeaderConverter::new, "responseHeader");
    }

    private static void registerEscaping(Supplier<AccessConverter> converter, String... conversionWords) {
        for (String conversionWord : conversionWords) {
            PatternLayout.ACCESS_DEFAULT_CONVERTER_SUPPLIER_MAP.put(
                    conversionWord, () -> new EscapingAccessConverter(converter.get()));
        }
    }

    public LogbackAccessRequestLayout(Context context, TimeZone timeZone) {
        setOutputPatternAsHeader(false);
        setPattern("%h %l %u [%t{dd/MMM/yyyy:HH:mm:ss Z," + timeZone.getID()
                + "}] \"%r\" %s %b \"%i{Referer}\" \"%i{User-Agent}\" %D");
        setContext(context);
    }
}
