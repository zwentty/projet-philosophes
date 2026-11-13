# Partie 1 – Philosophes gâtés

N philosophes indépendants exécutent chacun une boucle infinie
**Penser → Avoir faim → Manger → Penser**. Aucune ressource n'est partagée : ils peuvent tous manger
en même temps. Chaque transition est envoyée au moniteur, qui reconstruit l'historique.

```
 philosopher-service (id=1, :8081) ─┐
 philosopher-service (id=2, :8082) ─┼── POST /api/events ──► monitor-service :8080
            ...                    ─┘   HUNGRY / EATING / DONE + horloge logique
```

## Code

Chaque service contient seulement un contrôleur, un service et un enum (plus la classe `main`).

| Service | Classe | Rôle |
|---|---|---|
| philosopher-service | `PhilosopherService` | Boucle de vie dans un thread, durées aléatoires, horloge logique, envoi au moniteur |
| | `PhilosopherController` | `GET /api/philosopher` : état courant |
| | `PhilosopherState` | `THINKING`, `HUNGRY`, `EATING` |
| monitor-service | `MonitorService` | Mémorise les événements, historique trié par horloge logique |
| | `MonitorController` | `POST /api/events`, `GET /api/philosophers`, `GET /api/philosophers/{id}/events` |
| | `PhilosopherState` | Mêmes états + conversion événement → état (`DONE` → `THINKING`) |

Événement envoyé :

```json
{ "philosopherId": 1, "name": "Socrate", "type": "EATING", "clock": 8 }
```

## Lancer

```bash
./scripts/start-local.sh 5        # ou .\scripts\start-local.ps1
./scripts/stop-local.sh           # ou .\scripts\stop-local.ps1
```

```bash
docker compose up --build         # moniteur + 5 philosophes
```

À la main :

```bash
./mvnw package
java -jar monitor-service/target/monitor-service-1.0.0.jar
java -jar philosopher-service/target/philosopher-service-1.0.0.jar --server.port=8081 --philosopher.id=1
java -jar philosopher-service/target/philosopher-service-1.0.0.jar --server.port=8082 --philosopher.id=2
```

Observer : <http://localhost:8080/api/philosophers> et <http://localhost:8080/api/philosophers/1/events>.

## Choix

- **Horloge logique locale** : un compteur incrémenté à chaque événement (H=1, 2, 3...).
- **Reconstruction de l'historique** : les requêtes peuvent arriver dans le désordre (Tomcat les traite
  en parallèle) ; le moniteur trie l'historique de chaque philosophe par estampille.
- **Concurrence** : les méthodes de `MonitorService` sont `synchronized`.
- **Moniteur indisponible** : le philosophe journalise l'échec et continue son cycle.

## Limites

- Historique en mémoire, perdu au redémarrage du moniteur.
- Un philosophe redémarré repart à H=1 : son nouvel historique se mélange à l'ancien.
