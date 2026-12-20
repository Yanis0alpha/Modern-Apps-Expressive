# Compiler Veyro sur Colab — mode d'emploi

Tout ce qu'il faut pour reconstruire l'APK sans redemander : le bloc à coller, ce que tu dois voir,
quoi faire quand ça casse, et de quoi relancer une session d'agent à froid.

- Dépôt : `Yanis0alpha/Modern-Apps-Expressive`
- Branche de travail : **`arena/6dcf926c-modern-apps-expressive`** (jamais une autre)
- Module / tâche : `:youpipe:assembleDev` → `youpipe/build/outputs/apk/dev/youpipe-dev.apk`
- Cible : Android 9 / One UI 1, 32 bits (`armv7`), `compileSdk 37.1`
- Outillages : **`bash setup.sh`** (idempotent), puis `source /content/veyro-env.sh` et `./gradlew`

> **Sur téléphone** : va directement à la **section 6** — les mêmes commandes, découpées en
> cellules courtes, une par action, faciles à copier au doigt. Et si un lien Rust échoue avec
> « linker … not found », c'est la **section 7** : le NDK, jamais le code.

---

## 0. Préparer une VM neuve (une seule fois)

**Le plus court : le dépôt contient `setup.sh`.** Il installe tout ce que cette section décrit,
et seulement ce qui manque — relancé après une coupure, il reprend où il s'était arrêté. Il ne
compile pas : il écrit un fichier d'environnement, puis tu lances Gradle toi-même.

```bash
git clone -b arena/6dcf926c-modern-apps-expressive \
  https://github.com/Yanis0alpha/Modern-Apps-Expressive.git
cd Modern-Apps-Expressive
bash setup.sh            # ou: bash setup.sh --check, pour regarder sans rien installer
source /content/veyro-env.sh
./gradlew -Pmodernapps.abis=armv7 :youpipe:assembleDev
```

> **`main` ne contient pas ce travail.** Le dépôt par défaut est le socle du monorepo : sans
> `-b <branche>` (ou un `git checkout`), il n'y a ni `setup.sh`, ni `COLAB.md`, ni la moitié des
> fichiers dont ce fichier parle. Si `ls setup.sh` répond « introuvable », c'est que tu es sur
> `main` — deux commandes plus haut.

Le reste de cette section est la même chose **à la main**, commande par commande : utile quand le
script échoue quelque part, ou pour comprendre ce qu'il fait.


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
for pkg in "platform-tools" "build-tools;37.0.0" "ndk;29.0.14206865" "cmake;3.22.1"; do
  sdkmanager --install "$pkg" > /dev/null || echo "pas encore installé : $pkg"
done
# La plateforme n'a pas toujours le nom qu'on croit (API 37.1 est un niveau mineur, publié
# parfois seulement dans le canal 3) : on tente, et sinon Gradle la prendra seule.
sdkmanager --install "platforms;android-37" > /dev/null 2>&1 \
  || sdkmanager --install --channel=3 "platforms;android-37.1" > /dev/null 2>&1 \
  || echo "plateforme 37 : voir 0.f, ou laisser Gradle la télécharger"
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
apt-get install -y -qq curl unzip git build-essential python3 > /dev/null 2>&1

export ANDROID_HOME=/content/android-sdk ANDROID_SDK_ROOT=/content/android-sdk
export CARGO_HOME=/content/rust/cargo RUSTUP_HOME=/content/rust/rustup
export GRADLE_USER_HOME=/content/gradle-home

# Java 21 : toutes les images Colab n'en ont pas, et Gradle 9 refuse un JDK 17. Temurin dans
# /content survit au redémarrage de la session, contrairement à un paquet apt mal nommé.
if ! java -version 2>&1 | grep -q '\"21'; then
  if [ ! -x /content/jdk21/bin/java ]; then
    echo "JDK 21 : téléchargement…"
    curl -sSLo /tmp/jdk21.tgz "https://api.adoptium.net/v3/binary/latest/21/ga/linux/x64/jdk/hotspot/normal/eclipse"
    mkdir -p /content/jdk21 && tar -xzf /tmp/jdk21.tgz -C /content/jdk21 --strip-components=1
  fi
  export JAVA_HOME=/content/jdk21
fi
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$CARGO_HOME/bin:$PATH"
if [ -n "$JAVA_HOME" ]; then export PATH="$JAVA_HOME/bin:$PATH"; fi

if [ ! -d "$ANDROID_HOME/platform-tools" ]; then
  mkdir -p "$ANDROID_HOME/cmdline-tools"
  cd "$ANDROID_HOME/cmdline-tools"
  curl -sSLo tools.zip https://dl.google.com/android/repository/commandlinetools-linux-13114758_latest.zip
  unzip -q tools.zip && rm tools.zip && mv cmdline-tools latest
  SDKMANAGER="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
  yes | "$SDKMANAGER" --licenses > /dev/null
  for pkg in "platform-tools" "build-tools;37.0.0" "ndk;29.0.14206865" "cmake;3.22.1"; do
    echo "SDK : $pkg"
    "$SDKMANAGER" --install "$pkg" > /dev/null || echo "  pas encore installé : $pkg"
  done
  # Nom de paquet variable pour la plateforme ; repli canary, puis Gradle s'en charge.
  "$SDKMANAGER" --install "platforms;android-37" > /dev/null 2>&1 \
    || "$SDKMANAGER" --install --channel=3 "platforms;android-37.1" > /dev/null 2>&1 \
    || echo "plateforme 37 : Gradle la téléchargera"
fi

if [ ! -x "$CARGO_HOME/bin/rustup" ]; then
  echo "Rust 1.97.0 + cibles Android…"
  curl -sSf https://sh.rustup.rs | sh -s -- -y --no-modify-path --default-toolchain none
  "$CARGO_HOME/bin/rustup" toolchain install 1.97.0 --profile minimal \
    --target aarch64-linux-android --target armv7-linux-androideabi
fi
ln -sfn "$CARGO_HOME" /root/.cargo; ln -sfn "$RUSTUP_HOME" /root/.rustup

echo "--- outillages ---"
java -version 2>&1 | head -1
echo "rust : $("$CARGO_HOME/bin/rustup" target list --installed --toolchain 1.97.0 | tr '\n' ' ')"
NDKBIN="$ANDROID_HOME/ndk/29.0.14206865/toolchains/llvm/prebuilt/linux-x86_64/bin"
echo "ndk  : $(du -sh "$ANDROID_HOME/ndk/29.0.14206865" 2>/dev/null | cut -f1)  clang armv7 : $(ls "$NDKBIN" 2>/dev/null | grep -oE '^armv7a-linux-androideabi[0-9]+-clang$' | grep -oE '[0-9]+' | sort -n | tr '\n' ' ')"

cd /content
[ -d Modern-Apps-Expressive ] || git clone https://github.com/Yanis0alpha/Modern-Apps-Expressive.git
cd Modern-Apps-Expressive
git fetch origin && git reset --hard origin/arena/6dcf926c-modern-apps-expressive
git log --oneline -1
./gradlew --stop
./gradlew --no-daemon --no-parallel --max-workers=2 -Pkotlin.compiler.execution.strategy=in-process \
  -Pmodernapps.abis=armv7 \
  :youpipe:assembleDev 2>&1 | grep -E "^e: |error:|BUILD |Unresolved|rustNativeLib" | head -40
python3 -c "from google.colab import files; files.download('/content/Modern-Apps-Expressive/youpipe/build/outputs/apk/dev/youpipe-dev.apk')"
```

Compte **25 à 40 min** la première fois (SDK + NDK ~3 Go, Rust, distribution Gradle), **4 min**
ensuite.

### 0.f « Failed to find package 'platforms;android-37' »

C'est le seul paquet dont le nom bouge : `sdkmanager` ne le trouve pas, mais tout le reste
(platform-tools, build-tools, NDK, cmake) s'installe. Deux commandes pour voir le nom réel :

```bash
export ANDROID_HOME=/content/android-sdk ANDROID_SDK_ROOT=/content/android-sdk
SDKMANAGER="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
"$SDKMANAGER" --list | grep -i "platforms;android-3"
"$SDKMANAGER" --list --channel=3 | grep -i "platforms;android-37"
```

Le premier cherche dans le canal stable, le second dans le **canal 3 (canary)** — les API en
préversion et les niveaux mineurs (`36.1`, `37.1`…) vivent souvent là. Installe ce que la liste
affiche, tel quel :

```bash
"$SDKMANAGER" --install --channel=3 "platforms;android-37.1"
```

Ou, plus simple : **ne l'installe pas du tout**. Les licences sont acceptées, donc Gradle télécharge
lui-même le composant manquant au moment du build (`platforms`, `build-tools`, `ndk`). Relance
directement le bloc de la section 1 : s'il manque vraiment quelque chose, Gradle le dit avec le nom
exact du paquet dans son message d'erreur.

Pour compiler contre un autre niveau pendant que la 37.1 n'est pas disponible, on peut aussi
descendre temporairement `compileSdk` — mais ça se décide avec l'agent, pas tout seul : une partie
du code utilise des API récentes.

---

## 1. Le bloc à coller dans Colab

Une cellule, du bash normal. La VM peut être neuve, le bloc s'occupe de tout : il met le dépôt à
jour sur le **dernier commit poussé** (donc l'APK correspond toujours à ce que l'agent vient de
te dire), construit, puis télécharge l'APK.

> **La barre de progression.** Le bloc ci-dessous envoie la sortie dans un `grep` : Gradle n'a plus
> de terminal et **supprime sa barre** — c'est voulu dans une cellule, où une barre qui se rafraîchit
> ne laisse que du bruit. Dans un vrai terminal (PC, SSH), lance plutôt la version sans filtre, deux
> paragraphes plus bas : tu vois `> Task :youpipe:compileDevKotlin` défiler et le pourcentage en bas.

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export ANDROID_HOME=/content/android-sdk ANDROID_SDK_ROOT=/content/android-sdk
export CARGO_HOME=/content/rust/cargo RUSTUP_HOME=/content/rust/rustup
export GRADLE_USER_HOME=/content/gradle-home
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$CARGO_HOME/bin:$PATH"
ln -sfn /content/rust/cargo /root/.cargo; ln -sfn /content/rust/rustup /root/.rustup
cd /content/Modern-Apps-Expressive
git fetch origin && git reset --hard origin/arena/6dcf926c-modern-apps-expressive
git log --oneline -1
./gradlew --stop
./gradlew --no-parallel --max-workers=2 -Pkotlin.compiler.execution.strategy=in-process \
  -Pmodernapps.abis=armv7 \
  :youpipe:assembleDev 2>&1 | grep -E "^e: |error:|BUILD |Unresolved" | head -40
python3 -c "from google.colab import files; files.download('/content/Modern-Apps-Expressive/youpipe/build/outputs/apk/dev/youpipe-dev.apk')"
```

**Dans un terminal, avec la barre de progression** : pas de `grep`, pas de `tee`, et
`--console=rich` au cas où le shell ne serait pas reconnu comme interactif. Le log complet se garde
avec `script`, qui donne un faux terminal à Gradle et recopie tout :

```bash
source /content/veyro-env.sh
cd /content/Modern-Apps-Expressive
script -qec "./gradlew --console=rich --no-parallel --max-workers=2 \
  -Pkotlin.compiler.execution.strategy=in-process -Pmodernapps.abis=armv7 \
  :youpipe:assembleDev" /content/build.log
```

Puis `grep -a -A5 "What went wrong" /content/build.log` : les codes couleur ne gênent pas `grep`.

Si la VM n'a pas encore le dépôt (première fois sur une VM neuve) :

```bash
cd /content && git clone -b arena/6dcf926c-modern-apps-expressive \
  https://github.com/Yanis0alpha/Modern-Apps-Expressive.git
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
- **`Failed to find package 'platforms;android-37'`** → voir **0.f** : c'est un nom de paquet, pas
  une panne. Le reste de l'outillage est installé, et Gradle peut prendre la plateforme seul.
- **`OutOfMemoryError`, daemon qui disparaît, `BUILD FAILED` sans message** → ne baisse **jamais**
  le tas : `gradle.properties` demande `-Xmx8g` parce que la configuration porte sur ~800 modules.
  Un `-Dorg.gradle.jvmargs=…` sur la ligne de commande **remplace** cette valeur, et 4 Go ne
  suffisent pas. Sur une VM Colab de 12 Go, ajoute plutôt un fichier d'échange, et arrête les
  daemons avant :

  ```bash
  sudo fallocate -l 8G /swapfile && sudo chmod 600 /swapfile
  sudo mkswap /swapfile && sudo swapon /swapfile
  ./gradlew --stop
  ```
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
> `arena/6dcf926c-modern-apps-expressive` : commit et push dessus, jamais ailleurs, ne la renomme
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

---

## 6. Téléphone : une cellule par action

Colab ne garde pas les variables d'une cellule à l'autre, donc la première cellule écrit un
`/content/env.sh` et **toutes les autres commencent par le lire**. Chaque cellule est courte : on
copie, on lance, on regarde une ou deux lignes de sortie.

> **Format notebook :** un notebook lit une cellule comme du Python. Pour y coller du shell, mets
> **`%%bash` en première ligne de la cellule** : tout ce qui suit est alors exécuté par bash. C'est
> ce qui est écrit dans les cellules ci-dessous — garde la première ligne. (Équivalent : préfixer
> chaque ligne par `!`, mais c'est plus long à corriger à la main.)

### Cellule 1 — l'environnement (une fois par VM)

```bash
%%bash
cat > /content/env.sh <<'EOF'
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
export ANDROID_HOME=/content/android-sdk ANDROID_SDK_ROOT=/content/android-sdk
export CARGO_HOME=/content/rust/cargo RUSTUP_HOME=/content/rust/rustup
export GRADLE_USER_HOME=/content/gradle-home
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$CARGO_HOME/bin:$PATH"
EOF
ln -sfn /content/rust/cargo /root/.cargo; ln -sfn /content/rust/rustup /root/.rustup
source /content/env.sh && java -version && echo ENV-OK
```

Doit afficher `openjdk version "21…"` puis `ENV-OK`.

### Cellule 2 — le dépôt (une fois)

```bash
%%bash
cd /content
[ -d Modern-Apps-Expressive ] || git clone https://github.com/Yanis0alpha/Modern-Apps-Expressive.git
cd Modern-Apps-Expressive
git fetch origin && git checkout arena/6dcf926c-modern-apps-expressive 2>/dev/null \
  || git checkout -b arena/6dcf926c-modern-apps-expressive origin/arena/6dcf926c-modern-apps-expressive
git log --oneline -1 && echo DEPOT-OK
```

### Cellule 3 — le nom de la plateforme

```bash
%%bash
source /content/env.sh
sdkmanager --list 2>/dev/null | grep -i "platforms;android-3"
sdkmanager --list --channel=3 2>/dev/null | grep -i "platforms;android-37"
```

Une ou deux lignes doivent apparaître, du genre `platforms;android-37.1`. Retiens le nom exact :
c'est lui qu'on installe dans la cellule 4.

### Cellule 4 — installer ce qui manque

```bash
%%bash
source /content/env.sh
sdkmanager --install --channel=3 "platforms;android-37.1"
sdkmanager --list_installed | grep -E "platforms|ndk|build-tools"
```

Remplace le nom par celui de la cellule 3 si besoin. Le `grep` final doit montrer la plateforme, le
NDK et les build-tools.

### Cellule 5 — construire

```bash
%%bash
source /content/env.sh
cd /content/Modern-Apps-Expressive
git fetch origin && git reset --hard origin/arena/6dcf926c-modern-apps-expressive
git log --oneline -1
./gradlew --stop
./gradlew --no-parallel --max-workers=2 -Pkotlin.compiler.execution.strategy=in-process \
  -Pmodernapps.abis=armv7 \
  :youpipe:assembleDev 2>&1 | grep -E "^e: |FAILURE|BUILD |What went wrong|Failed to (install|find)" | head -20
```

La sortie est filtrée exprès : soit `BUILD SUCCESSFUL`, soit une ou deux lignes qui disent quoi
faire. Si une ligne dit `Failed to install the following Android SDK packages`, elle contient le nom
du paquet — colle-le dans la cellule 4.

### Cellule 6 — télécharger l'APK

```python
from google.colab import files
files.download('/content/Modern-Apps-Expressive/youpipe/build/outputs/apk/dev/youpipe-dev.apk')
```

### Cellule 7 — tout vérifier d'un coup (si un doute)

```bash
%%bash
source /content/env.sh
which java cargo sdkmanager
java -version 2>&1 | head -1
rustup target list --installed --toolchain 1.97.0
sdkmanager --list_installed | grep -E "platforms|ndk|build-tools" 
ls -l /content/Modern-Apps-Expressive/youpipe/build/outputs/apk/dev/ 2>/dev/null
```

Six lignes au plus : Java, cargo, sdkmanager, les cibles Rust, les paquets SDK, et si l'APK existe
déjà.

## 7. « linker … not found » : le NDK, pas le code

Symptôme, au fond d'un build qui a l'air de marcher jusque-là :

```
error: linker `/content/android-sdk/ndk/29.0.14206865/toolchains/llvm/prebuilt/linux-x86_64/bin/armv7a-linux-androideabi28-clang` not found
error: could not compile `youpipe_extractor` (lib)
```

Le NDK fournit **un lanceur `clang` par niveau d'API**, et le nom encode le niveau :
`armv7a-linux-androideabi` + `28` (le `minSdk` de `:youpipe`) + `-clang`. Deux causes possibles.

**a. Le niveau demandé n'existe pas dans ce NDK.** La liste des niveaux change d'une version à
l'autre et n'est pas la même pour chaque ABI. `RustNative.kt` prend maintenant le niveau **le plus
haut qui existe sans dépasser** le `minSdk`, et le dit :

```
rustNativeLib(youpipe_extractor): the NDK has no 28 wrapper for armeabi-v7a; linking against its 29 one.
```

Cette ligne est normale, pas une erreur.

**b. Le NDK est vide.** Une installation interrompue (cellule coupée, `Broken pipe`) laisse
`ndk/29.0.14206865` alloué mais **sans `toolchains/`** ; le message devient alors
`The NDK toolchain is missing: …/bin does not exist`. Vérifier puis réparer, deux cellules :

```bash
%%bash
du -sh /content/android-sdk/ndk/* 2>/dev/null
echo "APIs armv7 : $(ls /content/android-sdk/ndk/29.0.14206865/toolchains/llvm/prebuilt/linux-x86_64/bin 2>/dev/null | grep -oE '^armv7a-linux-androideabi[0-9]+-clang$' | grep -oE '[0-9]+' | sort -n | tr '\n' ' ')"
```

```bash
%%bash
source /content/env.sh
rm -rf /content/android-sdk/ndk/29.0.14206865
echo y | sdkmanager --install "ndk;29.0.14206865" 2>&1 | tail -2
du -sh /content/android-sdk/ndk/29.0.14206865
```

Un NDK complet pèse **~2 Go** ; en dessous de 100 Mo c'est un squelette, et la réinstallation est la
seule sortie. Ne coupe jamais une cellule pendant que `sdkmanager` installe : c'est ce qui crée ce
genre de squelette, et `Broken pipe` en est souvent la trace dans le log.

Enfin, un rappel qui vaut pour tout ce fichier : **un seul build à la fois**. Deux `./gradlew` sur la
même VM donnent `Could not write standard input to Gradle build daemon. Broken pipe`, et la coupure
au milieu d'une installation d'outil casse le NDK comme ci-dessus.

---

