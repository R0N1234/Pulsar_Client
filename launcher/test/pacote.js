// Confere se os arquivos que o main.js abre (preloads, telas, ícone) entraram mesmo no instalador.
// Um arquivo esquecido na lista "files" do package.json só quebra no PC de quem instalou.
const fs = require("fs");
const path = require("path");
const asar = require("@electron/asar");

const root = path.join(__dirname, "..");
const archive = path.join(root, "dist", "win-unpacked", "resources", "app.asar");
const inside = new Set(asar.listPackage(archive).map((f) => f.replace(/\\/g, "/").replace(/^\//, "")));

const main = fs.readFileSync(path.join(root, "main.js"), "utf8");
const wanted = [...main.matchAll(/path\.join\(__dirname((?:\s*,\s*"[^"]+")+)\s*\)/g)]
  .map((m) => [...m[1].matchAll(/"([^"]+)"/g)].map((x) => x[1]).join("/"))
  .filter((p) => !p.startsWith(".."));

const missing = wanted.filter((p) => !inside.has(p));
console.log(`Arquivos usados pelo main.js: ${wanted.join(", ")}`);
if (missing.length) {
  console.error(`Faltando no instalador: ${missing.join(", ")}`);
  process.exit(1);
}
// A tela de atualização vai fora do app.asar, em resources/atualizador.
const atualizador = path.join(root, "dist", "win-unpacked", "resources", "atualizador", "PulsarAtualizador.exe");
if (!fs.existsSync(atualizador)) {
  console.error("Faltando no instalador: resources/atualizador/PulsarAtualizador.exe");
  process.exit(1);
}
// A versão anterior do mod (aba Versões) vai em resources/anterior.
const anterior = path.join(root, "dist", "win-unpacked", "resources", "anterior");
const jars = fs.existsSync(anterior) ? fs.readdirSync(anterior).filter((f) => /^pulsar-client-.+\.jar$/.test(f)) : [];
if (jars.length !== 1) {
  console.error(`resources/anterior deveria ter 1 jar do Pulsar e tem ${jars.length}: ${jars.join(", ")}`);
  process.exit(1);
}
console.log(`Versão anterior no instalador: ${jars[0]}`);
// O mod da 26.2 (Fabric) vai em resources/mods, junto com o da 1.8.9.
const mods = path.join(root, "dist", "win-unpacked", "resources", "mods");
const jar26 = fs.existsSync(mods) ? fs.readdirSync(mods).filter((f) => /^pulsar-26\.2-.+\.jar$/.test(f)) : [];
if (jar26.length !== 1) {
  console.error(`resources/mods deveria ter 1 jar do Pulsar 26.2 e tem ${jar26.length}: ${jar26.join(", ")}`);
  process.exit(1);
}
console.log(`Mod da 26.2 no instalador: ${jar26[0]}`);
console.log("Todos os arquivos estão no instalador.");
