# Suivi Hydratation 💧

Application Android (Kotlin + Jetpack Compose) pour suivre sa consommation d'eau
quotidienne : objectif journalier, ajout rapide (+250 / +500 ml), historique du jour,
graphique des 7 derniers jours, série de jours réussis et rappels par notification.

## Technologies

- **Kotlin** + **Jetpack Compose** (Material 3)
- **Room** pour la persistance locale des consommations
- **WorkManager** pour les rappels périodiques
- **ViewModel** + **StateFlow** (architecture MVVM)

## Prérequis

- [Android Studio](https://developer.android.com/studio) (version récente)
- Un JDK 17 ou supérieur (fourni avec Android Studio)
- Le SDK Android **API 36** installé (via *SDK Manager*)

## Lancer le projet

1. Ouvrir Android Studio → **Open** → sélectionner le dossier du projet.
2. Laisser Gradle se synchroniser (téléchargement des dépendances au premier lancement).
3. Choisir un émulateur ou brancher un téléphone Android (API 24 minimum).
4. Cliquer sur **Run ▶︎**.

Aucune configuration supplémentaire n'est nécessaire : pas de fichier `.env`,
pas de clé API, pas de `google-services.json`.

## Ligne de commande

```bash
# Compiler l'APK de debug
./gradlew :app:assembleDebug

# Installer sur un appareil connecté
./gradlew :app:installDebug
```

L'APK généré se trouve dans `app/build/outputs/apk/debug/`.
