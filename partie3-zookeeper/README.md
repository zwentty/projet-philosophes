# Partie 3.4 – Verrous distribués avec ZooKeeper (Apache Curator)

5 philosophes coordonnés par un serveur ZooKeeper, à la place du protocole par jetons de la 3.3.

## Lancer
docker compose up --build
État de chaque philosophe : http://localhost:8091/state ... http://localhost:8095/state

Voir les verrous d'une fourchette (sous Git Bash, garder `MSYS_NO_PATHCONV=1`) :
MSYS_NO_PATHCONV=1 docker compose exec zookeeper zkCli.sh ls /diner/fourchettes/F2

## Fonctionnement
- Chaque fourchette est un verrou ZooKeeper : `/diner/fourchettes/F1` ... `/diner/fourchettes/F5`.
- Prendre une fourchette = créer un nœud **séquentiel éphémère**. Le plus petit numéro détient le verrou,
  les autres attendent dans l'ordre d'arrivée (FIFO).
- Un philosophe prend ses deux fourchettes avec `InterProcessMultiLock` de Curator,
  **toujours dans l'ordre croissant** (ex. P5 prend F1 puis F5) : pas d'attente circulaire, donc pas d'interblocage.
- Si un philosophe plante, sa session ZooKeeper expire (5 s) et ses nœuds éphémères sont supprimés :
  ses fourchettes sont libérées automatiquement.

## Test de panne
Pendant que le philosophe 2 mange :
docker kill partie3-zookeeper-philosopher-2-1
-> après ~5 s, les philosophes 1 et 3 obtiennent F2 et F3 et continuent de manger.
docker compose start philosopher-2   # le relancer

## Tests JUnit (`ZookeeperLockTest`, serveur ZooKeeper embarqué)
- 5 philosophes affamés en même temps, 10 repas chacun : aucune fourchette partagée, aucun interblocage.
- Un philosophe disparaît en tenant ses fourchettes : son voisin les obtient quand même.

## Comparaison avec la 3.3 (protocole par jetons)

| Critère | 3.3 – Jetons | 3.4 – ZooKeeper |
|---|---|---|
| Coordination | Totalement distribuée, aucun serveur central | Passe par le serveur ZooKeeper (centralisée, sauf cluster) |
| Code | ~350 lignes, protocole à concevoir et prouver | ~100 lignes, l'algorithme est fourni par Curator |
| Messages par demande | Diffusion à tous les philosophes (N-1 messages) | Quelques échanges avec ZooKeeper seulement |
| Équité | Ordre des horodatages de Lamport | File FIFO des nœuds séquentiels |
| Interblocage | Évité : priorité à la demande la plus ancienne | Évité : fourchettes prises dans l'ordre croissant |
| Panne d'un philosophe | ❌ Ses jetons sont perdus, ses voisins restent bloqués | ✅ Nœuds éphémères : fourchettes libérées après expiration de la session |
| Panne du coordinateur | Pas de coordinateur | ❌ Si ZooKeeper tombe, tout s'arrête (solution : cluster de 3 ou 5 nœuds) |
| Dépendances | Aucune | Un service supplémentaire à déployer et surveiller |

**Conclusion :** la 3.3 montre comment construire l'exclusion mutuelle distribuée « à la main »
(horloges logiques, jetons, file d'attente) sans point central. La 3.4 délègue ce travail à un outil
éprouvé : le code est beaucoup plus simple et la panne d'un philosophe est gérée automatiquement,
au prix d'une dépendance à ZooKeeper, qui doit lui-même être répliqué pour ne pas devenir
un point unique de défaillance.
