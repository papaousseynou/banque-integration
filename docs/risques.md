# Analyse des risques

## Sécurité

| Risque | Mesure visible en classe | Évolution pour un déploiement réel |
|---|---|---|
| Un agent interprète une donnée comme une consigne ou tente un virement sans accord | L’outil exige une réponse positive à l’elicitation MCP. Il s’arrête si le client décline ou ne sait pas afficher la demande. | Authentifier l’approbateur, associer son autorisation à une opération précise et conserver une piste d’audit. |
| Accès direct à une API ou fuite des données | La gateway et le webhook vérifient une clé de démonstration. Les ports sont liés à 127.0.0.1. SOAP et WSO2 restent sur le réseau Docker. | TLS, OAuth, séparation lecture/écriture, secrets gérés et rotation. Restreindre également l’accès à l’éditeur n8n. |
| Données invalides ou XML mal formé | Le MCP et n8n valident les entrées usuelles. Le service SOAP contrôle les comptes, le montant et la référence. | Normaliser et valider tous les appels REST contre un schéma, encoder systématiquement les champs XML et limiter la taille des requêtes. |

## Panne

| Risque | Comportement et correction |
|---|---|
| Service comptes indisponible | Deux instances sont enregistrées dans Eureka. Le service virements renvoie un 503 quand le disjoncteur ne peut plus obtenir le solde. Le client peut réessayer après rétablissement. |
| Réponse perdue pendant un virement | Un nouvel appel portant la même référence et les mêmes paramètres renvoie le résultat mémorisé par le SOAP sans second débit. Un changement de paramètres sur cette référence est refusé au SOAP. La mémoire est réinitialisée au redémarrage. En exploitation, associer une contrainte d’unicité sur la référence à la transaction comptable dans une base durable. |
| Notification en échec après le débit | Une erreur n8n est visible dans l’historique. Le débit et l’e-mail constituent deux étapes et un rejeu peut envoyer plusieurs notifications. Une boîte transactionnelle et un consommateur idempotent permettraient un envoi différé fiable. |

## Montée en charge

Les deux instances de comptes répartissent les lectures côté gateway, mais appellent le même SOAP. Le verrou Java protège l’écriture sur les deux comptes dans cette démonstration et sérialise les accès à la mémoire. À plus grande charge, utiliser une base transactionnelle, mesurer les temps de réponse et la contention, dimensionner la gateway et la médiation, puis déplacer les notifications vers une file asynchrone. Chaque métrique doit être ventilée par composant et les journaux corrélés par référence de virement.
