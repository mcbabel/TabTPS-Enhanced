#!/bin/bash
set -u

cd "$(dirname "$0")"
root=$(pwd)
mkdir -p logs work

newest_jar() {
  ls -t $1 2>/dev/null | grep -v -e unshaded -e sources | head -1
}

java_for() {
  local var="JAVA$1"
  if [ -n "${!var:-}" ]; then
    echo "${!var}"
    return
  fi
  for candidate in "$HOME"/.gradle/jdks/*-"$1"-*/bin/java "$HOME"/.gradle/jdks/*-"$1".*/bin/java /usr/lib/jvm/java-"$1"-*/bin/java; do
    if [ -f "$candidate" ] && [ -x "$candidate" ]; then
      echo "$candidate"
      return
    fi
  done
}

fetch() {
  local source=$1 sha=$2 java=$3
  if [[ $source == buildtools:* ]]; then
    local rev=${source#buildtools:}
    local bt="$root/work/buildtools-$rev"
    mkdir -p "$bt"
    curl -fsSL --retry 2 -o "$bt/BuildTools.jar" https://hub.spigotmc.org/jenkins/job/BuildTools/lastSuccessfulBuild/artifact/target/BuildTools.jar || return 1
    (cd "$bt" && "$java" -Xmx2G -jar BuildTools.jar --rev "$rev" --compile spigot --output-dir out > buildtools.log 2>&1) || { echo "BuildTools failed, see $bt/buildtools.log"; return 1; }
    mv "$bt"/out/spigot-*.jar server.jar || return 1
    rm -rf "$bt"
    echo "-jar server.jar nogui" > launch.args
    return
  fi
  if [[ $source == neo:* ]]; then
    local build=${source#neo:}
    curl -fsSL --retry 2 -o installer.jar "https://maven.neoforged.net/releases/net/neoforged/neoforge/$build/neoforge-$build-installer.jar" || return 1
    "$java" -Xmx2G -jar installer.jar --installServer > install.log 2>&1 || { echo "NeoForge installer failed, see $(pwd)/install.log"; return 1; }
    rm -f installer.jar installer.jar.log
    echo "@libraries/net/neoforged/neoforge/$build/unix_args.txt nogui" > launch.args
    return
  fi
  if [[ $source == forge:* ]]; then
    local forge=${source#forge:}
    curl -fsSL --retry 2 -o installer.jar "https://maven.minecraftforge.net/net/minecraftforge/forge/$forge/forge-$forge-installer.jar" || return 1
    "$java" -Xmx2G -jar installer.jar --installServer . > install.log 2>&1 || { echo "Forge installer failed, see $(pwd)/install.log"; return 1; }
    rm -f installer.jar installer.jar.log
    echo "@libraries/net/minecraftforge/forge/$forge/unix_args.txt nogui" > launch.args
    return
  fi
  if [[ $source == fabric:* ]]; then
    local mc=${name#fabric-}
    curl -fsSL --retry 2 -o server.jar "https://meta.fabricmc.net/v2/versions/loader/$mc/0.20.1/1.1.2/server/jar" || return 1
    curl -fsSL --retry 2 -o mods/fabric-api.jar "${source#fabric:}" || return 1
    echo "$sha  mods/fabric-api.jar" | sha512sum -c --quiet || return 1
    echo "-jar server.jar nogui" > launch.args
    return
  fi
  curl -fsSL --retry 2 -o server.jar "$source" || return 1
  if [ "$sha" != "-" ]; then
    echo "$sha  server.jar" | sha256sum -c --quiet || { echo "Checksum mismatch for server.jar"; return 1; }
  fi
  echo "-jar server.jar nogui" > launch.args
}

run() {
  local name=$1 version=$2 source=$3 sha=$4
  local java jar folder
  java=$(java_for "$version")
  if [ -z "$java" ]; then
    printf '%-14s SKIPPED (no Java %s found, set JAVA%s)\n' "$name" "$version" "$version"
    return 1
  fi
  if [[ $name == sponge-* ]]; then
    jar=$(newest_jar "../sponge/${name#sponge-}/build/libs/tabtps-sponge-mc${name#sponge-}-*.jar")
    folder=mods
  elif [[ $name == fabric-* ]]; then
    jar=$(newest_jar "../fabric/build/libs/tabtps-fabric-*.jar")
    folder=mods
  elif [[ $name == forge-* || $name == neoforge-* ]]; then
    local loader=${name%%-*} mc=${name#*-}
    local range=$mc
    case $mc in
      26.1|26.1.1|26.1.2|26.2|26.3) mc=26.1-26.3; range=$mc ;;
      26.4|26.4.1) mc=26.4; range=26.4-26.4.1 ;;
    esac
    jar=$(newest_jar "../$loader/$mc/build/libs/tabtps-$loader-mc$range-*.jar")
    folder=mods
  elif [[ $name == velocity-* ]]; then
    jar=$(newest_jar "../velocity/build/libs/tabtps-velocity-*.jar")
    folder=plugins
  else
    jar=$(newest_jar "../folia/build/libs/tabtps-enhanced-*.jar")
    folder=plugins
  fi
  if [ -z "$jar" ] && [ -z "${NO_JAR:-}" ]; then
    printf '%-14s SKIPPED (no jar built, run ./gradlew build first)\n' "$name"
    return 1
  fi
  [ -n "${NO_JAR:-}" ] || jar=$(realpath "$jar")
  local dir="$root/work/$name"
  rm -rf "$dir"
  mkdir -p "$dir/$folder"
  cd "$dir" || return
  if ! fetch "$source" "$sha" "$java"; then
    printf '%-14s DOWNLOAD FAILED\n' "$name"
    cd "$root" && rm -rf "$dir"
    return 1
  fi
  if [ -z "${NO_JAR:-}" ]; then
    cp "$jar" "$folder/" || return 1
  fi
  if [[ $name == velocity-* ]]; then
    echo "-jar server.jar" > launch.args
  fi
  for url in ${EXTRA_PLUGINS:-}; do
    curl -fsSL --retry 2 -o "$folder/$(basename "$url")" "$url" || return 1
  done
  if [ -n "${PRESEED:-}" ]; then
    cp -r "$PRESEED"/. "$dir/" || return 1
  fi
  echo eula=true > eula.txt
  printf 'server-ip=127.0.0.1\nonline-mode=false\nserver-port=%s\nview-distance=4\nsimulation-distance=4\nlevel-type=minecraft\\:flat\ngenerator-settings={"layers":[{"block":"minecraft:bedrock","height":1},{"block":"minecraft:grass_block","height":3}],"biome":"minecraft:plains"}\n' "${PORT:-25599}" > server.properties
  local player_test=false player_status=0 player_timeout=50
  local -a player_args=()
  if [[ ${PLAYER_TEST:-} == afk ]]; then
    player_args=(--afk)
    player_timeout=145
    echo 'pause-when-empty-seconds=-1' >> server.properties
  fi
  if [[ ${PLAYER_TEST:-} =~ ^(1|afk)$ && $name =~ -(26[.]4([.]1)?)$ && -z ${NO_JAR:-} && -z ${PRESEED:-} ]]; then
    player_test=true
    printf 'white-list=false\nnetwork-compression-threshold=-1\nenforce-secure-profile=false\n' >> server.properties
  fi
  if [[ $name == velocity-* && ! -e velocity.toml ]]; then
    printf 'bind = "127.0.0.1:%s"\n' "${PORT:-25599}" > velocity.toml
  fi
  if [[ $name == leaf-26.2 || $name == leaf-26.3 ]] && [ ! -f config/leaf-loader.yml ]; then
    "$java" -Xmx1G -jar server.jar nogui > loader.log 2>&1 || return 1
    [ -s config/leaf-loader.yml ] || return 1
  fi
  : > console.log
  mkfifo cmd.txt || return 1
  exec 3<> cmd.txt
  "$java" -Duser.language=en -Duser.country=US -Dtabtps.testserver="$dir" -Xms512M -Xmx2G $(cat launch.args) <&3 > console.log 2>&1 &
  local server=$! deadline=$((SECONDS + 300))
  until grep -qE 'Done \(|Failed to start|Encountered an unexpected exception|Crash report saved|Failed to load datapacks' console.log; do
    kill -0 "$server" 2>/dev/null && (( SECONDS < deadline )) || break
    sleep 1
  done
  local commands=("tickinfo" "tabtps reload" "tickinfo" "memory" "tabtps about" "ping" "ping TabTPSMissing" "pingall")
  if [ -n "${NO_JAR:-}" ]; then
    commands=()
  elif [[ $name == velocity-* ]]; then
    commands=("networktps" "ntps")
  elif [ "$folder" = plugins ]; then
    commands+=("ping @a")
  fi
  if [ -n "${EXTRA_COMMANDS:-}" ]; then
    IFS=';' read -r -a extra <<< "$EXTRA_COMMANDS"
    commands+=("${extra[@]}")
  fi
  if grep -q 'Done (' console.log; then
    if [[ $player_test == true ]]; then
      sleep 2
      timeout "$player_timeout" python3 "$root/check-player.py" "${name#*-}" "${PORT:-25599}" "${player_args[@]}" >&3 || player_status=1
    fi
    for command in "${commands[@]}"; do
      echo "$command" >&3
      sleep 2
    done
  fi
  echo stop >&3
  timeout 120 tail --pid="$server" -f /dev/null
  kill "$server" 2>/dev/null || true
  wait "$server" 2>/dev/null
  local status=$?
  if [[ ${PLAYER_TEST:-} == afk ]] && { ! grep -qi 'Timeout expired' console.log || grep -q 'Failed to watch settings menu clicks' console.log; }; then
    echo "$name: AFK timer failed or click handler was installed on the fake player" >&2
    player_status=1
  fi
  if [[ $player_status != 0 ]]; then
    echo "$name: player test failed" >&2
    status=1
  fi
  exec 3>&-
  cp console.log "$root/logs/$name.log"
  local mode tps exceptions
  if ! grep -q 'Done (' console.log; then
    mode="FAILED START"
  elif [ -n "${NO_JAR:-}" ]; then
    mode="server only"
  elif grep -Eqi 'Failed to construct plugin tabtps|Could not execute command .* from plugin .tabtps.|Error (occurred while )?enabling TabTPS|Could not pass event .* to TabTPS|Could not load .*tabtps|Error executing command .*tabtps|unexpected error occurred during command execution|unexpected exception executing command|failed to resolve player selector' console.log; then
    mode="PLUGIN ERROR"
  elif [[ $name == velocity-* ]]; then
    grep -q "Loaded plugin tabtps" console.log && mode="proxy" || mode="NOT ENABLED"
  elif grep -q "Successfully initialized Folia region tick data accessor" console.log; then
    mode="per region"
  elif grep -q "is not a regionized server" console.log; then
    mode="global"
  elif [[ $folder == mods ]] && grep -q "Server Tick Information" console.log; then
    mode=${name%%-*}
  else
    mode="NOT ENABLED"
  fi
  sed -E 's/\x1b\[[0-9;]*m//g' console.log > plain.log
  if [[ -z ${NO_JAR:-} && -z ${PRESEED:-} && $status == 0 ]]; then
    bash "$root/check-output.sh" "$name" plain.log || status=1
    if [[ $folder == mods ]]; then
      if [[ ! -s config/tabtps/main.conf ]] || grep -q '^send-stats-to-proxy=' config/tabtps/main.conf; then
        echo "$name: expected a mod config without send-stats-to-proxy" >&2
        status=1
      fi
    elif [[ $name != velocity-* ]] && ! grep -qx 'send-stats-to-proxy=false' plugins/TabTPS/main.conf; then
      echo "$name: expected send-stats-to-proxy=false in the plugin config" >&2
      status=1
    fi
  fi
  tps=$(grep -m1 -oE "TPS: [0-9,. ()a-z]+" plain.log | head -1)
  exceptions=$(grep -c "Exception" console.log)
  printf '%-17s %-11s exceptions=%-3s status=%s %s\n' "$name" "$mode" "$exceptions" "$status" "$tps"
  cd "$root"
  [ "${KEEP:-}" = 1 ] || rm -rf "$dir"
  [[ $status == 0 && $mode != "NOT ENABLED" && $mode != "FAILED START" && $mode != "PLUGIN ERROR" ]]
}

if [ $# -eq 0 ]; then
  echo "Usage: $0 all | <name>...   (names from servers.txt)"
  awk '{print "  " $1}' servers.txt
  exit 1
fi

if [[ ${PLAYER_TEST:-} == afk && ( $# != 1 || ! $1 =~ ^fabric-26[.]4([.]1)?$ || -z ${EXTRA_PLUGINS:-} || -n ${PRESEED:-} || -n ${NO_JAR:-} ) ]]; then
  echo "Use PLAYER_TEST=afk with one clean Fabric 26.4 or 26.4.1 server and an Unplugged AFK jar in EXTRA_PLUGINS" >&2
  exit 1
fi

failed=0
for requested in "$@"; do
  if [[ $requested != all ]] && ! cut -d' ' -f1 servers.txt | grep -Fxq -- "$requested"; then
    echo "Unknown test server: $requested"
    exit 1
  fi
done
while read -r name version source sha; do
  [ -z "$name" ] && continue
  if [ "$1" = "all" ] || printf '%s\n' "$@" | grep -Fxq "$name"; then
    (run "$name" "$version" "$source" "$sha") || failed=1
  fi
done < servers.txt

rmdir work 2>/dev/null
echo "Logs: $root/logs"
exit "$failed"
