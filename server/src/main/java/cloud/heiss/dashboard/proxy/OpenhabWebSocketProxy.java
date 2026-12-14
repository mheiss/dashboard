package cloud.heiss.dashboard.proxy;

import java.util.ArrayList;

import io.quarkus.vertx.http.HttpServerOptionsCustomizer;
import io.vertx.core.http.HttpServerOptions;
import io.vertx.core.http.WebSocketConnectOptions;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class OpenhabWebSocketProxy extends WebSocketProxy implements HttpServerOptionsCustomizer {

    private static final String OPENHAB_WS_PROTOCOL = "org.openhab.ws.protocol.default";

    @Override
    protected void configure(WebSocketConnectOptions options) {
        options.getHeaders().remove("X-OPENHAB-TOKEN");
        options.getHeaders().set("Authorization", "Bearer " + config.openhabToken().orElseThrow());
        options.setAllowOriginHeader(true);
    }

    @Override
    public void customizeHttpServer(HttpServerOptions options) {
        configureSubProtocols(options);
    }

    @Override
    public void customizeHttpsServer(HttpServerOptions options) {
        configureSubProtocols(options);
    }

    @Override
    public void customizeDomainSocketServer(HttpServerOptions options) {
        configureSubProtocols(options);
    }

    private void configureSubProtocols(HttpServerOptions options) {
        var protocols = new ArrayList<>(options.getWebSocketSubProtocols());
        if (!protocols.contains(OPENHAB_WS_PROTOCOL)) {
            protocols.add(OPENHAB_WS_PROTOCOL);
            options.setWebSocketSubProtocols(protocols);
        }
    }
}