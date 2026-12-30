#!/usr/bin/env bash
# Installs the desktop app from its installer, starts it and waits until its window is open.
# On Windows and Linux the app stays installed, so run it there only on a computer that is thrown away.
# Usage: check-installer.sh <installer>
set -euo pipefail

installer="$1"
work_dir="$(mktemp -d)"
data_dir="$work_dir/data"
log="$work_dir/app.log"

case "$installer" in
  *.dmg)
    hdiutil attach -quiet -nobrowse -readonly -mountpoint "$work_dir/disk" "$installer"
    cp -R "$work_dir/disk/DailyCommit.app" "$work_dir"
    hdiutil detach -quiet "$work_dir/disk"
    codesign --verify --deep --strict "$work_dir/DailyCommit.app"
    app="$work_dir/DailyCommit.app/Contents/MacOS/DailyCommit"
    ;;
  *.msi)
    # Without the variable, Git Bash turns options such as /i into paths
    if ! MSYS2_ARG_CONV_EXCL='*' msiexec.exe /i "$(cygpath -w "$installer")" /qn /l*v "$(cygpath -w "$work_dir/install.log")"; then
      iconv -f UTF-16LE -t UTF-8 "$work_dir/install.log" | tail -n 100 >&2
      exit 1
    fi
    app="$(find "$(cygpath "$LOCALAPPDATA")" -maxdepth 3 -name DailyCommit.exe -print -quit)"
    data_dir="$(cygpath -w "$data_dir")"
    ;;
  *.deb)
    # A system without a desktop lacks this folder, and adding the app to the menu fails without it
    sudo mkdir -p /usr/share/desktop-directories
    sudo apt-get update -qq
    sudo apt-get install -y "$(realpath "$installer")"
    app=/opt/dailycommit/bin/DailyCommit
    Xvfb :99 -screen 0 1280x1024x24 &
    export DISPLAY=:99
    ;;
  *)
    echo "Error: unknown installer $installer" >&2
    exit 1
    ;;
esac

if [ ! -x "$app" ]; then
  echo "Error: the installed app was not found" >&2
  exit 1
fi

DAILYCOMMIT_DATA_DIR="$data_dir" "$app" > "$log" 2>&1 &
pid=$!

stop_app() {
  if [[ "$app" == *.exe ]]; then
    MSYS2_ARG_CONV_EXCL='*' taskkill.exe /IM DailyCommit.exe /F > /dev/null || true
  else
    kill "$pid" 2> /dev/null || true
  fi
}
trap stop_app EXIT

# The app saves where its window is soon after opening it. An error message would not write that
for _ in {1..60}; do
  sleep 1
  if ! kill -0 "$pid" 2> /dev/null; then
    break
  elif grep -qs '^window=' "$data_dir/settings.properties" && [ -s "$data_dir/dailycommit.db" ]; then
    echo "The installed app opened its window and created its database."
    exit
  fi
done

echo "Error: the installed app did not open its window. Its output:" >&2
cat "$log" >&2
exit 1
