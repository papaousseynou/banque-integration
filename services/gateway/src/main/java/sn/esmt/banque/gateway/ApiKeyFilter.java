package sn.esmt.banque.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Set;

@Component
public class ApiKeyFilter implements GlobalFilter, Ordered {

    private final Set<String> keys;

    public ApiKeyFilter(@Value("${banque.api-keys}") Set<String> keys) {
        this.keys = keys;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String key = exchange.getRequest().getHeaders().getFirst("X-API-Key");
        boolean ok = key != null && keys.stream().anyMatch(k ->
                MessageDigest.isEqual(k.getBytes(StandardCharsets.UTF_8),
                                      key.getBytes(StandardCharsets.UTF_8)));   // comparaison à temps constant
        if (!ok) {
            exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
            return exchange.getResponse().setComplete();
        }
        return chain.filter(exchange);
    }

    @Override
    public int getOrder() { return -1; }   // avant les autres filtres
}
