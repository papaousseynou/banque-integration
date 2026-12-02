# Plateforme Banque intégrée · ESMT M2 ISI

Le projet assemble le service SOAP des comptes, WSO2 Micro Integrator, Spring Cloud Gateway et Eureka, l’orchestration n8n et le serveur MCP. Tous les comptes et e-mails utilisés sont fictifs. Le contrat XSD fourni dans ce dépôt suit les opérations du cours et pourra être remplacé par le contrat officiel si le professeur le remet.

## Démarrer en classe

Démarre Docker Desktop et ouvre un terminal dans le dossier de ce dépôt.

```bash
docker compose up -d --build
docker compose ps
curl -fsS -H 'X-API-Key: classe-banque-local' http://127.0.0.1:8000/banque/clients/C001/solde
```

Le premier démarrage télécharge les images et les dépendances. Attends que le dernier appel affiche le solde avant de lancer le scénario. L’import et la publication du workflow n8n se font automatiquement à la première initialisation du volume.

| Écran | Adresse |
|---|---|
| n8n et historique des exécutions | [127.0.0.1:5678](http://127.0.0.1:5678) |
| Courriels de test Mailpit | [127.0.0.1:8025](http://127.0.0.1:8025) |
| Registre Eureka | [127.0.0.1:8761](http://127.0.0.1:8761) |
| Serveur MCP | `http://127.0.0.1:8001/mcp` |

## Faire la démonstration

1. Ouvre le dépôt dans VS Code, active le serveur **banque** dans les personnalisations de l’agent Copilot, puis autorise ses outils. Le fichier `.mcp.json` donne l’adresse du serveur. Le host doit prendre en charge l’elicitation MCP pour valider l’écriture. [Configurer un serveur MCP dans VS Code](https://code.visualstudio.com/docs/agents/reference/mcp-configuration)
2. Demande **« Consulte le solde de C001, puis prépare un virement de 10 000 FCFA vers C002. Demande-moi de confirmer. »** Confirme, puis demande le solde de C001. Avec des données fraîches, il passe de **150 000** à **140 000 FCFA**.
3. Ouvre Mailpit pour montrer le message **Virement exécuté**, puis n8n pour montrer les étapes de l’exécution.
4. Si l’agent est indisponible, exécute la commande suivante. Ce client MCP interactif affiche les outils, demande ton accord, appelle les mêmes services et vérifie le solde après l’opération. Saisis **NON** pour démontrer l’annulation, puis relance et saisis **OUI**.

```bash
docker compose exec mcp python demo.py
```

Pour montrer le refus de fonds avec le client terminal, ajoute `1000000` après `demo.py`, puis confirme. Pour remettre les soldes de démonstration à leur valeur initiale, utilise `docker compose restart soap-banque` et attends que l’API réponde à nouveau.

## Vérifier les services

```bash
./scripts/smoke-test.sh
for i in 1 2 3 4; do
  curl -fsS -D - -o /dev/null -H 'X-API-Key: classe-banque-local' \
    http://127.0.0.1:8000/comptes/C001/solde | grep -i x-instance
done
```

Le test de fumée vérifie l’accès, le débit et le crédit, le rejeu d’une référence, le refus de fonds, et la présence des deux notifications. Il effectue un virement fictif de 1 000 FCFA. Les requêtes successives à `/comptes` permettent de voir les deux instances via `X-Instance`. Pour tester la continuité après arrêt de la première instance, utilise `docker stop "$(docker compose ps -q comptes-service | head -n 1)"`, attends la mise à jour du registre et répète les lectures. Rétablis ensuite l’instance avec `docker compose start comptes-service`.

```bash
docker compose logs -f soap-banque wso2mi gateway n8n mcp
docker compose down
```

Les soldes et les références de virement sont en mémoire. La configuration et l’historique n8n résident dans un volume. Les clés de la démonstration peuvent être remplacées par des variables d’environnement ou par un fichier `.env` créé depuis `.env.example`. Exporte les mêmes clés dans le terminal si tu exécutes le test de fumée avec une configuration personnalisée.

Pour vérifier les quatre opérations SOAP sur un jeu de données fraîchement redémarré, publie temporairement le port du SOAP sur la boucle locale puis lance le test dédié.

```bash
docker compose -f docker-compose.yml -f docker-compose.dev.yml up -d soap-banque
python3 scripts/check-soap.py
```

## Livrables pour l’oral

- [Schéma d’architecture et séquence de virement](docs/architecture.md)
- [Analyse des risques](docs/risques.md)
- [Soutenance de 15 minutes](docs/soutenance.md)
- [Contrat SOAP](soap-banque/src/main/resources/banque.xsd)
- [Workflows n8n](n8n/workflows/)
