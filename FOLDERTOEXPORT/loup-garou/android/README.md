# 📱 Loup Garou — Appli Android (APK)

`LoupGarou.apk` (à la racine du jeu) = le jeu complet embarqué : interface MJ,
rôles, sons et musiques. **Aucun serveur, aucun navigateur, aucun Node à
installer** — l'appli embarque son propre mini serveur local (127.0.0.1).

## Installer sur tablette / téléphone
1. Copie `LoupGarou.apk` sur l'appareil (câble USB, Drive, mail…).
2. Ouvre le fichier → Android demande d'autoriser les *sources inconnues*
   pour l'appli utilisée (Fichiers/Chrome) → autorise → Installer.
3. L'icône 🐺 « Loup Garou » apparaît. L'écran reste allumé pendant la partie,
   et les parties en cours sont sauvegardées automatiquement (localStorage),
   comme dans le navigateur.

## Reconstruire l'APK (après modif du jeu)
Sous Linux (ou WSL) :
```bash
# 1. Prérequis une seule fois
#    - JDK 11+ (javac, keytool), node, rsync, python3+Pillow (icône)
#    - build-tools Android 30.0.3 : https://dl.google.com/android/repository/build-tools_r30.0.3-linux.zip
#    - android.jar API 34        : https://dl.google.com/android/repository/platform-34-ext7_r03.zip
export BT=/chemin/vers/build-tools-30.0.3   # contient aapt, d8, zipalign, apksigner
export AJ=/chemin/vers/android-34/android.jar

# 2. Build
./build-apk.sh
```
Le script : régénère `roles/index.json`, copie le jeu dans les assets
(sans `_archive`, `docs`, `start.bat`, `sw.js`, `server.js`), compile la
WebView Java, empaquette, aligne et signe → `LoupGarou.apk`.

⚠️ Garde `loupgarou.keystore` : c'est la clé de signature. Tant que tu signes
avec la même clé, les mises à jour s'installent par-dessus l'ancienne version
sans perdre les sauvegardes. Son mot de passe n'est jamais écrit dans le dépôt :
le script le lit dans la variable `LG_KS_PASS` ou dans le fichier local
`android/keystore.pass` (ignoré par git, comme la clé).

Pense à incrémenter `versionCode` dans `AndroidManifest.xml` à chaque mise à
jour, sinon Android peut refuser d'installer par-dessus.

## Structure
- `src/fr/denis/loupgarou/MainActivity.java` — WebView plein écran immersif
- `src/fr/denis/loupgarou/LocalServer.java` — mini serveur HTTP des assets (avec support Range pour l'audio)
- `AndroidManifest.xml` — minSdk 24 (Android 7.0+), target 34
- `make-icon.py` — génère l'icône (lune + loup)
