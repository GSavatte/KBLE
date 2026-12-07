# Architecture

## Vue générale

KBLE est une application Android Compose construite autour de ViewModels exposant des `StateFlow`. `AppNavigation` contrôle les écrans accessibles après authentification ou passage en mode invité.

```text
Compose UI
    |
ViewModels / StateFlow
    |
Android APIs + Supabase
```

Les sources principales sont:

- Bluetooth Low Energy pour détecter les balises et les seuils RSSI.
- Capteurs Android pour estimer la distance parcourue pendant la calibration.
- OpenCV/CameraX pour détecter les marqueurs ArUco.
- Supabase Auth, Postgrest, Realtime et Storage pour le backend.

## Packages

| Package | Responsabilité |
| --- | --- |
| `navigation` | Routes Compose et navigation principal/retour |
| `auth` | Session, profil, inscription, connexion et avatar |
| `home` | Accueil et raccourcis vers les fonctionnalités |
| `race` | Lobby, courses, classements, chronométrage, QR et ArUco |
| `diagnostic` | Création de circuits, podomètre et balayage BLE |
| `vision` | Analyse des marqueurs ArUco |
| `network` | Construction du client Supabase |
| `settings` | Modification du profil |
| `ui` | Thème, composants et tutoriels |

## Flux d’une course

1. Le hôte charge les circuits disponibles.
2. Le hôte crée une `Course` et les associations `KartDb`.
3. Les joueurs rejoignent la course et deviennent des `Joueur`.
4. Le hôte passe la course de `LOBBY` à `EN_COURS`.
5. La liste des joueurs est observée en temps réel.
6. Le passage attendu est validé par BLE, puis le champ `dernierePorte` est mis à jour.
7. ArUco peut confirmer des dépassements et ajuster `rangSecteur`.
8. Quand tous les joueurs ont fini, l’interface affiche `TERMINEE` et les résultats.

Les modes hôte et joueur sont gérés par `ModeCourse`. L’état partagé est porté par `CourseUiState`.

## Synchronisation

Supabase est utilisé si l’URL et la clé anonyme sont valides. Sinon, l’application bascule sur un lobby local sans persistance ni temps réel.

Les cours configurés Supabase utilisent des flux Realtime sur `courses` et `joueurs`. Les modifications locales sont mises à jour rapidement, puis synchronisées avec Postgrest.

## Flux de données BLE

Lors de la calibration:

- seuls les noms `TRACK_BEACON_<numéro>` sont acceptés;
- le RSSI est lissé avec une moyenne exponentielle;
- l’application demande la sélection d’une balise;
- la distance du podomètre est associée à la balise;
- le seuil retenu est le RSSI actuel réduit de 5 dBm;
- les données sont enregistrées dans `circuits` et `balises_circuit`.

Pendant une course, deux lectures consécutives au-dessus du seuil et un délai de trois secondes sont nécessaires pour confirmer un passage.

## Flux ArUco

CameraX fournit des images Y à environ 10 FPS. OpenCV détecte les marqueurs du dictionnaire `DICT_4X4_50`, puis calcule une largeur moyenne en pixels.

La distance approximative est:

```text
distance = taille du marqueur en mètres * 600 / largeur observée en pixels
```

La constante `focalePixels` doit être calibrée selon le dispositif et la distance de prise de vue.
