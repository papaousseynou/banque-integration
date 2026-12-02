package sn.esmt.banque.comptes;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@RestController
@RequestMapping("/comptes")
public class ComptesController {

    private final RestClient mi;
    private final String instance;

    public ComptesController(RestClient mi, @Value("${eureka.instance.instance-id}") String instance) {
        this.mi = mi;
        this.instance = instance;
    }

    @GetMapping(value = "/{id}/solde", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> solde(@PathVariable String id) {
        String json = mi.get().uri("/clients/{id}/solde", id).retrieve().body(String.class);
        return ResponseEntity.ok().header("X-Instance", instance).body(json);
    }

    /** Erreur métier de MI (ex. 422 client inconnu) : on la relaie telle quelle. */
    @ExceptionHandler(RestClientResponseException.class)
    ResponseEntity<String> erreurAmont(RestClientResponseException e) {
        return ResponseEntity.status(e.getStatusCode())
                .contentType(MediaType.APPLICATION_JSON)
                .body(e.getResponseBodyAsString());
    }

    /** MI injoignable : 502 Bad Gateway. */
    @ExceptionHandler(ResourceAccessException.class)
    ResponseEntity<String> amontInjoignable(ResourceAccessException e) {
        return ResponseEntity.status(502)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"erreur\":\"WSO2 MI injoignable\"}");
    }
}
