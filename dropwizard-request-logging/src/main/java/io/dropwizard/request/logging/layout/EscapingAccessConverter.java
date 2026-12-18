package io.dropwizard.request.logging.layout;

import ch.qos.logback.access.common.pattern.AccessConverter;
import ch.qos.logback.access.common.spi.IAccessEvent;
import ch.qos.logback.core.Context;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * Decorates an {@link AccessConverter} that renders a free-form value, such as a request header or the request
 * body, and runs its output through {@link AccessLogEscaping}. Options, context and lifecycle are forwarded to
 * the decorated converter, so it behaves exactly as it does when used directly.
 */
class EscapingAccessConverter extends AccessConverter {

    private final AccessConverter delegate;

    EscapingAccessConverter(AccessConverter delegate) {
        this.delegate = delegate;
    }

    @Override
    public void setOptionList(List<String> optionList) {
        super.setOptionList(optionList);
        delegate.setOptionList(optionList);
    }

    @Override
    public void setContext(Context context) {
        super.setContext(context);
        delegate.setContext(context);
    }

    @Override
    public void start() {
        delegate.start();
        super.start();
    }

    @Override
    public void stop() {
        delegate.stop();
        super.stop();
    }

    @Override
    @Nullable
    public String convert(IAccessEvent accessEvent) {
        return AccessLogEscaping.escapeNullable(delegate.convert(accessEvent));
    }

    AccessConverter getDelegate() {
        return delegate;
    }
}
