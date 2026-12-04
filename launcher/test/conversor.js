// Confere o conversor de texturas 1.8 -> 26.2 sem o jogo: todo nome da tabela existe na 26.2 e um pacote
// de mentira (feito aqui) sai com os arquivos e o pack.mcmeta certos. Uso: node test/conversor.js
const fs = require("fs");
const os = require("os");
const path = require("path");
const AdmZip = require("adm-zip");
const { PNG } = require("pngjs");
const { BLOCOS, ITENS } = require("../lib/conversor-nomes");
const { converter, FORMATO_26_2 } = require("../lib/conversor");

const existe = new Set(fs.readFileSync(path.join(__dirname, "..", "lib", "texturas-26.2.txt"), "utf8").split(/\r?\n/));
const falhas = [];
for (const [a, b] of Object.entries(BLOCOS)) if (b && !existe.has(`block/${b}.png`)) falhas.push(`blocks/${a} -> block/${b}`);
for (const [a, b] of Object.entries(ITENS)) if (b && !existe.has(`item/${b}.png`)) falhas.push(`items/${a} -> item/${b}`);

const png = (w, h, cor) => {
  const p = new PNG({ width: w, height: h });
  for (let i = 0; i < w * h; i++) p.data.writeUInt32BE(cor(i % w, Math.floor(i / w)), i * 4);
  return PNG.sync.write(p);
};
const dir = fs.mkdtempSync(path.join(os.tmpdir(), "conversor-"));
const zip = new AdmZip();
zip.addFile("Pacote/pack.mcmeta", Buffer.from(JSON.stringify({ pack: { pack_format: 1, description: "Teste" } })));
const T = "Pacote/assets/minecraft/textures/";
zip.addFile(T + "blocks/wool_colored_red.png", png(16, 16, () => 0xff0000ff));
zip.addFile(T + "items/diamond_sword.png", png(16, 16, () => 0x00ffffff));
zip.addFile(T + "items/gold_sword.png", png(16, 16, () => 0xffff00ff));
zip.addFile(T + "models/armor/diamond_layer_2.png", png(64, 32, () => 0x0000ffff));
// icons.png em 32x (512 px): o coração cheio (52,0) pintado de verde para conferir o recorte.
zip.addFile(T + "gui/icons.png", png(512, 512, (x, y) => (x >= 104 && x < 122 && y < 18 ? 0x00ff00ff : 0x00000000)));
zip.addFile(T + "gui/widgets.png", png(256, 256, () => 0x808080ff));
zip.addFile(T + "gui/container/beacon.png", png(256, 256, () => 0x808080ff));
zip.addFile("Pacote/assets/minecraft/mcpatcher/ctm/x.png", png(16, 16, () => 0));
const entrada = path.join(dir, "teste.zip");
zip.writeZip(entrada);
const saida = path.join(dir, "teste [26.2].zip");
const r = converter(entrada, saida);
const out = new AdmZip(saida);
const tem = (n) => !!out.getEntry(n);
const S = "assets/minecraft/textures/";
for (const n of ["block/red_wool.png", "item/diamond_sword.png", "item/golden_sword.png", "entity/equipment/humanoid_leggings/diamond.png",
  "gui/sprites/hud/heart/full.png", "gui/sprites/hud/hotbar.png", "gui/sprites/widget/button.png"]) if (!tem(S + n)) falhas.push(`faltou ${n}`);
if (tem(S + "gui/container/beacon.png")) falhas.push("copiou o beacon.png, que mudou de desenho");
const coracao = PNG.sync.read(out.readFile(S + "gui/sprites/hud/heart/full.png"));
if (coracao.width !== 18 || coracao.data.readUInt32BE(0) !== 0x00ff00ff) falhas.push(`coração recortado errado (${coracao.width} px)`);
const meta = JSON.parse(out.readAsText("pack.mcmeta"));
if (meta.pack.min_format !== FORMATO_26_2 || meta.pack.max_format !== FORMATO_26_2) falhas.push("pack.mcmeta sem o formato da 26.2");
if (r.foraDoFormato.optifine !== 1) falhas.push("não contou o arquivo do MCPatcher");
fs.rmSync(dir, { recursive: true, force: true });

if (falhas.length) {
  console.error("FALHOU:\n" + falhas.join("\n"));
  process.exit(1);
}
console.log(`OK: ${Object.keys(BLOCOS).length} blocos e ${Object.keys(ITENS).length} itens na tabela, pacote de teste convertido (${r.recortados} recortes)`);
