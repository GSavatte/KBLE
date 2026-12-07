# Contribution

## Principes

- Conserver une interface en français pour les libellés utilisateur.
- Suivre les conventions Kotlin officielles.
- Utiliser Jetpack Compose et les composants existants dans `ui/components`.
- Garder les accès réseau et la logique métier dans les ViewModels.
- Ne pas versionner les configurations locales ni les clés Supabase.
- Préférer des changements ciblés avec une validation locale.

## Organisation du code

- Les écrans sont dans les packages fonctionnels associés.
- Les données UI sont exposées via `MutableStateFlow`/`StateFlow`.
- Les opérations Supabase sont effectuées dans les ViewModels.
- Les modèles sérialisables utilisent les noms de colonnes backend via `@SerialName`.
- Les ressources visuelles communes sont centralisées dans `ui/theme` et `ui/components`.

## Validation avant remise

Avant une modification ou une merge request:

```powershell
.\gradlew.bat test
.\gradlew.bat lint
.\gradlew.bat assembleDebug
```

Pour une modification BLE, caméra ou Realtime, tester sur un appareil physique compatible.

Pour une modification Supabase, vérifier:

- les noms de tables et colonnes;
- les erreurs réseau;
- l’isolation du mode hors ligne;
- les règles d’accès backend;
- les mises à jour Realtime.

## Ajout d’une fonctionnalité

1. Identifier le package et les ViewModels concernés.
2. Vérifier la navigation existante dans `AppNavigation`.
3. Réutiliser les composants et couleurs du thème.
4. Ajouter les tests unitaires ou instrumentés pertinents.
5. Mettre à jour les documents directement concernés.
