# 💧 Suivi Hydratation

Application Android native de **suivi de la consommation d'eau quotidienne**, développée en
**Kotlin** avec **Jetpack Compose** et **Material 3**. L'utilisateur définit un objectif
journalier, enregistre ses prises d'eau, visualise sa progression en temps réel, consulte
l'historique des 7 derniers jours et reçoit des rappels par notification.

---

## 📑 Table des matières

1. [Présentation](#-présentation)
2. [Fonctionnalités](#-fonctionnalités)
3. [Aperçu de l'application](#-aperçu-de-lapplication)
4. [Architecture](#-architecture)
5. [Structure du projet](#-structure-du-projet)
6. [Description détaillée des composants](#-description-détaillée-des-composants)
7. [Modèle de données](#-modèle-de-données)
8. [Flux de données](#-flux-de-données)
9. [Stack technique](#-stack-technique)
10. [Prérequis](#-prérequis)
11. [Installation et exécution](#-installation-et-exécution)
12. [Compilation en ligne de commande](#-compilation-en-ligne-de-commande)
13. [Tests](#-tests)
14. [Permissions](#-permissions)
15. [Personnalisation](#-personnalisation)
16. [Dépannage (FAQ)](#-dépannage-faq)
17. [Pistes d'amélioration](#-pistes-damélioration)
18. [Auteur](#-auteur)

---

## 🎯 Présentation

**Suivi Hydratation** aide à rester bien hydraté au quotidien. L'application est
entièrement **hors-ligne** : toutes les données sont stockées localement sur l'appareil
(aucun compte, aucun serveur, aucune connexion internet requise pour fonctionner).

L'interface adopte un **thème sombre élégant** aux accents turquoise, pensé pour être
lisible et agréable. Toute l'interface est construite en **Jetpack Compose** (UI déclarative).

---

## ✨ Fonctionnalités

| Fonctionnalité | Description |
|---|---|
| **Objectif quotidien** | Définissable librement (1 à 10 000 ml), avec raccourcis prédéfinis (1500 / 2000 / 2500 / 3000 ml). Sauvegardé dans les préférences. |
| **Ajout rapide** | Boutons **+250 ml** et **+500 ml** pour enregistrer une prise en un clic. |
| **Cercle de progression animé** | Dessiné au `Canvas`, il affiche les litres consommés, l'objectif et le pourcentage atteint, avec animation fluide. |
| **Annuler / Réinitialiser** | Annulation de la dernière prise, ou remise à zéro de la journée (avec boîte de dialogue de confirmation). |
| **Historique du jour** | Liste horodatée de chaque prise, supprimable individuellement. |
| **Statistiques** | Cartes « Restant » (ml jusqu'à l'objectif) et « Série ». |
| **Graphique 7 jours** | Diagramme en barres de la consommation des 7 derniers jours ; les jours où l'objectif est atteint sont mis en valeur. |
| **Série (streak)** | Nombre de jours consécutifs où l'objectif a été atteint. |
| **Rappels par notification** | Rappel automatique **toutes les 2 heures** (via WorkManager), activable/désactivable, avec un bouton **Tester** pour un rappel immédiat. |
| **Retour haptique** | Vibration légère à chaque action importante. |

---

## 📱 Aperçu de l'application

Le projet inclut des **aperçus Jetpack Compose** (`@Preview`) : il n'est **pas nécessaire de
lancer un émulateur** pour voir l'interface.

1. Ouvrir `app/src/main/java/com/example/MainActivity.kt`
2. Basculer l'éditeur en vue **Split** ou **Design** (icônes en haut à droite)
3. Quatre aperçus s'affichent :
   - **Écran complet – Rempli** : l'application avec des données d'exemple
   - **Écran complet – Vide** : l'application au premier lancement
   - **Cercle de progression** : le composant central isolé
   - **Carte de rappels** : la carte de notification isolée

---

## 🏗 Architecture

L'application suit le patron **MVVM** (Model – View – ViewModel) recommandé par Google,
avec une séparation nette en trois couches et un flux de données **unidirectionnel réactif**.

```
┌──────────────────────────────────────────────────────────────┐
│                         COUCHE UI (View)                       │
│  MainActivity.kt — Jetpack Compose                             │
│   • HydrationScreen        (relié au ViewModel)                │
│   • HydrationScreenContent (sans état, 100 % prévisualisable)  │
│   • Sous-composants : CircularProgressWater, WaterBarChart,    │
│     NotificationReminderCard, WaterLogItem, GoalDialog…        │
└───────────────▲───────────────────────────┬──────────────────┘
                │ StateFlow (état observable) │ événements (clics)
                │                             ▼
┌──────────────────────────────────────────────────────────────┐
│                       COUCHE ViewModel                         │
│  WaterViewModel.kt (AndroidViewModel)                          │
│   • Expose des StateFlow (progress, todayIntakeMl, streak…)    │
│   • Calcule la progression, la série, l'historique 7 jours     │
│   • Planifie/annule les rappels (WorkManager)                  │
│   • Stocke l'objectif et l'état des notifs (SharedPreferences) │
└───────────────▲───────────────────────────┬──────────────────┘
                │ Flow<List<WaterIntake>>     │ suspend fun
                │                             ▼
┌──────────────────────────────────────────────────────────────┐
│                    COUCHE DONNÉES (Model)                      │
│  WaterRepository → WaterIntakeDao → AppDatabase (Room/SQLite)  │
└──────────────────────────────────────────────────────────────┘

  En parallèle : WaterReminderWorker (CoroutineWorker) —
  déclenché par WorkManager pour afficher les notifications de rappel.
```

**Principe clé :** l'interface **observe** des `StateFlow` et se redessine automatiquement
quand les données changent. Les actions de l'utilisateur remontent au `ViewModel` sous
forme de fonctions (lambdas), qui modifient la base de données ; Room émet alors un nouveau
`Flow`, ce qui met à jour l'UI. C'est le **flux de données unidirectionnel**.

---

## 📂 Structure du projet

```
suivi-hydratation/
├── app/
│   ├── build.gradle.kts              # Configuration du module app (SDK, dépendances)
│   ├── proguard-rules.pro            # Règles ProGuard/R8 (release)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml   # Déclaration de l'app, permission notifications
│       │   ├── java/com/example/
│       │   │   ├── MainActivity.kt         # Point d'entrée + toute l'UI Compose
│       │   │   ├── WaterReminderWorker.kt  # Worker d'envoi des notifications
│       │   │   ├── data/                   # ── COUCHE DONNÉES ──
│       │   │   │   ├── WaterIntake.kt       # Entité Room (une prise d'eau)
│       │   │   │   ├── WaterIntakeDao.kt    # Requêtes SQL (DAO)
│       │   │   │   ├── AppDatabase.kt       # Base de données Room (singleton)
│       │   │   │   └── WaterRepository.kt   # Intermédiaire DAO ↔ ViewModel
│       │   │   └── ui/                      # ── COUCHE PRÉSENTATION ──
│       │   │       ├── WaterViewModel.kt    # Logique métier + états observables
│       │   │       └── theme/               # Thème Material 3
│       │   │           ├── Color.kt         # Palette de couleurs
│       │   │           ├── Theme.kt         # Schéma de couleurs sombre
│       │   │           └── Type.kt          # Typographie
│       │   └── res/                         # Ressources (icônes, chaînes, thèmes XML)
│       ├── test/                            # Tests unitaires (JVM)
│       │   └── java/com/example/ExampleUnitTest.kt
│       └── androidTest/                     # Tests instrumentés (appareil/émulateur)
│           └── java/com/example/ExampleInstrumentedTest.kt
├── build.gradle.kts                  # Configuration racine (versions des plugins)
├── settings.gradle.kts              # Déclaration des modules et dépôts
├── gradle/
│   └── libs.versions.toml           # Catalogue centralisé des versions (Version Catalog)
├── gradle.properties                # Options Gradle (mémoire, cache…)
├── gradlew / gradlew.bat            # Scripts du wrapper Gradle
└── README.md                        # Ce fichier
```

---

## 🔍 Description détaillée des composants

### Couche données (`com.example.data`)

#### `WaterIntake.kt` — l'entité
Représente **une prise d'eau** enregistrée. C'est une table de la base SQLite gérée par Room.

```kotlin
@Entity(tableName = "water_intake")
data class WaterIntake(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val amountMl: Int,                        // quantité bue en millilitres
    val timestamp: Long = System.currentTimeMillis()  // date/heure de la prise
)
```

#### `WaterIntakeDao.kt` — l'accès aux données
Interface DAO (*Data Access Object*) : Room génère automatiquement le code SQL.

| Méthode | Rôle |
|---|---|
| `getAllRecords(): Flow<List<WaterIntake>>` | Toutes les prises, triées de la plus récente à la plus ancienne. Le `Flow` émet à chaque changement. |
| `insertRecord(record)` | Ajoute une prise. |
| `deleteRecord(record)` | Supprime une prise précise. |
| `deleteAll()` | Vide la table. |
| `deleteLastRecord()` | Supprime la dernière prise enregistrée (pour « Annuler »). |

#### `AppDatabase.kt` — la base de données
Classe `RoomDatabase` abstraite exposée en **singleton** (`getDatabase`) pour éviter d'ouvrir
plusieurs connexions. Base nommée `water_tracker_database`, version 1.

#### `WaterRepository.kt` — le dépôt
Fine couche d'abstraction entre le DAO et le ViewModel. Elle centralise l'accès aux données
et rend le ViewModel indépendant de Room (bon pour la testabilité et l'évolutivité).

---

### Couche présentation (`com.example.ui`)

#### `WaterViewModel.kt` — le cerveau de l'application
`AndroidViewModel` qui contient **toute la logique métier**. Il expose des `StateFlow`
(états observables) que l'UI consomme :

| État exposé | Type | Description |
|---|---|---|
| `goalMl` | `StateFlow<Int>` | Objectif quotidien (persisté dans les préférences). |
| `todayIntakeMl` | `StateFlow<Int>` | Total bu aujourd'hui. |
| `progress` | `StateFlow<Float>` | Progression 0.0 → 1.0 (bornée). |
| `todayRecords` | `StateFlow<List<WaterIntake>>` | Prises du jour. |
| `last7DaysIntake` | `StateFlow<List<DailyIntakeHistory>>` | Agrégat des 7 derniers jours. |
| `streakDays` | `StateFlow<Int>` | Jours consécutifs avec objectif atteint. |
| `notificationsEnabled` | `StateFlow<Boolean>` | État de l'interrupteur de rappels. |

**Actions publiques :** `addWater(ml)`, `undoLast()`, `resetToday()`, `removeRecord(record)`,
`updateGoal(ml)`, `setNotificationsEnabled(bool)`, `triggerInstantReminder()`.

Points techniques notables :
- Les états dérivés sont construits avec les opérateurs Flow `combine`, `map` et `stateIn`
  (mise en cache partagée via `SharingStarted.WhileSubscribed`).
- **Calcul de la série** (`calculateStreak`) : les prises sont regroupées par date
  (`AAAA-MM-JJ`), puis on remonte jour par jour tant que le total quotidien ≥ objectif.
- L'objectif et l'état des notifications sont stockés dans les **SharedPreferences**
  (`water_tracker_prefs`), donc conservés après fermeture de l'app.
- La planification des rappels s'appuie sur **WorkManager**
  (`PeriodicWorkRequest` toutes les 2 h, `enqueueUniquePeriodicWork`).

`DailyIntakeHistory` (modèle d'affichage du graphique) est également défini ici :

```kotlin
data class DailyIntakeHistory(
    val dayLabel: String,     // "Lun", "Mar"…
    val dateLabel: String,    // "07/07"
    val amountMl: Int,        // total bu ce jour-là
    val isGoalReached: Boolean
)
```

#### `theme/` — l'identité visuelle (Material 3)
- **`Color.kt`** : palette sombre + accents turquoise (`ElegantCyanPrimary`, `ElegantDarkBackground`…).
- **`Theme.kt`** : `MyApplicationTheme`, appliquant un `darkColorScheme` fixe (thème sombre garanti, couleurs dynamiques désactivées pour un rendu cohérent).
- **`Type.kt`** : styles typographiques.

---

### Interface (`MainActivity.kt`)

Tout l'écran est écrit en Jetpack Compose. Le fichier est organisé en deux niveaux
volontairement séparés :

- **`HydrationScreen(viewModel)`** — version **avec état** : elle lit les `StateFlow` du
  ViewModel (`collectAsStateWithLifecycle`), gère le contexte, le retour haptique et la
  demande de permission des notifications. Elle délègue l'affichage à…
- **`HydrationScreenContent(...)`** — version **sans état** : elle ne reçoit que des données
  simples et des lambdas (`onAddWater`, `onUpdateGoal`…). Ne dépendant pas du ViewModel,
  elle est **100 % prévisualisable** dans Android Studio.

Cette séparation (*stateful / stateless*) est une bonne pratique Compose : elle rend l'UI
testable, réutilisable et affichable en `@Preview`.

**Sous-composants réutilisables :** `CircularProgressWater` (cercle animé au `Canvas`),
`WaterBarChart` (graphique 7 jours), `NotificationReminderCard`, `WaterLogItem` (ligne
d'historique), `GoalDialog` (dialogue d'objectif), `StatCard`, `EmptyHistoryCard`.

### Rappels (`WaterReminderWorker.kt`)
`CoroutineWorker` exécuté par WorkManager. À chaque déclenchement, il crée un canal de
notification (Android 8+) et affiche une notification « Rappel d'hydratation 💧 » qui ouvre
l'application au clic.

---

## 🗃 Modèle de données

**Une seule table** (`water_intake`) suffit ; les statistiques sont calculées à la volée.

| Colonne | Type | Description |
|---|---|---|
| `id` | `INTEGER` (PK, auto) | Identifiant unique de la prise. |
| `amountMl` | `INTEGER` | Quantité bue, en millilitres. |
| `timestamp` | `INTEGER` (Long) | Horodatage de la prise (millisecondes). |

Les autres réglages (objectif, activation des rappels) ne sont pas dans la base mais dans
les **SharedPreferences**, car ce sont de simples clés/valeurs.

---

## 🔄 Flux de données

**Exemple — l'utilisateur appuie sur « +250 ml » :**

1. Le bouton appelle `onAddWater(250)` → `WaterViewModel.addWater(250)`.
2. Le ViewModel appelle `WaterRepository.addRecord(250)` dans une coroutine.
3. Le repository insère un `WaterIntake` via le DAO → écriture dans SQLite.
4. Room ré-émet automatiquement le `Flow<List<WaterIntake>>`.
5. Les `StateFlow` dérivés (`todayIntakeMl`, `progress`, `streakDays`…) se recalculent.
6. L'UI, qui observe ces états, **se redessine toute seule** : le cercle s'anime, l'historique
   se met à jour.

L'utilisateur n'a jamais à « rafraîchir » : l'affichage est toujours synchronisé avec la base.

---

## 🧰 Stack technique

| Domaine | Technologie / Version |
|---|---|
| Langage | **Kotlin 2.0.21** |
| UI | **Jetpack Compose** (BOM 2024.10.01) + **Material 3** |
| Architecture | MVVM + `StateFlow` (Kotlin Coroutines) |
| Persistance | **Room 2.7.0** (SQLite) |
| Tâches en arrière-plan | **WorkManager 2.9.1** |
| Cycle de vie | AndroidX Lifecycle 2.8.7 |
| Build | **Android Gradle Plugin 8.9.1**, **Gradle 8.12**, KSP |
| Java | **JDK 17** |
| `compileSdk` / `targetSdk` | **36** |
| `minSdk` | **24** (Android 7.0) |
| `applicationId` | `com.example.suivihydratation` |

> ℹ️ La version de l'AGP (8.9.1) est volontairement choisie pour être compatible avec
> **Android Studio Meerkat**.

---

## ✅ Prérequis

- [**Android Studio**](https://developer.android.com/studio) (Meerkat ou plus récent)
- Le **JDK 17** (fourni avec Android Studio)
- Le **SDK Android API 36** installé (via *Tools → SDK Manager*)
- Un émulateur configuré **ou** un téléphone Android (API 24 minimum) avec le débogage USB

---

## 🚀 Installation et exécution

1. **Ouvrir** Android Studio → **File → Open** → sélectionner le dossier du projet.
2. Attendre la **synchronisation Gradle** (au premier lancement : téléchargement de Gradle et
   des dépendances — nécessite une connexion internet, quelques minutes).
3. Sélectionner un **appareil** (émulateur ou téléphone branché).
4. Cliquer sur **Run ▶︎**.

Aucune configuration supplémentaire n'est requise : **pas de fichier `.env`, pas de clé API,
pas de `google-services.json`**.

---

## 💻 Compilation en ligne de commande

```bash
# Compiler l'APK de debug
./gradlew :app:assembleDebug

# Installer sur un appareil connecté
./gradlew :app:installDebug

# Lancer les tests unitaires
./gradlew :app:testDebugUnitTest

# Nettoyer le projet
./gradlew clean
```

L'APK généré se trouve dans `app/build/outputs/apk/debug/app-debug.apk`.

---

## 🧪 Tests

| Type | Emplacement | Contenu |
|---|---|---|
| **Unitaires (JVM)** | `app/src/test/` | `ExampleUnitTest` — test de base exécuté sur la machine de développement. |
| **Instrumentés** | `app/src/androidTest/` | `ExampleInstrumentedTest` — vérifie le contexte de l'application (nécessite un appareil/émulateur). |

```bash
./gradlew test                 # tests unitaires
./gradlew connectedAndroidTest # tests instrumentés (appareil requis)
```

---

## 🔐 Permissions

| Permission | Pourquoi | Détail |
|---|---|---|
| `POST_NOTIFICATIONS` | Afficher les rappels d'hydratation | Déclarée dans le `AndroidManifest.xml`. Sur **Android 13+ (API 33)**, elle est demandée à l'exécution la première fois que l'utilisateur active les rappels. |

L'application ne demande **aucune** autre permission (pas d'internet, pas de localisation,
pas de caméra…).

---

## 🎨 Personnalisation

- **Couleurs / thème** : `app/src/main/java/com/example/ui/theme/Color.kt` et `Theme.kt`.
- **Nom de l'application** : `app/src/main/res/values/strings.xml` (`app_name`).
- **Objectif par défaut** : constante `2000` dans `WaterViewModel.kt` (`prefs.getInt("goal_ml", 2000)`).
- **Fréquence des rappels** : `scheduleWaterReminders()` dans `WaterViewModel.kt` (`2, TimeUnit.HOURS`).
- **Quantités des boutons** : appels `onAddWater(250)` / `onAddWater(500)` dans `MainActivity.kt`.

---

## 🩺 Dépannage (FAQ)

**« Gradle sync needed » / erreurs qui apparaissent dans l'éditeur**
➜ Cliquer sur **Sync Project with Gradle Files** (icône éléphant 🐘). Tant que la
synchronisation n'est pas faite, l'IDE affiche des erreurs périmées qui n'existent pas
réellement.

**`Activity class {…} does not exist` au lancement**
➜ Une ancienne version de l'app est encore installée. Dans *Device Manager*, faire
**Wipe Data** sur l'émulateur (ou désinstaller l'app), puis relancer.

**L'émulateur est lent / « System UI isn't responding »**
➜ C'est l'émulateur qui manque de ressources, pas l'application. Solutions : augmenter la
RAM de l'AVD (2–4 Go), activer l'accélération matérielle (*Graphics: Hardware*), faire un
**Cold Boot**, ou — plus fiable — lancer sur un **vrai téléphone Android**.

**Le premier build est long**
➜ Normal : Gradle et les dépendances se téléchargent une seule fois, puis sont mis en cache.

---

## 🌱 Pistes d'amélioration

- Choix libre de la quantité lors d'un ajout personnalisé.
- Notifications adaptatives (rappel uniquement si l'objectif n'est pas encore atteint).
- Écran de statistiques mensuelles.
- Export des données (CSV).
- Support multilingue et thème clair.
- Widget d'écran d'accueil.

---

## 👤 Auteur

Projet réalisé par ** Yaya Dembele** dans le cadre d'un travail scolaire.

Application Android — Kotlin / Jetpack Compose.
