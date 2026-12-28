/* Items custom Cantale + clefs de caisse — lore repris de CustomItemManager / CantalameManager / CrateManager. */
(function (global) {
  const PACK = "assets/pack/item/";

  function uses(tier) {
    if (String(tier).includes("NETHERITE")) return 4000;
    if (String(tier).includes("DIAMOND")) return 2000;
    return 1000;
  }
  function eff(tier) {
    if (String(tier).includes("NETHERITE")) return "Efficacité X";
    if (String(tier).includes("DIAMOND")) return "Efficacité VII";
    return "Efficacité V";
  }

  const CUSTOM = {};

  function add(id, spec) { CUSTOM[id] = spec; }

  const pick = [
    ["PICKANTAXE_IRON_1X1", "Pickantaxe Fer 1x1", "IRON_PICKAXE", 1, "pickantaxe_iron.png", 1001],
    ["PICKANTAXE_IRON_3X3", "Pickantaxe Fer 3x3", "IRON_PICKAXE", 3, "pickantaxe_iron.png", 1002],
    ["PICKANTAXE_IRON_5X5", "Pickantaxe Fer 5x5", "IRON_PICKAXE", 5, "pickantaxe_iron.png", 1003],
    ["PICKANTAXE_IRON_7X7", "Pickantaxe Fer 7x7", "IRON_PICKAXE", 7, "pickantaxe_iron.png", 1004],
    ["PICKANTAXE_DIAMOND_1X1", "Pickantaxe Diamant 1x1", "DIAMOND_PICKAXE", 1, "pickantaxe_diamond.png", 1011],
    ["PICKANTAXE_DIAMOND_3X3", "Pickantaxe Diamant 3x3", "DIAMOND_PICKAXE", 3, "pickantaxe_diamond.png", 1012],
    ["PICKANTAXE_DIAMOND_5X5", "Pickantaxe Diamant 5x5", "DIAMOND_PICKAXE", 5, "pickantaxe_diamond.png", 1013],
    ["PICKANTAXE_DIAMOND_7X7", "Pickantaxe Diamant 7x7", "DIAMOND_PICKAXE", 7, "pickantaxe_diamond.png", 1014],
    ["PICKANTAXE_NETHERITE_1X1", "Pickantaxe Netherite 1x1", "NETHERITE_PICKAXE", 1, "pickantaxe_netherite.png", 1021],
    ["PICKANTAXE_NETHERITE_3X3", "Pickantaxe Netherite 3x3", "NETHERITE_PICKAXE", 3, "pickantaxe_netherite.png", 1022],
    ["PICKANTAXE_NETHERITE_5X5", "Pickantaxe Netherite 5x5", "NETHERITE_PICKAXE", 5, "pickantaxe_netherite.png", 1023],
    ["PICKANTAXE_NETHERITE_7X7", "Pickantaxe Netherite 7x7", "NETHERITE_PICKAXE", 7, "pickantaxe_netherite.png", 1024],
  ];
  pick.forEach(([id, name, mat, r, tex, cmd]) => {
    add(id, {
      id, name: "§6" + name, material: mat, texture: PACK + tex, cmd, custom: true, s1: true,
      lore: ["", "§7Item custom Cantale", "§bZone de minage : " + r + "x" + r,
        "§7Utilisations restantes : §e" + uses(id),
        "§71 coup = 1 utilisation, quelle que soit la zone",
        "§7" + eff(id),
        "§8Enchantements fixes — enclume et meule bloquées",
        "§cNon-craftable"],
    });
  });

  [["CANTAXE_IRON", "Cantaxe Fer", "IRON_AXE", "cantaxe_iron.png", 2001],
   ["CANTAXE_DIAMOND", "Cantaxe Diamant", "DIAMOND_AXE", "cantaxe_diamond.png", 2002],
   ["CANTAXE_NETHERITE", "Cantaxe Netherite", "NETHERITE_AXE", "cantaxe_netherite.png", 2003]
  ].forEach(([id, name, mat, tex, cmd]) => {
    add(id, {
      id, name: "§6" + name, material: mat, texture: PACK + tex, cmd, custom: true, s1: true,
      lore: ["", "§7Item custom Cantale", "§bOne-shot tous les arbres",
        "§7Utilisations restantes : §e" + uses(id),
        "§71 arbre abattu = 1 utilisation",
        "§7" + eff(id),
        "§8Enchantements fixes — enclume et meule bloquées",
        "§cNon-craftable"],
    });
  });

  [["MULTI_CANTOOL_IRON_1X1", "Multi-Cantool Fer 1x1", "IRON_PICKAXE", "multicantool_iron.png", 3001],
   ["MULTI_CANTOOL_IRON", "Multi-Cantool Fer", "IRON_PICKAXE", "multicantool_iron.png", 3002],
   ["MULTI_CANTOOL_DIAMOND_1X1", "Multi-Cantool Diamant 1x1", "DIAMOND_PICKAXE", "multicantool_diamond.png", 3011],
   ["MULTI_CANTOOL_DIAMOND", "Multi-Cantool Diamant", "DIAMOND_PICKAXE", "multicantool_diamond.png", 3012],
   ["MULTI_CANTOOL_NETHERITE_1X1", "Multi-Cantool Netherite 1x1", "NETHERITE_PICKAXE", "multicantool_netherite.png", 3021],
   ["MULTI_CANTOOL_NETHERITE", "Multi-Cantool Netherite", "NETHERITE_PICKAXE", "multicantool_netherite.png", 3022]
  ].forEach(([id, name, mat, tex, cmd]) => {
    add(id, {
      id, name: "§6" + name, material: mat, texture: PACK + tex, cmd, custom: true, s1: true,
      lore: ["", "§7Item custom Cantale", "§bOutil multifonction",
        "§7S'adapte au bloc : Pioche + Hache + Pelle + Cisailles",
        "§7Mode 1x1 (un seul bloc)",
        "§7Utilisations restantes : §e" + uses(id),
        "§7" + eff(id),
        "§8Enchantements fixes — enclume et meule bloquées",
        "§cNon-craftable"],
    });
  });

  add("CANTALAME", {
    id: "CANTALAME", name: "§6Cantalame §7[§cDébutant§7]", material: "NETHERITE_SWORD",
    texture: PACK + "cantalame.png", cmd: 5001, custom: true, s1: true, glint: true,
    lore: ["§7Kills uniques: §e0/100", "§7Puissance: §cFaible", "§8Non enchantable à la table / enclume"],
  });

  add("VIE", {
    id: "VIE", name: "§6Vie", material: "TOTEM_OF_UNDYING", texture: PACK + "vie.png",
    cmd: 7001, custom: true, s1: false, deprecated: true,
    lore: ["", "§7Item custom Cantale", "§bClic-droit pour gagner 1 vie",
      "§7Item consommable — disparaît après usage", "§cNon-craftable", "§cRécompense de grade mensuelle",
      "§8Retiré du gameplay Saison 1"],
  });

  add("RUNE_FORTIFICATION", {
    id: "RUNE_FORTIFICATION", name: "§6Rune de Fortification", material: "PAPER",
    texture: PACK + "rune_fortification.png", cmd: 6001, custom: true, s1: false, deprecated: true,
    lore: ["", "§7Item custom Cantale", "§bClic-droit dans un claim de votre royaume",
      "§7Fortifie le chunk entier : seuls les membres",
      "§7de votre royaume peuvent y casser des blocks,",
      "§7et rien n'y explose (TNT, cristaux, wither…).", "",
      "§6Coût : 50 Cantox/jour par chunk fortifié",
      "§7Sneak + clic-droit pour retirer (rune récupérée)",
      "§cNon-craftable", "§8Retiré du gameplay Saison 1"],
  });

  const gardeLore = (extra) => {
    const lore = ["", "§7Item custom Cantale", "§6Armure du Garde", "§7Pièce authentique — non craftable",
      "§7Protection IX • Épines V • Solidité VII • Réparation", "",
      "§bBonus par pièce (25% du set) :", "§7  +1.5 cœurs  |  +7.5% vitesse  |  +6.25% saut",
      "§bSet complet (4 pièces) :", "§7  +6 cœurs  |  +30% vitesse  |  +25% saut"];
    if (extra) { lore.push(""); lore.push(extra); }
    return lore;
  };
  add("GARDE_HELMET", { id: "GARDE_HELMET", name: "§6Casque du Garde", material: "NETHERITE_HELMET", texture: null, cmd: 9001, custom: true, s1: true, glint: true, lore: gardeLore("§3Extras : Respiration III, Affinité aquatique") });
  add("GARDE_CHESTPLATE", { id: "GARDE_CHESTPLATE", name: "§6Plastron du Garde", material: "NETHERITE_CHESTPLATE", texture: null, cmd: 9002, custom: true, s1: true, glint: true, lore: gardeLore(null) });
  add("GARDE_LEGGINGS", { id: "GARDE_LEGGINGS", name: "§6Jambières du Garde", material: "NETHERITE_LEGGINGS", texture: null, cmd: 9003, custom: true, s1: true, glint: true, lore: gardeLore("§3Extras : Pas furtifs III") });
  add("GARDE_BOOTS", { id: "GARDE_BOOTS", name: "§6Bottes du Garde", material: "NETHERITE_BOOTS", texture: null, cmd: 9004, custom: true, s1: true, glint: true, lore: gardeLore("§3Extras : Chute amortie IV, Agilité aquatique III, Vitesse des âmes III") });

  add("STATIO_LYTRAS", {
    id: "STATIO_LYTRAS", name: "§6Statio-Lytras", material: "ELYTRA",
    texture: PACK + "statio_lytras.png", cmd: 22, custom: true, s1: false, deprecated: true,
    lore: ["§7Élytra de rang (getter conservé)", "§8Retiré du gameplay Saison 1"],
  });

  const CRATES = {
    CRATE_VOTE: { id: "CRATE_VOTE", name: "§7Cadeau du Roi", material: "PAPER", cmd: 100, custom: true, s1: true,
      lore: ["§7Un présent royal envoyé par la poste...", "", "§8Courrier royal", "§7Dépose-le dans une §fboîte aux lettres", "§7(§eTonneau §7ou §eMétier à tisser§7)", "§eClic-droit sur la boîte en le tenant"] },
    CRATE_RARE: { id: "CRATE_RARE", name: "§9Trésor Public", material: "TRIPWIRE_HOOK", cmd: 101, custom: true, s1: true,
      lore: ["§9Une clef mystérieuse ouvrant un coffre ancien.", "", "§8Clef du Trésor Public", "§7Ouvre le §fcoffre du Trésor Public", "§7au §espawn§7.", "§eClic-droit sur le coffre en la tenant"] },
    CRATE_EPIC: { id: "CRATE_EPIC", name: "§5Médaille du Tournoi", material: "SUNFLOWER", cmd: 102, custom: true, s1: true,
      lore: ["§5Trophée glorieux à consacrer sur l'autel.", "", "§8Médaille du Tournoi", "§7Consacre-la sur une §dBalise", "§7ou une §eTable d'enchantement§7.", "§eClic-droit sur l'autel en la tenant"] },
    CRATE_MYTHIC: { id: "CRATE_MYTHIC", name: "§dPièce Mythique", material: "GOLD_NUGGET", cmd: 103, custom: true, s1: true,
      lore: ["§dUne pièce légendaire à offrir à la fontaine.", "", "§8Offrande mythique", "§7§eJette-la §7dans la §efontaine", "§7du §espawn §7(eau / chaudron)", "§epour réclamer ta récompense."] },
    CRATE_LEGENDARY: { id: "CRATE_LEGENDARY", name: "§6Ticket Légendaire", material: "WRITABLE_BOOK", cmd: 104, custom: true, s1: true,
      lore: ["§6Contacte le staff sur Discord pour recevoir l'item de ton choix.", "", "§8Audience royale", "§7Clic-droit pour ouvrir ton", "§6ticket Discord §7automatiquement."] },
  };

  function allCustom() {
    return Object.assign({}, CUSTOM, CRATES);
  }

  global.CantaleItems = { CUSTOM, CRATES, allCustom };
})(window);
