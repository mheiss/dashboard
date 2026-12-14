package cloud.heiss.dashboard.proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;

import cloud.heiss.dashboard.config.IntegrationProxyConfig;
import io.vertx.core.MultiMap;
import io.vertx.core.http.WebSocketConnectOptions;

class OpenhabProxyTest {

    @Test
    void authenticatesUpstreamRequestsWithoutForwardingClientCredentials() {
        var config = mock(IntegrationProxyConfig.class);
        when(config.openhabToken()).thenReturn(Optional.of("oh.test.token"));

        var rest = new OpenhabProxy();
        rest.config = config;
        var restHeaders = MultiMap.caseInsensitiveMultiMap().set("X-OPENHAB-TOKEN", "client-token");
        rest.configureHttpHeaders(restHeaders);
        assertEquals("Bearer oh.test.token", restHeaders.get("Authorization"));
        assertNull(restHeaders.get("X-OPENHAB-TOKEN"));

        var socket = new OpenhabWebSocketProxy();
        socket.config = config;
        var socketHeaders = MultiMap.caseInsensitiveMultiMap().set("X-OPENHAB-TOKEN", "client-token");
        var options = new WebSocketConnectOptions().setHeaders(socketHeaders);
        socket.configure(options);
        assertEquals("Bearer oh.test.token", options.getHeaders().get("Authorization"));
        assertNull(options.getHeaders().get("X-OPENHAB-TOKEN"));
        assertTrue(options.getSubProtocols() == null || options.getSubProtocols().isEmpty());
    }
}
