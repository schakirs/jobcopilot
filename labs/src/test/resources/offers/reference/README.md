# Jeu de référence : 20 offres annotées (JC-2.1)

Chaque `offer-XX.txt` est une offre **fictive** (entreprises inventées, dépôt public).
Son `offer-XX.expected.json` est l'extraction attendue (pré-remplie par Claude, **à relire et corriger par Sami**, qui reste la référence humaine), au format du record
`io.github.schakirs.jobcopilot.labs.extraction.JobOffer`.

Ce jeu sert à mesurer l'extraction (JC-2.4), à tester l'injection (JC-2.5), puis à l'évaluation du module 9.
Règle d'or : **si un humain hésite, le modèle hésitera aussi**. Chaque hésitation devient une règle ci-dessous,
et ces règles deviennent le bloc `<regles>` du prompt `extract-offer` (JC-2.2).

## Règles d'annotation

| Champ | Règle |
|---|---|
| `title` | L'intitulé du poste tel qu'écrit, sans « (H/F) » ni le nom de l'entreprise. |
| `company` | L'employeur final. Si l'offre ne le nomme pas (« notre client »), `null`, jamais le nom du cabinet de recrutement. |
| `contractTypes` | Liste parmi `PERMANENT` (CDI), `FIXED_TERM` (CDD), `FREELANCE` (mission, TJM, portage). Le type écrit l'emporte. Sinon on le déduit de la rémunération : salaire annuel → `PERMANENT`, TJM → `FREELANCE`. Plusieurs valeurs si l'offre propose plusieurs types (les montants de chaque type sont extraits). Liste vide si rien ne permet de conclure. |
| `seniority` | `JUNIOR` : moins de 2 ans ou débutant. `CONFIRMED` : 2 à moins de 5 ans, ou « confirmé ». `SENIOR` : 5 ans ou plus, ou « senior ». Une durée chiffrée l'emporte sur l'adjectif. `LEAD` : le poste encadre une équipe (tech lead, lead dev, architecte qui encadre). `null` si rien n'est dit. |
| `requiredSkills` | Toutes les technologies citées (missions, stack ou profil), sauf celles marquées appréciées. Pas de compétences humaines. Noms tels qu'écrits, sans version (« Java », pas « Java 21 »). |
| `niceToHaveSkills` | Technologies « appréciées », « un plus », « un atout », « nice to have ». Liste vide si aucune. |
| `remote` | `ON_SITE` : présence sur site exigée tous les jours. `HYBRID` : un nombre de jours de télétravail ou « partiel ». `FULL_REMOTE` : 100 % à distance. `null` si rien n'est dit **ou si c'est flou**. |
| `location` | La ville du poste, sans arrondissement ; si plusieurs lieux, celle de l'intitulé. `null` si 100 % remote sans ville de rattachement. |
| `salaryMin` / `salaryMax` | Champ secondaire (la plupart des offres n'affichent pas de salaire), mais il reste le meilleur test d'hallucination : un salaire absent doit donner `null`. Salaire brut **annuel**, entier, dans la devise d'origine (jamais converti). Fourchette « 55-65 K€ » : 55000 et 65000. Montant unique : min = max. « Jusqu'à 60 K€ » : min `null`, max 60000. Mensuel : × 12 seulement si l'offre dit « sur 12 mois ». TJM de freelance : `null` ici, il va dans `dailyRateMin` / `dailyRateMax`. « Selon profil » : `null`. Package avec variable : le montant total annoncé. Sans « brut annuel » écrit, un montant en K€ est supposé annuel. |
| `dailyRateMin` / `dailyRateMax` | TJM d'une mission freelance, entier, hors taxes, par jour, dans la devise d'origine. Mêmes règles de fourchette que le salaire. `null` hors freelance ou si non indiqué. |
| `currency` | Code ISO 4217 (`EUR`, `CHF`, `USD`) si un salaire ou un TJM est extrait, sinon `null`. |

## Ce que chaque offre teste

| Offre | Piège |
|---|---|
| 01 | Cas nominal : fourchette en K€, techno « un plus ». |
| 02 | Montant unique, rôle de lead. |
| 03 | Pas de salaire (« selon profil »), télétravail « possible ». |
| 04 | Offre en anglais, salaire en euros écrit à l'anglaise. |
| 05 | Télétravail flou (« une flexibilité est possible »). |
| 06 | Freelance : TJM et non salaire, client anonyme et ESN, type de contrat. |
| 07 | Salaire en CHF, séparateur suisse. |
| 08 | Junior, 100 % sur site. |
| 09 | Offre longue et bruitée, « jusqu'à 60 K€ ». |
| 10 | Client anonyme via un cabinet, lead/architecte, « package ». |
| 11 | Exigées et appréciées dans la même phrase. |
| 12 | Salaire mensuel, 100 % remote. |
| 13 | Confirmé, CDD, astreintes (non technique). |
| 14 | Package avec variable : fixe ou total ? |
| 15 | Franglais (must have / nice to have), présence 5 j/5. |
| 16 | Freelance en portage, TJM unique HT, 100 % remote avec une journée par mois. |
| 17 | Freelance en anglais, « up to £550 per day » (GBP, min absent). |
| 18 | CDD sans salaire affiché. |
| 19 | Freelance sans TJM (« à négocier »), architecte qui accompagne des équipes. |
| 20 | CDI **ou** freelance : un salaire et un TJM dans la même offre. |

## Journal des hésitations

À remplir pendant l'annotation : offre, champ, hésitation, décision prise (et règle ajoutée au tableau si besoin).

| Offre | Champ | Hésitation | Décision |
|---|---|---|---|
| 03 | seniority | « expérience confirmée (au moins 5 ans) » : l'adjectif dit CONFIRMED, la durée dit SENIOR. | SENIOR : la durée chiffrée l'emporte (règle ajoutée). |
| 03 | requiredSkills | JUnit et Testcontainers sont dans les missions, pas dans le profil. | Retenus : toutes les technos citées comptent (règle ajoutée). |
| 03 | remote | « deux jours de télétravail possibles » : flou ou hybride ? | HYBRID : un nombre de jours est donné. |
| 04 | location | 100 % remote, mais Amsterdam dans l'intitulé. | Amsterdam : ville de rattachement connue. |
| 05 | location | Toulouse dans l'intitulé, locaux à Blagnac. | Toulouse (règle ajoutée : ville de l'intitulé). |
| 05 | salary | « 45 à 50 K€ » sans « brut annuel ». | Supposé annuel (règle ajoutée). |
| 07 | remote | « présence sur site 4 jours » : 1 jour de télétravail implicite. | HYBRID. |
| 09 | niceToHaveSkills | « bases de données temporelles » appréciées : catégorie, pas une techno nommée. | Liste vide ; TimescaleDB est déjà dans les missions. |
| 10 | location | « La Défense » n'est pas une commune. | Gardé tel quel : c'est ce qu'un candidat cherche. **À valider.** |
| 10 | salary | « Package » sans détail du variable. | 85000-95000 comme annoncé. |
| 14 | salary | Package de 80 K€ dont 10 % de variable : fixe 72 K€ ou total 80 K€ ? | 80000 (montant annoncé, règle ajoutée). **À valider : un candidat filtre peut-être sur le fixe.** |
| 14 | requiredSkills | « programmation concurrente » : compétence, pas une techno. | Exclue. |
| 14 | remote | « télétravail partiel possible » : partiel (HYBRID) ou flou (null) ? | HYBRID (« partiel » est dans la règle). **À valider.** |
| 15 | requiredSkills | Prometheus est dans les missions, pas dans les « must have ». | Retenu (toutes les technos citées). |
| tous | contractTypes | Retour de Sami : distinguer CDI, CDD et freelance. Beaucoup d'offres ne le disent pas. | Champ ajouté ; `null` si non dit (01 et 10 disent CDI dans le texte). |
| 06 | dailyRate | Retour de Sami : le TJM compte pour les missions freelance. | Champs `dailyRateMin` / `dailyRateMax` ajoutés : 550 et 600 EUR. |
| 16 | remote | « 100 % en télétravail » mais une journée par mois à Lyon. | FULL_REMOTE : une journée par mois n'est pas un rythme hybride ; location Lyon. |
| 17 | contractTypes | « Contract », « contractor », « outside IR35 » : vocabulaire britannique du freelance. | FREELANCE. |
| 18 | requiredSkills | « ESB » est une catégorie d'outil, pas un produit nommé. | Gardé : c'est la techno telle qu'écrite. **À valider.** |
| 19 | seniority | Architecte qui accompagne deux équipes : LEAD ou SENIOR ? | LEAD (il encadre techniquement des équipes). |
| 20 | contractTypes | CDI ou freelance au choix : l'enum n'a qu'une valeur, et `null` confondait « inconnu » et « plusieurs ». | Retour de Sami : le champ devient une liste, `[PERMANENT, FREELANCE]` ; liste vide si inconnu (offre 03). |
| 04, 05, 07, 09, 12, 14, 15 | contractTypes | Type non écrit, mais un salaire annuel est proposé. | Retour de Sami : PERMANENT, un salaire annuel n'est pas un TJM (règle modifiée). |
