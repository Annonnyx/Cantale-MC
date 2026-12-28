Overview

Cantale Saison 1 est un serveur Minecraft chill-compétitif : build, PvP et farm, organisés en **royaumes**. Runtime : **Paper 26.3**, **Java 25**. Clients Java 1.21+ via Via ; Bedrock via Geyser + Floodgate.

Identité :
- Quatre mondes : hub, Build, Ressources, Warzone
- Respawn libre, plus de vies
- Économie Cantox (jamais vendus) ; boutique **Couronnes** cosmétique / QoL
- Guerres déclarées par les joueurs ; siège 18h–22h
- Bot Discord JDA embarqué dans le plugin Paper

Composants :
- `CantalePlugin` : point d’entrée
- DAO / `DatabaseManager` : MySQL ou SQLite
- DiscordBot (JDA) : slash, chat, tickets
- Mondes : `WorldBootstrap`, `/mondes`, `/rtp` Build ou Ressources
- Onboarding : kit de départ, `/guide`, `/faq`
