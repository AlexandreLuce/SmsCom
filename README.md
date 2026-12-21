# SmsCom

Application Android pour envoyer des **SMS préenregistrés d'un simple appui**,
et voir les réponses des destinataires dans l'application.

<p>
  <img src="docs/captures/accueil.png" width="200" alt="Écran d'accueil">
  <img src="docs/captures/modeEdition.png" width="200" alt="Mode édition">
  <img src="docs/captures/ficheBouton.png" width="200" alt="Fiche d'un bouton">
  <img src="docs/captures/accueilSombre.png" width="200" alt="Thème sombre">
</p>

**[⬇ Télécharger la dernière version](../../releases/latest)** · [Historique des versions](CHANGELOG.md)

## Fonctionnalités

- **Boutons d'envoi épurés** : chaque bouton affiche son nom et une pastille
  d'envoi, qui indique aussi l'envoi en cours, le succès ✓ ou l'échec ⚠.
- **Confirmation avant envoi** pour éviter les envois accidentels (désactivable :
  menu ⋮ → « Confirmer avant l'envoi »). En cas d'échec, un message propose de
  **réessayer**.
- **Mode édition** (crayon en haut de l'écran) :
  - **ajouter** un bouton (« Ajouter un bouton ») ;
  - **modifier, dupliquer ou supprimer** un bouton en le touchant ;
  - le **déplacer** par glisser-déposer (poignée ⠿ ou appui long).
- **Fiche d'un bouton** : nom, numéro (saisi ou choisi dans les contacts),
  message, couleur, avec **aperçu en direct** et compteur de caractères / SMS
  (accents et emojis pris en compte).
- **Zone « Réponses »** : les SMS reçus des numéros enregistrés s'affichent,
  rattachés au bouton envoyé en dernier à cette personne.
- **Notification** quand une réponse arrive alors que l'application est fermée.
- **Enregistrer / charger la configuration** (menu ⋮) dans un fichier `.json`
  (téléphone, carte SD, Google Drive…), en **remplaçant** ou en **complétant**
  les boutons existants : sauvegarde, changement de téléphone, partage.
- Interface Material 3, thème clair / sombre, couleurs du fond d'écran
  (Android 12+), affichage adapté au mode paysage et aux tablettes.

### Confidentialité

Tout reste sur le téléphone : aucune donnée n'est envoyée sur Internet.
Seuls les SMS provenant des numéros enregistrés dans un bouton sont lus par
l'application ; les autres sont ignorés.

## Installation

### 1. Télécharger l'APK

- **Version stable** : page [Releases](../../releases/latest) → `SmsCom-vX.Y.apk`.
- **Dernier build** (chaque modification du code) : release
  **« dernier-build »** → `SmsCom.apk`.

Depuis le téléphone, il suffit d'ouvrir ces pages dans le navigateur (connecté
à GitHub) et de toucher le fichier `.apk`.

### 2. Installer

1. Ouvrir le fichier `.apk` sur le téléphone.
2. Si Android le demande, autoriser l'installation depuis cette source
   (navigateur ou gestionnaire de fichiers) → revenir et toucher **Installer**.
3. Si **Google Play Protect** bloque l'installation :
   - toucher **Plus de détails → Installer quand même** ;
   - si ce choix n'existe pas : Play Store → photo de profil → **Play Protect**
     → ⚙ → désactiver **Analyser les applis avec Play Protect**, installer,
     ouvrir SmsCom une fois, puis **réactiver** l'analyse (et choisir
     « Ignorer » si Play Protect signale ensuite SmsCom) ;
   - en dernier recours, installer par câble USB : `adb install SmsCom.apk`.

   Ce blocage est normal : l'application n'est pas publiée sur le Play Store
   et elle a besoin de lire les SMS reçus.

Les nouvelles versions s'installent par-dessus la précédente en conservant les
boutons (exception : la version 1.0 doit être désinstallée une fois).

### 3. Autoriser

Au premier lancement, accepter **SMS** (envoi et réception) et
**Notifications**. En cas de refus, un bandeau rouge permet de redemander ;
sinon : Paramètres Android → Applications → SmsCom → Autorisations.

Android 8.0 minimum. Les SMS sont facturés selon votre forfait ; avec un
téléphone double SIM, la SIM par défaut pour les SMS est utilisée.

## Scénario de test conseillé

1. **Sans destinataire extérieur** : créer un bouton avec **votre propre
   numéro** et un message « Test ». Envoyer → la pastille devient verte (✓),
   puis le SMS reçu apparaît dans **Réponses**.
2. **Notification** : renvoyer ce bouton et revenir aussitôt à l'écran
   d'accueil du téléphone → une notification apparaît.
3. **Plusieurs boutons vers le même numéro** : en créer deux vers votre numéro,
   envoyer le second → la réponse porte le nom du second.
4. **Mode édition** : ajouter, modifier, dupliquer, déplacer un bouton, puis
   « Terminé » (l'ordre est conservé).
5. **Sauvegarde** : ⋮ → « Enregistrer la configuration », supprimer un bouton,
   ⋮ → « Charger une configuration » → « Remplacer » : le bouton revient.
6. **Message long** : au-delà de 160 caractères (70 avec emojis), le message
   part en plusieurs SMS ; le compteur l'indique.

## Développement

Kotlin · Jetpack Compose · Material 3 · minSdk 26 · targetSdk 35.

```
app/src/main/java/com/smscom/app/
├── data/       Modèles, stockage local (SharedPreferences + JSON), fichier de configuration
├── sms/        Envoi, accusés d'envoi, réception des SMS, notifications
└── ui/         HomeScreen (données) · HomeContent (affichage) · ButtonCard ·
                EditButtonSheet · Components · theme/
```

- Compiler : `./gradlew assembleRelease` (APK dans `app/build/outputs/apk/release/`).
- Installer sur un téléphone branché (débogage USB activé) : `./gradlew installDebug`.
- Tests unitaires : `./gradlew testDebugUnitTest --tests 'com.smscom.app.data.*'`.
- Captures d'écran (Paparazzi) : `./gradlew recordPaparazziDebug`
  (images dans `app/src/test/snapshots/images/`).

Avec [Android Studio](https://developer.android.com/studio) : ouvrir le dossier,
activer le **débogage USB** sur le téléphone (Paramètres → À propos → toucher
7 fois « Numéro de build », puis Options pour les développeurs), le brancher et
cliquer sur ▶ **Run**.

### Intégration continue (GitHub Actions)

| Déclencheur | Résultat |
|---|---|
| Chaque `push` | Tests + APK publié dans la release **« dernier-build »** |
| Chaque `push` | Captures d'écran publiées dans la release **« captures-ecran »** |
| `push` sur `main` avec une nouvelle version | Release **SmsCom X.Y** (tag `vX.Y`) avec `SmsCom-vX.Y.apk` et les notes du [CHANGELOG](CHANGELOG.md) |

Publier une version : augmenter `versionCode` / `versionName` dans
`app/build.gradle.kts`, ajouter la section correspondante au `CHANGELOG.md`,
puis fusionner dans `main` : la release est créée automatiquement.

### Signature des APK

Par défaut, les APK sont signés avec la clé de debug du dépôt
(`app/debug.keystore`, non secrète) afin que les mises à jour s'installent
par-dessus la version précédente. Pour utiliser une clé privée, ajouter dans
**Settings → Secrets and variables → Actions** du dépôt :
`SIGNING_KEYSTORE_BASE64` (fichier `.jks` encodé en base64),
`SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`
(changer de clé impose de désinstaller l'application une fois).
