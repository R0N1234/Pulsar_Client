// Minecraft 26.2 com o Fabric Loader e os mods do Pulsar (pasta mod-26 do repositório).
// - Perfil do Fabric: o mesmo JSON que o instalador oficial grava em versions/fabric-loader-<loader>-<mc>
//   (baixado do meta.fabricmc.net; sem internet, usa o modelo abaixo, que é o perfil 0.19.3 + 26.2).
// - Mods: o jar pulsar-26.2-<versão>.jar e a Fabric API da 26.2 (Modrinth). Sem a Fabric API o jogo não carrega
//   os sons e as traduções do Pulsar; o resto funciona, então a falha no download só vira um aviso.
// - Configuração: a 26.2 tem a sua (instancia-26.2/pulsar/config.json); quais mods estão ligados vem da 1.8.9,
//   que é o que o launcher edita, sem mexer nas posições e opções que o mod salvou.
const fs = require("fs");
const path = require("path");
const crypto = require("crypto");
const { baixarBuffer, baixarJson } = require("./baixar");

const MC = "26.2";
const LOADER = "0.19.3";
const PERFIL_ID = `fabric-loader-${LOADER}-${MC}`;
const PERFIL_URL = `https://meta.fabricmc.net/v2/versions/loader/${MC}/${LOADER}/profile/json`;
const MODRINTH_URL = `https://api.modrinth.com/v2/project/fabric-api/version?game_versions=${encodeURIComponent(JSON.stringify([MC]))}&loaders=${encodeURIComponent(JSON.stringify(["fabric"]))}`;
const JAR_PULSAR = /^pulsar-26\.2-.+\.jar$/;
const JAR_FABRIC_API = /^fabric-api-.+\.jar$/;

// Perfil do Fabric Loader 0.19.3 para a 26.2, igual ao que o instalador do Fabric gravou num PC com a 26.2.
const PERFIL_MODELO = {
  inheritsFrom: MC,
  id: PERFIL_ID,
  type: "release",
  libraries: [
    { name: "org.ow2.asm:asm:9.10.1", url: "https://maven.fabricmc.net/" },
    { name: "org.ow2.asm:asm-analysis:9.10.1", url: "https://maven.fabricmc.net/" },
    { name: "org.ow2.asm:asm-commons:9.10.1", url: "https://maven.fabricmc.net/" },
    { name: "org.ow2.asm:asm-tree:9.10.1", url: "https://maven.fabricmc.net/" },
    { name: "org.ow2.asm:asm-util:9.10.1", url: "https://maven.fabricmc.net/" },
    { name: "net.fabricmc:sponge-mixin:0.17.3+mixin.0.8.7", url: "https://maven.fabricmc.net/" },
    { name: `net.fabricmc:fabric-loader:${LOADER}`, url: "https://maven.fabricmc.net/" },
  ],
  mainClass: "net.fabricmc.loader.impl.launch.knot.KnotClient",
  arguments: { game: [], jvm: ["-DFabricMcEmu= net.minecraft.client.main.Main "] },
};

/** Grava o perfil do Fabric na .minecraft (se ainda não existir) e devolve o id dele, para o version.custom. */
async function garantirPerfil(root, onLog = () => {}) {
  const arquivo = path.join(root, "versions", PERFIL_ID, `${PERFIL_ID}.json`);
  if (fs.existsSync(arquivo)) {
    try {
      const atual = JSON.parse(fs.readFileSync(arquivo, "utf8"));
      if (atual.mainClass && Array.isArray(atual.libraries)) return PERFIL_ID;
    } catch {}
  }
  let perfil;
  try {
    perfil = await baixarJson(PERFIL_URL);
    if (!perfil || !perfil.mainClass || !Array.isArray(perfil.libraries)) throw new Error("perfil incompleto");
  } catch (e) {
    onLog(`[Pulsar] Fabric: não consegui baixar o perfil (${e.message}); usando o perfil ${LOADER} que vem no launcher`);
    perfil = PERFIL_MODELO;
  }
  fs.mkdirSync(path.dirname(arquivo), { recursive: true });
  fs.writeFileSync(arquivo, JSON.stringify(perfil, null, 2));
  onLog(`[Pulsar] Fabric: perfil ${PERFIL_ID} pronto`);
  return PERFIL_ID;
}

/** O jar do Pulsar 26.2 mais novo (pela data) entre as pastas, ou null. */
function acharJarPulsar(pastas) {
  let melhor = null;
  for (const pasta of pastas) {
    if (!pasta || !fs.existsSync(pasta)) continue;
    for (const f of fs.readdirSync(pasta)) {
      if (!JAR_PULSAR.test(f) || /-(sources|dev)\.jar$/.test(f)) continue;
      const p = path.join(pasta, f);
      const t = fs.statSync(p).mtimeMs;
      if (!melhor || t > melhor.t) melhor = { p, f, t };
    }
  }
  return melhor;
}

function instalarPulsar(modsDir, pastas) {
  const jar = acharJarPulsar(pastas);
  if (!jar) throw new Error(`O mod do Pulsar para a 26.2 não foi encontrado (${pastas.filter(Boolean).join(", ")}). Rode "./gradlew build" na pasta mod-26 primeiro.`);
  fs.mkdirSync(modsDir, { recursive: true });
  for (const f of fs.readdirSync(modsDir)) if (JAR_PULSAR.test(f)) fs.rmSync(path.join(modsDir, f));
  fs.copyFileSync(jar.p, path.join(modsDir, jar.f));
  return jar.f;
}

/**
 * Fabric API da 26.2: guarda uma cópia em .minecraft/pulsar/fabric-api e põe na pasta mods da instância.
 * Confere o SHA-1 que o Modrinth informa. Devolve o nome do arquivo ou null (sem internet e sem cópia guardada).
 */
async function instalarFabricApi(root, modsDir, onLog = () => {}) {
  const cache = path.join(root, "pulsar", "fabric-api", MC);
  let arquivo = null;
  try {
    const versoes = await baixarJson(MODRINTH_URL);
    const v = (versoes || []).find((x) => (x.game_versions || []).includes(MC) && (x.loaders || []).includes("fabric"));
    if (!v) throw new Error("o Modrinth não tem a Fabric API para a 26.2");
    const f = (v.files || []).find((x) => x.primary) || (v.files || [])[0];
    if (!f || !JAR_FABRIC_API.test(f.filename)) throw new Error("arquivo da Fabric API não encontrado");
    const destino = path.join(cache, f.filename);
    const sha1 = (b) => crypto.createHash("sha1").update(b).digest("hex");
    if (!fs.existsSync(destino) || sha1(fs.readFileSync(destino)) !== f.hashes.sha1) {
      const dados = await baixarBuffer(f.url);
      if (sha1(dados) !== f.hashes.sha1) throw new Error("o arquivo baixado não confere com o SHA-1 do Modrinth");
      fs.mkdirSync(cache, { recursive: true });
      for (const x of fs.readdirSync(cache)) if (JAR_FABRIC_API.test(x)) fs.rmSync(path.join(cache, x));
      fs.writeFileSync(destino, dados);
    }
    arquivo = destino;
  } catch (e) {
    const guardado = fs.existsSync(cache) ? fs.readdirSync(cache).filter((x) => JAR_FABRIC_API.test(x)).sort().at(-1) : null;
    if (guardado) arquivo = path.join(cache, guardado);
    onLog(`[Pulsar] Fabric API: ${e.message}${guardado ? ` (usando a cópia guardada ${guardado})` : " (o jogo abre, mas os sons e os nomes das teclas do Pulsar ficam sem tradução)"}`);
  }
  if (!arquivo) return null;
  fs.mkdirSync(modsDir, { recursive: true });
  for (const f of fs.readdirSync(modsDir)) if (JAR_FABRIC_API.test(f) && f !== path.basename(arquivo)) fs.rmSync(path.join(modsDir, f));
  const alvo = path.join(modsDir, path.basename(arquivo));
  if (!fs.existsSync(alvo)) fs.copyFileSync(arquivo, alvo);
  return path.basename(arquivo);
}

/** Copia só o "ligado/desligado" de cada mod da config da 1.8.9 para a da 26.2 (o resto da 26.2 fica como está). */
function sincronizarLigados(cfg189, cfg262) {
  let origem = {};
  try {
    origem = JSON.parse(fs.readFileSync(cfg189, "utf8")).mods || {};
  } catch {
    return 0;
  }
  let destino = {};
  try {
    destino = JSON.parse(fs.readFileSync(cfg262, "utf8"));
  } catch {}
  destino.mods = destino.mods || {};
  let n = 0;
  for (const [id, m] of Object.entries(origem)) {
    if (!m || typeof m.enabled !== "boolean") continue;
    destino.mods[id] = { ...(destino.mods[id] || {}), enabled: m.enabled };
    n++;
  }
  fs.mkdirSync(path.dirname(cfg262), { recursive: true });
  fs.writeFileSync(cfg262, JSON.stringify(destino, null, 2));
  return n;
}

module.exports = { MC, LOADER, PERFIL_ID, PERFIL_MODELO, garantirPerfil, acharJarPulsar, instalarPulsar, instalarFabricApi, sincronizarLigados };
