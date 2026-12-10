# Labs LLM (modules 1 et 2)

Appels bruts à l'API d'un LLM, sans Spring AI, pour voir ce que le framework cachera plus tard :
messages envoyés, texte renvoyé, compteurs de tokens et durées.

## JC-1.1 Lancer Ollama et appeler `/api/chat` à la main

### 1. Démarrer Ollama

Ollama est déclaré dans le `compose.yaml` racine. Pour le lancer seul, sans l'application :

```bash
docker compose up -d ollama
```

L'API écoute sur `http://localhost:11434`. Les modèles téléchargés restent dans le volume `ollama-data`.

### 2. Télécharger les modèles

```bash
docker compose exec ollama ollama pull llama3.1:8b        # modèle de chat (~4,9 Go, quantifié en 4 bits)
docker compose exec ollama ollama pull nomic-embed-text   # modèle d'embeddings, utilisé au module 4
docker compose exec ollama ollama list                    # vérifier
```

`llama3.1:8b` demande environ 8 Go de RAM libre. Sans GPU, il tourne sur le CPU, plus lentement.

### 3. Premier appel en `curl`

```bash
curl -s http://localhost:11434/api/chat -d '{
  "model": "llama3.1:8b",
  "stream": false,
  "options": { "temperature": 0 },
  "messages": [
    { "role": "system", "content": "Tu aides un candidat à trier des offres. Réponds en une phrase." },
    { "role": "user", "content": "Résume cette offre : Acme Logiciels recrute un développeur Java senior à Lyon, Spring Boot, Postgres, télétravail partiel." }
  ]
}' | jq
```

Sans `"stream": false`, Ollama renvoie la réponse morceau par morceau (une ligne JSON par fragment) :
c'est le streaming, utile pour l'affichage mais moins lisible ici.

### 4. Lire la réponse

```json
{
  "model": "llama3.1:8b",
  "message": { "role": "assistant", "content": "..." },
  "done_reason": "stop",
  "done": true,
  "total_duration": 2154321000,
  "load_duration": 31245000,
  "prompt_eval_count": 52,
  "prompt_eval_duration": 120456000,
  "eval_count": 34,
  "eval_duration": 1987654000
}
```

| Champ | Signification |
|---|---|
| `prompt_eval_count` | tokens d'entrée (system + user + gabarit du modèle) |
| `eval_count` | tokens de sortie générés |
| `done_reason` | `stop` : le modèle a fini ; `length` : coupé par la limite `num_predict` |
| `*_duration` | durées en nanosecondes ; `load_duration` est élevée au premier appel (chargement du modèle en mémoire) |

Débit de génération en tokens par seconde : `eval_count / eval_duration * 1e9`.

Chez un fournisseur cloud, ce sont ces deux compteurs (entrée et sortie, à des prix différents)
qui sont facturés : c'est la base de l'estimation de coût du ticket JC-1.5.

### À observer

- Relancer la même requête : `load_duration` chute, le modèle est déjà en mémoire.
- Ajouter `"num_predict": 5` dans `options` : la réponse est coupée et `done_reason` vaut `length`.
- Comparer `prompt_eval_count` avec la longueur du texte : environ 1 token pour 3 à 4 caractères en anglais, souvent plus de tokens en français.

## JC-1.5 Estimer le coût sur un modèle cloud

`CostEstimator` (package `io.github.schakirs.jobcopilot.labs.cost`) calcule :

```
coût d'un appel = tokens d'entrée × prix entrée / 1 M + tokens de sortie × prix sortie / 1 M
```

puis le multiplie par le volume (offres par jour, 30 jours par mois). Les prix sont dans
`src/main/resources/pricing.properties`, en dollars par million de tokens : on les met à jour sans toucher au code.

Ordre de grandeur pour 100 offres par jour, à 800 tokens d'entrée et 300 de sortie par offre
(prix du 2026-12-10) :

| Modèle | Par offre | Par mois |
|---|---|---|
| `claude-haiku-5-5` | 0,00023 $ | 0,69 $ |
| `claude-sonnet-5-5` | 0,0046 $ | 13,80 $ |
| `claude-opus-5-5` | 0,0092 $ | 27,60 $ |

Deux leviers à retenir : la sortie coûte 5 fois plus cher que l'entrée (demander une réponse courte
et structurée économise plus que raccourcir le prompt), et le choix du modèle fait varier le coût d'un facteur 40.
Les vrais compteurs de tokens viendront des mesures de JC-1.2.
