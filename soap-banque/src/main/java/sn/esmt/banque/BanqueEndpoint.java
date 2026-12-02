package sn.esmt.banque;

import org.springframework.ws.server.endpoint.annotation.Endpoint;
import org.springframework.ws.server.endpoint.annotation.PayloadRoot;
import org.springframework.ws.server.endpoint.annotation.RequestPayload;
import org.springframework.ws.server.endpoint.annotation.ResponsePayload;
import sn.esmt.banque.ws.gen.*;

@Endpoint
public class BanqueEndpoint {

    private static final String NS = "http://esmt.sn/banque";
    private final BanqueService service;

    public BanqueEndpoint(BanqueService service) {
        this.service = service;
    }

    @PayloadRoot(namespace = NS, localPart = "getSoldeRequest")
    @ResponsePayload
    public GetSoldeResponse getSolde(@RequestPayload GetSoldeRequest req) {
        var res = new GetSoldeResponse();
        res.setClientId(req.getClientId());
        res.setSolde(service.solde(req.getClientId()));
        res.setDevise("FCFA");
        return res;
    }

    @PayloadRoot(namespace = NS, localPart = "addClientRequest")
    @ResponsePayload
    public AddClientResponse addClient(@RequestPayload AddClientRequest req) {
        service.addClient(req.getClientId(), req.getNom(), req.getSoldeInitial());
        var res = new AddClientResponse();
        res.setClientId(req.getClientId());
        res.setStatut("CREE");
        return res;
    }

    @PayloadRoot(namespace = NS, localPart = "addTransferRequest")
    @ResponsePayload
    public AddTransferResponse addTransfer(@RequestPayload AddTransferRequest req) {
        var r = service.transfer(req.getReference(), req.getSource(),
                                 req.getDestination(), req.getMontant());
        var res = new AddTransferResponse();
        res.setReference(r.reference());
        res.setStatut(r.statut());
        res.setSoldeSource(r.soldeSource());
        return res;
    }

    @PayloadRoot(namespace = NS, localPart = "addPaymentRequest")
    @ResponsePayload
    public AddPaymentResponse addPayment(@RequestPayload AddPaymentRequest req) {
        var r = service.pay(req.getReference(), req.getClientId(),
                            req.getBeneficiaire(), req.getMontant());
        var res = new AddPaymentResponse();
        res.setReference(r.reference());
        res.setStatut(r.statut());
        return res;
    }
}
