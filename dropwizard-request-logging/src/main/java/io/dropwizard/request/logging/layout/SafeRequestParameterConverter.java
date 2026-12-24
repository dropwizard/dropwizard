package io.dropwizard.request.logging.layout;

import ch.qos.logback.access.common.pattern.AccessConverter;
import ch.qos.logback.access.common.spi.IAccessEvent;
import ch.qos.logback.core.util.OptionHelper;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;

/**
 * A safe version of {@link ch.qos.logback.access.common.pattern.RequestParameterConverter} which works
 * with async appenders. It loads request parameters from a cached map rather than trying to load
 * request data from the original request which may be closed.
 */
public class SafeRequestParameterConverter extends AccessConverter {

    @Nullable
    private String key;

    @Override
    public void start() {
        key = getFirstOption();
        if (OptionHelper.isNullOrEmptyOrAllSpaces(key)) {
            addWarn("Missing key for the request parameter");
        } else {
            super.start();
        }
    }

    @Override
    public String convert(IAccessEvent accessEvent) {
        if (!isStarted()) {
            return "INACTIVE_REQUEST_PARAM_CONV";
        }

        // This call should be safe, because the request map is cached beforehand
        final String[] paramArray = accessEvent.getRequestParameterMap().get(key);
        // Parameter values are percent-decoded, so unlike a header value they can hold a line break and end
        // the log record early
        if (paramArray == null || paramArray.length == 0) {
            return "-";
        } else if (paramArray.length == 1) {
            return AccessLogEscaping.escape(paramArray[0]);
        } else {
            return AccessLogEscaping.escape(Arrays.toString(paramArray));
        }
    }
}
