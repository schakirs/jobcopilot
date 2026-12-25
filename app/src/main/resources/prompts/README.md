# Prompts de l'application

Versionnés (`nom.vN.md`) : une modification = une nouvelle version, l'ancienne reste.

| Prompt | Origine | Différence |
|---|---|---|
| `extract-offer.v3.md` | `labs/.../prompts/extract-offer.v2.md` (89 %, 7/20 parfaites sur llama3.1:8b) | Plus de `{{schema}}` en dur : Spring AI génère le schéma depuis `JobOffer` et l'envoie au fournisseur (`useProviderStructuredOutput`). |
| `offer-message.v1.md` | identique aux labs | Message utilisateur : l'offre entre balises `<offre>`. |
| `extract-profile.v1.md` | nouveau (JC-4.1) | CV → `CandidateProfile`. Le modèle recopie les dates, Java calcule les années d'expérience. |
| `cv-message.v1.md` | nouveau (JC-4.1) | Message utilisateur : le CV entre balises `<cv>`. |
