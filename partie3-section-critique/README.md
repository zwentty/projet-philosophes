# Partie 3.2 – Section critique, solution avec verrou

Reprise de la partie 1 : le moniteur devient le **superviseur**. Il reçoit toujours les événements
`HUNGRY`, `EATING`, `DONE`, et il gère en plus les fourchettes.

- 5 philosophes et 5 fourchettes en cercle : le philosophe `i` utilise `F_i` et `F_i+1`
  (le philosophe 5 utilise `F_5` et `F_1`).
- Quand il a faim, le philosophe demande **ses deux fourchettes en même temps** au superviseur.
  En cas de refus, il réessaie un peu plus tard.
- Le superviseur vérifie que `F_i` et `F_i+1` sont libres puis réserve les deux. Cette opération est
  une **section critique** protégée par un verrou (`synchronized` dans `ForkService`) : deux requêtes
  traitées en parallèle par Tomcat ne peuvent pas réserver la même fourchette.
- Après avoir mangé, le philosophe rend ses deux fourchettes.

## Lancer

```bash
docker compose up --build
```

- Fourchettes (numéro → id du philosophe qui la tient, 0 = libre) : <http://localhost:8080/forks>
- État des philosophes : <http://localhost:8080/philosophers>
- Historique du philosophe 1 : <http://localhost:8080/philosophers/1>

## API du superviseur

| Méthode | Chemin | Rôle |
|---|---|---|
| POST | `/forks/{id}/take` | Demande les deux fourchettes du philosophe `id` → `true` ou `false` |
| POST | `/forks/{id}/release` | Rend les deux fourchettes du philosophe `id` |
| GET | `/forks` | État des fourchettes |
| POST | `/events` | Reçoit un événement d'un philosophe |
| GET | `/philosophers` | État de chaque philosophe |
| GET | `/philosophers/{id}` | Historique d'un philosophe |

## Partie 3.1 – Sans verrou

Lancer : `docker compose -f docker-compose-sans-verrou.yml up --build`
Nombre de conflits : http://localhost:8080/forks/conflicts

Sans `synchronized`, deux threads Tomcat peuvent vérifier en même temps que F_i et F_i+1
sont libres, puis les réserver tous les deux : deux philosophes voisins croient tenir
la même fourchette. Le service sans verrou (`UnsafeForkService`) n'est activé qu'avec
`SUPERVISOR_LOCK=false` ; sinon, c'est la version avec verrou (3.2) qui tourne.

Exemple observé : `CONFLIT n°1 : le philosophe 2 prend une fourchette déjà tenue (gauche=0, droite=3)`,
F3 était tenue par le philosophe 3, qui était en train de manger.

Test : `UnsafeForkServiceTest`.
