# DashKitMobile

## Version web mobile

[Ouvrir DashKitMobile](https://dashkitmobile.netlify.app/)

Netlify construit la branche main avec Node 22 et publie dist. L’API reste sur https://dashkits.yonkou.info/api/dashkits. Utiliser l’e-mail et le mot de passe définis sur Laravel. La session est stockée dans sessionStorage (12 h maximum), ou localStorage si la case de 30 jours est cochée. Le mot de passe n’est pas enregistré par l’application. Utiliser uniquement sur un appareil de confiance. La déconnexion laisse les données locales sur l’appareil.

Au premier accès, le client charge la sauvegarde distante. En son absence, il propose de copier le contenu local. Envoyer les modifications depuis Synchro. Les connexions suivantes rouvrent le cache du compte. Le stockage local est propre au navigateur et à l’origine.

## Ionic 8 et Capacitor 7 pour Android

À la racine du dépôt avec Node 22, Android Studio et JDK 21 disponibles, exécuter dans cet ordre.

    npm install
    npm run build
    npx cap add android
    npm run android

Pour tester dans le navigateur utiliser npm run dev. Le projet utilise Ionic Core et le même code métier que la version autonome. Les fonctions d’impression et de téléchargement JSON dépendent du navigateur et peuvent nécessiter une intégration native dans WebView. Aucun jeton n’est inclus.

## Attribution

QRCode for JavaScript, copyright 2009 Kazuhiko Arase, licence MIT. Le code est intégré depuis le dossier vendor/QRCode de qrcode-terminal, avec un chargeur de modules local.

En mode local, pour synchroniser les kits avec un ancien jeton, ouvre Synchro et saisis ton jeton Sanctum. L’adresse par défaut est `https://dashkits.yonkou.info/api/dashkits`. Une adresse personnalisée déjà enregistrée reste prioritaire.
