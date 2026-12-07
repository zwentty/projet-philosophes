# Le dîner des philosophes en microservices

Projet de groupe – Master Informatique.
Du comportement naïf à l'exclusion mutuelle et à l'interblocage, avec des microservices Spring Boot.

## Organisation du dépôt

Chaque partie du sujet a son propre dossier, autonome (son propre build Maven, ses Dockerfiles, son README).

| Dossier | Partie du sujet | État |
|---|---|---|
| [`partie1-philosophes-gates/`](partie1-philosophes-gates/) | 1 – Philosophes gâtés (aucune ressource partagée, moniteur) | ✅ fait |
<<<<<<< Updated upstream
| `partie2-superviseur/` | 2 – Philosophes sous la supervision d'un superviseur (version naïve + tests des failles) | à faire |
| [`partie3-section-critique/`](partie3-section-critique/) | 3.1 / 3.2 – Section critique sans puis avec verrou | 3.2 ✅ fait, 3.1✅ fait |
| `partie3-protocole-jetons/` | 3.3 – Protocole distribué par jetons | ✅ fait |
| `partie3-zookeeper/` | 3.4 – Comparaison avec ZooKeeper / Curator | ✅ fait |
=======
| [`partie2-superviseur/`](partie2-superviseur/) | 2 – Philosophes sous la supervision d'un superviseur (version naïve + tests des failles) | 🚧 en cours |
| `partie3-section-critique/` | 3.1 / 3.2 – Section critique sans puis avec verrou | à faire |
| `partie3-protocole-jetons/` | 3.3 – Protocole distribué par jetons | à faire |
| `partie3-zookeeper/` | 3.4 – Comparaison avec ZooKeeper / Curator | à faire |
>>>>>>> Stashed changes
| `partie4-tests/` | 4 – Stratégie de tests (unitaires, intégration, concurrence, résilience) | à faire |
| `partie5-master-worker/` | 5 – Master–Worker : degrés et accessibilité dans un graphe | à faire |
| `partie6-devops/` | 6 – Docker, Kafka, Kubernetes, CI/CD | à faire |

Les noms des dossiers à venir sont une proposition : à ajuster en groupe.

## Prérequis

- Docker (avec `docker compose`)

## Démarrage rapide (partie 1)

```bash
cd partie1-philosophes-gates
docker compose up --build
# Etat des philosophes : http://localhost:8080/philosophers
```

Voir [partie1-philosophes-gates/README.md](partie1-philosophes-gates/README.md) pour le détail.

## Travail en groupe

- `main` doit toujours compiler et passer les tests.
- Une branche par fonctionnalité : `partie2/superviseur-naif`, `partie3/verrou`, ...
- Fusion dans `main` via Pull Request relue par au moins un autre membre.
- Avant de pousser : vérifier que `docker compose up --build` fonctionne dans le dossier de la partie concernée.
- Messages de commit courts et explicites, au présent (« Ajoute le superviseur naïf »).
