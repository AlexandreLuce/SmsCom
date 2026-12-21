# SmsCom

Application Android pour envoyer des SMS préenregistrés d'un simple appui.

## Fonctionnalités

- **Boutons d'envoi épurés** : chaque bouton n'affiche que son nom et une pastille
  d'envoi (qui indique aussi l'envoi en cours, le succès ou l'échec).
- **Bouton général d'édition** (crayon en haut de l'écran) : il active le mode
  édition, où l'on peut **ajouter** un bouton (« Ajouter un bouton ») ou
  **modifier / supprimer** un bouton existant en le touchant, ou le **déplacer**
  par glisser-déposer (poignée ⠿ à gauche du nom, ou appui long sur le bouton).
  « Terminé » revient au mode envoi.
- Chaque bouton est paramétré avec un nom, un numéro (saisi ou choisi dans les
  contacts), un message et une couleur.
- **Enregistrer / charger la configuration** (menu ⋮ en haut à droite) : les
  boutons sont sauvegardés dans un fichier `.json` à l'emplacement de votre choix
  (téléphone, carte SD, Google Drive…). Au chargement, on choisit de
  **remplacer** les boutons actuels ou de les **compléter**. Pratique pour
  sauvegarder ses boutons, changer de téléphone ou les partager.
- **Confirmation avant envoi** pour éviter les envois accidentels (désactivable :
  menu ⋮ → « Confirmer avant l'envoi »).
- En cas d'échec d'envoi, un message propose de **réessayer**.
- Fiche d'un bouton : **aperçu en direct**, choix d'un contact, **Dupliquer**
  et Supprimer (icônes en haut de la fiche).
- **Zone « Réponses »** : les SMS reçus des numéros enregistrés s'affichent dans
  l'application.
- **Notification** lorsqu'une réponse arrive alors que l'application est fermée
  ou en arrière-plan (un appui l'ouvre).
- Compteur de caractères et de SMS (tient compte des accents et emojis).
- Interface Material 3, couleurs dynamiques (Android 12+), thème clair / sombre.

Seuls les SMS provenant des numéros enregistrés dans un bouton sont lus par
l'application ; les autres sont ignorés.

## Essayer l'application sur son téléphone

### 1. Télécharger l'APK

À chaque modification poussée sur GitHub, l'APK est compilé automatiquement
(onglet **Actions**) puis publié dans la release **« dernier-build »** :

- Depuis le téléphone, connecté à GitHub dans le navigateur : ouvrir le dépôt →
  **Releases** → **SmsCom – dernier build** → toucher **SmsCom.apk**.
- Ou depuis un ordinateur : même chemin, puis copier `SmsCom.apk` sur le
  téléphone (câble USB, Google Drive, e-mail…).

### 2. Installer

1. Ouvrir `SmsCom.apk` sur le téléphone.
2. Si Android le demande, autoriser l'installation depuis cette source
   (navigateur ou gestionnaire de fichiers) → revenir et toucher **Installer**.
3. Si Play Protect affiche un avertissement (« application inconnue »), choisir
   **Plus de détails → Installer quand même** : l'application n'est pas
   publiée sur le Play Store, c'est normal.

> Les versions suivantes s'installent par-dessus la précédente en conservant
> les boutons. **Seule exception :** si vous aviez installé la toute première
> version (1.0), désinstallez-la une fois avant d'installer la 1.1 (la clé de
> signature a changé).

### 3. Autoriser

Au premier lancement, accepter **SMS** (envoi et réception) et
**Notifications**. En cas de refus, un bandeau rouge permet de redemander ;
sinon : Paramètres Android → Applications → SmsCom → Autorisations.

### 4. Scénario de test conseillé

1. **Test sans destinataire extérieur** : créer un bouton avec **votre propre
   numéro** et un message « Test ». Envoyer → la pastille devient verte (✓),
   puis le SMS reçu apparaît dans la zone **Réponses** (vous êtes à la fois
   l'expéditeur et le destinataire).
2. **Test de la notification** : renvoyer ce bouton, puis quitter tout de suite
   l'application (touche Accueil) → une notification « Test » doit apparaître
   ; la toucher ouvre l'application.
3. **Test réel** : créer un bouton vers un proche et lui demander de répondre.
4. **Mode édition** : toucher le crayon en haut, ajouter un bouton, en modifier
   un autre, faire glisser un bouton pour changer sa place, puis toucher
   « Terminé » (l'ordre est conservé à la réouverture de l'application).
5. **Sauvegarde** : menu ⋮ → « Enregistrer la configuration », puis supprimer
   un bouton et faire ⋮ → « Charger une configuration » → « Remplacer » : le
   bouton revient.
6. **Message long** : un message de plus de 160 caractères (ou 70 avec
   emojis) est envoyé en plusieurs SMS ; le compteur l'indique.

> Les SMS sont facturés selon votre forfait. Avec un téléphone double SIM,
> la SIM par défaut pour les SMS est utilisée.

### Pour aller plus loin : Android Studio

Pour modifier le code et lancer l'application directement depuis un ordinateur :

1. Installer [Android Studio](https://developer.android.com/studio) et ouvrir ce dossier.
2. Sur le téléphone : Paramètres → À propos → toucher 7 fois **Numéro de build**
   pour activer les options développeur, puis activer **Débogage USB**.
3. Brancher le téléphone, accepter l'empreinte de l'ordinateur, choisir
   l'appareil dans Android Studio et cliquer sur ▶ **Run**.

En ligne de commande : `./gradlew installDebug` (téléphone branché) ;
tests unitaires : `./gradlew testDebugUnitTest`.

## Signature des APK

Par défaut, les APK sont signés avec la clé de debug du dépôt
(`app/debug.keystore`, non secrète) afin que les mises à jour s'installent
par-dessus la version précédente. Pour utiliser une clé privée, ajouter dans
**Settings → Secrets and variables → Actions** du dépôt :
`SIGNING_KEYSTORE_BASE64` (fichier `.jks` encodé en base64),
`SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`
(changer de clé impose de désinstaller l'application une fois).

Android 8.0 minimum.

## Captures d'écran

À chaque modification, GitHub génère des captures d'écran de l'interface
(workflow « Captures d'écran », outil Paparazzi) et les publie dans la release
**« captures-ecran »** du dépôt. Pour les produire soi-même :
`./gradlew recordPaparazziDebug` (images dans `app/src/test/snapshots/images/`).

