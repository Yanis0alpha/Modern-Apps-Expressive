#!/usr/bin/env bash
#
# Prepare this machine to compile Veyro, and nothing else.
#
#   bash setup.sh            install or repair the toolchains, then write the env file
#   bash setup.sh --check    look only: say what is there and what is missing
#
# Run it once per machine - Colab, a Debian box, WSL. It is idempotent: whatever is already
# installed is left alone, so re-running after an interrupted download costs nothing, and the
# only thing it does to the repository is read two files to learn which NDK and which Rust
# toolchain this checkout pins.
#
# It does not build. When it finishes:
#
#   source /content/veyro-env.sh
#   ./gradlew -Pmodernapps.abis=armv7 :youpipe:assembleDev
#
# Paths follow COLAB.md: everything under /content on Colab, under $HOME elsewhere, and each of
# them can be overridden by the variable of the same name in the environment.

REPO=$(cd "$(dirname "$0")" && pwd)

PROBLEMS=0
say()  { printf '\n\033[1m== %s\033[0m\n' "$*"; }
ok()   { printf '   \033[32mok\033[0m   %s\n' "$*"; }
todo() { printf '   \033[33m..\033[0m   %s\n' "$*"; }
warn() { PROBLEMS=$((PROBLEMS + 1)); printf '   \033[31m!!\033[0m   %s\n' "$*"; }

CHECK_ONLY=0
if [ "${1:-}" = "--check" ] || [ "${1:-}" = "-c" ]; then CHECK_ONLY=1; fi

# ---------------------------------------------------------------- what this checkout wants

ndk_pinned=$(sed -n 's/^const val NDK_VERSION = "\(.*\)"$/\1/p' \
  "$REPO/build-logic/src/main/kotlin/NdkVersion.kt" 2>/dev/null | head -1)
NDK_VERSION=${ndk_pinned:-29.0.14206865}

rust_pinned=$(sed -n 's/^channel *= *"\(.*\)"$/\1/p' "$REPO/rust-toolchain.toml" 2>/dev/null | head -1)
RUST_TOOLCHAIN=${rust_pinned:-1.97.0}
rust_targets=$(sed -n 's/^targets *= *\[\(.*\)\]$/\1/p' "$REPO/rust-toolchain.toml" 2>/dev/null \
  | tr -d '",' | tr '\n' ' ')
RUST_TARGETS=${rust_targets:-aarch64-linux-android armv7-linux-androideabi}
RUST_TARGETS=${RUST_TARGETS% }

# The one SDK package whose name moves: API 37 is a minor level, so it is published as 37.1 on
# some channels and not at all on others. Both are tried, and Gradle can fetch it on its own.
PLATFORMS_PACKAGES="platforms;android-37 platforms;android-37.1"
SDK_PACKAGES="platform-tools build-tools;37.0.0 ndk;$NDK_VERSION cmake;3.22.1"

# ---------------------------------------------------------------- where everything lives

if [ -d /content ]; then base=/content; else base=$HOME; fi
ROOT=${VEYRO_ROOT:-$base}
ANDROID_HOME=${ANDROID_HOME:-$ROOT/android-sdk}
CARGO_HOME=${CARGO_HOME:-$ROOT/rust/cargo}
RUSTUP_HOME=${RUSTUP_HOME:-$ROOT/rust/rustup}
GRADLE_USER_HOME=${GRADLE_USER_HOME:-$ROOT/gradle-home}
JDK_FALLBACK=$ROOT/jdk21
ENV_FILE=$ROOT/veyro-env.sh
SDKMANAGER=$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager
CMDLINE_TOOLS_URL=${CMDLINE_TOOLS_URL:-https://dl.google.com/android/repository/commandlinetools-linux-13114758_latest.zip}
NDK_BIN=$ANDROID_HOME/ndk/$NDK_VERSION/toolchains/llvm/prebuilt/linux-x86_64/bin

# The installers are child processes: rustup reads CARGO_HOME and RUSTUP_HOME, sdkmanager reads
# ANDROID_HOME. A shell variable that is not exported is invisible to them, and rustup then installs
# into ~/.cargo while every later check looks in $CARGO_HOME - which is exactly how a machine ends
# up saying "rustup absent" after having installed it.
export ANDROID_HOME ANDROID_SDK_ROOT
export CARGO_HOME RUSTUP_HOME GRADLE_USER_HOME

if [ "$(id -u)" = "0" ]; then SUDO=""; elif command -v sudo >/dev/null 2>&1; then SUDO="sudo"; else SUDO=""; fi

# ---------------------------------------------------------------- help

# Java 21 is what Gradle 9 wants; an image that ships 17 fails the build with a sentence about
# the daemon's JVM, which is why this is decided here rather than left to the user.
java_major() {
  java -version 2>&1 | head -1 | sed -n 's/.*version "\([0-9][0-9]*\).*/\1/p'
}

jdk_home() {
  if [ -x "$JDK_FALLBACK/bin/java" ]; then echo "$JDK_FALLBACK"; return; fi
  if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then echo "$JAVA_HOME"; return; fi
  for candidate in /usr/lib/jvm/java-21-openjdk-amd64 /usr/lib/jvm/java-21-openjdk; do
    if [ -x "$candidate/bin/java" ]; then echo "$candidate"; return; fi
  done
  echo ""
}

temurin_arch() {
  case $(uname -m) in
    aarch64|arm64) echo aarch64 ;;
    *)             echo x64 ;;
  esac
}

# ---------------------------------------------------------------- the toolchains

install_base_packages() {
  say "Paquets de base"
  if ! command -v apt-get >/dev/null 2>&1; then
    warn "apt-get absent : installe toi-même curl, unzip, git, build-essential, python3"
    return
  fi
  todo "apt-get update"
  $SUDO apt-get update -qq >/dev/null 2>&1
  for pkg in curl unzip git build-essential python3; do
    if dpkg -s "$pkg" >/dev/null 2>&1; then ok "$pkg"; else
      todo "apt-get install $pkg"
      $SUDO apt-get install -y -qq "$pkg" >/dev/null 2>&1 && ok "$pkg" || warn "$pkg : échec"
    fi
  done
  # Best effort only: several images have no JDK 21 package, and the Temurin path below does not
  # need apt at all.
  if [ "$(java_major)" != "21" ] && ! dpkg -s openjdk-21-jdk-headless >/dev/null 2>&1; then
    $SUDO apt-get install -y -qq openjdk-21-jdk-headless >/dev/null 2>&1 \
      && ok "openjdk-21 (apt)" || todo "pas de JDK 21 dans les dépôts : Temurin à la place"
  fi
}

install_java() {
  say "Java 21"
  if [ "$(java_major)" = "21" ]; then ok "java $(java -version 2>&1 | head -1)"; return; fi
  if [ -x "$JDK_FALLBACK/bin/java" ]; then ok "JDK 21 déjà dans $JDK_FALLBACK"; return; fi
  todo "téléchargement de Temurin 21 ($(temurin_arch))"
  mkdir -p "$JDK_FALLBACK"
  curl -sSLo /tmp/veyro-jdk21.tgz \
    "https://api.adoptium.net/v3/binary/latest/21/ga/linux/$(temurin_arch)/jdk/hotspot/normal/eclipse"
  if tar -xzf /tmp/veyro-jdk21.tgz -C "$JDK_FALLBACK" --strip-components=1; then
    rm -f /tmp/veyro-jdk21.tgz
    ok "JDK 21 dans $JDK_FALLBACK"
  else
    warn "Temurin : téléchargement ou extraction impossible"
  fi
}

sdk_package_installed() {
  case "$1" in
    platform-tools)  [ -d "$ANDROID_HOME/platform-tools" ] ;;
    ndk\;*)          [ -d "$ANDROID_HOME/ndk/${1#ndk;}/toolchains" ] ;;
    build-tools\;*)  [ -d "$ANDROID_HOME/build-tools/${1#build-tools;}" ] ;;
    cmake\;*)        [ -d "$ANDROID_HOME/cmake/${1#cmake;}" ] ;;
    platforms\;*)    [ -d "$ANDROID_HOME/platforms/${1#platforms;}" ] ;;
    *)               return 1 ;;
  esac
}

install_android_sdk() {
  say "SDK Android"
  if [ -x "$SDKMANAGER" ]; then
    ok "sdkmanager déjà en place"
  else
    todo "téléchargement des cmdline-tools"
    mkdir -p "$ANDROID_HOME/cmdline-tools"
    curl -sSLo /tmp/veyro-tools.zip "$CMDLINE_TOOLS_URL" || warn "téléchargement impossible (404 ?)"
    ( cd "$ANDROID_HOME/cmdline-tools" \
      && unzip -q -o /tmp/veyro-tools.zip \
      && rm -rf latest \
      && mv cmdline-tools latest ) \
      && ok "cmdline-tools" || { warn "cmdline-tools : extraction impossible"; return; }
    rm -f /tmp/veyro-tools.zip
  fi

  yes | "$SDKMANAGER" --licenses >/dev/null 2>&1
  ok "licences acceptées"

  for pkg in $SDK_PACKAGES; do
    if sdk_package_installed "$pkg"; then ok "$pkg"; continue; fi
    todo "installation de $pkg"
    if "$SDKMANAGER" --install "$pkg" >/dev/null 2>&1; then
      ok "$pkg"
    else
      warn "$pkg : échec (relance le script, il reprend ici)"
    fi
  done

  if sdk_package_installed "platforms;android-37" || sdk_package_installed "platforms;android-37.1"; then
    ok "plateforme 37"
  else
    todo "plateforme 37 : nom variable, tentative stable puis canari"
    installed=0
    for pkg in $PLATFORMS_PACKAGES; do
      for channel in "" "--channel=3"; do
        if "$SDKMANAGER" --install $channel "$pkg" >/dev/null 2>&1; then
          ok "$pkg"; installed=1; break 2
        fi
      done
    done
    [ "$installed" = "1" ] || todo "acceptée : Gradle la téléchargera lui-même au premier build"
  fi
}

install_rust() {
  say "Rust $RUST_TOOLCHAIN"
  if [ -x "$CARGO_HOME/bin/rustup" ]; then
    ok "rustup déjà en place"
  else
    todo "installation de rustup dans $CARGO_HOME"
    curl -sSf https://sh.rustup.rs | sh -s -- -y --no-modify-path --default-toolchain none \
      >/tmp/veyro-rustup.log 2>&1
    if [ -x "$CARGO_HOME/bin/rustup" ]; then
      ok "rustup"
    else
      warn "rustup : échec, voici la fin du log"
      tail -5 /tmp/veyro-rustup.log | sed 's/^/        /'
      return
    fi
  fi

  if "$CARGO_HOME/bin/rustup" toolchain list 2>/dev/null | grep -q "^$RUST_TOOLCHAIN"; then
    ok "toolchain $RUST_TOOLCHAIN"
  else
    todo "toolchain $RUST_TOOLCHAIN + cibles"
    targets=""
    for t in $RUST_TARGETS; do targets="$targets --target $t"; done
    # shellcheck disable=SC2086
    "$CARGO_HOME/bin/rustup" toolchain install "$RUST_TOOLCHAIN" --profile minimal $targets \
      && ok "toolchain $RUST_TOOLCHAIN" || warn "toolchain : échec"
  fi

  for t in $RUST_TARGETS; do
    if "$CARGO_HOME/bin/rustup" target list --installed --toolchain "$RUST_TOOLCHAIN" \
         2>/dev/null | grep -qx "$t"; then
      ok "cible $t"
    else
      todo "ajout de la cible $t"
      "$CARGO_HOME/bin/rustup" target add "$t" --toolchain "$RUST_TOOLCHAIN" >/dev/null 2>&1 \
        && ok "cible $t" || warn "cible $t : échec"
    fi
  done

  # A rustup shell profile only points at one place; these keep cargo/rustc reachable from a
  # shell that never sourced anything. Only when the path is free: `ln -sfn` onto a real directory
  # puts the link *inside* it, which is how an older run's ~/.cargo would be turned into a mess.
  if [ -w "$HOME" ]; then
    if [ -L "$HOME/.cargo" ] || [ ! -e "$HOME/.cargo" ]; then ln -sfn "$CARGO_HOME" "$HOME/.cargo"; fi
    if [ -L "$HOME/.rustup" ] || [ ! -e "$HOME/.rustup" ]; then ln -sfn "$RUSTUP_HOME" "$HOME/.rustup"; fi
  fi
}

write_env_file() {
  local java_home
  java_home=$(jdk_home)
  if [ -z "$java_home" ]; then
    warn "aucun JDK 21 : $ENV_FILE n'exportera pas JAVA_HOME"
    java_home=''
  fi
  cat > "$ENV_FILE" <<EOF
# Written by setup.sh - source it, do not edit: run setup.sh again instead.
export JAVA_HOME="$java_home"
export ANDROID_HOME="$ANDROID_HOME"
export ANDROID_SDK_ROOT="$ANDROID_HOME"
export CARGO_HOME="$CARGO_HOME"
export RUSTUP_HOME="$RUSTUP_HOME"
export GRADLE_USER_HOME="$GRADLE_USER_HOME"
export PATH="\$JAVA_HOME/bin:\$ANDROID_HOME/cmdline-tools/latest/bin:\$ANDROID_HOME/platform-tools:\$CARGO_HOME/bin:\$PATH"
EOF
  ok "$ENV_FILE"
}

# ---------------------------------------------------------------- the report

report() {
  say "Où en est la machine"
  local java_home major
  major=$(java_major)
  java_home=$(jdk_home)
  if [ "$major" = "21" ] || [ -n "$java_home" ]; then
    ok "java    : $( [ -n "$java_home" ] && "$java_home/bin/java" -version 2>&1 | head -1 || java -version 2>&1 | head -1 )"
  else
    warn "java    : pas de JDK 21"
  fi

  if [ -x "$SDKMANAGER" ]; then ok "sdk     : $ANDROID_HOME"; else warn "sdk     : cmdline-tools absents"; fi

  for pkg in $SDK_PACKAGES; do
    if sdk_package_installed "$pkg"; then ok "paquet  : $pkg"; else warn "paquet  : $pkg manquant"; fi
  done

  if [ -d "$NDK_BIN" ]; then
    local levels size
    levels=$(ls "$NDK_BIN" 2>/dev/null | grep -oE '^armv7a-linux-androideabi[0-9]+-clang$' \
      | grep -oE '[0-9]+' | sort -n | tr '\n' ' ')
    size=$(du -sh "$ANDROID_HOME/ndk/$NDK_VERSION" 2>/dev/null | cut -f1)
    if [ -n "$levels" ]; then
      ok "ndk     : $size, clang armv7 pour ${levels}"
    else
      warn "ndk     : $size mais aucun lanceur armv7 - NDK incomplet, relance le script"
    fi
  else
    warn "ndk     : $ANDROID_HOME/ndk/$NDK_VERSION absent ou vide"
  fi

  if [ -x "$CARGO_HOME/bin/rustup" ]; then
    ok "rust    : $("$CARGO_HOME/bin/rustup" toolchain list 2>/dev/null | tr '\n' ' ')"
    for t in $RUST_TARGETS; do
      if "$CARGO_HOME/bin/rustup" target list --installed --toolchain "$RUST_TOOLCHAIN" \
           2>/dev/null | grep -qx "$t"; then
        ok "cible   : $t"
      else
        warn "cible   : $t manquante"
      fi
    done
  else
    warn "rust    : rustup absent"
  fi
}

finish() {
  if [ "$PROBLEMS" != "0" ]; then
    say "Pas prêt : $PROBLEMS problème(s) ci-dessus"
    cat <<EOF
   Rien n'est cassé : chaque étape reprend là où elle s'est arrêtée.
   Corrige ce qui est marqué !! (souvent le réseau), puis relance :

     bash setup.sh

   Pour seulement regarder l'état, sans rien installer :

     bash setup.sh --check
EOF
    return 1
  fi
  say "Prêt"
  cat <<EOF
   source $ENV_FILE
   cd $REPO
   ./gradlew --no-parallel --max-workers=2 -Pkotlin.compiler.execution.strategy=in-process \\
     -Pmodernapps.abis=armv7 -Dorg.gradle.jvmargs="-Xmx4g -XX:MaxMetaspaceSize=768m" \\
     :youpipe:assembleDev

   APK : $REPO/youpipe/build/outputs/apk/dev/youpipe-dev.apk
   Compte 25 à 40 min la première fois, ~4 min ensuite.
EOF
}

# ---------------------------------------------------------------- run

say "Veyro - préparation ($( [ "$CHECK_ONLY" = "1" ] && echo diagnostic || echo installation ))"
echo "   dépôt   : $REPO"
echo "   racine  : $ROOT"
echo "   ndk     : $NDK_VERSION   rust : $RUST_TOOLCHAIN ($RUST_TARGETS)"

if [ "$CHECK_ONLY" = "0" ]; then
  install_base_packages
  install_java
  install_android_sdk
  install_rust
  write_env_file
fi

report

if [ "$CHECK_ONLY" = "0" ]; then finish || exit 1; fi
