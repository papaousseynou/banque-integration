package sn.esmt.banque.virements;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/virements")
public class VirementsController {

    public record VirementRequest(String reference, String source, String destination, long montant) {}

    private final ComptesClient comptes;
    private final RestClient mi;

    public VirementsController(ComptesClient comptes, RestClient mi) {
        this.comptes = comptes;
        this.mi = mi;
    }

    @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Object> virer(@RequestBody VirementRequest req) {
        if (req.montant() <= 0)
            return erreur(400, "Montant invalide");

        Long solde = comptes.solde(req.source());
        if (solde == null)                          return erreur(503, "Solde indisponible, réessayez");
        if (solde == ComptesClient.INCONNU)         return erreur(404, "Client inconnu : " + req.source());
        if (solde < req.montant())                  return erreur(422, "Fonds insuffisants");

        String ref = (req.reference() == null || req.reference().isBlank())
                ? "VIR-" + UUID.randomUUID().toString().substring(0, 12)
                : req.reference();

        String res = mi.post().uri("/transferts")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("reference", ref, "source", req.source(),
                             "destination", req.destination(), "montant", req.montant()))
                .retrieve().body(String.class);
        return ResponseEntity.ok(res);
    }

    @ExceptionHandler(RestClientResponseException.class)
    ResponseEntity<String> erreurAmont(RestClientResponseException e) {
        return ResponseEntity.status(e.getStatusCode())
                .contentType(MediaType.APPLICATION_JSON)
                .body(e.getResponseBodyAsString());
    }

    private static ResponseEntity<Object> erreur(int status, String msg) {
        return ResponseEntity.status(status).body(Map.of("erreur", msg));
    }
}
