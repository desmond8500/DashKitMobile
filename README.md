# DashKitMobile

## Ionic 8 et Capacitor 7 pour Android

À la racine du dépôt avec Node 22, Android Studio et JDK 21 disponibles, exécuter dans cet ordre.

    npm install
    npm run build
    npx cap add android
    npm run android

Pour tester dans le navigateur utiliser npm run dev. Le projet utilise Ionic Core et le même code métier que la version autonome. Les fonctions d’impression et de téléchargement JSON dépendent du navigateur et peuvent nécessiter une intégration native dans WebView. Aucun jeton n’est inclus.

## Attribution

QRCode for JavaScript, copyright 2009 Kazuhiko Arase, licence MIT. Le code est intégré depuis le dossier vendor/QRCode de qrcode-terminal, avec un chargeur de modules local.

Pour synchroniser les kits, ouvre Synchro et saisis ton jeton Sanctum. L’adresse par défaut est `https://dashkits.yonkou.info/api/dashkits`. Une adresse personnalisée déjà enregistrée reste prioritaire.
