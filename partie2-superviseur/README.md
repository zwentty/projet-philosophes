# Partie 2 – Philosophes sous la supervision d'un superviseur (version naïve)

Le philosophe P_i a besoin de F_i (gauche) et F_{i+1} (droite, F_1 pour P_5).
Il les demande **une par une** au `supervisor-service` :

1. `GET /forks/{i}` : est-elle libre ? Si oui, `POST /forks/{i}/take`. Sinon, il réessaie 200 ms plus tard.
2. Même chose pour F_{i+1}, **sans lâcher F_i**.
3. Il mange, puis `POST /forks/{f}/release` pour les deux.

Le superviseur ne fait qu'attribuer une fourchette libre et accepter sa restitution. Il n'a aucune
vision globale et aucun verrou.

## Lancer

```powershell
cd partie2-superviseur
docker compose up --build
```

- État des philosophes : <http://localhost:8080/philosophers>
- Historique de P1 : <http://localhost:8080/philosophers/1>
- Propriétaire de chaque fourchette (0 = libre) : <http://localhost:8081/forks>

### Provoquer l'interblocage

Penser presque pas, et attendre 1 s entre la 1re et la 2e fourchette :

```powershell
$env:THINK_MIN_MS=0; $env:THINK_MAX_MS=10; $env:FORK_DELAY_MS=1000; docker compose up --build
```

Au bout de quelques secondes, les 5 philosophes restent `HUNGRY` et `/forks` montre que chaque
fourchette est tenue par un philosophe différent. Plus rien ne bouge.
(Pour revenir au mode normal : `Remove-Item Env:THINK_MIN_MS, Env:THINK_MAX_MS, Env:FORK_DELAY_MS`.)

## Tests des failles

```powershell
cd supervisor-service
mvn test
```

| Faille | Test |
|---|---|
| Course « vérifier puis prendre » : une fourchette attribuée à plusieurs philosophes | `SupervisorConcurrencyTest.faille_memeFourchetteAttribueeAPlusieursPhilosophes` |
| Interblocage : chacun tient sa gauche et attend sa droite | `SupervisorConcurrencyTest.faille_interblocageQuandTousPrennentLaGauche` |
| Restitution non contrôlée : un philosophe rend la fourchette d'un autre | `SupervisorServiceTest.faille_unPhilosopheRendLaFourchetteDUnAutre`, `SupervisorControllerIntegrationTest` |
| Pas de vision globale : un philosophe peut prendre toutes les fourchettes | `SupervisorServiceTest.faille_unPhilosophePeutPrendreToutesLesFourchettes` |
| Pas d'expiration : une fourchette tenue par un philosophe en panne n'est jamais récupérée | `SupervisorServiceTest.faille_fourchetteJamaisRecupereeApresPanne` |

La propriété `supervisor.race-delay-ms` ajoute une pause entre la vérification et l'attribution.
Elle vaut 0 en fonctionnement normal. Le test de course la met à 50 ms pour que la course se
produise à chaque exécution, alors qu'elle serait sinon rare et aléatoire.

Ce que ces tests ne montrent pas : la **famine**. Elle est possible, car rien ne garantit l'ordre de
service, mais elle est statistique. Pour l'observer, il faut comparer le nombre de repas de chaque
philosophe dans l'historique du moniteur sur une longue exécution.
