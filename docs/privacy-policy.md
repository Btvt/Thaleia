# Thaleia privacy policy

Last updated: 26 December 2026

Thaleia is a local period and pregnancy tracker for Android. Your data stays on your phone. Thaleia has no account, no ads, no analytics, no tracking and no cloud sync.

## Short version

- Thaleia does not collect or send your health data.
- Your cycle data stays on this device, in an encrypted database.
- The Google Play version makes no network request and has no internet permission.
- The GitHub APK uses the internet only for the optional update check. This check is off until you allow it.
- Data leaves the app only when you export or share it yourself.
- You can delete all data in Settings at any time.

## Data you enter

Thaleia stores the data you enter: period days, flow, symptoms, mood, discharge, digestion, contraception, weight, notes, pregnancy dates and appointments, journal entries, and app settings. This data stays in private app storage on your phone.

## Where data is stored

- The database is encrypted with SQLCipher.
- App settings are encrypted.
- The encryption key is kept by the Android Keystore and does not leave the phone.
- The automatic backup is one encrypted file on this phone. It is deleted when you delete all data.
- Android cloud backup is disabled (`android:allowBackup="false"`).

## Network use

The GitHub APK has one network feature: the optional update check. The Google Play version has no update check and no internet permission, so it makes no network requests.

- In the GitHub APK, the update check is off until you allow it in the first-launch prompt. You can turn it on or off in Settings > Updates.
- When it is on, the app asks GitHub for the latest Thaleia release (the public GitHub API). It sends no cycle data, no personal data and no account details.
- As with any internet request, GitHub can see the IP address of the request and standard request details. GitHub handles this data under the GitHub privacy statement.
- When the update check is off, the app makes no network requests.
- Article links, the privacy policy link and the GitHub link open in your external browser when you tap them. External sites have their own privacy policies.
- The 3D models and other app content are bundled in the app and load locally. They do not use the network.

## Export, import and sharing

- Export and import use only the files you choose. You can save an encrypted backup with a passphrase you set, or an unencrypted backup that anyone who opens the file can read.
- Partner sharing creates an encrypted QR code only when you choose it. The app does not send it. Anyone who scans the code with Thaleia can import the data.
- The developer does not receive your data in any of these cases.

## Permissions

- Internet (GitHub APK only): for the optional update check. The Google Play version does not request internet access.
- Notifications: for local reminders. Reminders are created on the device. Notifications never contain dates, symptoms or notes.
- Camera: only to scan a partner QR code. The app does not need the camera to work.
- Background work permissions (wake lock, start at boot, foreground service): used by Android WorkManager for local reminders and automatic backup.
- Thaleia does not use location, contacts, microphone, health platform data or broad photo/video access.

## Data deletion

- In the app, open Settings and tap Delete all my data. This removes your periods, day logs, automatic backup and settings from this phone.
- Uninstalling the app removes all app data from this phone.
- Exported or shared files that you saved elsewhere are not affected. Delete them yourself if you want to remove them.
- The developer holds no server copy of your data.

## Medical disclaimer

Thaleia is not a medical device and does not diagnose or treat any condition. Period, fertility and due date estimates are estimates only and are not a method of contraception. For health concerns, talk to a health professional.

## Children

Thaleia is not directed at children. It is intended for people who track their own cycle or pregnancy.

## Changes

If this policy changes, the new version is posted in this folder and linked from the app and the store listing. The date at the top shows the last update.

## Contact

Questions or requests: open an issue at [github.com/Btvt/Thaleia/issues](https://github.com/Btvt/Thaleia/issues).

---

# Politique de confidentialité de Thaleia

Dernière mise à jour : 26 décembre 2026

Thaleia est une application Android de suivi local des règles et de la grossesse. Vos données restent sur votre téléphone. Thaleia n'a ni compte, ni publicité, ni analyse, ni suivi, ni synchronisation dans le cloud.

## En bref

- Thaleia ne collecte ni n'envoie vos données de santé.
- Vos données de cycle restent sur cet appareil, dans une base de données chiffrée.
- La version Google Play n'effectue aucune requête réseau et ne demande pas l'autorisation Internet.
- L'APK GitHub n'utilise Internet que pour la vérification optionnelle des mises à jour. Cette vérification est désactivée jusqu'à ce que vous l'autorisiez.
- Les données ne quittent l'application que lorsque vous les exportez ou les partagez vous-même.
- Vous pouvez supprimer toutes les données dans Paramètres à tout moment.

## Données que vous saisissez

Thaleia enregistre les données que vous saisissez : jours de règle, flux, symptômes, humeur, pertes vaginales, digestion, contraception, poids, notes, dates et rendez-vous de grossesse, journal et paramètres de l'application. Ces données restent dans le stockage privé de l'application sur votre téléphone.

## Stockage des données

- La base de données est chiffrée avec SQLCipher.
- Les paramètres de l'application sont chiffrés.
- La clé de chiffrement est conservée par le Android Keystore et ne quitte pas le téléphone.
- La sauvegarde automatique est un fichier chiffré unique sur ce téléphone. Elle est supprimée lorsque vous supprimez toutes les données.
- La sauvegarde Android dans le cloud est désactivée (`android:allowBackup="false"`).

## Utilisation du réseau

L'APK GitHub a une seule fonction réseau : la vérification optionnelle des mises à jour. La version Google Play n'a pas de vérification des mises à jour et pas d'autorisation Internet : elle n'effectue aucune requête réseau.

- Dans l'APK GitHub, la vérification est désactivée jusqu'à ce que vous l'autorisiez au premier lancement. Vous pouvez l'activer ou la désactiver dans Paramètres > Mises à jour.
- Lorsqu'elle est activée, l'application demande à GitHub la dernière version de Thaleia (API publique GitHub). Elle n'envoie aucune donnée de cycle, aucune donnée personnelle et aucun identifiant de compte.
- Comme pour toute requête Internet, GitHub peut voir l'adresse IP de la requête et les détails standards de la requête. GitHub traite ces données selon sa propre politique de confidentialité.
- Lorsque la vérification est désactivée, l'application n'effectue aucune requête réseau.
- Les liens des articles, de cette politique et de GitHub s'ouvrent dans votre navigateur externe quand vous appuyez dessus. Les sites externes ont leurs propres politiques de confidentialité.
- Les modèles 3D et les autres contenus de l'application sont inclus dans l'application et se chargent localement. Ils n'utilisent pas le réseau.

## Export, import et partage

- L'export et l'import utilisent uniquement les fichiers que vous choisissez. Vous pouvez enregistrer une sauvegarde chiffrée avec un mot de passe que vous définissez, ou une sauvegarde non chiffrée que toute personne qui ouvre le fichier peut lire.
- Le partage avec un partenaire crée un code QR chiffré uniquement lorsque vous le choisissez. L'application ne l'envoie pas. Toute personne qui scanne le code avec Thaleia peut importer les données.
- Le développeur ne reçoit vos données dans aucun de ces cas.

## Autorisations

- Internet (APK GitHub uniquement) : pour la vérification optionnelle des mises à jour. La version Google Play ne demande pas l'accès à Internet.
- Notifications : pour les rappels locaux. Les rappels sont créés sur l'appareil. Les notifications ne contiennent jamais de dates, de symptômes ou de notes.
- Appareil photo : uniquement pour scanner un code QR de partenaire. L'application n'a pas besoin de l'appareil photo pour fonctionner.
- Autorisations de travail en arrière-plan (verrou d'éveil, démarrage, service au premier plan) : utilisées par Android WorkManager pour les rappels locaux et la sauvegarde automatique.
- Thaleia n'utilise ni la localisation, ni les contacts, ni le micro, ni les données de plateforme de santé, ni l'accès large aux photos et vidéos.

## Suppression des données

- Dans l'application, ouvrez Paramètres et appuyez sur Supprimer toutes mes données. Cela supprime vos règles, journaux, sauvegarde automatique et paramètres de ce téléphone.
- Désinstaller l'application supprime toutes les données de l'application sur ce téléphone.
- Les fichiers exportés ou partagés que vous avez enregistrés ailleurs ne sont pas affectés. Supprimez-les vous-même si vous le souhaitez.
- Le développeur ne détient aucune copie serveur de vos données.

## Avertissement médical

Thaleia n'est pas un dispositif médical et ne diagnostique ni ne traite aucune condition. Les estimations de règles, de fertilité et de date prévue sont des estimations uniquement et ne constituent pas une méthode de contraception. Pour toute question de santé, parlez-en à un professionnel de santé.

## Enfants

Thaleia n'est pas destinée aux enfants. Elle est destinée aux personnes qui suivent leur propre cycle ou grossesse.

## Modifications

Si cette politique change, la nouvelle version est publiée dans ce dossier et liée depuis l'application et la fiche du store. La date en haut indique la dernière mise à jour.

## Contact

Questions ou demandes : ouvrez un ticket sur [github.com/Btvt/Thaleia/issues](https://github.com/Btvt/Thaleia/issues).
