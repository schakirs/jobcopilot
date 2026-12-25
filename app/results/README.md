# Résultats de ModelComparisonLab (JC-3.6)

Une exécution par modèle (`<modèle>/extract-offer.vN.json`) et le tableau comparatif `comparison.md`.
Lancer depuis la racine, avec Ollama démarré et `ANTHROPIC_API_KEY` dans `.env` :

```
docker compose up -d ollama
./mvnw -pl app test -Pllm -Dtest=ModelComparisonLab
```

Données : les 20 offres fictives de référence du module 2 (`labs/src/test/resources/offers/reference`).

# Résultats de EmbeddingModelLab (JC-4.4)

`embeddings.md` compare deux modèles d'embedding sur un profil fictif en français et 26 offres annotées
(`app/src/test/resources/matching`). Le lab télécharge les modèles au premier lancement (environ 1,5 Go) :

```
docker compose up -d ollama
./mvnw -pl app test -Pllm -Dtest=EmbeddingModelLab
```

Lecture du run du 2026-12-25 (CPU, 4 cœurs) :

- **`bge-m3` est retenu** : rappel@10 de 64 % contre 36 %, et 98 % des paires bien classées face à un autre métier contre 79 %.
- **`nomic-embed-text` échoue entre deux langues** : les deux offres Java en anglais finissent 24e et 26e, derrière l'offre
  de comptable en français. Il est surtout entraîné sur de l'anglais : ici, la langue pèse plus que le métier.
  Avec `bge-m3`, elles sont 4e et 9e.
- **Aucun modèle ne sépare bien le niveau** (67 % et 40 %, où 50 % est le hasard) : une offre junior ou lead parle des mêmes sujets
  qu'une offre senior. La séniorité doit donc être un filtre sur le champ extrait, pas un effet de la similarité.
- **Les similarités brutes ne se comparent pas d'un modèle à l'autre** : `nomic-embed-text` donne 0,71 en moyenne aux offres
  d'un autre métier, plus que `bge-m3` aux offres pertinentes (0,69). Un seuil se règle par modèle.
- **Coût du choix** : environ 2 fois plus lent (514 ms contre 226 ms par offre) et 1 024 dimensions au lieu de 768.
  L'embedding d'une offre est calculé une seule fois, à sa création : c'est acceptable.

Prudence : un seul profil et 26 offres. Les écarts de quelques points ne sont pas un signal, ceux-ci sont larges.
