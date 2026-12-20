# SmsCom

Application Android pour envoyer des SMS préenregistrés d'un simple appui.

## Fonctionnalités

- **Boutons d'envoi personnalisables** : nom, numéro, message et couleur.
- **Activation / désactivation** de chaque bouton (interrupteur sur la carte).
- **Confirmation avant envoi** pour éviter les envois accidentels.
- **Suivi d'envoi** : « Envoi… », « Envoyé » ou « Échec » affiché sur la carte.
- **Zone « Réponses »** : les SMS reçus des numéros enregistrés s'affichent
  dans l'application (la dernière réponse apparaît aussi sur la carte du bouton).
- Interface Material 3, couleurs dynamiques (Android 12+), thème clair / sombre.

Appui court sur un bouton actif : envoi (après confirmation).
Icône crayon ou appui long : modification / suppression.

## Installation

1. Récupérer l'APK :
   - onglet **Actions** du dépôt GitHub → dernier build → artefact `SmsCom-apk`,
   - ou compiler soi-même : `./gradlew assembleRelease`
     (fichier `app/build/outputs/apk/release/app-release.apk`).
2. Copier l'APK sur le téléphone et l'ouvrir (autoriser l'installation
   d'applications de sources inconnues).
3. Au premier lancement, accepter les autorisations **SMS** (envoi et réception).

Android 8.0 minimum. Les SMS sont envoyés via l'opérateur du téléphone
(tarification habituelle de votre forfait).
