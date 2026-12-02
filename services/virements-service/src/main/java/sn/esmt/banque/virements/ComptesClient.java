package sn.esmt.banque.virements;

import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;
import org.springframework.stereotype.Service;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Service
public class ComptesClient {

    public record SoldeDto(String clientId, long solde, String devise) {}

    /** Valeur sentinelle : le client n'existe pas (erreur métier, pas une panne). */
    public static final long INCONNU = -1L;

    private final RestClient comptes;
    private final CircuitBreakerFactory<?, ?> cbFactory;

    public ComptesClient(@LoadBalanced RestClient.Builder lbBuilder, CircuitBreakerFactory<?, ?> cbFactory) {
        this.comptes = lbBuilder.baseUrl("http://comptes-service").build();   // nom logique, jamais d'IP
        this.cbFactory = cbFactory;
    }

    /** @return le solde, {@link #INCONNU}, ou null si comptes-service est indisponible (repli). */
    public Long solde(String id) {
        return cbFactory.create("comptes").run(
                () -> {
                    try {
                        return comptes.get().uri("/comptes/{id}/solde", id)
                                .retrieve().body(SoldeDto.class).solde();
                    } catch (HttpClientErrorException e) {
                        return INCONNU;   // 4xx : on ne le compte pas comme une panne
                    }
                },
                ex -> null);              // repli : service indisponible
    }
}
