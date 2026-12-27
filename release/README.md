# DashKits Android

La version de production utilise sn.tytoservices.dashkits.mobile. La version de test est indépendante. Exporter le JSON ou envoyer les données au serveur avant toute désinstallation.

## Préparer la prochaine livraison

Conserver la clé PKCS12 et son mot de passe hors du dépôt et du serveur web. L’alias est dashkits. Le certificat de production doit avoir cette empreinte SHA-256 :

    A6:58:C3:7F:27:42:A7:A1:1C:B2:CE:BF:AB:3F:5F:F7:CD:B6:E0:F6:EE:5F:42:E7:BE:26:F5:9B:11:04:E6:F6

Pour signer en CI, utiliser un environnement GitHub de confiance et protéger la branche principale. Avec GitHub CLI authentifié dans PowerShell depuis le dossier privé des deux fichiers :

    $repo = 'desmond8500/DashKitMobile'
    [Convert]::ToBase64String([IO.File]::ReadAllBytes((Resolve-Path './DashKits-release.p12').Path)) | gh secret set DASHKITS_KEYSTORE --repo $repo
    (Get-Content -Raw './DashKits-password.txt').Trim() | gh secret set DASHKITS_PASSWORD --repo $repo

Ne jamais inscrire ces valeurs dans les sources, les variables publiques ou Netlify. Sans ces secrets, le workflow fournit un APK aligné à signer localement avec apksigner des Android SDK Build Tools. Ne pas installer l’APK non signé.

1. Augmenter versionCode et versionName dans release/version.json, par exemple 10001 et 1.0.1. Garder le même identifiant.
2. Pousser sur main et récupérer le résultat du workflow Android release. Comparer le certificat à celui indiqué ci-dessus.
3. Placer le nouvel APK signé nommé DashKits-1.0.1.apk dans le répertoire public/updates de Laravel puis remplacer update.json en dernier. Conserver le nom du fichier exact et vérifier que les deux URL répondent sans authentification. Pour une signature locale, ajouter la propriété sha256 (empreinte SHA-256 du fichier APK signé en hexadécimal minuscule) au contenu de version.json pour obtenir update.json.
4. Éviter la mise en cache du manifeste par le serveur. Une publication sur cette adresse rend le binaire accessible publiquement.

## Fonctionnement

L’application interroge https://dashkits.yonkou.info/updates/update.json au lancement et toutes les quinze minutes au premier plan. Elle propose les versions strictement supérieures. Après accord elle télécharge l’APK par HTTPS, contrôle le SHA-256, le nom du paquet, la version et le certificat, puis ouvre l’installateur Android. Si besoin, autoriser cette source et revenir à DashKits. Une interruption ou une réponse invalide laisse la version actuelle installée. Aucune vérification en arrière-plan quand l’application est fermée.
