# 📱💻 Guide d'installation de A à Z — Appli centralisation cours

> ## 🚀 MÉTHODE LA PLUS SIMPLE : télécharger les applis toutes prêtes
>
> Le dépôt compile automatiquement l'application à chaque mise à jour (GitHub Actions).
> Tu peux télécharger directement l'APK Android et l'installateur PC **sans rien installer**
> (ni Android Studio, ni Java) :
>
> 1. Ouvre https://github.com/mikaJ7169/Appli-pour-centraliser-les-cours/actions
> 2. Clique sur le run **« Build APK + PC »** avec la coche verte ✅ (le plus récent)
> 3. Descend jusqu'à la section **Artifacts** (en bas de la page)
> 4. Télécharge :
>    - **`appli-android-apk`** → contient l'APK à installer sur ton téléphone
>      (ouvre-le sur ton téléphone, accepte « installer une app inconnue »)
>    - **`appli-pc-windows`** → contient l'installateur `.msi` pour ton PC
>      (dézippe puis double-clique sur le `.msi`)
>
> Les étapes ci-dessous ne sont utiles que si tu veux compiler toi-même ou modifier l'appli.

Ce guide part de zéro : aucune connaissance présumée. Suis les étapes dans l'ordre.

---

## Étape 0 — Récupérer le projet depuis GitHub

**Option A : télécharger le ZIP (le plus simple)**
1. Ouvre https://github.com/mikaJ7169/Appli-pour-centraliser-les-cours dans ton navigateur.
2. Bouton vert **`<> Code`** → **`Download ZIP`**.
3. Décompresse le ZIP **complètement** (clic droit → Extraire tout) où tu veux, par exemple dans
   `Documents`. Tu obtiens un dossier nommé **`Appli-pour-centraliser-les-cours-main`**.
4. Renomme-le si tu veux (ex: `Appli-cours`) — peu importe, mais **garde tout son contenu intact**.

**Option B : avec Git** (si tu l'as installé) :
```
git clone https://github.com/mikaJ7169/Appli-pour-centraliser-les-cours.git
```

À la fin de cette étape, tu dois avoir sur ton disque un dossier qui contient **exactement** :

```
Appli-pour-centraliser-les-cours/        ← LE dossier racine (il contient tout ce qui suit)
│   gradlew                              ← script Linux/Mac
│   gradlew.bat                          ← script Windows
│   gradle.properties
│   settings.gradle.kts                  ← IMPORTANT : ce fichier doit être ici
│   README.md
│   GUIDE_INSTALLATION.md                ← ce guide
│
├── gradle/
│   └── wrapper/                          (gradle-wrapper.jar + .properties)
├── composeApp/                          ← le module de l'application (code)
│   ├── build.gradle.kts
│   ├── google-services.example.json
│   └── src/...
└── desktop/
    └── firebase.properties.example
```

> ✅ **C'est CE dossier-là (`Appli-pour-centraliser-les-cours`) que tu ouvriras dans Android
> Studio.** Pas `composeApp`, pas le ZIP lui-même : le dossier racine qui contient
> `settings.gradle.kts`.

---

## Étape 1 — Installer Android Studio (une seule fois)

1. Télécharge Android Studio : https://developer.android.com/studio
2. Installe-le en laissant les options par défaut (il installe aussi l'Android SDK).
3. Au premier lancement : assistant **Setup Wizard** → laisse tout par défaut → **Finish**.
   (Il télécharge les composants du SDK, il faut Internet, compte 5-15 min.)
4. Ferme l'écran « Welcome to Android Studio » quand il apparaît — on va ouvrir notre projet.

> Android Studio sert **aux deux versions** : l'appli Android ET l'appli PC.

---

## Étape 2 — Ouvrir le projet et lancer la synchronisation Gradle

1. Sur l'écran d'accueil d'Android Studio, clique **`Open`** (ou menu **File > Open**).
2. Navigue jusqu'au dossier **`Appli-pour-centraliser-les-cours`** (le dossier racine vu à
   l'étape 0), **clique dessus UNE FOIS** pour le sélectionner (ne double-clique pas dessus —
   le but est de le sélectionner, pas de l'ouvrir), puis clique **`OK`**.
3. Si une fenêtre « Trust project? » apparaît → coche **Trust project**.
4. En bas de la fenêtre, une barre de progression **« Gradle Sync »** apparaît. Attends qu'elle
   se termine (5 à 15 min la toute première fois : Gradle télécharge Kotlin, Compose, Firebase…).
   - ☕ Si un message propose « Download Gradle 8.7 » : accepte.
   - ✅ C'est fini quand la barre disparaît sans message d'erreur rouge en bas.
5. Si la fenêtre de Gradle n'est pas visible : bande latérale **droite** → icône **éléphant
   (Gradle)** → déplie `Appli-pour-centraliser-les-cours > composeApp`.

> ⚠️ À ce stade, une erreur `google-services.json not found` est **normale** : ce fichier se
> configure à l'étape 4 (Firebase). S'il empêche la synchro, fais d'abord l'Étape 4-A puis
> relance **File > Sync Project with Gradle Files** (icône 🔄 éléphant dans la barre du haut).

---

## Étape 3A — Installer l'application sur ton téléphone Android

1. **Préparer le téléphone :**
   1. `Paramètres > À propos du téléphone` → tape **7 fois** sur « Numéro de build »
      (ou « Numéro de version »). Un message « Vous êtes développeur ! » apparaît.
   2. `Paramètres > Système > Options pour développeurs` → active **Débogage USB**.
2. **Brancher le téléphone :**
   1. Connecte le téléphone au PC avec un câble USB (câble de données, pas charge seule).
   2. Sur l'écran du téléphone, une popup « Autoriser le débogage USB ? » → **Autoriser**.
3. **Lancer l'application :**
   1. En haut d'Android Studio, une liste d'appareils affiche le nom de ton téléphone
      (ex: « Galaxy S23 »). Sélectionne-le si ce n'est pas déjà fait.
   2. Clique sur le triangle vert **`Run ▶`** (ou menu **Run > Run 'composeApp'**).
   3. Android Studio compile, envoie l'appli sur le téléphone et la lance. ✅

**Sans câble (optionnel) :**
1. Gradle panel (droite) → `composeApp > Tasks > android > assembleDebug` (double-clic).
2. L'APK est dans `composeApp/build/outputs/apk/debug/composeApp-debug.apk`.
3. Envoie-le sur ton téléphone (Drive, mail…), ouvre-le, accepte « installer une app inconnue ».

---

## Étape 3B — Installer l'application sur PC (Windows/Mac/Linux)

1. Android Studio ouvert sur le projet, va dans le **panneau Gradle** (côté droit, icône
   éléphant → clique dessus s'il est replié).
2. Déplie : `composeApp > Tasks > desktop`.
3. **Double-clique sur `run`**.
4. La fenêtre de l'application s'ouvre : c'est la même appli que sur le téléphone. ✅

**Astuces PC :**
- Tu peux aussi taper la commande dans le terminal d'Android Studio
  (**View > Tool Windows > Terminal**) :
  - Windows : `gradlew.bat :composeApp:run`
  - Mac/Linux : `./gradlew :composeApp:run`
- Pour créer un **installateur** (appli dans ton menu Démarrer, sans Android Studio) :
  `composeApp > Tasks > desktop > packageDistributionForCurrentOS`.
  Le fichier est ensuite dans `composeApp/build/compose/binaries/` :
  `.msi` ou `.exe` (Windows), `.dmg` (Mac), `.deb` (Linux).

---

## Étape 4 — Synchroniser le téléphone et le PC (Firebase, ~5 min, gratuit, optionnel)

> Sans cette étape, l'appli marche quand même en **mode local** : chaque appareil garde ses
> propres données (une icône nuage barrée s'affiche sur la page d'accueil « Travail »).
> Avec Firebase, tout est dans le cloud et synchronisé entre tes deux appareils.

### 4-A — Sur Android Studio (côté téléphone)

1. Va sur https://console.firebase.google.com → **« Ajouter un projet »** → nom : `appli-cours`
   → continue → Google Analytics : **désactiver** → **Créer le projet**.
2. Sur la page d'accueil du projet, clique l'icône **Android** (petit robot) pour ajouter une app.
3. **« Nom du package Android »** : tape **exactement** `com.mistral.studentcompanion`
   (copie-colle, sans faute) → **Enregistrer l'application**.
4. Clique **« Télécharger google-services.json »**.
5. **Place ce fichier dans le dossier `composeApp/` du projet** (à côté de
   `build.gradle.kts`). Dans Android Studio tu peux le faire par glisser-déposer sur le
   dossier `composeApp` dans l'arbre des fichiers (vue **Project**, gauche).
6. Skip les étapes suivantes de la console, puis de retour dans Android Studio :
   **File > Sync Project with Gradle Files**.

### 4-B — Sur le PC

1. Dans la console Firebase : rouvre le projet → **Paramètres du projet** (⚙️) >
   onglet **Général** > section **Vos applications** → clique l'icône **Web `</>`** →
   **Enregistrer l'app** → copie la **clé API** (elle commence par `AIza`).
2. Dans le dossier du projet, ouvre `desktop/`, copie le fichier
   `firebase.properties.example` et renomme la copie en **`firebase.properties`**.
3. Ouvre `firebase.properties` avec un éditeur de texte et remplis :
   ```
   projectId=appli-cours
   apiKey=AIza...ta-clé-web...
   storageBucket=appli-cours.appspot.com
   ```
   - `projectId` : visible dans **Paramètres du projet** (ou l'URL de la console).
   - `storageBucket` : `projectId` + `.appspot.com`.
4. Redémarre l'appli PC (`run`) → l'icône nuage barrée a disparu → tout est synchronisé. ✅

### 4-C — Activer les bases (une fois, obligatoire pour la synchro)

Dans la console Firebase :
1. Menu **Firestore Database** → **Créer une base de données** → **Mode test** →
   région **europe-west** → Activer.
2. Menu **Storage** → **Commencer** → **Mode test** → Activer.

> ⚠️ `google-services.json` et `firebase.properties` sont ignorés par Git (contenu privé).
> Si tu changes d'ordinateur, il faudra les recopier. Ne les publie jamais.

---

## Étape 5 — Premiers pas dans l'appli

| Onglet | Que faire |
|---|---|
| **Travail** | Bouton `+` → crée un projet d'alternance → ouvre-le → **« Choisir la photo de couverture »**, bouton **« + Dossier »** pour organiser, puis Scanner / Photo/Vidéo / Fichier / Note |
| **Cours** | Bouton `+` → crée une matière → ouvre-la → scanne tes polycopiés (le texte est extrait automatiquement), range-les dans des dossiers |
| **Emploi du temps** | **« 📥 Importer .ics »** : exporte ton EDT depuis ton ENT IUT → l'appli crée les créneaux, détecte les **IE/DS/contrôles/partiels** (→ évaluations + rappels de révision 7 j / 3 j / veille / 2 h avant) et les **RDV/rendez-vous** (→ rappel 1 h avant) |

---

## Dépannage

| Problème | Solution |
|---|---|
| « Which folder to open ? » — hésite | Le dossier qui contient `settings.gradle.kts` (racine), jamais `composeApp` |
| Synchro Gradle échoue avec erreur `google-services` | Fais l'étape 4-A (placer `google-services.json` dans `composeApp/`) puis relance la synchro (icône 🔄 éléphant en haut) |
| Synchro Gradle échoue autrement | `File > Invalidate Caches > Invalidate and Restart`, vérifie le JDK 17 : `File > Settings > Build, Execution, Deployment > Build Tools > Gradle > Gradle JDK` |
| Téléphone invisible dans la liste | Vérifie Débogage USB + accepte la popup sur le téléphone + essaye un autre câble/port |
| Icône nuage barrée persiste sur PC | `desktop/firebase.properties` absent ou mal rempli (vérifie `projectId` = ID exact de la console) |
| Le PC ne voit pas les données du téléphone | Vérifie que Firestore + Storage sont créés (étape 4-C) et que les deux apps pointent vers le **même** projet Firebase |
| Pas de notifications de rappels (Android 13+) | Accepte la permission « Notifications » au premier lancement ; Paramètres > Applis > Student Companion > Notifications : activées |
