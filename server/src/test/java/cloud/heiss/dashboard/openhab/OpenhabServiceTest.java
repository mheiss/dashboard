package cloud.heiss.dashboard.openhab;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.net.InetSocketAddress;
import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import com.sun.net.httpserver.HttpServer;

import cloud.heiss.dashboard.config.DashboardConfig;
import cloud.heiss.dashboard.config.IntegrationProxyConfig;
import cloud.heiss.dashboard.protect.MotionSnapshots;

class OpenhabServiceTest {

    @Test
    void authenticatesWebSocketAndRestWithRawToken() throws Exception {
        var requests = new LinkedBlockingQueue<List<String>>();
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            requests.add(List.of(exchange.getRequestURI().getPath(), exchange.getRequestHeaders().getFirst("Authorization"),
                    Optional.ofNullable(exchange.getRequestHeaders().getFirst("Sec-WebSocket-Protocol")).orElse("")));
            exchange.sendResponseHeaders(exchange.getRequestURI().getPath().equals("/ws") ? 401 : 200, -1);
            exchange.close();
        });
        server.start();

        var service = new OpenhabService();
        try {
            service.config = mock(DashboardConfig.class, RETURNS_DEEP_STUBS);
            when(service.config.openhab().items().security()).thenReturn(Optional.empty());
            when(service.config.openhab().items().pin()).thenReturn(Optional.of("pin"));
            when(service.config.openhab().items().doorbell()).thenReturn(Optional.empty());
            when(service.config.openhab().doorbellCamera()).thenReturn(Optional.empty());
            when(service.config.protect().cameras()).thenReturn(List.of());
            service.proxy = mock(IntegrationProxyConfig.class);
            when(service.proxy.openhabUrl())
                    .thenReturn(Optional.of(URI.create("http://127.0.0.1:" + server.getAddress().getPort())));
            when(service.proxy.openhabToken()).thenReturn(Optional.of("oh.test.token"));
            when(service.proxy.connectTimeoutMs()).thenReturn(5000);
            when(service.proxy.requestTimeoutMs()).thenReturn(5000L);
            service.snapshots = mock(MotionSnapshots.class);
            service.initialize();

            service.maintainConnection();
            assertEquals(List.of("/ws", "Bearer oh.test.token", ""), requests.poll(5, TimeUnit.SECONDS));
            assertTrue(service.submitPin("1234"));
            assertEquals(List.of("/rest/items/pin", "Bearer oh.test.token", ""), requests.poll(5, TimeUnit.SECONDS));
            assertNull(requests.poll());
        } finally {
            service.close();
            server.stop(0);
        }
    }
}
