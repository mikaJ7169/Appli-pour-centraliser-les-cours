# 📱💻 Guide d'installation — Appli centralisation cours

Application Android **et** PC (Windows/Mac/Linux) pour centraliser tes cours, ton emploi du temps,
tes évaluations, tes rappels et tes projets d'alternance. Une seule base de code → les deux
versions sont identiques.

> **Résumé express**
> - **PC** : installe Java 17, ouvre le projet dans Android Studio, tâche `:composeApp:run`.
> - **Android** : même projet, bouton **Run ▶** sur ton téléphone.
> - **Synchronisation des deux** : configure Firebase (5 min, gratuite) — sinon l'appli fonctionne
>   quand même en mode local.

---

## 1. Prérequis (une seule fois)

| Outil | Lien | Remarque |
|---|---|---|
| Android Studio (Hedgehog ou +) | developer.android.com/studio | Sert **aussi pour la version PC** |
| JDK 17 | inclus avec Android Studio | Vérifie dans `File > Settings > Build Tools > Gradle` |
| Un compte Google | — | Uniquement pour la synchro Firebase (optionnelle) |

1. Installe Android Studio et ouvre-le une première fois (il télécharge l'Android SDK).
2. `git clone https://github.com/mikaJ7169/Appli-pour-centraliser-les-cours.git` (ou télécharge le ZIP du dépôt et décompresse-le).
3. Dans Android Studio : **File > Open** → sélectionne le dossier du projet.

La première synchronisation Gradle télécharge les dépendances (5 à 15 min selon ta connexion).
C'est normal si ça prend du temps la première fois.

---

## 2. Installation sur PC (Windows, Mac ou Linux)

### Lancer l'application
1. Ouvre le projet dans Android Studio et attends la fin de la synchro Gradle.
2. Onglet **Gradle** (petit éléphant, à droite) → `composeApp` → `Tasks` → `desktop` →
   double-clique sur **`run`**.
   - Ou en terminal, à la racine du projet :
     - Windows : `gradlew.bat :composeApp:run`
     - Mac/Linux : `./gradlew :composeApp:run`
3. La fenêtre de l'application s'ouvre sur ton PC. C'est tout ✅

### Créer un installateur (optionnel)
Pour avoir l'appli dans ton menu Démarrer / Applications sans Android Studio :
- Gradle → `composeApp` → `Tasks` → `desktop` → **`packageDistributionForCurrentOS`**
- L'installateur se trouve dans `composeApp/build/compose/binaries/`
  (`.msi`/`.exe` sous Windows, `.dmg` sous Mac, `.deb` sous Linux).

---

## 3. Installation sur Android

1. Sur ton téléphone : **Paramètres > À propos > tape 7 fois sur « Numéro de build »** →
   les options développeur s'activent → active le **débogage USB**.
2. Branche le téléphone au PC en USB (accepte la demande de confiance sur l'écran du téléphone).
3. Dans Android Studio, le téléphone apparaît dans la liste des appareils (barre du haut).
4. Clique sur **Run ▶** (triangle vert).
5. L'application s'installe et se lance sur ton téléphone ✅

> Astuce : sans câble, tu peux aussi générer un APK
> (`Tasks > android > assembleDebug`, fichier dans `composeApp/build/outputs/apk/debug/`)
> et l'installer en l'ouvrant depuis ton téléphone (autorise « sources inconnues »).

---

## 4. Synchroniser PC et téléphone (Firebase, ~5 min, gratuit)

Sans cette étape, l'appli fonctionne en **mode local** (icône nuage barrée) : les données sont
enregistrées sur chaque appareil séparément. Avec Firebase, tout est synchronisé via le cloud.

### Étape 1 — Créer le projet Firebase
1. Va sur [console.firebase.google.com](https://console.firebase.google.com/) → **Ajouter un projet**
   → nomme-le (ex: `appli-cours`) → continue (Analytics non nécessaire).

### Étape 2 — Activer les bases
1. Menu **Firestore Database** → **Créer une base de données** → mode test → région Europe.
2. Menu **Storage** → **Commencer** → mode test.

### Étape 3 — Côté Android
1. Page d'accueil du projet → icône **Android** pour ajouter une app.
2. Nom de package : **`com.mistral.studentcompanion`** (exactement, sans faute) → Enregistrer.
3. Télécharge le fichier **`google-services.json`**.
4. Place ce fichier dans le dossier **`composeApp/`** du projet (un modèle est fourni :
   `composeApp/google-services.example.json`).
5. Relance la synchro Gradle → Run ▶ sur le téléphone.

### Étape 4 — Côté PC
1. Dans la console Firebase : **Paramètres du projet > Général > Vos applications** →
   ajoute une application **Web** (icône `</>`) → copie sa **clé API**.
2. À la racine du projet, copie `desktop/firebase.properties.example` en
   `desktop/firebase.properties` et remplis :
   ```
   projectId=appli-cours          ← l'ID de ton projet Firebase
   apiKey=AIza...                 ← la clé API de l'application WEB
   storageBucket=appli-cours.appspot.com
   ```
3. Relance `:composeApp:run` → l'icône nuage barrée disparaît : les données sont synchronisées ✅

> ⚠️ Les deux fichiers (`google-services.json` et `firebase.properties`) sont ignorés par Git :
> ils restent sur ta machine. Si tu changes d'ordinateur, recopie-les.

---

## 5. Premiers pas dans l'appli

| Onglet | Que faire |
|---|---|
| **Travail** | `+` pour créer un projet d'alternance → ouvre-le → **Choisir la photo de couverture**, crée des dossiers, ajoute photos/vidéos/fichiers/notes/scans |
| **Cours** | `+` pour créer une matière → ouvre-la → scanne tes polycopiés (OCR automatique), range par dossiers |
| **Emploi du temps** | **📥 Importer .ics** depuis ton ENT/IUT : créneaux hebdo, événements, et détection automatique des **IE/contrôles/DS** (→ évaluations + rappels de révision) et des **RDV** (→ rappel 1 h avant) |

---

## 6. Problèmes fréquents

| Symptôme | Solution |
|---|---|
| Synchro Gradle bloque/échoue | Vérifie ta connexion ; `File > Invalidate Caches / Restart` ; vérifie que le JDK 17 est sélectionné dans les paramètres Gradle |
| « Nuage barré » sur l'écran Cours | Firebase n'est pas configuré (voir section 4) ou `firebase.properties` est mal rempli |
| La version PC ne voit pas les données du téléphone | Vérifie que `projectId` correspond **exactement** à l'ID de la console Firebase, et que Firestore/Storage sont créés |
| L'appareil Android n'apparaît pas | Débogage USB activé ? Pilotes USB installés ? Essaie un autre câble (certains câbles ne font que la charge) |
| Notification de rappel absente | Sur Android 13+, accepte la permission notifications demandée au premier lancement ; vérifie que la batterie ne « optimise » pas l'app |
