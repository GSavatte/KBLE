# Détection par marqueurs ArUco

Ce document détaille le rôle, le fonctionnement technique et l'utilisation des marqueurs **ArUco** dans l'application.

---

## 1. À quoi servent les marqueurs ArUco dans KBLE ?

Dans une course de karting, les balises BLE permettent de mesurer les passages aux portes (secteurs et tours), mais elles ne donnent aucune information sur ce qui se passe **entre deux balises**.

Les marqueurs ArUco, collés à l'arrière de chaque kart et lus par la caméra arrière des téléphones embarqués, comblent ce manque avec trois objectifs :

1. **Identifier les karts sur la piste** : associer de manière fiable un marqueur visuel unique (`aruco_id`) à un numéro de kart (`numero_kart`), puis au pilote qui le conduit.
2. **Estimer la distance en temps réel** : afficher au pilote l'écart en mètres avec le kart qui le précède directement.
3. **Mettre à jour le classement en direct lors d'un dépassement** : inverser instantanément les positions au classement entre deux portes BLE dès qu'un kart se fait doubler, sans altérer les chronomètres officiels.

---

## 2. Architecture et pile technique

| Composant | Technologie | Rôle |
| :--- | :--- | :--- |
| Capture vidéo | **Android CameraX** (`ImageAnalysis`) | Flux continu en arrière-plan (`STRATEGY_KEEP_ONLY_LATEST`) sans bloquer l'interface. |
| Détection | **OpenCV (ArUco)** | Détection des coins et décodage de l'identifiant du marqueur sur chaque frame (`ArucoAnalyzer`). |
| Logique métier | **CourseViewModel** (`RaceViewModel.kt`) | Calcul de distance, filtrage anti-faux positifs et gestion des dépassements. |
| Synchronisation | **Supabase (Postgres + Realtime)** | Stockage des associations `karts` et diffusion instantanée du classement (`rang_secteur`). |

---

## 3. Cycle d'utilisation dans l'application

### Étape 1 — Configuration par l'organisateur (Admin)
Avant de lancer le lobby, l'organisateur :
1. Renseigne la **largeur réelle** des marqueurs imprimés en centimètres (`taille_aruco_cm`, par défaut `15 cm`).
2. Active le scan caméra (**« Scanner un kart »**) et vise le marqueur ArUco de chaque kart.
3. Valide chaque détection (**« + Ajouter Kart »**), ce qui enregistre le couple `(numero_kart, aruco_id)` dans la table Supabase `karts` liée à la course.

### Étape 2 — Sélection du kart par les pilotes
Dans le lobby, chaque pilote choisit son numéro de kart parmi ceux enregistrés par l'organisateur. Le numéro est enregistré sur sa ligne dans la table `joueurs` (`numero_kart`), ce qui permet à tous les téléphones de relier un `aruco_id` vu à l'écran au bon pilote.

### Étape 3 — Suivi en course
Pendant la course :
* Le téléphone du pilote est fixé face à la piste (caméra arrière dégagée).
* `CameraArucoScanner` analyse le flux vidéo en continu tant que le pilote n'a pas terminé sa course (`!moi.aFini`).
* Le téléphone de l'organisateur (rôle observateur) n'active pas la caméra en course.

---

## 4. Estimation de la distance (modèle sténopé)

À chaque détection, `ArucoAnalyzer` renvoie l'identifiant du marqueur (`arucoId`) ainsi que sa largeur apparente en pixels dans l'image (`largeurPx`).

La distance estimée $d$ (en mètres) entre le téléphone et le kart devant lui est calculée par la formule du modèle de caméra sténopé :

$$d = \frac{W_{\text{réel}} \times f_{\text{px}}}{W_{\text{px}}}$$

Où :
* $W_{\text{réel}}$ est la largeur physique du marqueur en mètres (`tailleArucoCm / 100.0`).
* $f_{\text{px}}$ est la distance focale calibrée en pixels (`focalePixels = 600.0` par défaut).
* $W_{\text{px}}$ est la largeur du marqueur détectée sur l'image (`det.largeurPx`).

> **Calibration de la focale :** Pour affiner la précision sur un appareil donné, on pourrait placer un marqueur de taille connue (ex. $0{,}15\text{ m}$) à exactement $1{,}0\text{ m}$ de la caméra et de mesurer sa largeur en pixels : $f_{\text{px}} = \frac{W_{\text{px}} \times 1{,}0}{0{,}15}$.

---

## 5. Détection de dépassement en temps réel (`rang_secteur`)

### Pourquoi ne pas modifier `temps_ms` ?
Modifier le temps de passage (`temps_ms`) pour inverser deux joueurs au classement corromprait les statistiques personnelles et les records au tour.

À la place, KBLE utilise une colonne dédiée **`rang_secteur`** (entier initialisé à `0`) dans la table `joueurs` :
* **Au passage d'une porte BLE** : le vrai `temps_ms` est sauvegardé et `rang_secteur` est remis à `0`.
* **Entre deux portes** : le classement trie les joueurs selon l'ordre suivant :
  1. `tourActuel` (décroissant)
  2. `dernierePorte` (décroissant)
  3. **`rangSecteur` (croissant)**
  4. `tempsMs` (croissant)

### Principe de l'inversion de position
Si le joueur **A** (actuellement classé devant **B**) voit soudainement le marqueur ArUco du joueur **B** devant lui, c'est que **B** vient de le dépasser.

Le téléphone de **A** met alors à jour **sa propre ligne** dans Supabase en passant son `rang_secteur` à `B.rangSecteur + 1`.
* **Zéro conflit d'écriture** : chaque appareil ne modifie que sa propre ligne joueur.
* **Aller-retours gérés** : si **A** redouble **B** dans le même secteur, **B** verra **A** et passera son propre `rang_secteur` à `A.rangSecteur + 1`.
* **Temps réel** : Supabase Realtime propage immédiatement le changement à tous les pilotes et à l'écran de direction de course.

### Garde-fous anti-faux positifs
Dans `verifierDepassementAruco()`, un dépassement n'est validé que si **toutes** ces conditions sont réunies :
1. **Course active** : aucun des deux pilotes n'a terminé la course (`!aFini`).
2. **Même secteur** : les deux pilotes sont sur le même tour et la même porte (`tourActuel` et `dernierePorte` identiques), afin d'ignorer un retardataire qui a un tour de retard.
3. **Proximité réaliste** : la distance estimée est inférieure à **$4{,}0\text{ m}$** (évite de déclencher un dépassement en apercevant un kart au loin dans un virage en épingle).
4. **Cohérence du classement** : le joueur local est effectivement classé devant l'adversaire observé (`moiDansCourse.position < adversaire.position`).
5. **Confirmation multi-frames** : le même marqueur doit être détecté sur **2 frames consécutives**.
6. **Cooldown réseau** : un délai minimal de **$1{,}5\text{ s}$** entre deux mises à jour vers Supabase évite tout spam réseau.

---

## 6. Bonnes pratiques et limites connues

* **Contraste et impression** : imprimer les marqueurs sur papier mat (pour éviter les reflets) avec une bordure blanche (*quiet zone*) bien dégagée autour du carré noir.
* **Taille minimale** : un marqueur de **15 cm × 15 cm** offre un bon compromis entre encombrement à l'arrière du kart et distance de détection fiable jusqu'à 4–5 mètres.
* **Luminosité et flou de mouvement** : en intérieur faiblement éclairé, la vitesse des karts peut introduire du flou de mouvement ; la stratégie `STRATEGY_KEEP_ONLY_LATEST` garantit que l'application traite toujours l'image la plus récente sans accumuler de latence.