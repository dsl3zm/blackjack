#!/bin/bash
# Build helper: builds, installs on the USB-connected phone, creates the GitHub repo,
# then waits for rebuild requests (written to .dev-request by Claude) for up to 60 minutes.
# Output goes to dev.log. Stop any time with Ctrl-C.
cd "$(dirname "$0")" || exit 1
LOG="$PWD/dev.log"
: > "$LOG"
exec > >(tee -a "$LOG") 2>&1

say() { echo; echo "=== $* [$(date +%H:%M:%S)]"; }

# ---- Java: OpenJDK 25 ------------------------------------------------------------
is_jdk25() { [ -x "$1/bin/java" ] && "$1/bin/java" -version 2>&1 | head -1 | grep -q '"25'; }
find_jdk25() {
  local c
  for c in "$(/usr/libexec/java_home -v 25 2>/dev/null)" \
           /opt/homebrew/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home \
           /opt/homebrew/opt/openjdk/libexec/openjdk.jdk/Contents/Home \
           /usr/local/opt/openjdk@25/libexec/openjdk.jdk/Contents/Home \
           /usr/local/opt/openjdk/libexec/openjdk.jdk/Contents/Home \
           /Library/Java/JavaVirtualMachines/*/Contents/Home \
           "$HOME"/Library/Java/JavaVirtualMachines/*/Contents/Home \
           "$HOME"/.sdkman/candidates/java/25*; do
    is_jdk25 "$c" && { echo "$c"; return 0; }
  done
  return 1
}

say "java"
JDK25="$(find_jdk25)"
if [ -z "$JDK25" ] && command -v brew >/dev/null; then
  echo "OpenJDK 25 not found — installing with Homebrew (brew install openjdk@25)"
  brew install openjdk@25 && JDK25="$(find_jdk25)"
fi
if [ -z "$JDK25" ]; then
  echo "JAVA ERROR: OpenJDK 25 not found and Homebrew is unavailable. Install it, then re-run."
  exit 1
fi
export JAVA_HOME="$JDK25"
export PATH="$JAVA_HOME/bin:$PATH"
echo "Using JAVA_HOME=$JAVA_HOME"

# Make it permanent in ~/.zshrc (replaces any earlier block written by this script; backup kept).
RC="$HOME/.zshrc"
touch "$RC"
cp "$RC" "$RC.bak-$(date +%Y%m%d%H%M%S)"
sed -i '' '/# >>> JAVA_HOME (OpenJDK 25) >>>/,/# <<< JAVA_HOME (OpenJDK 25) <<</d' "$RC"
cat >> "$RC" <<EOF
# >>> JAVA_HOME (OpenJDK 25) >>>
export JAVA_HOME="$JAVA_HOME"
export PATH="\$JAVA_HOME/bin:\$PATH"
# <<< JAVA_HOME (OpenJDK 25) <<<
EOF
echo "JAVA_HOME written to $RC (backup saved next to it)"
export ANDROID_HOME="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Library/Android/sdk}}"
ADB="$ANDROID_HOME/platform-tools/adb"
[ -x "$ADB" ] || ADB="$(command -v adb)"

say "environment"
echo "JAVA_HOME=$JAVA_HOME"; "${JAVA_HOME:+$JAVA_HOME/bin/}java" -version 2>&1 | head -1
echo "ANDROID_HOME=$ANDROID_HOME (exists: $([ -d "$ANDROID_HOME" ] && echo yes || echo no))"
ls "$ANDROID_HOME/platforms" 2>/dev/null | tr '\n' ' '; echo
echo "adb=$ADB"; [ -n "$ADB" ] && "$ADB" devices -l
echo "gh=$(command -v gh)"; command -v gh >/dev/null && gh auth status 2>&1 | head -4
echo "git=$(command -v git)"

[ -d "$ANDROID_HOME" ] && echo "sdk.dir=$ANDROID_HOME" > local.properties
chmod +x gradlew

build_install() {
  say "build"
  if ./gradlew --console=plain -q testDebugUnitTest assembleDebug; then
    echo "BUILD OK"
    say "install"
    "$ADB" install -r app/build/outputs/apk/debug/app-debug.apk && \
    "$ADB" shell am start -n com.lysinger.blackjack/.MainActivity && echo "INSTALL OK"
    sleep 3; shot
  else
    echo "BUILD FAILED"
  fi
}

shot() {
  "$ADB" exec-out screencap -p > screenshot.png && echo "SCREENSHOT OK $("$ADB" shell wm size | tail -1)"
}

push() {
  say "github"
  [ -d .git ] || { git init -q -b main && echo "git initialised"; }
  git add -A && git commit -q -m "${1:-Update}" && echo "committed"
  if ! git remote get-url origin >/dev/null 2>&1; then
    gh repo create blackjack --private --source . --remote origin --push \
      --description "Casino-style Blackjack for Android (Kotlin + Jetpack Compose)" && echo "PUSH OK"
  else
    git push -q origin main && echo "PUSH OK"
  fi
  git remote get-url origin
}

build_install

# ---- request loop ---------------------------------------------------------------
say "waiting for requests (Ctrl-C to stop)"
last=""
end=$(( $(date +%s) + 3600 ))
while [ "$(date +%s)" -lt "$end" ]; do
  if [ -f .dev-request ]; then
    req="$(cat .dev-request)"
    if [ "$req" != "$last" ]; then
      last="$req"
      # format: "<id> <verb> [args]" — verbs: build | shot | tap X Y | push MESSAGE
      set -- $req; shift
      verb="$1"; shift
      say "request: $verb $*"
      case "$verb" in
        build) build_install ;;
        shot)  shot ;;
        tap)   "$ADB" shell input tap "$1" "$2"; sleep "${3:-2}"; shot ;;
        push)  push "$*" ;;
        *)     echo "unknown request" ;;
      esac
      echo "DONE $last"
    fi
  fi
  sleep 2
done
say "helper stopped"
