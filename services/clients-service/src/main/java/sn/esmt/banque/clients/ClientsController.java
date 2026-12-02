package sn.esmt.banque.clients;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@RestController
@RequestMapping("/clients")
public class ClientsController {

    public record NouveauClient(String clientId, String nom, long soldeInitial) {}

    private final RestClient mi;
    public ClientsController(RestClient mi) { this.mi = mi; }

    @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> creer(@RequestBody NouveauClient c) {
        if (c.clientId() == null || !c.clientId().matches("C\\d{3,}"))
            return ResponseEntity.badRequest().body("{\"erreur\":\"clientId invalide (ex. C004)\"}");
        String res = mi.post().uri("/clients")
                .contentType(MediaType.APPLICATION_JSON)
                .body(c)
                .retrieve().body(String.class);
        return ResponseEntity.status(201).body(res);
    }

    @ExceptionHandler(RestClientResponseException.class)
    ResponseEntity<String> erreurAmont(RestClientResponseException e) {
        return ResponseEntity.status(e.getStatusCode()).contentType(MediaType.APPLICATION_JSON)
                .body(e.getResponseBodyAsString());
    }
}
