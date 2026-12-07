# Modèle de données

Les modèles Kotlin sont sérialisés avec `kotlinx.serialization`. Les colonnes serpent-case sont reliées aux propriétés Kotlin avec `@SerialName`.

## `profiles`

Utilisé par l’authentification et les paramètres.

| Colonne | Type | Description |
| --- | --- | --- |
| `id` | text/UUID | Identifiant Supabase Auth |
| `pseudo` | text | Nom affiché |
| `avatar_url` | text, nullable | URL publique de l’avatar |

Le bucket de stockage attendu est `avatars`. Le fichier est stocké sous `{userId}.jpg`.

## `circuits`

| Colonne | Type | Description |
| --- | --- | --- |
| `id` | text/UUID | Identifiant du circuit |
| `nom_circuit` | text | Nom affiché |
| `longueur_totale_m` | double | Distance calibrée |
| `nombre_portes` | integer | Nombre de balises |

## `balises_circuit`

| Colonne | Type | Description |
| --- | --- | --- |
| `circuit_id` | text/UUID | Circuit parent |
| `ordre_porte` | integer | Ordre de passage |
| `adresse_mac` | text | Identifiant utilisé: nom de balise |
| `nom` | text | Nom visible/scanné, ex. `TRACK_BEACON_1` |
| `distance_metres` | double | Position du podomètre |
| `seuil_rssi` | integer | Seuil de validation RSSI |

La course utilise `ordre_porte` pour déterminer la prochaine balise attendue.

## `courses`

| Colonne | Type | Description |
| --- | --- | --- |
| `id` | text | Code court de la course |
| `circuit_id` | text/UUID, nullable | Circuit sélectionné |
| `nom_circuit` | text | Nom utilisé localement |
| `hote` | text | Identifiant affiché de l’hôte |
| `etat` | enum/text | `LOBBY`, `EN_COURS` ou `TERMINEE` |
| `nombre_tours` | integer | Nombre total de tours |
| `portes_par_tour` | integer | Nombre de portes par tour |
| `max_joueurs` | integer | Limite configurée |
| `timestamp_depart` | long | Horodatage du départ |
| `taille_aruco_cm` | double | Taille physique des marqueurs |

## `joueurs`

| Colonne | Type | Description |
| --- | --- | --- |
| `id` | text | Identifiant court du joueur |
| `course_id` | text | Course parent |
| `nom` | text | Pseudo du joueur |
| `position` | integer | Position actuelle |
| `derniere_porte` | integer | Dernière porte franchie |
| `tour_actuel` | integer | Tour courant |
| `temps_ms` | long | Temps écoulé |
| `a_fini` | boolean | Fin de course atteinte |
| `numero_kart` | integer, nullable | Kart choisi |
| `rang_secteur` | integer | Rang pour départage ArUco |
| `user_id` | text, nullable | Utilisateur connecté associé |

## `karts`

| Colonne | Type | Description |
| --- | --- | --- |
| `course_id` | text | Course parent |
| `numero_kart` | integer | Numéro du kart |
| `aruco_id` | integer | Identifiant du marqueur associé |

## Classement

Les joueurs sont triés par:

1. `tourActuel` décroissant;
2. `dernierePorte` décroissant;
3. `rangSecteur` croissant;
4. `tempsMs` croissant.

Cette règle est appliquée localement puis reprise après réception des flux Realtime.

## Configuration backend

Le dépôt ne contient pas de migration SQL. À la mise en place de Supabase, créer les tables ci-dessus, leurs clés primaires/étrangères, les règles RLS nécessaires et les publications Realtime pour `courses` et `joueurs`.
