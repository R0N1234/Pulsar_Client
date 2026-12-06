// Nomes das texturas do Minecraft 1.8 (pasta textures/blocks e textures/items) para os da 26.2 (block e item).
// Desde a 1.13 os nomes mudaram ("wool_colored_red" virou "red_wool"). O que não está aqui e tem o mesmo nome
// nas duas versões é copiado direto; test/conversor.js confere que todo destino desta lista existe no jar da 26.2.
const CORES = ["white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "silver", "cyan", "purple", "blue", "brown", "green", "red", "black"];
const cor = (c) => (c === "silver" ? "light_gray" : c);
const MADEIRAS = { oak: "oak", spruce: "spruce", birch: "birch", jungle: "jungle", acacia: "acacia", big_oak: "dark_oak", roofed_oak: "dark_oak", wood: "oak" };

const BLOCOS = {
  anvil_base: "anvil", anvil_top_damaged_0: "anvil_top", anvil_top_damaged_1: "chipped_anvil_top", anvil_top_damaged_2: "damaged_anvil_top",
  brick: "bricks", cobblestone_mossy: "mossy_cobblestone", command_block: "command_block_side", comparator_off: "comparator",
  deadbush: "dead_bush", dirt_podzol_side: "podzol_side", dirt_podzol_top: "podzol_top", dispenser_front_horizontal: "dispenser_front",
  dropper_front_horizontal: "dropper_front", dropper_top_vertical: "dropper_front_vertical", end_bricks: "end_stone_bricks",
  endframe_eye: "end_portal_frame_eye", endframe_side: "end_portal_frame_side", endframe_top: "end_portal_frame_top",
  farmland_dry: "farmland", farmland_wet: "farmland_moist", fire_layer_0: "fire_0", fire_layer_1: "fire_1",
  flower_allium: "allium", flower_blue_orchid: "blue_orchid", flower_dandelion: "dandelion", flower_houstonia: "azure_bluet",
  flower_oxeye_daisy: "oxeye_daisy", flower_rose: "poppy", flower_tulip_orange: "orange_tulip", flower_tulip_pink: "pink_tulip",
  flower_tulip_red: "red_tulip", flower_tulip_white: "white_tulip", flower_pot: "flower_pot", furnace_front_off: "furnace_front",
  double_plant_fern_bottom: "large_fern_bottom", double_plant_fern_top: "large_fern_top", double_plant_grass_bottom: "tall_grass_bottom",
  double_plant_grass_top: "tall_grass_top", double_plant_paeonia_bottom: "peony_bottom", double_plant_paeonia_top: "peony_top",
  double_plant_rose_bottom: "rose_bush_bottom", double_plant_rose_top: "rose_bush_top", double_plant_sunflower_back: "sunflower_back",
  double_plant_sunflower_bottom: "sunflower_bottom", double_plant_sunflower_front: "sunflower_front", double_plant_sunflower_top: "sunflower_top",
  double_plant_syringa_bottom: "lilac_bottom", double_plant_syringa_top: "lilac_top",
  grass_path_side: "dirt_path_side", grass_path_top: "dirt_path_top", grass_side: "grass_block_side", grass_side_overlay: "grass_block_side_overlay",
  grass_side_snowed: "grass_block_snow", grass_top: "grass_block_top", tallgrass: "short_grass", hardened_clay: "terracotta",
  ice_packed: "packed_ice", itemframe_background: "item_frame", mob_spawner: "spawner",
  mushroom_block_skin_brown: "brown_mushroom_block", mushroom_block_skin_red: "red_mushroom_block", mushroom_block_skin_stem: "mushroom_stem",
  mushroom_block_inside: "mushroom_block_inside", mushroom_brown: "brown_mushroom", mushroom_red: "red_mushroom",
  melon_stem_connected: "attached_melon_stem", melon_stem_disconnected: "melon_stem", pumpkin_stem_connected: "attached_pumpkin_stem",
  pumpkin_stem_disconnected: "pumpkin_stem", pumpkin_face_off: "carved_pumpkin", pumpkin_face_on: "jack_o_lantern",
  nether_brick: "nether_bricks", noteblock: "note_block", piston_top_normal: "piston_top", piston_top_sticky: "piston_top_sticky",
  portal: "nether_portal", prismarine_dark: "dark_prismarine", prismarine_rough: "prismarine", prismarine_bricks: "prismarine_bricks",
  purpur_pillar: "purpur_pillar_side", quartz_block_chiseled: "chiseled_quartz_block", quartz_block_chiseled_top: "chiseled_quartz_block_top",
  quartz_block_lines: "quartz_pillar_side", quartz_block_lines_top: "quartz_pillar_top", quartz_ore: "nether_quartz_ore",
  rail_activator: "activator_rail", rail_activator_powered: "activator_rail_on", rail_detector: "detector_rail",
  rail_detector_powered: "detector_rail_on", rail_golden: "powered_rail", rail_golden_powered: "powered_rail_on", rail_normal: "rail",
  rail_normal_turned: "rail_corner", red_sandstone_carved: "chiseled_red_sandstone", red_sandstone_normal: "red_sandstone",
  red_sandstone_smooth: "cut_red_sandstone", redstone_dust_cross: "redstone_dust_dot", redstone_dust_line: "redstone_dust_line0",
  redstone_dust_line_end: "redstone_dust_line1", redstone_lamp_off: "redstone_lamp", redstone_torch_on: "redstone_torch",
  reeds: "sugar_cane", repeater_off: "repeater", sandstone_carved: "chiseled_sandstone", sandstone_normal: "sandstone",
  sandstone_smooth: "cut_sandstone", slime: "slime_block", sponge_wet: "wet_sponge", stone_andesite: "andesite",
  stone_andesite_smooth: "polished_andesite", stone_diorite: "diorite", stone_diorite_smooth: "polished_diorite", stone_granite: "granite",
  stone_granite_smooth: "polished_granite", stone_slab_side: "smooth_stone_slab_side", stone_slab_top: "smooth_stone",
  stonebrick: "stone_bricks", stonebrick_carved: "chiseled_stone_bricks", stonebrick_cracked: "cracked_stone_bricks",
  stonebrick_mossy: "mossy_stone_bricks", torch_on: "torch", trapdoor: "oak_trapdoor", trip_wire: "tripwire",
  trip_wire_source: "tripwire_hook", water_still: "water_still", water_flow: "water_flow", lava_still: "lava_still", lava_flow: "lava_flow",
  waterlily: "lily_pad", web: "cobweb", quartz_block_side: "quartz_block_side", quartz_block_top: "quartz_block_top",
  quartz_block_bottom: "quartz_block_bottom", glass_pane_top: "glass_pane_top", hay_block_side: "hay_block_side", hay_block_top: "hay_block_top",
  netherrack: "netherrack", log_big_oak_top: "dark_oak_log_top", sapling_roofed_oak: "dark_oak_sapling", door_iron_lower: "iron_door_bottom",
  door_iron_upper: "iron_door_top", door_wood_lower: "oak_door_bottom", door_wood_upper: "oak_door_top", piston_inner: "piston_inner",
  enchanting_table_bottom: "enchanting_table_bottom", destroy_stage_0: "destroy_stage_0",
};
for (const c of CORES) {
  BLOCOS[`wool_colored_${c}`] = `${cor(c)}_wool`;
  BLOCOS[`hardened_clay_stained_${c}`] = `${cor(c)}_terracotta`;
  BLOCOS[`glass_${c}`] = `${cor(c)}_stained_glass`;
  BLOCOS[`glass_pane_top_${c}`] = `${cor(c)}_stained_glass_pane_top`;
}
for (const [v, n] of Object.entries(MADEIRAS)) {
  if (v === "wood" || v === "roofed_oak") continue;
  BLOCOS[`log_${v}`] = `${n}_log`;
  BLOCOS[`log_${v}_top`] = `${n}_log_top`;
  BLOCOS[`planks_${v}`] = `${n}_planks`;
  BLOCOS[`leaves_${v}`] = `${n}_leaves`;
  BLOCOS[`sapling_${v}`] = `${n}_sapling`;
  BLOCOS[`door_${v}_lower`] = `${n}_door_bottom`;
  BLOCOS[`door_${v}_upper`] = `${n}_door_top`;
}
for (let i = 0; i <= 7; i++) BLOCOS[`wheat_stage_${i}`] = `wheat_stage${i}`;
for (let i = 0; i <= 3; i++) {
  BLOCOS[`carrots_stage_${i}`] = `carrots_stage${i}`;
  BLOCOS[`potatoes_stage_${i}`] = `potatoes_stage${i}`;
  BLOCOS[`beetroots_stage_${i}`] = `beetroots_stage${i}`;
}
for (let i = 0; i <= 2; i++) {
  BLOCOS[`cocoa_stage_${i}`] = `cocoa_stage${i}`;
  BLOCOS[`nether_wart_stage_${i}`] = `nether_wart_stage${i}`;
}

const ITENS = {
  apple_golden: "golden_apple", banner_base: null, bed: null, beef_cooked: "cooked_beef", beef_raw: "beef", boat: "oak_boat",
  book_enchanted: "enchanted_book", book_normal: "book", book_writable: "writable_book", book_written: "written_book",
  bow_standby: "bow", bucket_empty: "bucket", bucket_lava: "lava_bucket", bucket_milk: "milk_bucket", bucket_water: "water_bucket",
  carrot_golden: "golden_carrot", chicken_cooked: "cooked_chicken", chicken_raw: "chicken", clock: "clock_00", compass: "compass_00",
  door_acacia: "acacia_door", door_birch: "birch_door", door_dark_oak: "dark_oak_door", door_iron: "iron_door", door_jungle: "jungle_door",
  door_spruce: "spruce_door", door_wood: "oak_door", fireball: "fire_charge", fireworks: "firework_rocket", fireworks_charge: "firework_star",
  fireworks_charge_overlay: "firework_star_overlay", fish_clownfish_raw: "tropical_fish", fish_cod_cooked: "cooked_cod", fish_cod_raw: "cod",
  fish_pufferfish_raw: "pufferfish", fish_salmon_cooked: "cooked_salmon", fish_salmon_raw: "salmon", fishing_rod_uncast: "fishing_rod",
  fishing_rod_cast: "fishing_rod_cast", gold_axe: "golden_axe", gold_boots: "golden_boots", gold_chestplate: "golden_chestplate",
  gold_helmet: "golden_helmet", gold_hoe: "golden_hoe", gold_horse_armor: "golden_horse_armor", gold_leggings: "golden_leggings",
  gold_pickaxe: "golden_pickaxe", gold_shovel: "golden_shovel", gold_sword: "golden_sword", map_empty: "map", map_filled: "filled_map",
  melon: "melon_slice", melon_speckled: "glistering_melon_slice", minecart_chest: "chest_minecart", minecart_command_block: "command_block_minecart",
  minecart_furnace: "furnace_minecart", minecart_hopper: "hopper_minecart", minecart_normal: "minecart", minecart_tnt: "tnt_minecart",
  mutton_cooked: "cooked_mutton", mutton_raw: "mutton", netherbrick: "nether_brick", porkchop_cooked: "cooked_porkchop", porkchop_raw: "porkchop",
  potato_baked: "baked_potato", potato_poisonous: "poisonous_potato", potion_bottle_drinkable: "potion", potion_bottle_empty: "glass_bottle",
  potion_bottle_splash: "splash_potion", potion_overlay: "potion_overlay", rabbit_cooked: "cooked_rabbit", rabbit_raw: "rabbit",
  redstone_dust: "redstone", reeds: "sugar_cane", seeds_melon: "melon_seeds", seeds_pumpkin: "pumpkin_seeds", seeds_wheat: "wheat_seeds",
  sign: "oak_sign", slimeball: "slime_ball", spider_eye_fermented: "fermented_spider_eye", wood_axe: "wooden_axe", wood_hoe: "wooden_hoe",
  wood_pickaxe: "wooden_pickaxe", wood_shovel: "wooden_shovel", wood_sword: "wooden_sword", wooden_armorstand: "armor_stand",
  empty_armor_slot_boots: null, empty_armor_slot_chestplate: null, empty_armor_slot_helmet: null, empty_armor_slot_leggings: null,
  dye_powder_black: "ink_sac", dye_powder_blue: "lapis_lazuli", dye_powder_brown: "cocoa_beans", dye_powder_white: "bone_meal",
  ender_pearl: "ender_pearl", ender_eye: "ender_eye", quiver: null, spawn_egg: null, spawn_egg_overlay: null,
  record_11: "music_disc_11", record_13: "music_disc_13", record_blocks: "music_disc_blocks", record_cat: "music_disc_cat",
  record_chirp: "music_disc_chirp", record_far: "music_disc_far", record_mall: "music_disc_mall", record_mellohi: "music_disc_mellohi",
  record_stal: "music_disc_stal", record_strad: "music_disc_strad", record_wait: "music_disc_wait", record_ward: "music_disc_ward",
  skull_creeper: null, skull_skeleton: null, skull_steve: null, skull_wither: null, skull_zombie: null,
};
for (const c of ["cyan", "gray", "light_blue", "lime", "magenta", "orange", "pink", "purple", "silver", "red", "green", "yellow"]) ITENS[`dye_powder_${c}`] = `${cor(c)}_dye`;

module.exports = { BLOCOS, ITENS };
