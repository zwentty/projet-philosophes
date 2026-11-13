# Partie 1 – Philosophes gâtés

N philosophes indépendants exécutent chacun une boucle infinie
**Penser → Avoir faim → Manger → Penser**. Aucune ressource n'est partagée : ils peuvent tous manger
en même temps. Chaque transition est envoyée à un moniteur qui reconstruit l'historique et l'affiche
dans un tableau de bord.

## Architecture

```
 philosopher-service (id=1, :8081) ─┐
 philosopher-service (id=2, :8082) ─┤  POST /api/events   ┌──────────────────────┐   GET /api/...   ┌──────────────┐
 philosopher-service (id=3, :8083) ─┼───────────────────► │ monitor-service :8080│ ◄─────────────── │ tableau de   │
            ...                     │  HUNGRY/EATING/DONE │  EventStore          │                  │ bord (navig.)│
 philosopher-service (id=N)        ─┘  + horloge logique  └──────────────────────┘                  └──────────────┘
```

| Module | Rôle |
|---|---|
| `philosopher-service` | Un philosophe. Boucle de vie dans un thread dédié, durées aléatoires, horloge logique locale, envoi des événements au moniteur. Lancé N fois avec des `id` différents. |
| `monitor-service` | Reçoit les événements, reconstruit l'historique de chaque philosophe, calcule l'état courant et des statistiques, sert le tableau de bord (`/`). |

### Format d'un événement

```json
{
  "philosopherId": 3,
  "philosopherName": "Philosophe-3",
  "incarnation": 1794571974319,
  "type": "EATING",
  "logicalClock": 8,
  "mealNumber": 3,
  "physicalTime": "2026-11-13T10:52:58.123Z"
}
```

## Lancer

### Script (Windows / Linux / macOS)

```powershell
.\scripts\start-local.ps1            # 5 philosophes ; -N 8 pour en lancer 8 ; -SkipBuild pour ne pas recompiler
.\scripts\stop-local.ps1
```
```bash
./scripts/start-local.sh 5
./scripts/stop-local.sh
```

Logs dans `logs/`. Tableau de bord : <http://localhost:8080>.

### Docker

```bash
docker compose up --build     # moniteur + 5 philosophes (Socrate, Platon, Aristote, Descartes, Kant)
```

### À la main

```bash
./mvnw package -DskipTests
java -jar monitor-service/target/monitor-service-1.0.0.jar
java -jar philosopher-service/target/philosopher-service-1.0.0.jar --server.port=8081 --philosopher.id=1
java -jar philosopher-service/target/philosopher-service-1.0.0.jar --server.port=8082 --philosopher.id=2
```

### Configuration d'un philosophe (`application.yml`)

| Propriété | Défaut | Variable d'env. |
|---|---|---|
| `philosopher.id` | 1 | `PHILOSOPHER_ID` |
| `philosopher.name` | `Philosophe-<id>` | `PHILOSOPHER_NAME` |
| `philosopher.monitor-url` | `http://localhost:8080` | `MONITOR_URL` |
| `philosopher.think.min/max` | 2 s / 6 s | |
| `philosopher.hungry.min/max` | 200 ms / 800 ms | |
| `philosopher.eat.min/max` | 1 s / 4 s | |
| `philosopher.http-timeout` | 1 s | |
| `philosopher.auto-start` | true | |

Le délai `hungry` ne correspond à aucune attente de ressource (il n'y en a pas dans cette partie) :
il rend seulement l'état « a faim » visible sur le tableau de bord. Mettre `0ms` pour un passage immédiat.

## API

### philosopher-service

| Méthode | Chemin | Description |
|---|---|---|
| GET | `/api/philosopher` | État courant (état, repas, horloge, échecs d'envoi, boucle active ?) |
| POST | `/api/philosopher/start` | Démarre la boucle de vie |
| POST | `/api/philosopher/stop` | Arrête la boucle de vie |
| GET | `/actuator/health` | Santé |

### monitor-service

| Méthode | Chemin | Description |
|---|---|---|
| POST | `/api/events` | Reçoit un événement (201 nouveau, 200 doublon/obsolète, 400 invalide) |
| GET | `/api/events?limit=50` | Journal global, ordre d'arrivée |
| DELETE | `/api/events` | Efface tout |
| GET | `/api/philosophers` | Vue de chaque philosophe |
| GET | `/api/philosophers/{id}` | Vue d'un philosophe |
| GET | `/api/philosophers/{id}/events?limit=100` | Historique reconstruit, trié par horloge logique |
| GET | `/api/stats` | Statistiques globales (mangeurs simultanés, repas...) |
| GET | `/api/timeline?seconds=60` | Chronogramme des états |
| GET | `/` | Tableau de bord |

## Choix de conception

**Horloge logique locale (Lamport).** Chaque philosophe possède un compteur incrémenté à chaque
événement (`LogicalClock.tick()`). Le premier événement porte `H=1`, puis `H=2`, ... La méthode
`onReceive()` (max + 1) est déjà prévue pour la partie 3, où les philosophes échangeront des messages.

**Reconstruction de l'historique.** Les requêtes HTTP sont traitées en parallèle par Tomcat et peuvent
arriver dans le désordre. Le moniteur range les événements de chaque philosophe dans une `TreeMap`
indexée par l'estampille : l'historique est toujours dans l'ordre réel de production, quel que soit
l'ordre d'arrivée. Les événements arrivés après un événement plus récent sont marqués « tardifs ».

**Ordre entre philosophes.** Deux philosophes n'échangent aucun message : leurs événements sont
*concurrents* au sens de Lamport, aucun ordre causal n'existe entre eux. Le journal global est donc
affiché dans l'ordre d'arrivée, et le chronogramme utilise l'heure physique uniquement pour placer les
segments.

**Détection des pertes.** Les estampilles étant consécutives, le moniteur sait qu'il devrait avoir reçu
`1..H_max` : `manquants = H_max − reçus`. Un philosophe dont l'envoi échoue (moniteur arrêté, timeout)
continue son cycle ; le trou est visible côté moniteur.

**Idempotence.** Un événement reçu deux fois (même estampille) est ignoré, ce qui permettra plus tard
de retransmettre sans risque.

**Redémarrage.** Un philosophe redémarré repart à `H=1`. Le champ `incarnation` (instant de démarrage)
permet au moniteur de distinguer les deux exécutions : nouvel historique, et les retardataires de
l'ancienne exécution sont ignorés.

**Cohérence.** Le moniteur vérifie que deux estampilles consécutives respectent le cycle
`HUNGRY → EATING → DONE → HUNGRY` ; sinon il enregistre une anomalie.

**Concurrence dans le moniteur.** Toutes les méthodes publiques d'`EventStore` sont `synchronized` :
une section critique unique protège l'état partagé, suffisante au vu du faible débit.

**Inactivité.** Sans nouvelles d'un philosophe depuis 15 s (`monitor.inactive-after`), il est affiché
comme inactif et n'est plus compté parmi les mangeurs.

## Tests

```bash
./mvnw verify
```

| Classe | Type | Vérifie |
|---|---|---|
| `LogicalClockTest` | unitaire | incrément, règle max + 1, unicité des estampilles sous concurrence |
| `DurationRangeTest` | unitaire | tirage dans les bornes, validation |
| `PhilosopherTest` | unitaire (Mockito) | ordre HUNGRY/EATING/DONE, estampilles 1-2-3, durées, états, robustesse si le moniteur est injoignable |
| `HttpMonitorClientTest` | unitaire (MockRestServiceServer) | format JSON envoyé, propagation des erreurs HTTP |
| `PhilosopherApplicationTests` | intégration (`@SpringBootTest`) | boucle de vie réelle, API start/stop, estampilles sans trou |
| `EventStoreTest` | unitaire | réordonnancement, doublons, trous, anomalies, redémarrage, inactivité, mangeurs simultanés, chronogramme |
| `EventStoreConcurrencyTest` | concurrence | 16 threads, événements mélangés et dupliqués : rien de perdu, historique exact |
| `MonitorControllerTests` | intégration (MockMvc) | API REST, codes HTTP, tableau de bord |

## Limites connues

- L'historique est en mémoire : il est perdu au redémarrage du moniteur.
- Un événement non transmis n'est pas renvoyé (pas de file de retransmission) : il est seulement compté comme manquant.
- Le chronogramme dépend des horloges physiques des machines (dérive possible hors d'une même machine).
