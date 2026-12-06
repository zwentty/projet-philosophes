# Partie 3.3 – Protocole distribué par jetons

5 philosophes, **aucun superviseur** : ils s'échangent directement les jetons des fourchettes en HTTP.

## Lancer
docker compose up --build
État de chaque philosophe : http://localhost:8081/state ... http://localhost:8085/state

## Protocole
- Une fourchette = un jeton unique. Au départ, Pi détient le jeton de Fi.
- Règle d'attribution : Pi a besoin de F_i et F_(i mod N)+1 (fonction `forksOf`, modifiable : le protocole ne dépend pas du voisinage).
- Quand il a faim, un philosophe diffuse `REQUEST(id, ts)` à tous, avec une horloge de Lamport.
- Chaque philosophe mémorise les demandes dans une file triée par (horodatage, id).
- Un détenteur qui ne mange pas donne son jeton à la demande **la plus ancienne** qui en a besoin.
- On mange avec les deux jetons. À la fin : `RELEASE` diffusé, puis les jetons réclamés sont transmis.
- Délai d'attente dépassé (5 s) : la demande est retransmise (même ts, dédoublonnée).
- Chaque jeton a une version : un jeton reçu deux fois est ignoré.

## Propriétés
- **Exclusion mutuelle** : un seul jeton par fourchette.
- **Pas d'interblocage** : la demande la plus ancienne obtient toujours ses jetons (pas d'attente circulaire).
- **Pas de famine / équité** : les demandes sont servies dans l'ordre des horodatages de Lamport.
- **Limite** : si un philosophe tombe en détenant un jeton, la fourchette est perdue (cf. 3.4 avec ZooKeeper).

## Test
`TokenProtocolTest` : 5 philosophes affamés en même temps, 20 repas chacun, messages en mémoire.
Vérifie : aucune fourchette partagée, aucun interblocage (timeout 30 s), tout le monde mange.
