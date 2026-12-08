# Détection par balises BLE

Ce document détaille le rôle, le fonctionnement technique et la procédure de calibration des balises **Bluetooth Low Energy (BLE)** dans l'application **KBLE**.

## 1. À quoi servent les balises BLE dans KBLE ?

Dans une course de karting en intérieur (où le GPS est inutilisable ou trop imprécis), les balises BLE - dans le cadre de ce projet des microcontrôleurs **ESP32** placés en bord de piste - matérialisent les **portes (secteurs)** et la **ligne de départ/arrivée**.

Elles remplissent quatre fonctions principales :

1. **Mesurer la progression sur le circuit** : valider le passage successif à chaque porte (`derniere_porte`) et incrémenter le compteur de tours (`tour_actuel`).
2. **Chronométrer les pilotes** : enregistrer le temps officiel écoulé depuis le départ (`temps_ms`) au moment exact du franchissement d'une porte.
3. **Réinitialiser le rang de secteur** : remettre `rang_secteur` à `0` à chaque porte franchie, afin que les chronos officiels reprennent la priorité sur les dépassements visuels (ArUco) du secteur précédent.
4. **Détecter la fin de course** : marquer automatiquement un pilote comme arrivé (`a_fini = true`) dès que toutes les portes de tous les tours ont été franchies.

## 2. Architecture et pile technique

| Composant | Technologie | Rôle |
| :--- | :--- | :--- |
| Balises physiques | **ESP32 / Beacons BLE** | Émission continue de trames publicitaires BLE identifiées par leur nom d'appareil. |
| Scan mobile | **Android `BluetoothLeScanner`** | Scan continu en mode basse latence (`SCAN_MODE_LOW_LATENCY`). |
| Calibration | **`DiagnosticScreen.kt` / `BleViewModel`** | Enregistrement de l'ordre des portes, de la distance parcourue et du seuil RSSI de chaque balise. |
| Suivi en course | **`RaceViewModel.kt`** (`raceScanCallback`) | Filtrage du signal (EMA), validation des passages et mise à jour du classement. |
| Persistance & Sync | **Supabase (`circuits`, `balises_circuit`, `joueurs`)** | Stockage des circuits calibrés et diffusion temps réel des passages. |

## 3. Cycle d'utilisation dans l'application

### Étape 1 — Calibration d'un circuit (Écran « Créer un circuit »)

Avant de pouvoir lancer une course sur un nouveau tracé, l'organisateur calibre le circuit une seule fois :

1. Il saisit le **nom du circuit** et se place sur la ligne de départ.
2. Il appuie sur **« Démarrer scan »** : l'application active le scan BLE ainsi que le suivi de distance (`ACTIVITY_RECOGNITION`).
3. Il marche le long du tracé dans le sens de la course. Arrivé face à chaque balise, il touche son nom dans la liste des capteurs détectés.
4. L'application enregistre automatiquement pour cette balise :
   * son **ordre de passage** (`ordre_porte`),
   * la **distance cumulée** depuis le départ (`distance_metres`),
   * son **seuil RSSI de référence** (`seuil_rssi_calibration`).
5. Une fois le tour terminé, il appuie sur **« Valider & Envoyer »** pour sauvegarder le circuit dans `circuits` et ses portes dans `balises_circuit`.

### Étape 2 — Suivi automatique pendant la course

Lorsque la course démarre :

* Chaque téléphone joueur charge la liste ordonnée des balises du circuit (`balisesDuCircuit`).
* Le scanner BLE démarre en mode `SCAN_MODE_LOW_LATENCY` dès que les permissions sont accordées.
* Le téléphone de l'organisateur (mode direction de course) n'active pas le scan BLE.

## 4. Algorithme de détection d'un passage de porte

Le signal radio Bluetooth (RSSI, exprimé en $\text{dBm}$) est naturellement bruité par les obstacles, les mouvements et les réflexions métalliques. Pour éviter les faux déclenchements et les doubles comptages, `RaceViewModel` applique quatre mécanismes successifs.

### 1. Détection séquentielle stricte

À tout instant, le téléphone n'écoute **que la prochaine balise attendue** dans l'ordre du circuit :

$$
i_{\text{attendu}} = \text{dernierePorte} \bmod N_{\text{balises}}
$$

Toute autre balise captée (par exemple une balise située de l'autre côté d'un mur ou déjà franchie) est immédiatement ignorée. Cela empêche de sauter une porte ou de compter deux fois la même balise dans un virage serré.

### 2. Lissage exponentiel du RSSI (EMA)

Pour atténuer les pics ponctuels de signal, le RSSI brut est lissé par une moyenne mobile exponentielle (*Exponential Moving Average*) avec un facteur $\alpha = 0{,}6$ :

$$
\text{RSSI}_{\text{lissé}}(t) = \alpha \cdot \text{RSSI}_{\text{brut}}(t) + (1 - \alpha) \cdot \text{RSSI}_{\text{lissé}}(t-1)
$$

*(À la première lecture d'une balise, la valeur précédente est initialisée à $-100\text{ dBm}$.)*

### 3. Confirmation sur lectures consécutives

Un passage n'est pas validé sur un seul paquet BLE : le RSSI lissé doit dépasser le seuil calibré (`seuilRssiCalibration`) sur au moins **2 lectures consécutives** (`lecturesConsecutivesValides >= 2`). Si une lecture repasse sous le seuil, le compteur est remis à zéro.

### 4. Cooldown anti-rebond

Un délai minimal de **3 secondes** (`cooldownPassageMs = 3000L`) est imposé entre deux validations de porte. Dès qu'un passage est validé, l'historique de lissage de cette balise est réinitialisé.

## 5. Calcul des tours et synchronisation Supabase

Lorsqu'un passage est validé dans `enregistrerPassagePorte()` :

* $\text{nouvellePorte} = \text{dernierePorte} + 1$
* $\text{nouveauTour} = \lfloor \text{nouvellePorte} / \text{portesParTour} \rfloor + 1$
* $\text{aFini} = (\text{nouvellePorte} \ge \text{nombreToursTotal} \times \text{portesParTour})$
* $\text{tempsMs} = t_{\text{actuel}} - t_{\text{départ}}$

La ligne du joueur est mise à jour dans la table Supabase `joueurs` (`derniere_porte`, `tour_actuel`, `temps_ms`, `a_fini` et `rang_secteur = 0`). Supabase Realtime diffuse immédiatement cette mise à jour à tous les participants et à l'écran de direction de course.

## 6. Permissions Android requises

L'application gère automatiquement les différences entre versions d'Android :

| Version Android | Permissions demandées | Usage |
| :--- | :--- | :--- |
| **Android 12+ (API 31+)** | `BLUETOOTH_SCAN`, `BLUETOOTH_CONNECT` | Scan BLE en course et en calibration. |
| **Android < 12** | `ACCESS_FINE_LOCATION` | Requis par le système Android pour scanner les appareils BLE. |
| **Calibration uniquement** | `ACTIVITY_RECOGNITION` | Estimation de la distance parcourue lors de la création d'un circuit. |

## 7. Bonnes pratiques et limites connues

* **Placement des balises** : placer les balises à hauteur de kart (environ $50\text{ cm}$ à $1\text{ m}$ du sol), à l'écart des grosses masses métalliques qui absorbent le signal $2{,}4\text{ GHz}$.
* **Espacement minimal** : éviter de placer deux balises consécutives trop proches l'une de l'autre (garder idéalement au moins $5\text{ m}$ ou plus de $3\text{ s}$ de roulage entre deux portes en raison du cooldown).
* **Calibration réaliste** : lors de la création du circuit, se tenir à la distance réelle à laquelle passeront les karts (milieu de piste) au moment de toucher la balise, afin que le seuil RSSI enregistré ne soit ni trop strict ni trop permissif.