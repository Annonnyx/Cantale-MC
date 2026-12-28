/* Catalogue des inventaires Paper — titres, tailles, slots et lore repris du code Java. */
(function (global) {
  const I = (mat, name, lore, extra) => Object.assign({ mat, name, lore: lore || [] }, extra || {});
  const pane = (mat) => I(mat || "BLACK_STAINED_GLASS_PANE", " ");

  function fill(size, mat) {
    const slots = {};
    for (let i = 0; i < size; i++) slots[i] = pane(mat);
    return slots;
  }

  function nav(slots, size, back, refresh) {
    if (back) slots[size - 9] = I("ARROW", "§7§l← Retour", ["§7Cliquez pour revenir"]);
    slots[size - 5] = I("BARRIER", "§c§l✕ Fermer", ["§7Cliquez pour fermer"]);
    if (refresh) slots[size - 1] = I("COMPASS", "§e§l↻ Actualiser", ["§7Cliquez pour rafraîchir"]);
  }

  function shopLore(it) {
    const lore = [""];
    const fmt = (n) => (n === Math.floor(n) ? String(n) : n.toFixed(2));
    if (it.buyEnabled) {
      lore.push("§aAchat : §6" + fmt(it.buy) + " Cantox/u");
      if (it.dailyBuyCap) lore.push("§7Achat restant aujourd'hui : §e" + it.dailyBuyCap);
    } else lore.push("§8Non achetable au shop");
    if (it.sellEnabled) {
      lore.push("§cVente : §6" + fmt(it.sell) + " Cantox/u");
      if (it.dailySellCap) lore.push("§7Vente restante aujourd'hui : §e" + it.dailySellCap);
    } else lore.push("§8Non rachetable par le shop");
    lore.push("");
    if (it.buyEnabled) lore.push("§7Clic gauche : acheter 1 §8| §7Shift+gauche : acheter 64");
    if (it.sellEnabled) lore.push("§7Clic droit : vendre 1 §8| §7Shift+droit : vendre tout");
    lore.push("§7Ou §e/sell");
    return lore;
  }

  const PERM_LABELS = [
    ["ADD_CLAIMS", "Claim"], ["REMOVE_CLAIMS", "Unclaim"], ["SET_PERMS", "Modifier les permissions"],
    ["FACCEPT", "Inviter"], ["FKICK", "Expulser"], ["BAN", "Bannir"], ["UNBAN", "Débannir"],
    ["BANK_ADD", "Déposer en banque"], ["BANK_TAKE", "Retirer de la banque"], ["CULTURES", "Fermes publiques"],
    ["FWARP", "Warps publics"], ["INFO_BANK", "Voir la banque"], ["PASDIC", "Claim renforcé"],
    ["WAR", "Guerre / diplomatie"], ["BUILD", "Poser / casser"], ["CONTAINERS", "Ouvrir les coffres"],
    ["SPAWNERS", "Spawners"], ["HOME_TP", "Homes : téléportation"], ["HOME_SET", "Homes : poser / retirer"],
    ["SHOP", "Rshop"],
  ];

  function demoMembers() {
    return [
      { name: "Apercu", rank: "Leader", online: true, leader: true },
      { name: "Camille", rank: "Officier", online: true },
      { name: "Louis", rank: "Veteran", online: false },
      { name: "Ines", rank: "Membre", online: true },
      { name: "Noe", rank: "Recrue", online: false },
    ];
  }

  const builders = {};

  builders.main = (s) => {
    const size = 54;
    const slots = fill(size);
    slots[4] = I("NETHER_STAR", "§6§lCANTALE", ["§7Saison 1", "§7Paper 26.3"]);
    slots[10] = I("EMERALD", "§eBoutique Admin", ["§7Acheter / Vendre au shop", "§7Plancher de prix garanti"]);
    slots[11] = I("SHIELD", "§eRoyaumes", ["§7Gérer votre royaume", "§7Claims, membres, banque"]);
    slots[12] = I("GOLD_NUGGET", "§eÉconomie", ["§7Balance, paiements", "§7Cantox: §6" + s.balance]);
    slots[13] = I("EMERALD", "§eAuction House", ["§7Acheter / Vendre"]);
    slots[14] = I("RED_BED", "§eHomes", ["§7Téléportation personnelle"]);
    slots[15] = I("ENDER_PEARL", "§eWarps", ["§7Téléportation publique"]);
    slots[16] = I("COMPASS", "§eMondes", ["§7Hub, Build, Ressources, Warzone", "§7/mondes"]);
    slots[20] = I("PLAYER_HEAD", "§eProfil", ["§7Votre profil complet"]);
    slots[21] = I("BOOK", "§eLeaderboards", ["§7Classements"]);
    slots[22] = I("PAPER", "§eVote", ["§7Voter pour le serveur"]);
    slots[23] = I("SKELETON_SKULL", "§eWanted", ["§7Système de primes"]);
    slots[24] = I("BOOK", "§eTrade", ["§7Échanger avec un joueur"]);
    slots[25] = I("DIAMOND_PICKAXE", "§eItems Custom", ["§7Pickantaxes, Cantaxes..."]);
    slots[29] = I("CHEST", "§eCoffres Privés", ["§7/pc /pc2 /ec"]);
    slots[30] = I("DIAMOND_SWORD", "§eModération", ["§7Outils modérateur"]);
    slots[31] = I("COMMAND_BLOCK", "§eAdmin", ["§7Panel administrateur"]);
    slots[32] = I("NETHER_STAR", "§eRanks", ["§7Grades VIP / Chèvre"]);
    slots[33] = I("REPEATER", "§ePermissions", ["§7Gérer les permissions"]);
    slots[34] = I("COMPASS", "§eWeb / Link", ["§7Lier compte Discord/Site"]);
    slots[38] = I("WRITABLE_BOOK", "§eQuêtes", ["§7Journalières, hebdo, saison", "§7Courses de royaume"]);
    slots[40] = I("ITEM_FRAME", "§eCollections", ["§7Paliers long terme", "§7Minage, farming, combat"]);
    nav(slots, size, false, false);
    return {
      id: "main", title: "§8[§6Cantale§8] §7Menu Principal", size, slots,
      source: "MainMenuUI.java",
      open: "/cantale",
      permission: "joueur",
      clicks: {
        10: "shop", 11: "faction", 12: "economy", 13: { cmd: "ah" }, 14: { chat: "§7/home liste les homes (pas de GUI)." },
        15: { chat: "§7/warp liste les warps (pas de GUI)." }, 16: "mondes", 20: "profile",
        21: { chat: "§6=== Top 10 Kills ===\n§7/leaderboard kills affiche le chat, pas LeaderboardUI. Ouvre quand même le GUI historique via le bouton ci-dessous." },
        22: { chat: "§7/vote liste les sites (chat)." }, 23: { cmd: "wanted list" },
        24: "player_selector_trade", 25: { cmd: "customitem" }, 29: { cmd: "pc" },
        30: { chat: "§7/moderation — chat staff." }, 31: { chat: "§7/admin — aide chat (OP)." },
        38: "quests", 40: "collections", 49: { close: true },
      },
    };
  };

  builders.faction = (s) => {
    const size = 54;
    const slots = fill(size);
    if (!s.inFaction) {
      slots[4] = I("SHIELD", "§6§lPas de Royaume", ["§7Vous n'êtes dans aucun royaume."]);
      slots[20] = I("LIME_WOOL", "§aCréer un Royaume", ["§7Coût: §60 §7Cantox · 2 joueurs", "§7Cliquez pour créer"]);
      slots[24] = I("BOOK", "§eRejoindre un Royaume", ["§7Voir les invitations"]);
    } else {
      slots[4] = I("SHIELD", "§6§l" + s.faction, [
        "§7Membres: §e" + s.members, "§7Claims: §e" + s.claims,
        "§7Banque: §6" + s.bank + " §7Cantox", "§7Prestige: §e" + s.kPrestige,
      ]);
      slots[11] = I("PLAYER_HEAD", "§eMembres", ["§7Voir / gérer les membres", "§7Promote, demote, kick"]);
      slots[12] = I("GRASS_BLOCK", "§eClaims", ["§7Liste des chunks claimés", "§7TP et unclaim"]);
      slots[13] = I("GOLD_INGOT", "§eBanque", ["§7Déposer / Retirer", "§7Solde : §6" + s.bank + " §7Cantox"]);
      slots[14] = I("NETHER_STAR", "§bPrestige", ["§7Prestige : §b" + s.kPrestige, "§7Claims / homes / warps / rshop", "§8Aussi : §7/r prestige"]);
      slots[19] = I("CHEST", "§eShops de royaume", ["§7Coffres mono-item", "§7/rshop create · clic = achat"]);
      slots[15] = I("BOOK", "§ePermissions", ["§7Voir les permissions par grade"]);
      slots[16] = I("ENDER_PEARL", "§eSpawn", ["§7TP au spawn royaume"]);
      slots[17] = I("MAP", "§eCarte", ["§7Carte des claims"]);
      slots[18] = I("COMPASS", "§eWarps publics", ["§7Téléportations publiques", "§7/rw create · /rw delete · /rw"]);
      slots[20] = I("LIME_WOOL", "§aInviter", ["§7Envoyer une invitation"]);
      slots[21] = I("ANVIL", "§ePromouvoir / Rétrograder", ["§7Gérer les grades"]);
      slots[22] = I("RED_WOOL", "§cQuitter", ["§7Attention ! Action définitive"]);
      slots[23] = I("TNT", "§cSupprimer", ["§7Leader uniquement"]);
      slots[24] = I("WRITABLE_BOOK", "§bQuêtes de royaume", ["§7Courses partagées", "§7/quetes royaume"]);
    }
    nav(slots, size, true, false);
    const clicks = { 45: { back: true }, 49: { close: true } };
    if (!s.inFaction) {
      clicks[20] = { chat: "§8[§6Cantale§8] §7Utilisez §e/r create <nom>§7 pour créer votre royaume." };
      clicks[24] = { chat: "§eVérifiez vos invitations avec §e/r accept§7." };
    } else {
      Object.assign(clicks, {
        11: "faction_members", 12: "faction_claims", 13: "faction_bank",
        14: { chat: "§8[§6Prestige§8] §7Royaume §eR" + s.kPrestige + " §7— §e" + s.kPrestige + " §7pts." },
        19: { cmd: "rshop list" }, 15: { cmd: "f perms" }, 16: { chat: "§7/f spawn — téléportation." },
        17: "faction_map", 18: "faction_warps", 20: "player_selector_invite",
        21: "faction_members", 22: "confirm_leave", 23: "confirm_disband", 24: "quests_faction",
      });
    }
    return {
      id: "faction", title: "§8[§6Cantale§8] §7Royaume", size, slots, clicks,
      source: "FactionMainUI.java", open: "/r  /f  /faction  /royaume",
      permission: "joueur · membre pour les actions",
    };
  };

  builders.faction_members = (s) => {
    const size = 54;
    const slots = fill(size);
    slots[4] = I("PLAYER_HEAD", "§6§l" + s.faction, ["§7Membres : §e" + s.members, "§7Prestige : §e" + s.kPrestige]);
    demoMembers().forEach((m, i) => {
      slots[9 + i] = I("PLAYER_HEAD", (m.leader ? "§6👑 " : "§e") + m.name, [
        "§7Grade : §6" + m.rank, "§7Statut : " + (m.online ? "§aen ligne" : "§7hors-ligne"), "",
        "§a▶ Clic gauche §7: Promouvoir", "§e▶ Clic droit §7: Rétrograder", "§c▶ Shift+Clic §7: Expulser",
      ]);
    });
    nav(slots, size, true, true);
    const clicks = { 45: { back: true }, 49: { close: true }, 53: { refresh: true } };
    demoMembers().forEach((_, i) => { if (i > 0) clicks[9 + i] = "member_action"; });
    return { id: "faction_members", title: "§8[§6Cantale§8] §7Membres — " + s.faction, size, slots, clicks, source: "FactionMembersUI.java", open: "menu /r → Membres ( /r members = chat )", permission: "membre du royaume" };
  };

  builders.member_action = (s) => {
    const size = 27;
    const slots = fill(size);
    slots[4] = I("PLAYER_HEAD", "§6§lCamille", ["§7Grade actuel : §6Officier"]);
    slots[11] = I("GOLDEN_HELMET", "§a§l▲ Promouvoir", ["§7Augmenter le grade", "§7Recrue → Membre → Veteran → Officier"]);
    slots[13] = I("IRON_HELMET", "§e§l▼ Rétrograder", ["§7Diminuer le grade"]);
    slots[15] = I("BARRIER", "§c§l✕ Expulser", ["§7Retirer définitivement", "§7Camille du royaume"]);
    nav(slots, size, true, false);
    return { id: "member_action", title: "§8[§6Cantale§8] §7Actions — Camille", size, slots, source: "MemberActionUI.java", open: "clic membre", permission: "leader (promote) / officier+ (kick)", clicks: { 18: { back: true }, 22: { close: true } } };
  };

  builders.faction_claims = (s) => {
    const size = 54;
    const slots = fill(size);
    const list = s.empty ? [] : [
      { w: "world_factions", x: 8, z: -4, p: false },
      { w: "world_factions", x: 8, z: -3, p: false },
      { w: "world_factions", x: 9, z: -4, p: true },
    ];
    slots[4] = I("GRASS_BLOCK", "§6§lClaims de Royaume", [
      "§7" + list.length + "/" + s.maxClaims + " chunks claimés", "§7Prestige : §e" + s.kPrestige, "",
      "§7▶ Clic §7: actions (TP, unclaim, claim renforcé)",
    ]);
    list.forEach((c, i) => {
      slots[9 + i] = I(c.p ? "OBSIDIAN" : "GRASS_BLOCK", "§e" + c.w + " §7(" + c.x + ", " + c.z + ")", [
        "§7Position : §e" + (c.x * 16) + ", " + (c.z * 16),
        c.p ? "§5🔒 claim renforcé actif" : "§7État : normal", "", "§7▶ Clic §7: actions",
      ]);
    });
    if (!list.length) slots[22] = I("PAPER", "§7Aucun claim", ["§7Utilisez §e/r claim§7 pour claim", "§7le chunk où vous vous trouvez."]);
    slots[48] = I("LIME_WOOL", "§a§l+ Claim ici", ["§7/r claim", "§7Claim le chunk où vous êtes"]);
    slots[50] = I("MAP", "§eVoir la carte", ["§7/r map", "§7Carte inventaire (claim au clic)"]);
    nav(slots, size, true, true);
    const clicks = { 45: { back: true }, 49: { close: true }, 53: { refresh: true }, 48: { chat: "§7/r claim" }, 50: "faction_map" };
    list.forEach((_, i) => { clicks[9 + i] = "claim_action"; });
    return { id: "faction_claims", title: "§8[§6Cantale§8] §7Claims — " + s.faction, size, slots, clicks, source: "FactionClaimsUI.java", open: "menu /r → Claims", permission: "membre" };
  };

  builders.claim_action = () => {
    const size = 27;
    const slots = fill(size);
    slots[4] = I("GRASS_BLOCK", "§6§lworld_factions", ["§7Chunk : §e8§7, §e-4", "§7Claim normal"]);
    slots[11] = I("ENDER_PEARL", "§a§lTéléporter", ["§7Centre du chunk"]);
    slots[13] = I("IRON_SHOVEL", "§c§lUnclaim", ["§7Libérer ce chunk"]);
    slots[15] = I("OBSIDIAN", "§5§lClaim renforcé", ["§7Officier+, banque de royaume"]);
    nav(slots, size, true, false);
    return { id: "claim_action", title: "§8[§6Cantale§8] §7Claim §e(8, -4)", size, slots, source: "ClaimActionUI.java", open: "clic claim", permission: "unclaim / claim renforcé selon grade", clicks: { 15: "confirm_pasdic", 18: { back: true }, 22: { close: true } } };
  };

  builders.faction_bank = (s) => {
    const size = 45;
    const slots = fill(size);
    slots[4] = I("GOLD_BLOCK", "§6§lBanque de Royaume", ["§7Solde banque : §6" + s.bank + " §7Cantox", "§7Votre solde : §6" + s.balance + " §7Cantox"]);
    slots[10] = I("LIME_STAINED_GLASS_PANE", "§a§l▼ DÉPOSER", ["§7Transférer de votre solde", "§7vers la banque de royaume"]);
    slots[11] = I("GREEN_DYE", "§a+100 Cantox", ["§7Cliquez pour déposer 100"]);
    slots[12] = I("GREEN_DYE", "§a+1 000 Cantox", ["§7Cliquez pour déposer 1000"]);
    slots[13] = I("LIME_DYE", "§a+10 000 Cantox", ["§7Cliquez pour déposer 10 000"]);
    slots[14] = I("EMERALD", "§a+100 000 Cantox", ["§7Cliquez pour déposer 100 000"]);
    slots[15] = I("EMERALD_BLOCK", "§a§lTout déposer", ["§7Tout votre solde"]);
    slots[19] = I("ORANGE_STAINED_GLASS_PANE", "§6§l▲ RETIRER", ["§7Transférer de la banque", "§7vers votre solde personnel"]);
    slots[20] = I("ORANGE_DYE", "§6-100 Cantox", ["§7Cliquez pour retirer 100"]);
    slots[21] = I("ORANGE_DYE", "§6-1 000 Cantox", ["§7Cliquez pour retirer 1000"]);
    slots[22] = I("YELLOW_DYE", "§6-10 000 Cantox", ["§7Cliquez pour retirer 10 000"]);
    slots[23] = I("GOLD_INGOT", "§6-100 000 Cantox", ["§7Cliquez pour retirer 100 000"]);
    slots[24] = I("GOLD_BLOCK", "§6§lTout retirer", ["§7Tout le solde de la banque"]);
    slots[29] = I("NETHER_STAR", "§b§lPrestige", ["§7Prestige : §b" + s.kPrestige, "§7Quotas claims / warps", "§7Aussi : §e/r prestige"]);
    slots[31] = I("BOOK", "§eHistorique", ["§7Voir les transactions", "§7Dépôts et retraits"]);
    nav(slots, size, true, true);
    return { id: "faction_bank", title: "§8[§6Cantale§8] §7Banque — " + s.faction, size, slots, source: "FactionBankUI.java", open: "/r bank  /f bank", permission: "INFO_BANK / BANK_ADD / BANK_TAKE ou chef", clicks: { 31: "faction_bank_history", 36: { back: true }, 40: { close: true }, 44: { refresh: true } } };
  };

  builders.faction_bank_history = (s) => {
    const size = 54;
    const slots = fill(size);
    slots[4] = I("BOOK", "§e§lHistorique banque", ["§7Royaume : §6" + s.faction, "§7Solde actuel : §6" + s.bank + " §7Cantox", "§7Entrées : §e" + (s.empty ? 0 : 2), s.empty ? "§8Aucune transaction" : "§7Page §e1§7/§e1"]);
    if (s.empty) slots[22] = I("BARRIER", "§cAucune transaction", ["§7Les dépôts et retraits", "§7apparaîtront ici."]);
    else {
      slots[9] = I("EMERALD", "§a+ 1000 Cantox", ["§7Par : §eApercu", "§7Type : §aDépôt", "§7Montant : §a+1000 §7Cantox", "§7Solde après : §6" + s.bank + " §7Cantox"]);
      slots[10] = I("GOLD_NUGGET", "§6− 100 Cantox", ["§7Par : §eCamille", "§7Type : §6Retrait", "§7Montant : §c−100 §7Cantox"]);
    }
    slots[45] = I("ARROW", "§7§l← Retour", ["§7Revenir à la banque"]);
    slots[49] = I("BARRIER", "§c§l✕ Fermer", ["§7Cliquez pour fermer"]);
    slots[53] = I("COMPASS", "§e§l↻ Actualiser", ["§7Cliquez pour rafraîchir"]);
    return { id: "faction_bank_history", title: "§8[§6Cantale§8] §7Historique — " + s.faction, size, slots, source: "FactionBankHistoryUI.java", open: "banque → Historique", permission: "accès banque", clicks: { 45: { back: true }, 49: { close: true } } };
  };

  builders.faction_perms = () => {
    const size = 54;
    const slots = fill(size);
    slots[1] = I("LEATHER_HELMET", "§7Recrue", ["§eClic pour éditer ce grade"]);
    slots[2] = I("IRON_HELMET", "§a▶ Membre", ["§eClic pour éditer ce grade"]);
    slots[3] = I("GOLDEN_HELMET", "§7Veteran", ["§eClic pour éditer ce grade"]);
    slots[4] = I("DIAMOND_HELMET", "§7Officier", ["§eClic pour éditer ce grade"]);
    slots[5] = I("NETHERITE_HELMET", "&6Chef", ["&7Toutes les permissions", "&8Non modifiable"]);
    PERM_LABELS.forEach((p, i) => {
      const on = ["ADD_CLAIMS", "REMOVE_CLAIMS", "CULTURES", "BUILD", "CONTAINERS"].includes(p[0]);
      slots[9 + i] = I(on ? "LIME_DYE" : "GRAY_DYE", (on ? "&a" : "&c") + p[1], ["&7Grade : &eMembre", on ? "&aActivé" : "&cDésactivé", "&eClic pour basculer"]);
    });
    nav(slots, size, true, true);
    return { id: "faction_perms", title: "&8[&6Royaume&8] &7Permissions", size, slots, source: "FactionPermsUI.java", open: "/r perms  /f perms", permission: "chef ou SET_PERMS pour modifier", clicks: { 45: { back: true }, 49: { close: true }, 53: { refresh: true } } };
  };

  builders.faction_warps = (s) => {
    const size = 54;
    const slots = fill(size);
    const warps = s.empty ? [] : [{ name: "marche" }, { name: "mine" }];
    slots[4] = I("ENDER_PEARL", "§6§lWarps publics (FW)", ["§7" + warps.length + "/3 warps", "§7Quota selon le prestige du royaume", "§7Tout le serveur : §e/rw <nom>", "§7▶ Clic §7: actions (TP, supprimer)"]);
    warps.forEach((w, i) => { slots[9 + i] = I("COMPASS", "§e" + w.name, ["§7Royaume : §e" + s.faction, "§7▶ Clic §7: actions (/rw " + w.name + ")"]); });
    if (!warps.length) slots[22] = I("PAPER", "§7Aucun warp public", ["§7Officiers : §e/rw create <nom>", "§7dans un claim du royaume."]);
    slots[47] = I("BOOK", "§eListe du serveur", ["§7/rw", "§7Tous les warps de royaume publics"]);
    slots[48] = I("LIME_WOOL", "§a§l+ Créer un warp", ["§7/rw create <nom>", "§7Dans un claim, officiers+", "§7Cliquez puis tapez le nom"]);
    slots[50] = I("RED_WOOL", "§c§lSupprimer", ["§7Clic sur un warp puis Supprimer", "§7ou §e/rw delete <nom>"]);
    nav(slots, size, true, true);
    const clicks = { 45: { back: true }, 49: { close: true }, 53: { refresh: true }, 47: { cmd: "rw" } };
    warps.forEach((_, i) => { clicks[9 + i] = "warp_action"; });
    return { id: "faction_warps", title: "§8[§6Cantale§8] §7Warps — " + s.faction, size, slots, clicks, source: "FactionWarpsUI.java", open: "menu /r → Warps publics", permission: "créer : officier+ FWARP" };
  };

  builders.warp_action = (s) => {
    const size = 27;
    const slots = fill(size);
    slots[4] = I("COMPASS", "§6§lmarche", ["§7Royaume : §e" + s.faction, "§7/rw marche"]);
    slots[11] = I("ENDER_PEARL", "§a§lTéléporter", ["§7/rw marche"]);
    slots[15] = I("BARRIER", "§c§lSupprimer", ["§7Retirer ce warp public"]);
    nav(slots, size, true, false);
    return { id: "warp_action", title: "§8[§6Cantale§8] §7Warp §emarche", size, slots, source: "WarpActionUI.java", open: "clic warp", permission: "supprimer : officier+", clicks: { 18: { back: true }, 22: { close: true } } };
  };

  builders.faction_map = (s) => {
    const size = 54;
    const slots = {};
    const cx = 8, cz = -4;
    for (let row = 0; row < 5; row++) {
      for (let col = 0; col < 9; col++) {
        const dx = col - 4, dz = row - 2;
        const x = cx + dx, z = cz + dz;
        const here = dx === 0 && dz === 0;
        let mat = "GRAY_STAINED_GLASS_PANE", title = "§7Claimable";
        if (s.inFaction && dx >= -1 && dx <= 1 && dz >= -1 && dz <= 0) {
          mat = here ? "LIME_STAINED_GLASS_PANE" : "GREEN_STAINED_GLASS_PANE";
          title = "§aTon claim §8· §e" + s.faction;
        } else if (dx === 3 && dz === 1) {
          mat = "ORANGE_STAINED_GLASS_PANE"; title = "§6Autre §8· §eVoisin";
        } else if (dx === -3 && dz === -1) {
          mat = "LIGHT_BLUE_STAINED_GLASS_PANE"; title = "§bAllié §8· §eAllies";
        } else if (dx === 2 && dz === -2) {
          mat = "RED_STAINED_GLASS_PANE"; title = "§cEnnemi §8· §eRival";
        } else if (here) {
          mat = "LIME_STAINED_GLASS_PANE"; title = s.inFaction ? "§aClaimable §8· §etoi" : "§aWilderness §8· §etoi";
        }
        slots[row * 9 + col] = I(mat, title, ["§7Chunk §e" + x + "§7, §e" + z, "§8Blocs ≈ " + (x * 16) + ", " + (z * 16)].concat(here ? ["§e★ Vous êtes ici"] : []), { glint: here });
      }
    }
    for (let i = 45; i < 54; i++) slots[i] = pane();
    slots[46] = I("BOOK", "§e§lLégende", ["§aVert §7= ton royaume", "§aLime §7= ta position", "§7Gris §7= claimable (clic gauche)", "§cRouge §7= interdit / ennemi", "§bBleu §7= allié", "§6Orange §7= autre royaume", "§5Violet §7= claim renforcé", "", "§7Nord = haut de l'inventaire", "§eClic droit §7sur ton claim = unclaim", "§eBedrock : clic simple §7sur ton claim = actions"]);
    slots[47] = s.inFaction
      ? I("MAP", "§6§l" + s.faction, ["§7Tag : §e[ORI]", "§7Prestige : §e" + s.kPrestige, "§7Claims : §e" + s.claims + "§7/§e" + s.maxClaims, "§7Chunk : §e8§7, §e-4", "§7Monde : §eworld_factions"])
      : I("MAP", "§e§lCarte", ["§7Chunk : §e8§7, §e-4", "§7Monde : §eworld_factions", "", "§cPas de royaume — lecture seule."]);
    nav(slots, size, true, true);
    return { id: "faction_map", title: "§8[§6Cantale§8] §7Carte des claims", size, slots, source: "FactionMapUI.java", open: "/r map  /f map", permission: "joueur · claim si membre + ADD_CLAIMS", clicks: { 45: { back: true }, 49: { close: true }, 53: { refresh: true } } };
  };

  builders.faction_homes = (s) => {
    const size = 27;
    const slots = fill(size);
    slots[13] = I("BARRIER", "§cHomes de royaume retirés", ["§7Utilise §e/home §7(perso)", "§7ou §e/r spawn §7/ §e/rw"]);
    nav(slots, size, true, true);
    return { id: "faction_homes", title: "§8[§6Cantale§8] §7Homes — " + s.faction, size, slots, source: "FactionHomesUI.java (conservé, plus ouvert en S1)", open: "aucun — /r home utilise désormais les homes de royaume S1 côté commande", permission: "déprécié GUI", deprecated: true, clicks: { 18: { back: true }, 22: { close: true } } };
  };

  builders.faction_power = (s) => {
    const size = 54;
    const slots = fill(size);
    slots[4] = I("NETHER_STAR", "§b§lPouvoir de royaume", ["§7Pouvoir actuel : §b0", "§7Claims : §e" + s.claims + "§7/§e" + s.maxClaims, "§8S1 : pouvoir retiré — GUI conservée"]);
    slots[11] = I("GRASS_BLOCK", "§a§lClaims", ["§7Formule historique pouvoir"]);
    slots[13] = I("ENDER_PEARL", "§d§lWarps de royaume", ["§7Quota historique"]);
    slots[15] = I("HOPPER", "§6§lHoppers (anti-lag)", ["§7Craft vanilla interdit — achat §e/shop"]);
    slots[22] = I("PAPER", "§6§lÀ quoi sert le pouvoir ?", ["§7Plus de pouvoir = plus de territoire"]);
    nav(slots, size, true, true);
    return { id: "faction_power", title: "§8[§6Cantale§8] §7Pouvoir — " + s.faction, size, slots, source: "FactionPowerShopUI.java @Deprecated", open: "/r power affiche : pouvoir retiré. GUI encore dans le code.", permission: "déprécié S1", deprecated: true, clicks: { 45: { back: true }, 49: { close: true } } };
  };

  builders.shop = (s) => {
    const size = 36;
    const slots = fill(size);
    const cats = (global.SHOP_DATA && global.SHOP_DATA.categories) || [];
    slots[4] = I("SUNFLOWER", "§6§lBoutique Admin", ["§7Votre solde : §e" + s.balance + " Cantox", "§7Plancher de prix garanti — pas le marché réel", "§7Le vrai marché entre joueurs, c'est §e/ah"]);
    cats.forEach((c, i) => {
      const row = Math.floor(i / 7), col = i % 7;
      slots[9 * (row + 1) + 1 + col] = I(c.icon, c.displayName, ["§7Cliquez pour voir les items"]);
    });
    nav(slots, size, false, true);
    const clicks = { 31: { close: true }, 35: { refresh: true } };
    cats.forEach((c, i) => {
      const row = Math.floor(i / 7), col = i % 7;
      clicks[9 * (row + 1) + 1 + col] = "shop_cat:" + c.id;
    });
    return { id: "shop", title: "§8[§6Cantale§8] §7Boutique Admin", size, slots, clicks, source: "ShopMainUI.java + shop.yml", open: "/shop  /adminshop", permission: "joueur" };
  };

  builders.shop_cat = (s, catId, page) => {
    catId = catId || "BLOCS";
    page = page || 0;
    const size = 54;
    const slots = fill(size);
    const cat = ((global.SHOP_DATA && global.SHOP_DATA.categories) || []).find((c) => c.id === catId);
    const items = ((global.SHOP_DATA && global.SHOP_DATA.byCategory && global.SHOP_DATA.byCategory[catId]) || []);
    const PAGE = 36;
    slots[4] = I("GOLD_INGOT", "§6§lVotre solde", ["§e" + s.balance + " Cantox"]);
    slots[6] = I("CHEST", "§a§lMode achat", ["§7Clic simple : bascule achat / vente", "§7Bedrock : active la vente sans clic droit"]);
    const from = page * PAGE;
    const slice = items.slice(from, from + PAGE);
    slice.forEach((it, i) => {
      const name = it.material === "HOPPER" ? "§eHopper §8(HOPPER)" : "§e" + it.material;
      slots[9 + i] = I(it.material, name, shopLore(it));
    });
    slots[45] = I("ARROW", "§7§l← Retour", ["§7Revenir aux catégories"]);
    if (page > 0) slots[48] = I("PAPER", "§e§l← Page précédente");
    slots[49] = I("BARRIER", "§c§l✕ Fermer");
    if (from + PAGE < items.length) slots[50] = I("PAPER", "§e§lPage suivante →");
    slots[53] = I("COMPASS", "§e§l↻ Actualiser");
    const titleName = cat ? cat.displayName : catId;
    return {
      id: "shop_cat", title: "§8[§6Cantale§8] §7Shop — " + titleName, size, slots,
      source: "ShopCategoryUI.java", open: "/shop → catégorie", permission: "joueur",
      page, catId, pageCount: Math.max(1, Math.ceil(items.length / PAGE)),
      clicks: { 45: { back: true }, 49: { close: true }, 53: { refresh: true }, 48: { page: page - 1 }, 50: { page: page + 1 } },
    };
  };

  builders.auction = (s) => {
    const size = 36;
    const slots = fill(size);
    slots[4] = I("CHEST", "§6§lHôtel des Ventes", ["§7Vos en vente: §e" + (s.empty ? 0 : 1) + " §7types", "§7Cliquez un item → confirmation d'achat"]);
    if (s.empty) slots[22] = I("BARRIER", "§cAucune vente", ["§7Aucune vente en cours"]);
    else {
      slots[10] = I("DIAMOND", "§fDIAMOND §8· §6120§7/u", ["", "§7Vendeur : §eCamille", "§7Quantité : §e16", "§6Prix / unité : §e120 §6Cantox", "§6Total : §e1920 §6Cantox", "§8#1", "", "§aCliquez pour acheter (confirmation)"], { count: 16 });
      slots[11] = I("IRON_INGOT", "§fIRON_INGOT §8· §615§7/u", ["", "§7Vendeur : §eLouis", "§7Quantité : §e64", "§6Prix / unité : §e15 §6Cantox", "§6Total : §e960 §6Cantox", "§8#2", "", "§aCliquez pour acheter (confirmation)"], { count: 64 });
    }
    slots[30] = I("HOPPER", "§eVendre un item", ["§7Vendre l'item en main principale", "§7Commande : §e/ah sell <qté|all> <prix>"]);
    slots[32] = I("BOOK", "§eMes ventes", ["§7Voir et annuler vos ventes"]);
    nav(slots, size, true, true);
    return { id: "auction", title: "§8[§6Cantale§8] §7Hôtel des Ventes", size, slots, source: "AuctionUI.java", open: "/ah  /hdv  /auction", permission: "joueur", clicks: { 32: "auction_mine", 10: "confirm_ah", 27: { back: true }, 31: { close: true }, 35: { refresh: true }, 30: { chat: "§8[§6Cantale§8] §7Tapez: §e/ah sell [quantité|all] [prix]" } } };
  };

  builders.auction_mine = (s) => {
    const size = 36;
    const slots = fill(size);
    slots[4] = I("ENDER_CHEST", "§6§lMes Ventes", ["§7Gérez vos annonces", "§7Cliquez une annonce pour l'annuler"]);
    if (s.empty) slots[22] = I("BARRIER", "§cAucune vente", ["§7Vous n'avez aucune vente en cours"]);
    else slots[10] = I("GOLDEN_APPLE", "§fGOLDEN_APPLE §8· §680§7/u", ["", "§7Vendeur : §eApercu", "§7Quantité : §e8", "§6Prix / unité : §e80 §6Cantox"], { count: 8 });
    nav(slots, size, true, true);
    return { id: "auction_mine", title: "§8[§6Cantale§8] §7Mes Ventes", size, slots, source: "MyAuctionListingsUI.java", open: "/ah my", permission: "joueur", clicks: { 27: { back: true }, 31: { close: true }, 10: "confirm_ah_cancel" } };
  };

  builders.economy = (s) => {
    const size = 36;
    const slots = fill(size);
    slots[4] = I("GOLD_BLOCK", "§6§l" + s.player, ["§7Solde: §6" + s.balance + " §7Cantox"]);
    slots[11] = I("GOLD_NUGGET", "§ePayer un joueur", ["§7Transférer de l'argent"]);
    slots[13] = I("EMERALD", "§eAuction House", ["§7Acheter / Vendre"]);
    slots[15] = I("BOOK", "§eTransactions", ["§7Historique"]);
    nav(slots, size, true, false);
    return { id: "economy", title: "§8[§6Cantale§8] §7Économie", size, slots, source: "EconomyUI.java", open: "menu /cantale → Économie", permission: "joueur", clicks: { 11: "player_selector_pay", 13: "auction", 15: { chat: "§eHistorique des transactions — à implémenter." }, 27: { back: true }, 31: { close: true } } };
  };

  builders.profile = (s) => {
    const size = 45;
    const slots = fill(size);
    const lore = ["§7Grade: §7Aucun", "§7Royaume: §e" + (s.inFaction ? s.faction : "Aucun")];
    if (s.livesOn) lore.push("§7Vies: §c3");
    lore.push("§7Cantox: §6" + s.balance);
    slots[4] = I("PLAYER_HEAD", "§6§l" + s.player, lore);
    slots[11] = I("BOOK", "§eStatistiques", ["§7Kills, morts, playtime"]);
    if (s.livesOn) slots[13] = I("TOTEM_OF_UNDYING", "§eVies", ["§7Gérer vos vies"]);
    else slots[13] = I("COMPASS", "§eMondes", ["§7/mondes"]);
    slots[15] = I("GOLD_NUGGET", "§eÉconomie", ["§7Balance & transactions"]);
    slots[17] = I("SHIELD", "§eRoyaume", ["§7Votre royaume"]);
    slots[29] = I("RED_BED", "§eHomes", ["§7Vos homes"]);
    slots[31] = I("ENDER_PEARL", "§eWarps", ["§7Warps publics"]);
    slots[33] = I("SKELETON_SKULL", "§eWanted", ["§7Primes"]);
    slots[35] = I("NAME_TAG", "§ePersonnaliser mes Tags", ["§7Gérer vos tags et grades affichés"]);
    slots[27] = I("BEACON", "§aBossBar infos", ["§7Barre d'infos en haut de l'écran", "§7(solde, royaume, events…)", "", "§aÉtat : Activée", "§eClic pour désactiver"]);
    nav(slots, size, true, false);
    return { id: "profile", title: "§8[§6Cantale§8] §7Profil de " + s.player, size, slots, source: "ProfileUI.java", open: "/profile", permission: "joueur", clicks: { 11: "stats", 13: s.livesOn ? "life" : "mondes", 15: "economy", 17: "faction", 35: "tags", 33: { cmd: "wanted" }, 36: { back: true }, 40: { close: true } } };
  };

  builders.stats = (s) => {
    const size = 45;
    const slots = fill(size);
    slots[4] = I("PLAYER_HEAD", "§6§l" + s.player, ["§7Grade: §7Aucun", "§7Royaume: §e" + (s.inFaction ? s.faction : "Aucune"), "§7Cantox: §6" + s.balance]);
    slots[19] = I("DIAMOND_SWORD", "§c§lKills", ["§7Nombre de kills: §e0", "", "§7Total des éliminations"]);
    slots[21] = I("SKELETON_SKULL", "§7§lMorts", ["§7Nombre de morts: §e0", "", "§7Total des morts"]);
    slots[23] = I("FIREWORK_ROCKET", "§6§lKill Streak", ["§7Série actuelle: §e0", "", "§7Meilleure série consécutive"]);
    slots[25] = I("GOLDEN_APPLE", "§a§lRatio K/D", ["§7K/D: §e0.00", "", "§7Kills / Morts"]);
    slots[31] = I("CLOCK", "§b§lTemps de jeu", ["§7Playtime: §e0s", "", "§7Temps total passé sur Cantale"]);
    nav(slots, size, true, false);
    return { id: "stats", title: "§8[§6Cantale§8] §7Statistiques de " + s.player, size, slots, source: "StatisticsUI.java", open: "profil → Statistiques", permission: "joueur", clicks: { 36: { back: true }, 40: { close: true } } };
  };

  builders.life = () => {
    const size = 36;
    const slots = fill(size);
    slots[4] = I("TOTEM_OF_UNDYING", "§6§lVies", ["§7Vies restantes: §c3"]);
    slots[11] = I("RED_WOOL", "§cSacrifier une vie", ["§7/dropvie", "§7Transforme 1 vie en item", "§7Minimum: 2 vies requises"]);
    slots[13] = I("GOLDEN_APPLE", "§eDonner une vie", ["§7/givevie <joueur>", "§7Minimum: 2 vies requises"]);
    slots[15] = I("TOTEM_OF_UNDYING", "§eUtiliser une Vie (item)", ["§7Cliquez pour utiliser", "§7+1 vie en DB"]);
    nav(slots, size, true, false);
    return { id: "life", title: "§8[§6Cantale§8] §7Système de Vies", size, slots, source: "LifeUI.java (reliquat hors S1)", open: "jamais en S1 — démo reliquats uniquement", permission: "hors gameplay S1", deprecated: true, reliquat: true, clicks: { 27: { back: true }, 31: { close: true } } };
  };

  builders.tags = () => {
    const size = 36;
    const slots = fill(size);
    slots[10] = I("NAME_TAG", "§6§lAffichage du Grade", ["§7Grade actuel: §eAucun", "§7Statut: §aAffiché", "", "§eCliquez pour modifier"]);
    slots[16] = I("BARRIER", "§c§lDésactiver le Tag Customisé", ["§7Retire votre tag de tournoi/événement actif.", "§7Statut: §aAucun tag", "", "§eCliquez pour désactiver"]);
    slots[4] = I("BOOK", "§e§lVos Tags Débloqués", ["§7Ci-dessous se trouvent les tags", "§7que vous avez gagnés lors d'événements."]);
    slots[22] = I("PAPER", "§cAucun tag débloqué", ["§7Vous n'avez pas encore de tag customisé.", "§7Participez à des tournois pour en gagner !"]);
    nav(slots, size, true, false);
    return { id: "tags", title: "§8[§6Cantale§8] §7Gestion des Tags", size, slots, source: "TagCustomizationUI.java", open: "profil → tags", permission: "joueur", clicks: { 27: { back: true }, 31: { close: true } } };
  };

  builders.mondes = () => {
    const size = 27;
    const slots = fill(size);
    slots[10] = I("COMPASS", "&aHub", ["&7Joueurs : &e0", "&7Sanctuaire, spawn, shops", "&7PvP interdit, pas de faim", "&eClic pour voyager"]);
    slots[12] = I("GRASS_BLOCK", "&2Monde Build", ["&7Joueurs : &e0", "&7Bases, claims de royaume", "&7PvP hors guerre / event", "&eClic pour voyager"]);
    slots[14] = I("IRON_PICKAXE", "&eMonde Ressources", ["&7Joueurs : &e0", "&7Mine, récolte, exploration", "&7PvP interdit, pas de claims", "&eClic pour voyager"]);
    slots[16] = I("DIAMOND_SWORD", "&cWarzone", ["&7Joueurs : &e0", "&7PvP forcé, minerais rares", "&7Pas de claims", "&eClic pour voyager"]);
    slots[22] = I("RED_BED", "&6Retour spawn", ["&7Téléporte au hub"]);
    nav(slots, size, false, true);
    return { id: "mondes", title: "&8[&6Cantale&8] &7Mondes", size, slots, source: "MondesUI.java", open: "/mondes  /worlds  /monde", permission: "joueur", clicks: { 22: { close: true }, 26: { refresh: true } } };
  };

  builders.quests = () => {
    const size = 27;
    const slots = fill(size);
    slots[11] = I("DIAMOND_SWORD", "§a🗡️ Quêtes Solo", ["§7Quêtes individuelles", "§7• Journalières, Hebdomadaires, Saisonnières", "§eClic pour ouvrir le menu Solo"]);
    slots[15] = I("SHIELD", "§b🛡️ Quêtes de Royaume", ["§7Defis et courses de royaume", "§7• Journalières, Hebdomadaires, Saisonnières", "§eClic pour ouvrir le menu Royaume"]);
    nav(slots, size, true, true);
    return { id: "quests", title: "§8[§6Cantale§8] §7Quêtes", size, slots, source: "QuestMainUI.java", open: "/quetes  /quests", permission: "joueur", clicks: { 11: "quests_solo_select", 15: "quests_fac_select", 18: { back: true }, 22: { close: true }, 26: { refresh: true } } };
  };

  builders.quests_solo_select = () => questSelect(true);
  builders.quests_fac_select = () => questSelect(false);
  function questSelect(solo) {
    const size = 36;
    const slots = fill(size);
    if (solo) {
      slots[10] = I("SUNFLOWER", "§eJournalières", ["§7Récompense : §fclé rare", "§7Set complet : §eclé épique", "§eClic pour afficher"]);
      slots[12] = I("CLOCK", "§6Hebdomadaires", ["§7Récompense : §eclé épique", "§7Set complet : §dclé mythique", "§eClic pour afficher"]);
      slots[14] = I("MAP", "§bMensuelles", ["§7Récompense : §eclé épique", "§7Set complet : §dclé mythique", "§eClic pour afficher"]);
      slots[16] = I("NETHER_STAR", "§dSaisonnières", ["§7Récompense : §dclé mythique", "§7Set complet : §6ticket légendaire", "§eClic pour afficher"]);
    } else {
      slots[10] = I("SUNFLOWER", "§eJournalières Royaume", ["§7Prestige / Cantox collectifs", "§eClic pour afficher"]);
      slots[12] = I("CLOCK", "§6Hebdomadaires Royaume", ["§7Récompenses collectives & Spawner chance", "§eClic pour afficher"]);
      slots[14] = I("MAP", "§bMensuelles Royaume", ["§7Objectifs du mois", "§eClic pour afficher"]);
      slots[16] = I("NETHER_STAR", "§dSaisonnières Royaume", ["§7Grands trophées de saison", "§eClic pour afficher"]);
    }
    nav(slots, size, true, true);
    const dest = solo ? "quests_solo" : "quests_faction";
    return { id: solo ? "quests_solo_select" : "quests_fac_select", title: "§8[§6Cantale§8] §7Quêtes " + (solo ? "Solo" : "Royaume"), size, slots, source: "QuestCategorySelectUI.java", open: "/quetes", permission: solo ? "joueur" : "membre pour progresser", clicks: { 10: dest, 12: dest, 14: dest, 16: dest, 27: { back: true }, 31: { close: true }, 35: { refresh: true } } };
  }

  builders.quests_solo = (s) => {
    const size = 36;
    const slots = fill(size);
    const temps = ((global.QUESTS_DATA && global.QUESTS_DATA.templates) || []).slice(0, 5);
    temps.forEach((q, i) => {
      let slot = 10 + i;
      if (i >= 7) slot = 19 + (i - 7);
      slots[slot] = I("BOOK", "§f" + q.title, ["§7Objectif : §f" + q.daily, "§7Progression : §f0§8/§f" + q.daily, "§7Clique pour accepter", "§8", "§8"]);
    });
    nav(slots, size, true, true);
    return { id: "quests_solo", title: "§8[§6Cantale§8] §7Journalière", size, slots, source: "QuestSoloUI.java + quests.yml (pool daily=5, titres templates)", open: "/quetes → Solo → période", permission: "joueur", clicks: { 27: { back: true }, 31: { close: true }, 35: { refresh: true } } };
  };

  builders.quests_faction = (s) => {
    const size = 54;
    const slots = fill(size);
    const temps = ((global.QUESTS_DATA && global.QUESTS_DATA.templates) || []).slice(0, 12);
    temps.forEach((q, i) => {
      if (i >= 45) return;
      const amount = q.daily * 8;
      slots[i] = I("WRITABLE_BOOK", "§b" + q.title, ["§7Journalière", "§7Objectif : §f" + amount, "§7Ton royaume : §f0 §8(0%)", "§aCourse en cours", "§7Leader : §7Personne"]);
    });
    nav(slots, size, true, true);
    return { id: "quests_faction", title: "§8[§6Cantale§8] §7Quêtes de royaume (jour)", size, slots, source: "QuestFactionUI.java", open: "/quetes royaume", permission: "joueur (progression si membre)", clicks: { 45: { back: true }, 49: { close: true }, 53: { refresh: true } } };
  };

  builders.collections = () => {
    const size = 36;
    const slots = fill(size);
    const cats = ((global.COLLECTIONS_DATA && global.COLLECTIONS_DATA.categories) || []).filter((c) => !c.hidden);
    cats.forEach((c, i) => {
      let slot = 10 + i;
      if (i >= 7) slot = 19 + (i - 7);
      slots[slot] = I(c.icon, "§e" + c.label, ["§7" + c.keys.length + " sous-catégorie(s)", "§7Paliers long terme"]);
    });
    nav(slots, size, true, true);
    const clicks = { 27: { back: true }, 31: { close: true }, 35: { refresh: true } };
    cats.forEach((c, i) => {
      let slot = 10 + i;
      if (i >= 7) slot = 19 + (i - 7);
      clicks[slot] = "collection_cat:" + c.id;
    });
    return { id: "collections", title: "§8[§6Cantale§8] §7Collections", size, slots, clicks, source: "CollectionMainUI.java + collections.yml", open: "/collections  /collection", permission: "joueur" };
  };

  builders.collection_cat = (s, catId) => {
    const cats = (global.COLLECTIONS_DATA && global.COLLECTIONS_DATA.categories) || [];
    const cat = cats.find((c) => c.id === catId) || cats[0];
    const size = 54;
    const slots = fill(size);
    cat.keys.forEach((key, i) => {
      if (i >= 45) return;
      slots[i] = I("PAPER", "§e" + key, ["§7Progression : §f0", "§7Prochain palier : §f" + cat.tiers[0], "§7Clique pour voir / réclamer"]);
    });
    nav(slots, size, true, true);
    const clicks = { 45: { back: true }, 49: { close: true }, 53: { refresh: true } };
    cat.keys.forEach((key, i) => { if (i < 45) clicks[i] = "collection_tiers:" + cat.id + ":" + key; });
    return { id: "collection_cat", title: "§8[§6Cantale§8] §7" + cat.label, size, slots, clicks, source: "CollectionCategoryUI.java", open: "/collections → catégorie", permission: "joueur", catId: cat.id };
  };

  builders.collection_tiers = (s, catId, key) => {
    const cats = (global.COLLECTIONS_DATA && global.COLLECTIONS_DATA.categories) || [];
    const cat = cats.find((c) => c.id === catId) || cats[0];
    const size = 36;
    const slots = fill(size);
    const rewards = cat.rewards || ((global.COLLECTIONS_DATA && global.COLLECTIONS_DATA.defaultRewards) || []);
    cat.tiers.slice(0, 21).forEach((need, i) => {
      const r = rewards[i];
      let rewardLine = "§8";
      if (r) {
        rewardLine = "§6" + r.cantox + " Cantox";
        if (r.key) rewardLine += " §8+ §f" + r.key;
        if (r.spawner) rewardLine += " §8+ §dSpawner " + r.spawner;
      }
      slots[10 + i] = I("GRAY_DYE", "§ePalier " + (i + 1), ["§7Requis : §f" + need, "§7Toi : §f0", "§cPas encore", rewardLine]);
    });
    nav(slots, size, true, true);
    return { id: "collection_tiers", title: "§8[§6Cantale§8] §7" + (key || cat.keys[0]), size, slots, source: "CollectionTiersUI.java", open: "collections → palier", permission: "joueur", clicks: { 27: { back: true }, 31: { close: true }, 35: { refresh: true } } };
  };

  builders.leaderboard = () => {
    const size = 27;
    const slots = fill(size);
    slots[4] = I("BOOK", "§6§lClassements Généraux", ["§7Sélectionnez une catégorie à afficher"]);
    slots[10] = I("DIAMOND_SWORD", "§c§lTop Kills", ["§7Les joueurs ayant éliminé", "§7le plus d'adversaires.", "", "§eCliquez pour voir"]);
    slots[12] = I("SKELETON_SKULL", "§4§lTop Morts", ["§7Les joueurs ayant péri", "§7le plus grand nombre de fois.", "", "§eCliquez pour voir"]);
    slots[14] = I("GOLD_INGOT", "§6§lTop Richesse", ["§7Les joueurs possédant", "§7le plus de Cantox.", "", "§eCliquez pour voir"]);
    slots[16] = I("SHIELD", "§b§lTop Royaumes", ["§7Les royaumes les plus", "§7riches. Prestige via /top.", "", "§eCliquez pour voir"]);
    slots[22] = I("PAPER", "§d§lTop Réactions Chat", ["§7Victoires aux mini-événements", "§7scramble / casse de bloc.", "", "§eCliquez pour voir"]);
    nav(slots, size, true, false);
    return { id: "leaderboard", title: "§8[§6Cantale§8] §7Classements", size, slots, source: "LeaderboardUI.java (classe présente ; /top et /leaderboard kills = chat S1). addNavigationBar écrase le slot 22 (Fermer).", open: "GUI historique — /leaderboard kills n'ouvre plus ce menu", permission: "joueur", deprecated: true, clicks: { 10: "leaderboard_cat:KILLS", 12: "leaderboard_cat:DEATHS", 14: "leaderboard_cat:RICHEST", 16: "leaderboard_cat:FACTIONS", 18: { back: true }, 22: { close: true } } };
  };

  builders.leaderboard_cat = (s, cat) => {
    cat = cat || "KILLS";
    const size = 45;
    const slots = fill(size);
    const label = { KILLS: "§c§lTop Kills", DEATHS: "§4§lTop Morts", RICHEST: "§6§lTop Richesse", FACTIONS: "§b§lTop Royaumes", CHAT_REACTIONS: "§d§lTop Réactions Chat" }[cat];
    slots[4] = I("BOOK", label, ["§7Affichage des meilleurs joueurs/royaumes."]);
    if (!s.empty) {
      slots[10] = I(cat === "FACTIONS" ? "SHIELD" : "PLAYER_HEAD", "🥇 §e#1 §fApercu", ["§7Valeur: §60"]);
    }
    nav(slots, size, true, false);
    return { id: "leaderboard_cat", title: "§8[§6Cantale§8] §7Classement: " + cat, size, slots, source: "LeaderboardCategoryUI.java", open: "LeaderboardUI", permission: "joueur", clicks: { 36: { back: true }, 40: { close: true } } };
  };

  builders.wanted = (s) => {
    const size = 45;
    const slots = fill(size);
    slots[4] = I("SKELETON_SKULL", "§c§lWanted — Avis de Recherche", ["§7Visualisez les primes actives sur les joueurs.", "§7Éliminez ces cibles pour récupérer les Cantox !"]);
    if (s.empty) slots[22] = I("PAPER", "§cAucune prime active", ["§7Tous les criminels ont été capturés !"]);
    else slots[10] = I("PLAYER_HEAD", "§c§lRival", ["§6Prime : §e5000 Cantox", "§7Raison : §fdémo aperçu"]);
    nav(slots, size, true, false);
    return { id: "wanted", title: "§8[§6Cantale§8] §cPrimes Actives (Wanted)", size, slots, source: "WantedUI.java", open: "/wanted  /wanted list  /prime", permission: "joueur", clicks: { 36: { back: true }, 40: { close: true } } };
  };

  builders.trade = () => {
    const size = 27;
    const slots = fill(size);
    slots[13] = I("DIAMOND", "§6§lSystème d'Échange", ["§7Échangez des items et de l'argent", "§7avec d'autres joueurs"]);
    slots[11] = I("PLAYER_HEAD", "§eNouvel échange", ["§7Envoyer une demande à un joueur"]);
    slots[15] = I("GOLD_INGOT", "§eAjouter de l'argent", ["§7Dans la fenêtre d'échange, cliquez sur", "§7le lingot d'or puis tapez le montant"]);
    slots[22] = I("REDSTONE", "§cAucun échange en cours", ["§7Utilisez /trade <joueur>"]);
    nav(slots, size, true, false);
    return { id: "trade", title: "§8[§6Cantale§8] §7Trade", size, slots, source: "TradeUI.java", open: "menu /cantale → Trade ; /trade sans arg ouvre le sélecteur", permission: "joueur", clicks: { 11: "player_selector_trade", 22: { close: true }, 18: { back: true } } };
  };

  builders.trade_session = (s) => {
    const size = 54;
    const slots = fill(size, "GRAY_STAINED_GLASS_PANE");
    for (let row = 0; row < 6; row++) {
      for (let col = 0; col < 4; col++) {
        slots[row * 9 + col] = null;
        slots[row * 9 + (8 - col)] = null;
      }
    }
    slots[0] = I("DIAMOND", "§fDiamond", [], { count: 3 });
    slots[4] = I("GOLD_INGOT", "§eVotre argent : §60 Cantox", ["§7Clic pour saisir un montant", "§7(tapez §f0 §7ou §cannuler §7dans le chat)"]);
    slots[13] = I("GOLD_NUGGET", "§eSon argent : §60 Cantox");
    slots[22] = I("CLOCK", "§eStatut de l'échange", ["§7En attente des confirmations", "§7Toute modification réinitialise les confirmations"]);
    slots[31] = I("RED_DYE", "§cCamille n'a pas encore confirmé");
    slots[40] = I("RED_DYE", "§c§lConfirmer l'échange", ["§7Vérifiez l'offre adverse avant de confirmer"]);
    slots[49] = I("BARRIER", "§c§lAnnuler l'échange", ["§7Les items posés sont rendus à chacun"]);
    return { id: "trade_session", title: "§8Échange : §eCamille", size, slots, source: "TradeSessionUI.java", open: "/trade <joueur> après acceptation", permission: "joueurs concernés", clicks: { 49: { close: true } } };
  };

  builders.player_selector_trade = (s) => playerSelector("§8[§6Cantale§8] §7Sélectionner un joueur", "trade_session");
  builders.player_selector_invite = () => playerSelector("§7Inviter un joueur", null);
  builders.player_selector_pay = () => playerSelector("§7Payer un joueur", null);
  function playerSelector(title, next) {
    const size = 45;
    const slots = fill(size);
    slots[4] = I("COMPASS", "§6§lSélectionner un joueur", ["§7Cliquez sur un joueur"]);
    ["Camille", "Louis", "Ines"].forEach((n, i) => {
      slots[10 + i] = I("PLAYER_HEAD", "§e" + n, ["§7Clic pour sélectionner"]);
    });
    nav(slots, size, true, false);
    const clicks = { 36: { back: true }, 40: { close: true } };
    if (next) { clicks[10] = next; clicks[11] = next; clicks[12] = next; }
    else { clicks[10] = { chat: "§7Sélection : action chat / commande." }; }
    return { id: "player_selector", title, size, slots, clicks, source: "PlayerSelectorUI.java", open: "trade / invite / pay", permission: "joueur" };
  }

  builders.world_map = () => {
    const size = 54;
    const slots = {};
    for (let row = 0; row < 4; row++) {
      slots[row * 9] = pane();
      slots[row * 9 + 8] = pane();
      for (let col = 0; col < 7; col++) {
        slots[row * 9 + 1 + col] = I("FILLED_MAP", "§eZone §6" + (col * 128) + "§7, §6" + (row * 128), ["§7Tuile 128×128 blocs", "§8Clic gauche : s'y téléporter", "§8Clic droit : claim / claim renforcé / infos", "§8Clic molette : recentrer ici"]);
      }
    }
    slots[36] = I("ORANGE_DYE", "§e§lZoom −", ["§7Actuel : §e4 §7bloc(s)/px", "§7Max : §e16 §7(vue large)"]);
    slots[37] = I("LIME_DYE", "§a§lZoom +", ["§7Actuel : §e4 §7bloc(s)/px", "§7Min : §e1 §7(précision chunk)"]);
    slots[38] = I("RECOVERY_COMPASS", "§b§lMa position", ["§7Recentrer la carte sur toi"]);
    slots[39] = I("PAPER", "§f§lInfos", ["§7Monde : §eworld_factions", "§7Centre : §e128§7, §e-64", "§7Zoom : §e4 §7bloc(s)/px", "", "§7Clique une tuile pour les détails du chunk."]);
    slots[40] = I("OAK_FENCE", "§6Claims : §aON", ["§7Affiche les territoires colorés par relation"]);
    slots[41] = I("TORCH", "§6Marqueurs : §aON", ["§7Warps (cyan/or), tes homes (vert), f spawn (orange)"]);
    slots[42] = I("GRASS_BLOCK", "§6Terrain : §aON", ["§7Relief réel (avec cache) ou grille simple"]);
    slots[43] = I("BOOK", "§e§lLégende", ["§aVert §7= ton royaume §8│ §5Violet §7= claim renforcé", "§bBleu §7= allié §8│ §cRouge §7= en guerre", "§6Orange §7= autre royaume"]);
    slots[44] = I("FILLED_MAP", "§d§lMinimap", ["§7Reçois une carte live à tenir en main", "§7(terrain + claims + ta position)"]);
    nav(slots, size, true, true);
    return { id: "world_map", title: "§8[§6Cantale§8] §7Carte du monde", size, slots, source: "WorldMapUI.java — /carte retiré du plugin.yml ; GUI encore dans le code", open: "historique /carte · minimap Paper", permission: "joueur", deprecated: true, clicks: { 10: "world_map_tile", 45: { back: true }, 49: { close: true } } };
  };

  builders.world_map_tile = () => {
    const size = 27;
    const slots = fill(size);
    slots[4] = I("MAP", "§6§lworld_factions", ["§7Chunk : §e8§7, §e-4", "§7Blocs : §e128§7, §e-64"]);
    slots[10] = I("ENDER_PEARL", "§a§lTéléporter", ["§7Centre de la tuile"]);
    slots[12] = I("IRON_SHOVEL", "§c§lUnclaim", ["§7Libérer ce chunk"]);
    slots[14] = I("OBSIDIAN", "§5§lClaim renforcé", ["§7Officier+"]);
    nav(slots, size, true, false);
    return { id: "world_map_tile", title: "§8[§6Carte§8] §7Chunk §e8§7, §e-4", size, slots, source: "WorldMapTileActionUI.java", open: "clic tuile carte", permission: "joueur", clicks: { 18: { back: true }, 22: { close: true } } };
  };

  builders.rshop_buy = () => {
    const size = 27;
    const slots = fill(size);
    slots[4] = I("WHEAT", "§fWheat", ["§7Prix unitaire : §650 Cantox", "§7Stock : §e32"], { count: 1 });
    slots[11] = I("LIME_CONCRETE", "§aAcheter x1", ["§7Total : §650 Cantox", "§eClic pour acheter"]);
    slots[13] = I("LIME_CONCRETE", "§aAcheter x16", ["§7Total : §6800 Cantox", "§eClic pour acheter"]);
    slots[15] = I("GRAY_CONCRETE", "§8Acheter x64", ["§7Total : §63200 Cantox", "§cStock insuffisant"]);
    slots[18] = I("CHEST", "§eRéapprovisionner", ["§7Ouvre le coffre vanilla", "§7Le stock du shop est le contenu du coffre"]);
    slots[22] = I("ANVIL", "§eConfigurer", ["§7Item, prix, retrait du shop"]);
    nav(slots, size, false, true);
    return { id: "rshop_buy", title: "§8[§6Cantale§8] §7Shop de royaume", size, slots, source: "KingdomShopBuyUI.java", open: "clic coffre rshop · /rshop", permission: "tout joueur achète ; gérer = officier+", clicks: { 22: "rshop_config", 26: { refresh: true } } };
  };

  builders.rshop_config = () => {
    const size = 27;
    const slots = fill(size);
    slots[4] = I("WHEAT", "§fWheat");
    slots[11] = I("HOPPER", "§eDéfinir l'item", ["§7Prend l'item tenu en main", "§cMain vide"]);
    slots[13] = I("GOLD_INGOT", "§eDéfinir le prix", ["§7Prix actuel : §650 Cantox / unité", "§7Tapez le prix dans le chat"]);
    slots[15] = I("BARRIER", "§cRetirer le shop", ["§7Le coffre et son contenu restent"]);
    nav(slots, size, true, true);
    return { id: "rshop_config", title: "§8[§6Cantale§8] §7Configurer le shop", size, slots, source: "KingdomShopConfigUI.java", open: "/rshop item · bouton Configurer", permission: "officier+", clicks: { 18: { back: true }, 22: { close: true } } };
  };

  builders.harvest = () => {
    const size = 36;
    const slots = {};
    for (let i = 27; i < 36; i++) slots[i] = pane("GRAY_STAINED_GLASS_PANE");
    slots[30] = I("LIME_CONCRETE", "§a§lDéposer", ["§7Convertit le blé en points royaume."]);
    slots[32] = I("RED_CONCRETE", "§c§lAnnuler", ["§7Ferme et te rend les items."]);
    slots[31] = I("WHEAT", "§e§lBlé", ["§7Place uniquement du blé."]);
    return { id: "harvest", title: "&8[&6Récolte&8] &eBlé", size, slots, source: "HarvestDepositUI.java", open: "/recolte  /harvest  (event HARVEST actif)", permission: "membre, event actif", kind: "harvest", clicks: { 32: { close: true } } };
  };

  builders.crate_open = () => {
    const size = 27;
    const slots = {};
    for (let i = 0; i < size; i++) slots[i] = pane("BLUE_STAINED_GLASS_PANE");
    slots[0] = pane("LIGHT_BLUE_STAINED_GLASS_PANE");
    slots[8] = pane("LIGHT_BLUE_STAINED_GLASS_PANE");
    slots[18] = pane("LIGHT_BLUE_STAINED_GLASS_PANE");
    slots[26] = pane("LIGHT_BLUE_STAINED_GLASS_PANE");
    slots[13] = I("CHEST", "§9§lOuverture...", ["§7La clef tourne dans la serrure..."]);
    return { id: "crate_open", title: "&8⚔ &9Trésor Public &8⚔", size, slots, source: "CrateOpenUI.java", open: "clic-droit coffre spawn avec clef Rare", permission: "tenir la clef", clicks: {} };
  };

  builders.pc = (s) => chestGui("pc", "§6Coffre Privé §7#1", s.pcSize, "/pc", "joueur · taille 27 / 36 / 54 selon prestige");
  builders.pc2 = (s) => chestGui("pc2", "§6Coffre Privé §7#2", s.staff ? 54 : 27, "/pc2", "2e coffre : prestige P4+ ou VIP");
  builders.pc3 = (s) => chestGui("pc3", "§6Coffre Privé §7#3", s.staff ? 54 : 45, "/pc3", "3e coffre : prestige P6 ou GOAT");
  builders.ec = (s) => chestGui("ec", s.ecSize > 27 ? "§5Ender Chest §7(54)" : "§5Ender Chest", s.ecSize, "/ec", "27 vanilla dès P0, 54 dès P3 ou QoL Couronnes");
  builders.admin_pc = (s) => chestGui("admin_pc", "§c[Staff] §6Coffre Privé §7#1 §8— §eCamille", 54, "/adminpc  /apc", "cantale.moderator");
  builders.admin_ec = () => chestGui("admin_ec", "§c[Staff] §5Ender Chest §8— §eCamille", 54, "/adminec  /aec", "cantale.moderator");

  function chestGui(id, title, size, open, permission) {
    const slots = {};
    if (size >= 54) slots[53] = I("ARROW", "§eSuivant", ["§7Cliquez pour ouvrir le coffre suivant"]);
    return { id, title, size, slots, source: "PrivateChestService.java", open, permission, kind: "chest", clicks: {} };
  }

  builders.admin_inv = (s) => {
    const size = 54;
    const slots = {};
    slots[0] = I("DIAMOND_SWORD", "§fDiamond Sword");
    slots[36] = I("NETHERITE_HELMET", "§fCasque");
    slots[40] = I("SHIELD", "§fBouclier");
    for (let i = 41; i < 54; i++) slots[i] = I("GRAY_STAINED_GLASS_PANE", "§7[Séparateur — S.36-39: Armure | S.40: Offhand]");
    return { id: "admin_inv", title: "§c[Staff] Inventaire — §eCamille", size, slots, source: "AdminInvCommand.java", open: "/admininv  /ainv  /seeinv", permission: "cantale.moderator", kind: "chest", clicks: {} };
  };

  builders.last_death = (s) => {
    const size = 54;
    const slots = fill(size);
    slots[4] = I("SKELETON_SKULL", "§c§lInventaire à la mort", ["§7Joueur : §eCamille", "§7Lecture seule — aucun item n'est restitué", "§8Stockage · armure · main secondaire"]);
    slots[0] = I("GRAY_STAINED_GLASS_PANE", "§7Bottes", ["§8Vide"]);
    slots[1] = I("GRAY_STAINED_GLASS_PANE", "§7Jambières", ["§8Vide"]);
    slots[2] = I("GRAY_STAINED_GLASS_PANE", "§7Plastron", ["§8Vide"]);
    slots[3] = I("GRAY_STAINED_GLASS_PANE", "§7Casque", ["§8Vide"]);
    slots[8] = I("GRAY_STAINED_GLASS_PANE", "§7Main secondaire", ["§8Vide"]);
    slots[9] = I("IRON_PICKAXE", "§fIron Pickaxe");
    slots[49] = I("BARRIER", "§c§l✕ Fermer", ["§7Fermer (aucun item pris)"]);
    return { id: "last_death", title: "§8[§6Cantale§8] §7Mort — Camille", size, slots, source: "LastDeathInventoryUI.java", open: "/lastdeath <joueur> (admin, ou modo + /moderation trace)", permission: "cantale.admin / moderator+trace", clicks: { 49: { close: true } } };
  };

  builders.workbench = () => ({
    id: "workbench", title: "Crafting", size: 0, slots: {}, kind: "craft",
    source: "WorkbenchCommand.java → player.openWorkbench", open: "/workbench  /wb  /craft",
    permission: "VIP / GOAT", clicks: {},
  });

  builders.ender_vanilla = () => ({
    id: "ender_vanilla", title: "Ender Chest", size: 27, slots: {}, kind: "chest",
    source: "PrivateChestService.openEnderChest — 27 slots vanilla si P0–P2 sans QoL", open: "/ec (P0)",
    permission: "joueur", clicks: {},
  });

  function confirm(id, title, message) {
    const size = 27;
    const slots = fill(size);
    slots[4] = I("PAPER", "§6§lConfirmation", ["§7" + message]);
    slots[11] = I("LIME_WOOL", "§a§lConfirmer", ["§7Cliquez pour confirmer"]);
    slots[15] = I("RED_WOOL", "§c§lAnnuler", ["§7Cliquez pour annuler"]);
    return { id, title, size, slots, source: "ConfirmDialogUI.java", open: "dialogues de confirmation", permission: "selon action", clicks: { 11: { back: true }, 15: { back: true } } };
  }
  builders.confirm_leave = (s) => confirm("confirm_leave", "§7Quitter le royaume", "Voulez-vous vraiment quitter " + s.faction + " ?");
  builders.confirm_disband = (s) => confirm("confirm_disband", "§7Supprimer le royaume", "Voulez-vous vraiment SUPPRIMER " + s.faction + " ? Cette action est IRRÉVERSIBLE.");
  builders.confirm_ah = () => confirm("confirm_ah", "§7Confirmer l'achat AH", "Acheter §eDIAMOND §7x16 §7pour §61920 §7Cantox §8(120/u) §7?");
  builders.confirm_ah_cancel = () => confirm("confirm_ah_cancel", "§7Annuler la vente", "Annuler §eGOLDEN_APPLE §7x8 §7et récupérer l'item ?");
  builders.confirm_pasdic = () => confirm("confirm_pasdic", "§5§lclaim renforcé", "Convertir ce chunk en claim renforcé (banque de royaume) ?");

  builders.item_view = (s, itemId) => {
    const all = global.CantaleItems.allCustom();
    const it = all[itemId] || all.CANTALAME;
    const size = 27;
    const slots = fill(size);
    slots[13] = { mat: it.material, name: it.name, lore: it.lore, texture: it.texture, glint: it.glint, customId: it.id };
    nav(slots, size, false, false);
    return { id: "item_view", title: "§8[§6Cantale§8] §7Item custom", size, slots, source: "CustomItemManager / CrateManager", open: "/preview give <id>  /customitem  /i", permission: "aperçu (give réel = admin)", clicks: { 22: { close: true } }, itemId: it.id };
  };

  const CATALOG = [
    { id: "main", label: "Menu principal", group: "Menus" },
    { id: "faction", label: "Royaume", group: "Royaume" },
    { id: "faction_members", label: "Membres", group: "Royaume" },
    { id: "member_action", label: "Actions membre", group: "Royaume" },
    { id: "faction_claims", label: "Claims", group: "Royaume" },
    { id: "claim_action", label: "Actions claim", group: "Royaume" },
    { id: "faction_bank", label: "Banque", group: "Royaume" },
    { id: "faction_bank_history", label: "Historique banque", group: "Royaume" },
    { id: "faction_perms", label: "Permissions", group: "Royaume" },
    { id: "faction_warps", label: "Warps publics", group: "Royaume" },
    { id: "warp_action", label: "Actions warp", group: "Royaume" },
    { id: "faction_map", label: "Carte des claims", group: "Royaume" },
    { id: "faction_homes", label: "Homes royaume (retiré)", group: "Royaume" },
    { id: "faction_power", label: "Pouvoir (retiré S1)", group: "Royaume" },
    { id: "shop", label: "Boutique Admin", group: "Économie" },
    { id: "shop_cat", label: "Shop catégorie", group: "Économie" },
    { id: "auction", label: "Hôtel des ventes", group: "Économie" },
    { id: "auction_mine", label: "Mes ventes", group: "Économie" },
    { id: "economy", label: "Économie", group: "Économie" },
    { id: "rshop_buy", label: "Rshop achat", group: "Économie" },
    { id: "rshop_config", label: "Rshop config", group: "Économie" },
    { id: "profile", label: "Profil", group: "Joueur" },
    { id: "stats", label: "Statistiques", group: "Joueur" },
    { id: "tags", label: "Tags", group: "Joueur" },
    { id: "life", label: "Vies (reliquat hors S1)", group: "Reliquats", reliquat: true },
    { id: "mondes", label: "Mondes", group: "Joueur" },
    { id: "quests", label: "Quêtes", group: "Progression" },
    { id: "quests_solo_select", label: "Quêtes solo périodes", group: "Progression" },
    { id: "quests_solo", label: "Quêtes solo liste", group: "Progression" },
    { id: "quests_fac_select", label: "Quêtes royaume périodes", group: "Progression" },
    { id: "quests_faction", label: "Quêtes royaume liste", group: "Progression" },
    { id: "collections", label: "Collections", group: "Progression" },
    { id: "collection_cat", label: "Collection catégorie", group: "Progression" },
    { id: "collection_tiers", label: "Collection paliers", group: "Progression" },
    { id: "leaderboard", label: "Classements GUI", group: "Progression" },
    { id: "wanted", label: "Wanted", group: "PvP" },
    { id: "trade", label: "Trade menu", group: "PvP" },
    { id: "trade_session", label: "Trade session", group: "PvP" },
    { id: "player_selector_trade", label: "Sélecteur joueur", group: "PvP" },
    { id: "world_map", label: "Carte du monde Paper", group: "Cartes" },
    { id: "world_map_tile", label: "Action tuile carte", group: "Cartes" },
    { id: "harvest", label: "Dépôt récolte", group: "Events" },
    { id: "crate_open", label: "Ouverture Trésor Public", group: "Events" },
    { id: "pc", label: "Coffre privé #1", group: "Coffres" },
    { id: "pc2", label: "Coffre privé #2", group: "Coffres" },
    { id: "pc3", label: "Coffre privé #3", group: "Coffres" },
    { id: "ec", label: "Ender Chest /ec", group: "Coffres" },
    { id: "ender_vanilla", label: "Ender Chest vanilla 27", group: "Coffres" },
    { id: "workbench", label: "Établi portable", group: "Coffres" },
    { id: "admin_inv", label: "Staff inventaire", group: "Staff" },
    { id: "admin_pc", label: "Staff PC", group: "Staff" },
    { id: "admin_ec", label: "Staff EC", group: "Staff" },
    { id: "last_death", label: "Inventaire mort", group: "Staff" },
    { id: "confirm_leave", label: "Confirm quitter", group: "Dialogues" },
    { id: "confirm_ah", label: "Confirm achat AH", group: "Dialogues" },
    { id: "item_view", label: "Fiche item custom", group: "Items" },
  ];

  function build(id, state, a, b) {
    if (id.startsWith("shop_cat:")) return builders.shop_cat(state, id.split(":")[1], 0);
    if (id.startsWith("collection_cat:")) return builders.collection_cat(state, id.split(":")[1]);
    if (id.startsWith("collection_tiers:")) {
      const p = id.split(":");
      return builders.collection_tiers(state, p[1], p[2]);
    }
    if (id.startsWith("leaderboard_cat:")) return builders.leaderboard_cat(state, id.split(":")[1]);
    if (id.startsWith("item:")) return builders.item_view(state, id.slice(5));
    const fn = builders[id];
    if (!fn) return null;
    return fn(state, a, b);
  }

  global.CantaleGuis = { CATALOG, build, builders };
})(window);
