package io.dropwizard.request.logging.layout;

import ch.qos.logback.access.common.pattern.RequestHeaderConverter;
import ch.qos.logback.access.common.spi.IAccessEvent;
import ch.qos.logback.classic.LoggerContext;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EscapingAccessConverterTest {

    private final IAccessEvent event = mock(IAccessEvent.class);

    private EscapingAccessConverter userAgentConverter() {
        final EscapingAccessConverter converter = new EscapingAccessConverter(new RequestHeaderConverter());
        converter.setContext(mock(LoggerContext.class));
        converter.setOptionList(List.of("User-Agent"));
        converter.start();
        return converter;
    }

    @Test
    void forwardsOptionsToTheDecoratedConverter() {
        when(event.getRequestHeader("User-Agent")).thenReturn("curl/8.1.2");

        assertThat(userAgentConverter().convert(event)).isEqualTo("curl/8.1.2");
        assertThat(userAgentConverter().getDelegate()).isInstanceOf(RequestHeaderConverter.class);
    }

    @Test
    void escapesQuotesInAHeaderValue() {
        when(event.getRequestHeader("User-Agent")).thenReturn("curl/8.1.2\" 500 0 \"-\" \"forged");

        assertThat(userAgentConverter().convert(event))
            .isEqualTo("curl/8.1.2\\\" 500 0 \\\"-\\\" \\\"forged");
    }

    @Test
    void keepsAValueThatNeedsNoEscaping() {
        assertThat(AccessLogEscaping.escape("GET /ünïcodé?a=b HTTP/1.1")).isEqualTo("GET /ünïcodé?a=b HTTP/1.1");
        assertThat(AccessLogEscaping.escapeNullable(null)).isNull();
    }

    @Test
    void escapesTheCharactersThatRestructureARecord() {
        assertThat(AccessLogEscaping.escape("quote\"here")).isEqualTo("quote\\\"here");
        assertThat(AccessLogEscaping.escape("back\\slash")).isEqualTo("back\\\\slash");
        assertThat(AccessLogEscaping.escape("line\nbreak")).isEqualTo("line\\nbreak");
        assertThat(AccessLogEscaping.escape("carriage\rreturn")).isEqualTo("carriage\\rreturn");
        assertThat(AccessLogEscaping.escape("tab\there")).isEqualTo("tab\\there");
        assertThat(AccessLogEscaping.escape("null\u0000byte")).isEqualTo("null\\x00byte");
        assertThat(AccessLogEscaping.escape("escape\u001bsequence")).isEqualTo("escape\\x1bsequence");
        assertThat(AccessLogEscaping.escape("delete\u007fcharacter")).isEqualTo("delete\\x7fcharacter");
    }
}
