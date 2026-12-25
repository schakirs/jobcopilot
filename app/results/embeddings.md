# Comparaison des modèles d'embedding (JC-4.4)

| Mesure | `nomic-embed-text` | `bge-m3` |
|---|---|---|
| Offres pertinentes dans les 10 premières | 4/10 | 7/10 |
| Rappel@10 | 36 % | 64 % |
| Paires bien classées, contre un autre métier | 79 % | 98 % |
| Paires bien classées, contre un mauvais niveau | 40 % | 67 % |
| Similarité moyenne, RELEVANT | 0,775 | 0,687 |
| Similarité moyenne, WRONG_LEVEL | 0,805 | 0,668 |
| Similarité moyenne, OTHER_JOB | 0,714 | 0,554 |
| Rang des offres pertinentes en anglais (04, 17) | 24 et 26 | 4 et 9 |
| Dimensions | 768 | 1024 |
| Temps par offre | 226 ms | 514 ms |

## Classement complet

| Rang | `nomic-embed-text` | `bge-m3` |
|---|---|---|
| 1 | 01 RELEVANT 0,841 | 01 RELEVANT 0,749 |
| 2 | 06 RELEVANT 0,832 | 03 RELEVANT 0,729 |
| 3 | 15 RELEVANT 0,822 | 06 RELEVANT 0,721 |
| 4 | 07 RELEVANT 0,822 | 04 RELEVANT 0,716 |
| 5 | 18 WRONG_LEVEL 0,815 | 11 WRONG_LEVEL 0,709 |
| 6 | 08 WRONG_LEVEL 0,813 | 10 WRONG_LEVEL 0,707 |
| 7 | 12 WRONG_LEVEL 0,813 | 15 RELEVANT 0,688 |
| 8 | 10 WRONG_LEVEL 0,808 | 16 RELEVANT 0,688 |
| 9 | 11 WRONG_LEVEL 0,804 | 17 RELEVANT 0,676 |
| 10 | 19 WRONG_LEVEL 0,803 | 13 WRONG_LEVEL 0,675 |
| 11 | 05 WRONG_LEVEL 0,799 | 07 RELEVANT 0,674 |
| 12 | 03 RELEVANT 0,798 | 05 WRONG_LEVEL 0,667 |
| 13 | 02 WRONG_LEVEL 0,798 | 12 WRONG_LEVEL 0,661 |
| 14 | 20 RELEVANT 0,798 | 08 WRONG_LEVEL 0,661 |
| 15 | 16 RELEVANT 0,794 | 02 WRONG_LEVEL 0,659 |
| 16 | 13 WRONG_LEVEL 0,793 | 18 WRONG_LEVEL 0,658 |
| 17 | 14 RELEVANT 0,780 | 14 RELEVANT 0,654 |
| 18 | 21 OTHER_JOB 0,759 | 09 RELEVANT 0,637 |
| 19 | 23 OTHER_JOB 0,747 | 23 OTHER_JOB 0,626 |
| 20 | 22 OTHER_JOB 0,744 | 20 RELEVANT 0,621 |
| 21 | 09 RELEVANT 0,737 | 19 WRONG_LEVEL 0,617 |
| 22 | 26 OTHER_JOB 0,698 | 21 OTHER_JOB 0,603 |
| 23 | 24 OTHER_JOB 0,697 | 25 OTHER_JOB 0,597 |
| 24 | 04 RELEVANT 0,668 | 22 OTHER_JOB 0,562 |
| 25 | 25 OTHER_JOB 0,638 | 24 OTHER_JOB 0,523 |
| 26 | 17 RELEVANT 0,633 | 26 OTHER_JOB 0,412 |
