# Configuration

## Android Studio

1. Ouvrir le dossier racine du projet.
2. Vérifier l’utilisation d’un JDK compatible Java 11.
3. Synchroniser les dépendances Gradle.
4. Sélectionner un appareil Android avec API 29 ou supérieure.
5. Lancer la configuration `app`.

SDK configuré dans le module:

- SDK de compilation: 37
- SDK cible: 36
- SDK minimum: 29

## Supabase

Créer un fichier `.env` à la racine:

```dotenv
SUPABASE_URL=https://your-project.supabase.co
SUPABASE_ANON_KEY=your-anon-key
```

`app/build.gradle.kts` charge ces valeurs depuis `.env`, puis depuis `local.properties`. L’application les injecte dans `BuildConfig`.

La configuration est considérée valide uniquement si l’URL commence par `https://` et si la clé est renseignée.

Le backend doit exposer les tables décrites dans [Modèle de données](DATA_MODEL.md), les politiques d’accès adaptées à la connexion anonyme/authentifiée et un bucket de stockage public ou lisible nommé `avatars`.

La Realtime doit être activée pour les tables `courses` et `joueurs`.

## Permissions

Les permissions nécessaires sont déclarées dans `AndroidManifest.xml`:

- Internet;
- Bluetooth scan/connect et permissions Android antérieures;
- localisation pour le scan BLE sur certaines versions;
- reconnaissance d’activité pour les capteurs de pas;
- caméra pour QR code et ArUco.

Les autorisations sensibles sont demandées au moment de leur utilisation. Certaines fonctionnalités ne sont pas disponibles sur les appareils sans capteurs compatibles.

## Commandes

Depuis PowerShell à la racine:

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat installDebug
.\gradlew.bat test
.\gradlew.bat lint
```

Pour exécuter les tests instrumentés:

```powershell
.\gradlew.bat connectedAndroidTest
```

## Configuration locale

Ne pas versionner:

- `.env`;
- `local.properties`;
- fichiers de signature;
- APK/AAB.

Le dépôt ignore déjà `.env`, `local.properties` et les artefacts Android courants.
