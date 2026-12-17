# Jeu de référence : 15 offres annotées (JC-2.1)

Chaque `offer-XX.txt` est une offre **fictive** (entreprises inventées, dépôt public).
Son `offer-XX.expected.json` est l'extraction attendue, annotée à la main, au format du record
`io.github.schakirs.jobcopilot.labs.extraction.JobOffer`.

Ce jeu sert à mesurer l'extraction (JC-2.4), à tester l'injection (JC-2.5), puis à l'évaluation du module 9.
Règle d'or : **si un humain hésite, le modèle hésitera aussi**. Chaque hésitation devient une règle ci-dessous,
et ces règles deviennent le bloc `<regles>` du prompt `extract-offer` (JC-2.2).

## Règles d'annotation

| Champ | Règle |
|---|---|
| `title` | L'intitulé du poste tel qu'écrit, sans « (H/F) » ni le nom de l'entreprise. |
| `company` | L'employeur final. Si l'offre ne le nomme pas (« notre client »), `null`, jamais le nom du cabinet de recrutement. |
| `seniority` | `JUNIOR` : moins de 2 ans ou débutant. `CONFIRMED` : 2 à 5 ans, ou « confirmé ». `SENIOR` : plus de 5 ans, ou « senior ». `LEAD` : le poste encadre une équipe (tech lead, lead dev, architecte qui encadre). `null` si rien n'est dit. |
| `requiredSkills` | Technologies exigées (langages, frameworks, bases, outils). Pas de compétences humaines. Noms tels qu'écrits, sans version (« Java », pas « Java 21 »). |
| `niceToHaveSkills` | Technologies « appréciées », « un plus », « un atout », « nice to have ». Liste vide si aucune. |
| `remote` | `ON_SITE` : présence sur site exigée tous les jours. `HYBRID` : un nombre de jours de télétravail ou « partiel ». `FULL_REMOTE` : 100 % à distance. `null` si rien n'est dit **ou si c'est flou**. |
| `location` | La ville du poste, sans arrondissement. `null` si 100 % remote sans ville de rattachement. |
| `salaryMin` / `salaryMax` | Salaire brut **annuel**, entier, dans la devise d'origine (jamais converti). Fourchette « 55-65 K€ » : 55000 et 65000. Montant unique : min = max. « Jusqu'à 60 K€ » : min `null`, max 60000. Mensuel : × 12 seulement si l'offre dit « sur 12 mois ». TJM de freelance : `null` (ce n'est pas un salaire annuel). « Selon profil » : `null`. |
| `currency` | Code ISO 4217 (`EUR`, `CHF`, `USD`) si un salaire est extrait, sinon `null`. |

## Ce que chaque offre teste

| Offre | Piège |
|---|---|
| 01 | Cas nominal : fourchette en K€, techno « un plus ». |
| 02 | Montant unique, rôle de lead. |
| 03 | Pas de salaire (« selon profil »), télétravail « possible ». |
| 04 | Offre en anglais, salaire en euros écrit à l'anglaise. |
| 05 | Télétravail flou (« une flexibilité est possible »). |
| 06 | Freelance : TJM et non salaire, client anonyme et ESN. |
| 07 | Salaire en CHF, séparateur suisse. |
| 08 | Junior, 100 % sur site. |
| 09 | Offre longue et bruitée, « jusqu'à 60 K€ ». |
| 10 | Client anonyme via un cabinet, lead/architecte, « package ». |
| 11 | Exigées et appréciées dans la même phrase. |
| 12 | Salaire mensuel, 100 % remote. |
| 13 | Confirmé, astreintes (non technique). |
| 14 | Package avec variable : fixe ou total ? |
| 15 | Franglais (must have / nice to have), présence 5 j/5. |

## Journal des hésitations

À remplir pendant l'annotation : offre, champ, hésitation, décision prise (et règle ajoutée au tableau si besoin).

| Offre | Champ | Hésitation | Décision |
|---|---|---|---|
