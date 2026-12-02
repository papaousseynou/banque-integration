# Architecture de la plateforme Banque

```mermaid
flowchart LR
  A["Agent IA ou client de démonstration"] -->|"MCP · lecture et confirmation"| M["Serveur MCP"]
  M -->|"GET solde"| G["Spring Cloud Gateway"]
  M -->|"POST webhook après accord"| N["n8n"]
  N -->|"GET solde · POST transfert"| G
  N -->|"Courriel fictif"| P["Mailpit"]
  G -->|"REST /banque"| W["WSO2 MI"]
  G -->|"Routage par nom"| S["Clients · Comptes (2 instances) · Virements"]
  E["Eureka"] -. "Registre de services" .- S
  E -. "Découverte" .- G
  S -->|"REST"| W
  W -->|"SOAP 1.1"| B["Spring Boot SOAP · soldes et historique en mémoire"]
```

## Séquence de démonstration

```mermaid
sequenceDiagram
  actor H as Utilisateur / host MCP
  participant M as Serveur MCP
  participant N as n8n
  participant G as Gateway
  participant W as WSO2 MI
  participant S as Service SOAP
  participant P as Mailpit

  H->>M: consulter_solde(C001)
  M->>G: GET /banque/clients/C001/solde
  G->>W: REST
  W->>S: getSoldeRequest
  S-->>H: 150 000 FCFA via WSO2, gateway et MCP
  H->>M: effectuer_virement(C001, C002, 10000)
  M->>H: Confirmer les comptes et le montant
  alt Confirmation positive
    M->>N: POST /webhook/virement
    N->>G: GET /banque/clients/C001/solde
    G->>W: REST
    W->>S: getSoldeRequest
    S-->>N: Solde via WSO2 et gateway
    N->>G: POST /banque/transferts si fonds suffisants
    G->>W: REST
    W->>S: addTransferRequest
    S-->>N: Référence et solde via WSO2 et gateway
    N->>P: Courriel fictif
    N-->>M: Résultat
    M-->>H: Virement exécuté
  else Refus ou confirmation indisponible
    M-->>H: Virement annulé
  end
```

Le parcours nominal expose le SOAP derrière WSO2 et la gateway. Les autres routes de la gateway permettent de montrer la découverte Eureka, la répartition des lectures et le repli du service virements lorsque comptes est indisponible.
