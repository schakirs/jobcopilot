# JobCopilot

Assistant personnel de recherche d'emploi, projet d'apprentissage (LLM, RAG, agents, MCP).
Le développeur est un Java senior qui apprend l'IA : explique les choix propres à l'IA.

## Stack
Java 25, Spring Boot 4.1, Spring Modulith 2.1, Spring AI 2.0.x, Maven, Postgres 18 + pgvector, Flyway,
JUnit 5, Testcontainers. Modèles : Ollama (local) et Anthropic (cloud).
Versions centralisées dans le pom.xml racine (parent Spring Boot, BOM Spring AI et Spring Modulith).

## Structure
- `labs/` : modules 1 et 2, appels bruts à l'API d'un LLM.
- `app/` : application Spring Boot. Un module Spring Modulith par sous-package de
  `io.github.schakirs.jobcopilot` : offers, profile, matching, knowledge, prep, applications, coach, mcp, platform.
- `evals/` : suite d'évaluation (module 9), construite seulement avec le profil `evals`.
- `compose.yaml` : Postgres + pgvector et Ollama, démarrés par le support Docker Compose de Spring Boot.
- `docs/adr/`, `docs/evals/`, `docs/securite/` : décisions, rapports d'évaluation, red teaming.
- `knowledge/` : données personnelles, hors Git.

## Règles
- Toujours proposer un plan et attendre validation avant d'écrire du code.
- Petits changements, un ticket à la fois ; message de commit préfixé par l'identifiant du ticket (JC-x.y).
- Les modules Spring Modulith ne dépendent que des API publiques des autres modules ; `ModularityTests` doit rester vert.
- Prompts dans app/src/main/resources/prompts, versionnés (nom.vN.md), jamais en dur dans le code.
- Aucune donnée personnelle (CV, profil, notes) envoyée au modèle cloud sans configuration explicite.
- Le modèle n'écrit jamais directement : les écritures passent par pending_action et une confirmation.
- Aucun secret dans le code ni dans le dépôt : clés d'API par variables d'environnement, `.env` ignoré par Git.
- Dépôt public : uniquement des données fictives dans les exemples et les tests.
- Schéma de base de données uniquement via les migrations Flyway (app/src/main/resources/db/migration).
- Tests : unitaires avec ChatModel simulé ; intégration avec Testcontainers ; évaluations dans le module evals.

## Commandes
- Build et tests : ./mvnw verify
- Évaluations : ./mvnw -Pevals verify
- Lancer : ./mvnw -pl app spring-boot:run (Docker doit tourner ; démarre compose.yaml)
