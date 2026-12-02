package sn.esmt.banque;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class BanqueService {

    public record TransferResult(String reference, String statut, long soldeSource) {}

    private static class Compte {
        final String nom;
        long solde;
        Compte(String nom, long solde) { this.nom = nom; this.solde = solde; }
    }

    private final Map<String, Compte> comptes = new HashMap<>();
    /** référence -> résultat : garantit l'idempotence des opérations. */
    private record Operation(String type, String source, String destination, long montant, TransferResult result) {}

    private final Map<String, Operation> operations = new HashMap<>();

    @PostConstruct
    void init() {
        comptes.put("C001", new Compte("Awa Diop", 150_000));
        comptes.put("C002", new Compte("Moussa Ndiaye", 50_000));
        comptes.put("C003", new Compte("Fatou Sow", 0));
    }

    public synchronized long solde(String clientId) {
        return compte(clientId).solde;
    }

    public synchronized void addClient(String clientId, String nom, long soldeInitial) {
        if (clientId == null || !clientId.matches("C\\d{3,}"))
            throw new BanqueException("Identifiant invalide : " + clientId);
        if (comptes.containsKey(clientId))
            throw new BanqueException("Client déjà existant : " + clientId);
        if (soldeInitial < 0)
            throw new BanqueException("Solde initial négatif interdit");
        comptes.put(clientId, new Compte(nom, soldeInitial));
    }

    public synchronized TransferResult transfer(String reference, String source,
                                                String destination, long montant) {
        if (reference == null || !reference.matches("[A-Za-z0-9_-]{1,64}"))
            throw new BanqueException("Référence invalide");
        var deja = operations.get(reference);
        if (deja != null) return resultatRejeu(deja, "virement", source, destination, montant);

        if (montant <= 0) throw new BanqueException("Montant invalide : " + montant);
        if (java.util.Objects.equals(source, destination)) throw new BanqueException("Source et destination identiques");

        var src = compte(source);
        var dst = compte(destination);
        if (src.solde < montant) throw new BanqueException("Solde insuffisant pour " + source);

        if (dst.solde > Long.MAX_VALUE - montant) throw new BanqueException("Plafond du solde dépassé");
        src.solde -= montant;
        dst.solde += montant;
        var result = new TransferResult(reference, "EXECUTE", src.solde);
        operations.put(reference, new Operation("virement", source, destination, montant, result));
        return result;
    }

    public synchronized TransferResult pay(String reference, String clientId,
                                           String beneficiaire, long montant) {
        if (reference == null || !reference.matches("[A-Za-z0-9_-]{1,64}"))
            throw new BanqueException("Référence invalide");
        var deja = operations.get(reference);
        if (deja != null) return resultatRejeu(deja, "paiement", clientId, beneficiaire, montant);
        if (montant <= 0) throw new BanqueException("Montant invalide : " + montant);
        var c = compte(clientId);
        if (c.solde < montant) throw new BanqueException("Solde insuffisant pour " + clientId);
        c.solde -= montant;
        var result = new TransferResult(reference, "PAYE", c.solde);
        operations.put(reference, new Operation("paiement", clientId, beneficiaire, montant, result));
        return result;
    }

    private TransferResult resultatRejeu(Operation deja, String type, String source, String destination, long montant) {
        if (!java.util.Objects.equals(deja.source(), source) ||
            !java.util.Objects.equals(deja.destination(), destination) ||
            !deja.type().equals(type) || deja.montant() != montant)
            throw new BanqueException("Référence déjà utilisée pour une autre opération");
        return deja.result();
    }

    private Compte compte(String id) {
        var c = comptes.get(id);
        if (c == null) throw new BanqueException("Client inconnu : " + id);
        return c;
    }
}
