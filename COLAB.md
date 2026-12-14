# Compiler Veyro sur Colab — mode d'emploi

Tout ce qu'il faut pour reconstruire l'APK sans redemander : le bloc à coller, ce que tu dois voir,
quoi faire quand ça casse, et de quoi relancer une session d'agent à froid.

- Dépôt : `Yanis0alpha/Modern-Apps-Expressive`
- Branche de travail : **`arena/e312d6ea-modern-apps-expressive`** (jamais une autre)
- Module / tâche : `:youpipe:assembleDev` → `youpipe/build/outputs/apk/dev/youpipe-dev.apk`
- Cible : Android 9 / One UI 1, 32 bits (`armv7`), `compileSdk 37.1`

---

## 0. Préparer une VM neuve (une seule fois)

Colab arrive normalement avec tout ça déjà en place sous `/content`. Cette section sert quand les
outillages ont disparu (VM remise à zéro, autre machine, Debian à toi) : elle **recrée exactement
les chemins** que le bloc de build attend. Sur une Debian personnelle, remplace `/content` par
`/opt` et lance les mêmes commandes en `root` (`sudo -i`).

### 0.a Paquets de base et Java 21

```bash
apt-get update -qq
apt-get install -y -qq openjdk-21-jdk-headless curl unzip git build-essential python3 > /dev/null
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
java -version
```

Debian 12 n'a pas de JDK 21 dans ses dépôts : prends Temurin (`x64` sur PC, `aarch64` sur ARM) et
décompresse-le dans `/opt` ; `JAVA_HOME` devient alors `/opt/jdk-21…`.

```bash
curl -sSLo /tmp/jdk21.tar.gz "https://api.adoptium.net/v3/binary/latest/21/ga/linux/x64/jdk/hotspot/normal/eclipse"
mkdir -p /opt/jdk21 && tar -xzf /tmp/jdk21.tar.gz -C /opt/jdk21 --strip-components=1
export JAVA_HOME=/opt/jdk21
```

### 0.b SDK Android + NDK 29

```bash
export ANDROID_HOME=/content/android-sdk ANDROID_SDK_ROOT=/content/android-sdk
mkdir -p "$ANDROID_HOME/cmdline-tools"
cd "$ANDROID_HOME/cmdline-tools"
curl -sSLo tools.zip https://dl.google.com/android/repository/commandlinetools-linux-13114758_latest.zip
unzip -q tools.zip && rm tools.zip && mv cmdline-tools latest
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"
yes | sdkmanager --licenses > /dev/null
sdkmanager --install "platform-tools" "platforms;android-37" "build-tools;37.0.0" \
  "ndk;29.0.14206865" "cmake;3.22.1"
sdkmanager --list_installed
```

Si ce zip renvoie une 404 (Google change le numéro), prends l'URL du jour sur
<https://developer.android.com/studio#command-line-tools-only> — c'est le lien
`commandlinetools-linux-<build>_latest.zip`.

Le projet compile en **API 37.1** (niveau mineur). Si Gradle réclame `android-37.1`, regarde le nom
exact du paquet et installe-le tel quel :

```bash
sdkmanager --list | grep "platforms;android-37"
```

Les licences acceptées, Gradle sait aussi télécharger tout seul un composant manquant
(`platforms`, `build-tools`, `ndk`) : c'est plus lent, mais ça dépanne.

### 0.c Rust 1.97.0 + les deux cibles Android

Les cibles sont celles que le dépôt épingle dans `rust-toolchain.toml` : `aarch64-linux-android`
(arm64) et `armv7-linux-androideabi` (ton téléphone). Il n'y a **pas** de `cargo-ndk` : le build
donne lui-même à cargo les `clang` du NDK.

```bash
export CARGO_HOME=/content/rust/cargo RUSTUP_HOME=/content/rust/rustup
curl -sSf https://sh.rustup.rs | sh -s -- -y --no-modify-path --default-toolchain none
export PATH="$CARGO_HOME/bin:$PATH"
rustup toolchain install 1.97.0 --profile minimal \
  --target aarch64-linux-android --target armv7-linux-androideabi
ln -sfn /content/rust/cargo /root/.cargo; ln -sfn /content/rust/rustup /root/.rustup
rustup toolchain list
rustup target list --installed --toolchain 1.97.0
```

### 0.d Gradle

Rien à installer : le dépôt a son wrapper (`gradle 9.8.1`), il télécharge la distribution au premier
`./gradlew`. On ne fait que lui donner un dossier de cache stable, sinon chaque VM repart de zéro :

```bash
export GRADLE_USER_HOME=/content/gradle-home
cd /content/Modern-Apps-Expressive
./gradlew --version
```

> **Colab :** chaque cellule est un shell neuf, les `export` ne survivent pas d'une cellule à
> l'autre. C'est pour ça que le bloc de la section 1 commence par les refaire. Colle-le **entier**,
> jamais seulement la ligne `./gradlew`.

---

### 0.e Tout en une cellule, de zéro à l'APK

**Si tu ne retiens qu'une chose, c'est celle-ci.** Une cellule, sur une VM totalement neuve : elle
installe ce qui manque (et seulement ce qui manque), clone le dépôt, construit, télécharge l'APK.
Relançable à volonté — sur une VM déjà prête elle ne réinstalle rien et passe direct au build.

```bash
apt-get update -qq
apt-get install -y -qq openjdk-21-jdk-headless curl unzip git build-essential python3 > /dev/null

export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export ANDROID_HOME=/content/android-sdk ANDROID_SDK_ROOT=/content/android-sdk
export CARGO_HOME=/content/rust/cargo RUSTUP_HOME=/content/rust/rustup
export GRADLE_USER_HOME=/content/gradle-home
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$CARGO_HOME/bin:$PATH"

if [ ! -d "$ANDROID_HOME/platform-tools" ]; then
  mkdir -p "$ANDROID_HOME/cmdline-tools"
  cd "$ANDROID_HOME/cmdline-tools"
  curl -sSLo tools.zip https://dl.google.com/android/repository/commandlinetools-linux-13114758_latest.zip
  unzip -q tools.zip && rm tools.zip && mv cmdline-tools latest
  yes | "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --licenses > /dev/null
  "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --install \
    "platform-tools" "platforms;android-37" "build-tools;37.0.0" \
    "ndk;29.0.14206865" "cmake;3.22.1" > /dev/null
fi

if [ ! -x "$CARGO_HOME/bin/rustup" ]; then
  curl -sSf https://sh.rustup.rs | sh -s -- -y --no-modify-path --default-toolchain none
  "$CARGO_HOME/bin/rustup" toolchain install 1.97.0 --profile minimal \
    --target aarch64-linux-android --target armv7-linux-androideabi
fi
ln -sfn "$CARGO_HOME" /root/.cargo; ln -sfn "$RUSTUP_HOME" /root/.rustup

cd /content
[ -d Modern-Apps-Expressive ] || git clone https://github.com/Yanis0alpha/Modern-Apps-Expressive.git
cd Modern-Apps-Expressive
git fetch origin && git reset --hard origin/arena/e312d6ea-modern-apps-expressive
git log --oneline -1
./gradlew --stop
./gradlew --no-parallel --max-workers=2 -Pkotlin.compiler.execution.strategy=in-process \
  -Pmodernapps.abis=armv7 -Dorg.gradle.jvmargs="-Xmx4g -XX:MaxMetaspaceSize=768m" \
  :youpipe:assembleDev 2>&1 | grep -E "^e: |error:|BUILD |Unresolved" | head -40
python3 -c "from google.colab import files; files.download('/content/Modern-Apps-Expressive/youpipe/build/outputs/apk/dev/youpipe-dev.apk')"
```

Compte **25 à 40 min** la première fois (SDK + NDK ~3 Go, Rust, distribution Gradle), **4 min**
ensuite.

---

## 1. Le bloc à coller dans Colab

Une cellule, du bash normal. La VM peut être neuve, le bloc s'occupe de tout : il met le dépôt à
jour sur le **dernier commit poussé** (donc l'APK correspond toujours à ce que l'agent vient de
te dire), construit, puis télécharge l'APK.

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export ANDROID_HOME=/content/android-sdk ANDROID_SDK_ROOT=/content/android-sdk
export CARGO_HOME=/content/rust/cargo RUSTUP_HOME=/content/rust/rustup
export GRADLE_USER_HOME=/content/gradle-home
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$CARGO_HOME/bin:$PATH"
ln -sfn /content/rust/cargo /root/.cargo; ln -sfn /content/rust/rustup /root/.rustup
cd /content/Modern-Apps-Expressive
git fetch origin && git reset --hard origin/arena/e312d6ea-modern-apps-expressive
git log --oneline -1
./gradlew --stop
./gradlew --no-parallel --max-workers=2 -Pkotlin.compiler.execution.strategy=in-process \
  -Pmodernapps.abis=armv7 -Dorg.gradle.jvmargs="-Xmx4g -XX:MaxMetaspaceSize=768m" \
  :youpipe:assembleDev 2>&1 | grep -E "^e: |error:|BUILD |Unresolved" | head -40
python3 -c "from google.colab import files; files.download('/content/Modern-Apps-Expressive/youpipe/build/outputs/apk/dev/youpipe-dev.apk')"
```

Si la VM n'a pas encore le dépôt (première fois sur une VM neuve) :

```bash
cd /content && git clone https://github.com/Yanis0alpha/Modern-Apps-Expressive.git
```

Puis relancer le premier bloc.

---

## 2. Ce que tu dois voir

| ligne | attendu |
| --- | --- |
| `git log --oneline -1` | le hash du **dernier commit** annoncé par l'agent, avec son titre. Si c'est un vieux hash : le `push` n'est pas arrivé, dis-le. |
| `BUILD SUCCESSFUL` | à la fin (le bloc filtre ; tu vois `BUILD SUCCESSFUL in 3m 58s`) |
| le téléchargement | `youpipe-dev.apk` (~126 Mo) tombe dans les téléchargements du navigateur |

Temps : **~25 min** la première compilation d'une VM (Rust + SDK à préparer), **~4 min** ensuite.
Une VM Colab meurt après un moment d'inactivité : il suffit de refaire le bloc, `git reset --hard`
remet tout d'aplomb.

---

## 3. Quand ça casse

Les erreurs Kotlin commencent par `e: file:///…`. **Colle-moi les lignes `e:`** — elles nomment le
fichier, la ligne et le symbole manquant (`Unresolved reference 'X'`, `has no method 'setValue'`,
etc.). C'est presque toujours un import manquant de mon côté, ça se corrige en une minute.

Les autres cas courants :

- **`SDK location not found`** → les `export` n'ont pas été pris : relance le bloc entier.
- **`OutOfMemoryError` / daemon tué** → ajoute `-Xmx6g` à la place de `-Xmx4g`, et vérifie que
  `./gradlew --stop` a bien tourné avant.
- **`BUILD FAILED` sans aucune ligne `e:`** → filtre trop strict : relance avec
  `… :youpipe:assembleDev 2>&1 | tail -60` pour voir la vraie cause.
- **Le Python râle `'NoneType' object has no attribute 'kernel'`** → normal quand le build a
  échoué : il n'y a pas d'APK à télécharger. Ignore cette ligne, regarde le build.
- **`Failed to install` sur le téléphone** → l'APK est signé avec la même clé qu'avant : désinstalle
  l'ancienne version une fois si Android refuse, puis réinstalle.

---

## 4. Si tu perds la session — le brief à recoller

Colle ce bloc à un nouvel agent, il a tout le contexte nécessaire :

> Projet **Veyro** (dépôt `Yanis0alpha/Modern-Apps-Expressive`), client YouTube Material 3
> Expressive en Kotlin/Compose. Travaille **uniquement** sur la branche
> `arena/e312d6ea-modern-apps-expressive` : commit et push dessus, jamais ailleurs, ne la renomme
> pas. Lis `COLAB.md` pour la compilation.
>
> **Cible** : Android 9 (API 28), One UI 1, armeabi-v7a. Tâche de build `:youpipe:assembleDev`.
> Ne touche pas à `minSdk`, ne mets pas d'`adb`. Le fichier `.github/workflows/veyro-apk.yml` ne
> peut pas être poussé : ne supprime jamais `.github/`.
>
> **Méthode** : une manche = un sujet, un commit court et bien titré, puis push. Chaque réponse finit
> en **français** par un souvenir de ce qui est en attente, et par le bloc Colab ci-dessus.
> Vérifie `git fetch origin` avant de committer. Les imports oubliés sont la cause n°1 de build
> cassé : après chaque édition, vérifie que chaque symbole ajouté a son import.
>
> **Goût** : fond sombre, containers violets, pill de navigation flottante avec traînée élastique,
> aucune bande pleine largeur en haut de page (la flèche retour seule, dans une pilule), des
> **feuilles** et jamais de menus déroulants, tuiles connectées 24/4 avec 2 dp d'écart, barre de
> progression ondulée **statique** remplie à 100 %, séparateur animé, refresh à deux modes
> (Suivre / Étirer, choix dans Apparence). Le petit lecteur est une fenêtre : glisser vers le bas
> ferme, vers le haut rouvre, et la page se plie exactement dans son cadre — une seule session
> de lecture, une seule surface à la fois, rien ne se recharge.
>
> Avant de proposer quoi que ce soit, lis le code concerné et dis ce que tu as compris.

---

## 5. Rappel des règles de travail

- **Commit + push avant de donner un bloc de build** : l'APK doit toujours correspondre au dépôt.
- Le hash attendu est celui du **dernier commit poussé** ; il change à chaque manche, c'est normal.
- `:youpipe:metadata` n'est pas compilé (il ne sert qu'à la fiche du magasin).
- `assembleDev` produit la variante `dev` : c'est celle qu'on installe sur le téléphone.
