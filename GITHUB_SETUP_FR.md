# Installer DK26 sur GitHub pour générer l'APK

1. Télécharge `DK26-PROJECT-GITHUB.zip` sur ton PC.
2. Dans Windows, fais clic droit sur le ZIP → **Extraire tout**.
3. Ouvre le dossier extrait `DK26` et vérifie que tu vois directement `settings.gradle.kts`, `build.gradle.kts`, `app/`, `.github/` et `README.md`.
4. Sur GitHub, crée un dépôt vide nommé exactement `DK26`. Ne coche pas l'option pour ajouter un README, une licence ou un `.gitignore`.
5. Dans le dépôt, clique **Add file → Upload files**.
6. Fais glisser le CONTENU du dossier `DK26` (pas le dossier parent et pas le ZIP lui-même) dans la zone de dépôt. Vérifie que `.github/workflows/build-android.yml` est également envoyé. Si Windows masque les dossiers commençant par un point, active l'affichage des éléments masqués ou utilise Git pour envoyer le dossier complet.
7. Clique **Commit changes** sur la branche `main`.
8. Ouvre l'onglet **Actions**. Le workflow `DK26 Android APK` démarre automatiquement.
9. Quand l'exécution est verte, ouvre-la, descends jusqu'à **Artifacts**, puis télécharge `DK26-debug-apk`.
10. Décompresse l'artefact : tu y trouveras `app-debug.apk`. Transfère ce fichier sur ton téléphone et installe-le. Android peut demander d'autoriser l'installation depuis cette source.

## Si la compilation échoue

Ouvre Actions → exécution rouge → `Compile DK26 debug APK` → copie le premier bloc `e:` Kotlin ou `What went wrong` complet et partage-le. Ne supprime pas le dépôt : il faut corriger la source puis pousser un nouveau commit.

## Important

Ce projet fournit un APK **debug** pour les tests. Pour publier sur Google Play, il faudra préparer une signature de production (keystore), protéger les secrets GitHub et produire un APK/AAB release. Ne partage jamais ton keystore ni ses mots de passe.
