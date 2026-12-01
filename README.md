# Appli centralisation cours 📚

Application **Android + PC (Windows/Mac/Linux)** pour centraliser tes cours, suivre ton emploi du
temps, être prévenu des évaluations à réviser, gérer tes rappels et préparer tes comptes rendus
d'alternance. **Une seule base de code Kotlin (Compose Multiplatform)** : les deux versions sont
identiques, quelle que soit la plateforme.

## Fonctionnalités

- 💼 **Travail** : page de garde listant tes projets/périodes en entreprise, puis pour chaque
  projet une page dédiée : **dossiers personnalisés (ajout/suppression)**, scan de documents,
  photos/vidéos, fichiers et notes — tout ce qu'il faut pour tes comptes rendus d'alternance.
- 📚 **Cours** : page de garde listant tes matières, puis pour chaque matière une page dédiée avec
  **les mêmes outils** que Travail (dossiers, scan avec OCR ML Kit, photos/vidéos, fichiers, notes).
- 📅 **Emploi du temps** : un onglet unique avec 4 sections — **Créneaux** (hebdo + import .ics),
  **Événements**, **Évaluations** et **Rappels** (création, modification, suppression). À l'import .ics,
  les événements récurrents deviennent des créneaux hebdo, et la détection automatique reconnait
  toutes les écritures des **évaluations** (IE, interrogation écrite, contrôle, DS, partiel, examen,
  évaluation, devoir surveillé…) → évaluations avec rappels de révision, et des **rendez-vous**
  (RDV, rendez-vous, rendez vous…) → rappel 1 h avant.
- 📝 **Évaluations** : ajoute tes DS/examens — l'appli crée automatiquement des rappels de révision
  7 jours, 3 jours, la veille et 2 heures avant.
- ⏰ **Rappels** : notifications exactes (AlarmManager sur Android, notifications système sur PC),
  reprogrammées après redémarrage.
- 🗂 **Fichiers** : tous les fichiers ajoutés (scans, photos, vidéos, documents) sont ouvrables
  depuis le téléphone comme depuis le PC (Firebase Storage ou dossier local partagé).
- ☁️ **Cloud Firebase** (Firestore + Storage) : tes données sont synchronisées entre ton téléphone
  et ton PC. Tant que Firebase n'est pas configuré, l'appli fonctionne en mode local (fichier JSON).

## Ouvrir dans Android Studio

1. `File > Open` sur le dossier du projet (Hedgehog ou plus récent recommandé).
2. Laisser la synchronisation Gradle se terminer (téléchargement des dépendances au premier lancement).
3. **Android** : sélectionner la variante `composeApp` puis **Run ▶** sur un téléphone ou un émulateur.
4. **PC** : exécuter la tâche Gradle `run` (`composeApp > Tasks > desktop > run`) ou dans un
   terminal : `./gradlew :composeApp:run`. Pour un installateur : `./gradlew :composeApp:packageDistributionForCurrentOS`.

## Configuration de Firebase (synchronisation Android ↔ PC)

1. Crée un projet sur [console.firebase.google.com](https://console.firebase.google.com/) (offre Spark gratuite).
2. **Android** : ajoute une application Android avec le nom de package
   `com.mistral.studentcompanion`, télécharge `google-services.json` et place-le dans
   `composeApp/` (un modèle est fourni : `composeApp/google-services.example.json`).
3. **PC** : copie `desktop/firebase.properties.example` en `desktop/firebase.properties`
   (ou `~/.student-companion/firebase.properties`) et renseigne `projectId`, `apiKey`
   (clé de l'application **Web**) et `storageBucket`.
4. Dans la console Firebase, active **Firestore Database** et **Storage**. Pour un usage perso,
   commence avec des règles de test, puis resserre-les.

Sans ces fichiers, l'application démarre quand même en **mode local** (indiqué par une icône ☁️️
barrée sur l'écran Cours).

## Stack

- Kotlin 1.9, **Compose Multiplatform 1.6.11** (Material 3) — UI 100 % partagée Android + Desktop
- Thème visuel sombre, épuré et moderne
- Firebase : Firestore + Storage (SDK Android ; API REST sur PC)
- ML Kit Text Recognition (OCR hors ligne, Android)
- Parseur ICS intégré (commun aux deux plateformes)
- Notifications : AlarmManager exact + BootReceiver (Android), SystemTray (PC)

## Structure

```
composeApp/src/
├── commonMain/   # Tout le code partagé : entités, backend, écrans, ICS, planificateur
├── androidMain/  # MainActivity, Firebase (SDK), OCR ML Kit, caméra, alarmes
└── desktopMain/  # Main.kt, Firebase (REST), sélecteurs de fichiers, notifications système
```

## Notes

- L'OCR du texte scanné est disponible sur Android (ML Kit). Sur PC, les images sont stockées sans
  extraction de texte pour l'instant.
- Les rappels du PC ne s'affichent que si l'application est ouverte (pas de service arrière-plan
  multi-OS portable).
