# Jeu d'évaluation du matching (JC-4.4)

Un profil **fictif** (`profile-java-senior.fr.txt`) et 26 offres **fictives** : les 20 offres de référence du module 2
(`labs/src/test/resources/offers/reference`, toutes en Java) et 6 offres d'autres métiers (`offers/`, 21 à 26).

`relevance.json` dit, pour chaque offre, si elle convient au profil (pré-rempli par Claude, **à relire et corriger par Sami**,
qui reste la référence humaine).

| Étiquette | Règle |
|---|---|
| `RELEVANT` | Développeur Java senior (5 ans ou plus demandés), avec une forte part de code. |
| `WRONG_LEVEL` | Java aussi, mais niveau trop bas (junior, confirmé) ou rôle d'encadrement (lead, architecte). |
| `OTHER_JOB` | Autre métier ou autre langage principal. |

Le contrat, le télétravail, le lieu et la rémunération ne comptent pas ici : ce sont des filtres SQL, pas de la similarité.
