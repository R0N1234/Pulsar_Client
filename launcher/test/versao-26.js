// Teste do GitHub Actions: abre o Minecraft 26.2 com o Fabric e o Pulsar pelo mesmo código do botão JOGAR
// (lib/launch.js), com conta offline, tela virtual e o autoteste do mod ligado (-Dpulsar.selftest=true).
// O mod confere os mixins, abre as telas do Pulsar, cria um mundo, liga todos os mods e abre o inventário;
// este script tira um print em cada etapa e passa só com "[Pulsar] Autoteste: OK" no log.
// Uso: node test/versao-26.js <pasta-temporária> [pasta do jar pulsar-26.2]
const fs = require("fs");
const path = require("path");
const { execFile } = require("child_process");
const { Authenticator } = require("minecraft-launcher-core");
const { launch } = require("../lib/launch");

const work = path.resolve(process.argv[2] || "versao-26-work");
const jarDir = path.resolve(process.argv[3] || path.join(__dirname, "..", "..", "mod-26", "build", "libs"));
const TEMPO = 25 * 60 * 1000;
const ETAPA = /\[Pulsar\] Autoteste: (.+)/;
const ERROS = /(Mixin apply.*failed|InvalidInjectionException|InjectionError|MixinTransformerError|\[Pulsar\] O mod .+ deu erro)/;
fs.mkdirSync(work, { recursive: true });
const log = fs.createWriteStream(path.join(work, "versao-26.log"));
const escreve = (l) => log.write(String(l).replace(/\n?$/, "\n"));

function print(nome) {
  const arquivo = path.join(work, `26-${nome.replace(/[^a-z0-9]+/gi, "-")}.png`);
  return new Promise((r) => execFile("import", ["-window", "root", arquivo], () => r()));
}

(async () => {
  const auth = await Authenticator.getAuth("PulsarTeste");
  let proc = null;
  let fim = false;
  const erros = [];
  const terminar = (ok, motivo) => {
    if (fim) return;
    fim = true;
    const linha = `${ok ? "OK" : "FALHOU"} 26.2: ${motivo}`;
    console.log(linha);
    escreve(linha);
    if (erros.length) escreve(`Erros vistos no log:\n${erros.join("\n")}`);
    if (proc && proc.exitCode === null) proc.kill("SIGKILL");
    setTimeout(() => {
      log.end();
      process.exit(ok ? 0 : 1);
    }, 1500);
  };
  setTimeout(() => terminar(false, "o autoteste não terminou em 25 minutos"), TEMPO);
  const onLog = (texto) => {
    for (const l of String(texto).split("\n")) {
      if (!l.trim()) continue;
      escreve(l);
      if (ERROS.test(l)) erros.push(l.trim().slice(0, 300));
      const m = l.match(ETAPA);
      if (!m) continue;
      const etapa = m[1].trim();
      console.log(`[26.2] ${etapa}`);
      if (etapa.startsWith("OK")) {
        print("fim").then(() => terminar(erros.length === 0, erros.length ? `autoteste OK, mas com erros no log: ${erros[0]}` : etapa));
      } else if (etapa.startsWith("FALHOU")) {
        print("falhou").then(() => terminar(false, etapa));
      } else {
        // As telas e o mundo levam um instante para aparecer depois da linha do log.
        setTimeout(() => print(etapa), 2500);
      }
    }
  };
  try {
    proc = await launch({
      config: { gameDir: path.join(work, "mc"), version: "26.2", memoryMaxGb: 3, javaPath: "", loader: "forge" },
      authorization: auth,
      modSourceDir: jarDir,
      runtimeDir: path.join(work, "runtime"),
      extraJvmArgs: ["-Dpulsar.selftest=true"],
      onStatus: (s) => escreve(`[status] ${s.text}`),
      onLog,
      onClose: (code) => terminar(false, `o jogo fechou (código ${code}) antes do fim do autoteste`),
    });
  } catch (e) {
    escreve(e.stack || e);
    terminar(false, e.message);
  }
})();
