# Citizen Chasse - WorldGuard (citizenchassewg)

Fait passer **Citizen Chasse** au-dessus de **WorldGuard** : tout ce qui vient du mod `citizenchasse` marche aussi
dans les régions protégées. Le reste de la protection WorldGuard ne change pas.

- Minecraft 1.21.1 · NeoForge 21.1.215 · Java 21
- **Mod serveur uniquement** : à mettre dans `mods/` du serveur, à côté de `citizenchasse`. Rien à installer chez les joueurs.

## Ce qui passe au-dessus de WorldGuard

| Réglage | Actions |
|---|---|
| `utiliser` | clic droit sur un bloc du mod : table de boucher, table à filets, supports de canne, pièges… |
| `poser` | poser un bloc du mod, utiliser un objet du mod en main (appâts, couteaux, filets…) |
| `casser` | casser / récupérer un bloc du mod |
| `carcasses` | interagir avec les entités du mod (carcasses) : ramasser, découper, frapper |

Tout est activé par défaut. Fichier : `config/citizenchassewg-common.toml` (on peut aussi ajouter d'autres
identifiants de mod dans `mods`).

## Comment

1. **Serveur hybride (plugins Bukkit)** : écouteurs Bukkit en priorité `HIGHEST` (après WorldGuard) ; si l'action
   concerne Citizen Chasse, l'annulation de WorldGuard est levée.
2. **NeoForge** : mêmes contrôles en priorité `LOWEST` avec `receiveCanceled = true`.

WorldGuard peut encore afficher son message « Hey! Sorry… » : l'action passe quand même.
