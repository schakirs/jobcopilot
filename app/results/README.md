# Résultats de ModelComparisonLab (JC-3.6)

Une exécution par modèle (`<modèle>/extract-offer.vN.json`) et le tableau comparatif `comparison.md`.
Lancer depuis la racine, avec Ollama démarré et `ANTHROPIC_API_KEY` dans `.env` :

```
docker compose up -d ollama
./mvnw -pl app test -Pllm -Dtest=ModelComparisonLab
```

Données : les 20 offres fictives de référence du module 2 (`labs/src/test/resources/offers/reference`).
