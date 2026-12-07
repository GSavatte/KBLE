# KBLE

<p align="center">
  <img src="app/src/main/res/drawable/kble_logo_1024.png" alt="Logo KBLE" width="220">
</p>

Application Android de télémétrie indoor pour le karting. KBLE permet de créer des circuits, d’organiser des courses, de suivre les passages aux portes et de comparer les karts grâce à trois sources de données: balises Bluetooth Low Energy, marqueurs ArUco et capteurs du smartphone.

## Fonctionnalités

- Authentification Supabase par email ou accès invité.
- Profil utilisateur avec pseudo et avatar.
- Création et sauvegarde de circuits par calibration BLE.
- Comptage de distance basé sur l’accéléromètre et les capteurs de pas.
- Organisation de courses avec nombre de tours, circuits et karts configurés.
- Rejoindre une course par code ou QR code.
- Classement en temps réel, chronométrage et détection de dépassement.
- ArUco via OpenCV pour identifier les karts et estimer leur distance.
- Fonctionnement local limité lorsqu’aucune configuration Supabase n’est disponible.

## Prérequis

- Android Studio avec SDK Android 36.
- JDK compatible avec Java 11.
- Un appareil Android API 29 minimum.
- Bluetooth, caméra et activités physiques selon les fonctionnalités utilisées.
- Un projet Supabase pour la synchronisation, l’authentification et le stockage des avatars.

## Démarrage rapide

Renseigner `SUPABASE_URL` et `SUPABASE_ANON_KEY` dans `.env`, puis ouvrir le projet dans Android Studio et lancer le module `app` sur un appareil physique.

Le `.env` et `local.properties` restent locaux et ne doivent pas être versionnés. Les secrets ne doivent pas être ajoutés au dépôt.

## Utilisation

1. Créer un compte, se connecter ou continuer en invité.
2. Depuis l’accueil, utiliser « Créer un circuit » pour scanner les balises `TRACK_BEACON_*` et enregistrer leur position.
3. Organiser une course, sélectionner un circuit et associer les marqueurs ArUco aux numéros de kart.
4. Rejoindre une course avec son code ou son QR code.
5. Démarrer la course depuis le lobby hôte.
6. Pendant la course, KBLE combine BLE, ArUco et informations Supabase pour valider les portes et le classement.

Les balises BLE doivent annoncer des noms correspondant au format `TRACK_BEACON_<numéro>`.

## Architecture

Le projet est une application Android en Kotlin avec Jetpack Compose et un seul module `app`.

- `navigation`: routes Compose et accès aux écrans.
- `auth`: connexion, inscription, profil et avatars.
- `home` / `settings`: accueil et préférences utilisateur.
- `diagnostic`: calibration des circuits et lecture des capteurs.
- `race`: lobby, lancement, chronométrage, classement et QR/ArUco.
- `vision`: analyseur OpenCV pour les marqueurs ArUco.
- `network`: client Supabase partagé.
- `ui`: thème et composants Compose.

Détails dans [Architecture](docs/ARCHITECTURE.md).

## Configuration et données

- [Configuration](docs/SETUP.md): Android Studio, Gradle, permissions et Supabase.
- [Modèle de données](docs/DATA_MODEL.md): tables, relations et champs utilisés.

## Validation

```powershell
.\gradlew.bat test
.\gradlew.bat connectedAndroidTest
.\gradlew.bat assembleDebug
```

Les tests instrumentés nécessitent un appareil ou un émulateur Android. Les tests unitaires actuels sont des exemples fournis par le modèle Android.

## Limitations actuelles

- Les statistiques détaillées ne sont pas encore disponibles.
- Les résultats hors ligne restent limités au cycle de course actif.
- L’estimation ArUco dépend de la focale utilisée et de la calibration de taille des marqueurs.
- Aucun script SQL de création du backend Supabase n’est inclus dans le dépôt.
