# Partie 1 – Philosophes gâtés

5 philosophes indépendants bouclent sur **Penser → Avoir faim → Manger → Penser** (durées aléatoires,
aucune ressource partagée). Chaque événement `HUNGRY`, `EATING`, `DONE` est estampillé par une horloge
logique locale et envoyé au moniteur, qui reconstruit l'historique.

## Lancer

```bash
docker compose up --build
```

- État des philosophes : <http://localhost:8080/philosophers>
- Historique du philosophe 1 (trié par horloge logique) : <http://localhost:8080/philosophers/1>
