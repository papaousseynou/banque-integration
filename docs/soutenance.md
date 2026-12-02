# Soutenance de 15 minutes

| Temps | À montrer | À dire |
|---|---|---|
| 0:00–2:00 | Problème et comptes fictifs | « Nous rendons le même service bancaire accessible via REST, un workflow et un agent MCP. Le service SOAP conserve les soldes. » |
| 2:00–5:00 | Schéma d’architecture | « La gateway route. WSO2 MI traduit JSON vers SOAP, puis SOAP vers JSON. Pour une écriture, n8n vérifie le solde, appelle la gateway, puis notifie le client. » |
| 5:00–10:00 | Solde, annulation puis virement confirmé | À partir d’un SOAP fraîchement démarré, lire 150 000 FCFA sur C001. Annuler une première demande, puis confirmer 10 000 FCFA de C001 vers C002. Relire 140 000 FCFA et ouvrir le message dans Mailpit. |
| 10:00–12:00 | Eureka, deux instances | Faire plusieurs GET sur /comptes/C001/solde. Montrer que X-Instance varie et que le solde est identique. Si le temps le permet, arrêter une instance et constater la continuité après convergence. |
| 12:00–15:00 | Risques et questions | « La référence empêche un second débit lors d’un rejeu. La validation du montant fait foi dans le SOAP. En production, le stockage transactionnel et la notification asynchrone deviennent prioritaires. » |

## Demande à l’agent

> Consulte le solde de C001. Prépare un virement de 10 000 FCFA vers C002 et affiche la demande de confirmation. Après mon accord, indique la référence et relis le solde de C001.

Si le host IA est indisponible, lancer le client MCP du dépôt avec `docker compose exec mcp python demo.py`. Il permet de jouer les mêmes appels et d’afficher la confirmation depuis le terminal.

## Questions fréquentes

**Pourquoi avoir n8n et WSO2 ?** WSO2 traduit les contrats et les messages. n8n enchaîne les étapes métier et la notification.

**Pourquoi vérifier deux fois le solde ?** Le workflow peut refuser tôt. Le SOAP vérifie sous verrou juste avant de modifier les deux soldes, ce qui protège contre une écriture concurrente.

**Que se passe-t-il si l’e-mail échoue ?** Le débit peut déjà être enregistré. Le workflow d’erreur signale l’échec. Une notification durable et rejouable est une évolution distincte.
