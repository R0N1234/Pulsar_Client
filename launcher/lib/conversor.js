// Converte um pacote de texturas da 1.8 para o Minecraft 26.2 (formato de recursos 88, lido do version.json
// do jar da 26.2). Gera uma cópia nova; o pacote original nunca é alterado.
//
// O que é convertido:
// - blocos e itens (pastas blocks/items viraram block/item e muitos nomes mudaram: conversor-nomes.js);
// - ícones da HUD (gui/icons.png: corações, armadura, fome, ar, mira, barra de XP) e a barra de itens e os botões
//   (gui/widgets.png), recortados nos arquivos separados que a 26.2 usa em gui/sprites;
// - fundos de inventário, baú, bancada, fornalha, ejetor e funil (mesmo desenho nas duas versões);
// - armaduras no corpo (models/armor -> entity/equipment), brilho de encantamento, sol, fases da lua,
//   partícula de crítico, relógio e bússola (tiras da 1.8 viram um arquivo por quadro);
// - qualquer outra textura cujo caminho existe igual na 26.2 (lista em texturas-26.2.txt), menos as que mudaram de
//   desenho (baús, camas, placas, painéis de outros blocos).
// O que fica de fora e entra no relatório: OptiFine/MCPatcher (CTM, CIT, céu), modelos 3D, sons, idiomas e
// fontes unicode. Texturas que não existem mais na 26.2 também ficam de fora.
const fs = require("fs");
const path = require("path");
const AdmZip = require("adm-zip");
const { PNG } = require("pngjs");
const { BLOCOS, ITENS } = require("./conversor-nomes");

const FORMATO_26_2 = 88;
const T = "assets/minecraft/textures/";
const EXISTENTES = new Set(
  fs.readFileSync(path.join(__dirname, "texturas-26.2.txt"), "utf8").split(/\r?\n/).filter((l) => l && !l.startsWith("#"))
);
const GUI_IGUAIS = ["inventory", "generic_54", "crafting_table", "furnace", "dispenser", "hopper"].map((n) => `gui/container/${n}.png`);
const DESENHO_MUDOU = /^(entity\/chest\/|entity\/bed\/|entity\/signs?\b|entity\/banner|entity\/shield|gui\/)/;

// Recortes de gui/icons.png da 1.8 (x, y, largura, altura numa imagem de 256 px) -> sprite da 26.2.
const ICONES = [
  ["hud/crosshair", 0, 0, 15, 15],
  ["hud/heart/container", 16, 0, 9, 9], ["hud/heart/container_blinking", 25, 0, 9, 9],
  ["hud/heart/full", 52, 0, 9, 9], ["hud/heart/half", 61, 0, 9, 9],
  ["hud/heart/full_blinking", 70, 0, 9, 9], ["hud/heart/half_blinking", 79, 0, 9, 9],
  ["hud/heart/poisoned_full", 88, 0, 9, 9], ["hud/heart/poisoned_half", 97, 0, 9, 9],
  ["hud/heart/poisoned_full_blinking", 106, 0, 9, 9], ["hud/heart/poisoned_half_blinking", 115, 0, 9, 9],
  ["hud/heart/withered_full", 124, 0, 9, 9], ["hud/heart/withered_half", 133, 0, 9, 9],
  ["hud/heart/withered_full_blinking", 142, 0, 9, 9], ["hud/heart/withered_half_blinking", 151, 0, 9, 9],
  ["hud/heart/absorbing_full", 160, 0, 9, 9], ["hud/heart/absorbing_half", 169, 0, 9, 9],
  ["hud/heart/container_hardcore", 16, 45, 9, 9], ["hud/heart/container_hardcore_blinking", 25, 45, 9, 9],
  ["hud/heart/hardcore_full", 52, 45, 9, 9], ["hud/heart/hardcore_half", 61, 45, 9, 9],
  ["hud/heart/hardcore_full_blinking", 70, 45, 9, 9], ["hud/heart/hardcore_half_blinking", 79, 45, 9, 9],
  ["hud/heart/vehicle_container", 52, 9, 9, 9], ["hud/heart/vehicle_full", 88, 9, 9, 9], ["hud/heart/vehicle_half", 97, 9, 9, 9],
  ["hud/armor_empty", 16, 9, 9, 9], ["hud/armor_half", 25, 9, 9, 9], ["hud/armor_full", 34, 9, 9, 9],
  ["hud/air", 16, 18, 9, 9], ["hud/air_bursting", 25, 18, 9, 9],
  ["hud/food_empty", 16, 27, 9, 9], ["hud/food_full", 52, 27, 9, 9], ["hud/food_half", 61, 27, 9, 9],
  ["hud/food_empty_hunger", 133, 27, 9, 9], ["hud/food_full_hunger", 88, 27, 9, 9], ["hud/food_half_hunger", 97, 27, 9, 9],
  ["hud/experience_bar_background", 0, 64, 182, 5], ["hud/experience_bar_progress", 0, 69, 182, 5],
];
// gui/widgets.png da 1.8: barra de itens, seleção e botões. A seleção da 26.2 tem 24x23 (a da 1.8, 24x24).
const WIDGETS = [
  ["hud/hotbar", 0, 0, 182, 22], ["hud/hotbar_selection", 0, 22, 24, 23],
  ["widget/button_disabled", 0, 46, 200, 20], ["widget/button", 0, 66, 200, 20], ["widget/button_highlighted", 0, 86, 200, 20],
];
// moon_phases.png da 1.8: 4 colunas x 2 linhas, na ordem das fases.
const LUAS = ["full_moon", "waning_gibbous", "third_quarter", "waning_crescent", "new_moon", "waxing_crescent", "first_quarter", "waxing_gibbous"];

function recortar(png, x, y, w, h) {
  const out = new PNG({ width: w, height: h });
  PNG.bitblt(png, out, x, y, w, h, 0, 0);
  return PNG.sync.write(out);
}

/** Recorta pedaços de uma imagem desenhada para "base" px (256 para icons/widgets), na escala do pacote. */
function recortes(buffer, base, lista, prefixo, saida, rel) {
  let png;
  try {
    png = PNG.sync.read(buffer);
  } catch (e) {
    rel.ignorados.push(`${prefixo}: imagem ilegível (${e.message})`);
    return;
  }
  const s = png.width / base;
  for (const [nome, x, y, w, h] of lista) {
    const [X, Y, W, H] = [x, y, w, h].map((v) => Math.round(v * s));
    if (X + W > png.width || Y + H > png.height || W < 1 || H < 1) continue;
    saida(`${T}gui/sprites/${nome}.png`, recortar(png, X, Y, W, H));
    rel.recortados++;
  }
}

/** Descobre a pasta do pacote dentro do zip (alguns pacotes vêm com uma pasta a mais por fora). */
function raizDoPacote(zip) {
  const metas = zip.getEntries().map((e) => e.entryName).filter((n) => /(^|\/)pack\.mcmeta$/.test(n));
  if (!metas.length) return null;
  metas.sort((a, b) => a.length - b.length);
  return metas[0].slice(0, -"pack.mcmeta".length);
}

/** Destino na 26.2 de uma textura da 1.8 (relativo a textures/), ou null. */
function destino(rel18) {
  let m = rel18.match(/^blocks\/(.+)\.png$/);
  if (m) {
    const n = BLOCOS[m[1]] || m[1];
    return EXISTENTES.has(`block/${n}.png`) ? `block/${n}.png` : null;
  }
  m = rel18.match(/^items\/(.+)\.png$/);
  if (m) {
    const n = m[1] in ITENS ? ITENS[m[1]] : m[1];
    return n && EXISTENTES.has(`item/${n}.png`) ? `item/${n}.png` : null;
  }
  m = rel18.match(/^models\/armor\/(leather|chainmail|iron|gold|diamond)_layer_([12])(_overlay)?\.png$/);
  if (m) return `entity/equipment/${m[2] === "1" ? "humanoid" : "humanoid_leggings"}/${m[1]}${m[3] || ""}.png`;
  if (rel18 === "misc/enchanted_item_glint.png") return "misc/enchanted_glint_item.png";
  if (rel18 === "environment/sun.png") return "environment/celestial/sun.png";
  if (DESENHO_MUDOU.test(rel18)) return GUI_IGUAIS.includes(rel18) ? rel18 : null;
  if (/^font\/unicode_page/.test(rel18)) return null;
  return EXISTENTES.has(rel18) ? rel18 : null;
}

function descricao(meta) {
  try {
    const d = JSON.parse(meta.replace(/^﻿/, "")).pack.description;
    return typeof d === "string" ? d : JSON.stringify(d);
  } catch {
    return "";
  }
}

/** Formato do pack.mcmeta (1 = 1.8), ou null se não der para ler. */
function formatoDoPacote(arquivoZip) {
  try {
    const zip = new AdmZip(arquivoZip);
    const raiz = raizDoPacote(zip);
    if (raiz === null) return null;
    const j = JSON.parse(zip.readAsText(raiz + "pack.mcmeta").replace(/^﻿/, ""));
    return j.pack && typeof j.pack.pack_format === "number" ? j.pack.pack_format : null;
  } catch {
    return null;
  }
}

/**
 * Converte o zip de um pacote da 1.8 e grava em "saidaZip". Devolve o relatório:
 * { copiados, renomeados, recortados, ignorados: [texto], foraDoFormato: {optifine, modelos, sons, idiomas, unicode} }.
 */
function converter(entradaZip, saidaZip) {
  const zip = new AdmZip(entradaZip);
  const raiz = raizDoPacote(zip);
  if (raiz === null) throw new Error("o arquivo não tem pack.mcmeta (não é um pacote de texturas)");
  const out = new AdmZip();
  const escritos = new Set();
  const rel = { copiados: 0, renomeados: 0, recortados: 0, ignorados: [], foraDoFormato: { optifine: 0, modelos: 0, sons: 0, idiomas: 0, unicode: 0 } };
  const gravar = (caminho, dados) => {
    if (escritos.has(caminho)) return;
    escritos.add(caminho);
    out.addFile(caminho, dados);
  };
  const entradas = new Map();
  for (const e of zip.getEntries()) if (!e.isDirectory && e.entryName.startsWith(raiz)) entradas.set(e.entryName.slice(raiz.length), e);

  for (const [nome, e] of entradas) {
    if (nome === "pack.png") {
      gravar("pack.png", e.getData());
      continue;
    }
    if (/^assets\/minecraft\/(mcpatcher|optifine)\//.test(nome)) { rel.foraDoFormato.optifine++; continue; }
    if (/^assets\/minecraft\/(models|blockstates)\//.test(nome)) { rel.foraDoFormato.modelos++; continue; }
    if (/^assets\/minecraft\/(sounds\/|sounds\.json)/.test(nome)) { rel.foraDoFormato.sons++; continue; }
    if (/^assets\/minecraft\/(lang|texts)\//.test(nome)) { rel.foraDoFormato.idiomas++; continue; }
    if (!nome.startsWith(T) || !nome.endsWith(".png")) continue;
    const r18 = nome.slice(T.length);
    if (/^font\/unicode_page/.test(r18)) { rel.foraDoFormato.unicode++; continue; }

    if (r18 === "gui/icons.png") { recortes(e.getData(), 256, ICONES, r18, gravar, rel); continue; }
    if (r18 === "gui/widgets.png") { recortes(e.getData(), 256, WIDGETS, r18, gravar, rel); continue; }
    if (r18 === "environment/moon_phases.png") {
      try {
        const png = PNG.sync.read(e.getData());
        const w = png.width / 4, h = png.height / 2;
        LUAS.forEach((fase, i) => gravar(`${T}environment/celestial/moon/${fase}.png`, recortar(png, (i % 4) * w, Math.floor(i / 4) * h, w, h)));
        rel.recortados += LUAS.length;
      } catch (err) {
        rel.ignorados.push(`${r18}: ${err.message}`);
      }
      continue;
    }
    if (r18 === "particle/particles.png") {
      // Crítico na 1.8 = índice 65 da grade de 16x16 quadros de 8 px (coluna 1, linha 4).
      try {
        const png = PNG.sync.read(e.getData());
        const q = png.width / 16;
        const crit = recortar(png, 1 * q, 4 * q, q, q);
        gravar(`${T}particle/critical_hit.png`, crit);
        gravar(`${T}particle/enchanted_hit.png`, crit);
        rel.recortados += 2;
      } catch (err) {
        rel.ignorados.push(`${r18}: ${err.message}`);
      }
      continue;
    }
    if (r18 === "items/clock.png" || r18 === "items/compass.png") {
      // Na 1.8 é uma tira com todos os quadros; na 26.2, um arquivo por quadro (clock_00 a clock_63, compass_00 a compass_31).
      const base = r18 === "items/clock.png" ? "clock" : "compass";
      try {
        const png = PNG.sync.read(e.getData());
        const n = Math.floor(png.height / png.width);
        for (let i = 0; ; i++) {
          const alvo = `item/${base}_${String(i).padStart(2, "0")}.png`;
          if (!EXISTENTES.has(alvo)) break;
          gravar(T + alvo, recortar(png, 0, (Math.round((i * n) / (base === "clock" ? 64 : 32)) % n) * png.width, png.width, png.width));
          rel.recortados++;
        }
      } catch (err) {
        rel.ignorados.push(`${r18}: ${err.message}`);
      }
      continue;
    }

    const alvo = destino(r18);
    if (!alvo) {
      rel.ignorados.push(r18);
      continue;
    }
    gravar(T + alvo, e.getData());
    if (alvo === "misc/enchanted_glint_item.png") gravar(T + "misc/enchanted_glint_armor.png", e.getData());
    if (alvo === r18) rel.copiados++;
    else rel.renomeados++;
    const meta = entradas.get(nome + ".mcmeta");
    if (meta) gravar(T + alvo + ".mcmeta", meta.getData());
  }

  const desc = descricao(entradas.has("pack.mcmeta") ? entradas.get("pack.mcmeta").getData().toString("utf8") : "");
  const mcmeta = { pack: { description: `${desc}${desc ? " " : ""}§7(convertido para 26.2 pelo Pulsar)`, min_format: FORMATO_26_2, max_format: FORMATO_26_2 } };
  gravar("pack.mcmeta", Buffer.from(JSON.stringify(mcmeta, null, 2)));
  fs.mkdirSync(path.dirname(saidaZip), { recursive: true });
  out.writeZip(saidaZip + ".part");
  fs.renameSync(saidaZip + ".part", saidaZip);
  return rel;
}

module.exports = { converter, formatoDoPacote, destino, FORMATO_26_2, ICONES, WIDGETS };
