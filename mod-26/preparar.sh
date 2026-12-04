#!/usr/bin/env bash
# Baixa o que o mod 26.2 precisa para compilar (só para compilar: nada disso vai no jar do mod):
# o jar do cliente 26.2 e as bibliotecas Java dele (do JSON da versão, da Mojang), o Fabric Loader e o Mixin.
# Uso: ./preparar.sh   (precisa de curl e jq; não baixa de novo o que já está em deps/)
set -euo pipefail
cd "$(dirname "$0")"
MC=26.2
LOADER=0.19.3
MIXIN=0.17.3+mixin.0.8.7
mkdir -p deps
baixar() { [ -s "deps/$2" ] || curl -fsSL --retry 4 -o "deps/$2" "$1"; }

MANIFEST=$(curl -fsSL --retry 4 https://piston-meta.mojang.com/mc/game/version_manifest_v2.json)
URL=$(echo "$MANIFEST" | jq -r --arg v "$MC" '.versions[] | select(.id == $v) | .url')
[ -n "$URL" ] && [ "$URL" != null ] || { echo "versão $MC não está no manifesto da Mojang"; exit 1; }
curl -fsSL --retry 4 -o deps/versao.json "$URL"
baixar "$(jq -r '.downloads.client.url' deps/versao.json)" "minecraft-client-$MC.jar"
SHA=$(jq -r '.downloads.client.sha1' deps/versao.json)
echo "$SHA  deps/minecraft-client-$MC.jar" | sha1sum -c -
# Só os jars de código (os nativos vêm com classificador e não servem para compilar).
jq -r '.libraries[] | select(.downloads.artifact != null) | select((.name | split(":") | length) == 3) | .downloads.artifact.url' deps/versao.json |
  while read -r u; do baixar "$u" "$(basename "$u")"; done
baixar "https://maven.fabricmc.net/net/fabricmc/fabric-loader/$LOADER/fabric-loader-$LOADER.jar" "fabric-loader-$LOADER.jar"
baixar "https://maven.fabricmc.net/net/fabricmc/sponge-mixin/$MIXIN/sponge-mixin-$MIXIN.jar" "sponge-mixin-$MIXIN.jar"
echo "$MC (cliente $SHA), Fabric Loader $LOADER, Mixin $MIXIN" > deps/versao.txt
ls deps | wc -l | xargs echo "jars em deps:"
