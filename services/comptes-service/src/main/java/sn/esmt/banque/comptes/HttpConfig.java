package sn.esmt.banque.comptes;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
class HttpConfig {
    @Bean
    RestClient mi(@Value("${banque.mi-url}") String url) {
        return RestClient.builder().baseUrl(url).build();
    }
}
