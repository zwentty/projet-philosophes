# Le dîner des philosophes en microservices

Projet de groupe – Master Informatique.
Du comportement naïf à l'exclusion mutuelle et à l'interblocage, avec des microservices Spring Boot.

## Organisation du dépôt

Chaque partie du sujet a son propre dossier, autonome (son propre build Maven, ses scripts, son README).

| Dossier | Partie du sujet | État |
|---|---|---|
| [`partie1-philosophes-gates/`](partie1-philosophes-gates/) | 1 – Philosophes gâtés (aucune ressource partagée, moniteur + tableau de bord) | ✅ fait |
| `partie2-superviseur/` | 2 – Philosophes sous la supervision d'un superviseur (version naïve + tests des failles) | à faire |
| `partie3-section-critique/` | 3.1 / 3.2 – Section critique sans puis avec verrou | à faire |
| `partie3-protocole-jetons/` | 3.3 – Protocole distribué par jetons | à faire |
| `partie3-zookeeper/` | 3.4 – Comparaison avec ZooKeeper / Curator | à faire |
| `partie4-tests/` | 4 – Stratégie de tests (unitaires, intégration, concurrence, résilience) | à faire |
| `partie5-master-worker/` | 5 – Master–Worker : degrés et accessibilité dans un graphe | à faire |
| `partie6-devops/` | 6 – Docker, Kafka, Kubernetes, CI/CD | à faire |

Les noms des dossiers à venir sont une proposition : à ajuster en groupe.

## Prérequis

- Java 17 ou plus récent (`java -version`)
- Rien d'autre : chaque partie embarque le Maven Wrapper (`mvnw` / `mvnw.cmd`)
- Optionnel : Docker (pour `docker compose`)

## Démarrage rapide (partie 1)

```powershell
cd partie1-philosophes-gates
.\scripts\start-local.ps1        # Windows  (Linux/macOS : ./scripts/start-local.sh)
# Tableau de bord : http://localhost:8080
.\scripts\stop-local.ps1
```

Voir [partie1-philosophes-gates/README.md](partie1-philosophes-gates/README.md) pour le détail.

## Travail en groupe

- `main` doit toujours compiler et passer les tests.
- Une branche par fonctionnalité : `partie2/superviseur-naif`, `partie3/verrou`, ...
- Fusion dans `main` via Pull Request relue par au moins un autre membre.
- Avant de pousser : `./mvnw verify` dans le dossier de la partie concernée.
- Messages de commit courts et explicites, au présent (« Ajoute le superviseur naïf »).
