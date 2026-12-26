# HNSW sur 50 000 vecteurs (JC-4.5)

## Offres bien séparées par thème

### Recherche des 10 offres les plus proches

| Recherche | Temps médian | 95 % des requêtes sous | Rappel@10 | Résultats reçus sur 10 |
|---|---|---|---|---|
| Exacte, sans index | 148,6 ms | 153,9 ms | 100,0 % | 10,0 |
| HNSW, ef_search = 40 | 1,7 ms | 2,0 ms | 98,0 % | 10,0 |
| HNSW, ef_search = 100 | 1,8 ms | 2,0 ms | 99,0 % | 10,0 |
| HNSW, ef_search = 200 | 2,0 ms | 2,2 ms | 100,0 % | 10,0 |

### La même recherche, limitée aux offres freelance (10 % des lignes)

| Recherche | Temps médian | 95 % des requêtes sous | Rappel@10 | Résultats reçus sur 10 |
|---|---|---|---|---|
| Exacte, sans index | 20,6 ms | 21,7 ms | 100,0 % | 10,0 |
| HNSW, ef_search = 40 | 1,2 ms | 1,5 ms | 42,3 % | 4,3 |
| HNSW + iterative_scan | 1,9 ms | 3,1 ms | 98,0 % | 10,0 |

### Coût de l'index

- Construction : 17 s
- Taille de l'index : 391 MB (table et vecteurs : 266 MB)

### Plans choisis par Postgres sans le forcer

- Sans filtre : `Index Scan using offer_hnsw on offer`
- Avec filtre : `Index Scan using offer_hnsw on offer`

## Offres qui se ressemblent toutes

### Recherche des 10 offres les plus proches

| Recherche | Temps médian | 95 % des requêtes sous | Rappel@10 | Résultats reçus sur 10 |
|---|---|---|---|---|
| Exacte, sans index | 145,4 ms | 152,8 ms | 100,0 % | 10,0 |
| HNSW, ef_search = 40 | 2,0 ms | 2,6 ms | 97,9 % | 10,0 |
| HNSW, ef_search = 100 | 2,7 ms | 3,9 ms | 98,5 % | 10,0 |
| HNSW, ef_search = 200 | 4,3 ms | 5,9 ms | 99,1 % | 10,0 |

### La même recherche, limitée aux offres freelance (10 % des lignes)

| Recherche | Temps médian | 95 % des requêtes sous | Rappel@10 | Résultats reçus sur 10 |
|---|---|---|---|---|
| Exacte, sans index | 20,2 ms | 21,5 ms | 100,0 % | 10,0 |
| HNSW, ef_search = 40 | 1,6 ms | 2,2 ms | 38,8 % | 3,9 |
| HNSW + iterative_scan | 3,1 ms | 5,1 ms | 89,5 % | 10,0 |

### Coût de l'index

- Construction : 30 s
- Taille de l'index : 391 MB (table et vecteurs : 266 MB)

### Plans choisis par Postgres sans le forcer

- Sans filtre : `Index Scan using offer_hnsw on offer`
- Avec filtre : `Index Scan using offer_hnsw on offer`
