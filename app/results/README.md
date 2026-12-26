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

# Résultats de ProfileMatchingLab (JC-4.3)

`profile-matching.md` mesure, avec `bge-m3` et les 26 offres annotées, l'effet du profil structuré et du filtre de séniorité.
La séniorité est celle extraite par `llama3.1:8b` au module 2, erreurs comprises.

```
./mvnw -pl app test -Pllm -Dtest=ProfileMatchingLab
```

- **Le filtre fait passer le rappel@10 de 64 % à 82 %** (91 % au mieux, car 11 offres sont pertinentes pour 10 places).
- **Le profil structuré vaut le CV entier** sans filtre, et fait un peu mieux avec (9 contre 8, un écart d'une seule offre).
- **Un filtre dépend de l'extraction** : l'offre 03, pertinente, est perdue, car le modèle a lu CONFIRMED au lieu de SENIOR.
  À l'inverse, l'offre 02 (tech lead lue SENIOR) reste dans la liste.

Prudence : les étiquettes tiennent compte du niveau, donc un filtre sur le niveau aide par construction. La mesure montre
surtout qu'il aide encore malgré les erreurs d'extraction.

# Résultats de HnswLab (JC-4.5)

`hnsw.md` compare la recherche exacte et l'index HNSW sur 50 000 vecteurs synthétiques de 1 024 dimensions, dans un
Postgres jetable. Docker suffit, aucun modèle n'est appelé (environ 2 minutes) :

```
./mvnw -pl app test -Pbench -Dtest=HnswLab
```

Lecture du run du 2026-12-26 (4 cœurs, tout tient en mémoire), sur les offres qui se ressemblent, le cas le plus dur :

- **HNSW est environ 70 fois plus rapide** : 2 ms au lieu de 145 ms, pour un rappel@10 de 98 %.
- **`ef_search` échange du temps contre du rappel** : de 40 à 200, on passe de 2,0 à 4,3 ms et de 97,9 à 99,1 %.
- **Avec un filtre qui garde 10 % des lignes, on reçoit 3,9 offres au lieu de 10.** `iterative_scan` en rend 10, en 3 ms,
  mais le rappel n'est que de 90 % : la liste est complète, pas parfaite.
- **Filtrer puis comparer exactement prend 20 ms**, sans rien perdre. Sur ce volume, c'est une bonne option.
- **Le coût** : 30 s de construction, et un index (391 Mo) plus gros que les données (266 Mo).

Décision pour JobCopilot : **pas d'index**. Avec quelques centaines d'offres, la recherche exacte est instantanée et parfaite.
À réévaluer quand elle dépassera la latence acceptable : ici, 145 ms pour 50 000 offres.

Prudence : les vecteurs sont synthétiques. Le rappel dépend des données, donc il se mesure sur les siennes.
