# ADR 001 : choix des modèles de JobCopilot

- Statut : proposé
- Date : À REMPLIR
- Décideur : Sami

## Contexte

JobCopilot appelle un LLM pour deux usages aujourd'hui :
- **extraction d'offres** (`POST /api/offers`) : données publiques, sortie structurée validée, volume = chaque offre lue ;
- **coach d'entretien** (`/api/coach`) : données personnelles (réponses, parcours), conversation avec mémoire.

Contraintes : aucune donnée personnelle vers le cloud sans configuration explicite ; budget faible ;
machine locale sans GPU (32 Go de RAM, CPU).

## Options

1. Tout en local (Ollama, `llama3.1:8b`).
2. Tout dans le cloud (Anthropic, `claude-haiku-5-5`).
3. Routage par usage : local par défaut et pour les données personnelles, cloud pour les tâches publiques
   où il apporte un gain mesuré.

## Mesures

`ModelComparisonLab`, prompt `extract-offer.v3`, 20 offres fictives annotées (module 2).
Tableau généré : `app/results/comparison.md` (à coller ici).

À REMPLIR

## Décision

À REMPLIR : quel modèle pour l'extraction, quel modèle pour le coach, et le seuil qui ferait changer d'avis
(par exemple : « le cloud seulement s'il gagne au moins N points de score principal »).

## Conséquences

À REMPLIR : coût mensuel estimé (offres par mois × coût par offre), latence perçue, dépendance à un fournisseur,
comportement en cas de panne (repli autorisé seulement pour les données publiques), ce qu'il faudra re-mesurer
(nouveau prompt, nouveau modèle).
