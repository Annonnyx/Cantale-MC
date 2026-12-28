/* Moteur d'aperçu : rendu inventaire, tooltips, console, navigation. */
(function () {
  const $ = (id) => document.getElementById(id);
  const logEl = $("chat-log");
  const overlay = $("overlay");
  const shell = $("gui-shell");
  const tooltip = $("tooltip");
  const input = $("chat-input");

  const state = {
    player: "Apercu",
    faction: "Oriflamme",
    inFaction: true,
    balance: 10000,
    bank: 25000,
    members: 5,
    claims: 3,
    maxClaims: 8,
    kPrestige: 1,
    pcSize: 27,
    ecSize: 27,
    empty: false,
    livesOn: false,
    reliquatsOn: false,
    staff: false,
    history: [],
    current: null,
    shopPage: 0,
    shopCat: "BLOCS",
  };

  function chat(line) {
    const div = document.createElement("div");
    div.className = "line";
    div.innerHTML = McFormat.mcToHtml(line);
    logEl.appendChild(div);
    logEl.scrollTop = logEl.scrollHeight;
  }

  function applyMode(mode) {
    state.empty = mode === "empty";
    state.inFaction = mode !== "nofaction";
    if (!state.inFaction) state.faction = "Oriflamme";
  }

  function textureFor(item) {
    if (!item) return null;
    if (item.texture) return item.texture;
    if (item.customId && CantaleItems.allCustom()[item.customId] && CantaleItems.allCustom()[item.customId].texture) {
      return CantaleItems.allCustom()[item.customId].texture;
    }
    const mat = (item.mat || "").toLowerCase();
    if (!mat) return null;
    return "assets/vanilla/item/" + mat + ".png";
  }

  function bindIcon(img, item) {
    const primary = textureFor(item);
    const mat = (item.mat || "").toLowerCase();
    img.src = primary;
    img.alt = item.mat || "";
    img.onerror = function () {
      if (img.dataset.fallback === "2") {
        img.style.display = "none";
        return;
      }
      if (img.dataset.fallback !== "1") {
        img.dataset.fallback = "1";
        img.src = "assets/vanilla/block/" + mat + ".png";
      } else {
        img.dataset.fallback = "2";
        img.src = "assets/vanilla/block/" + mat + "_side.png";
      }
    };
  }

  function closeGui() {
    overlay.classList.remove("open");
    document.body.classList.remove("gui-open");
    shell.innerHTML = "";
    state.current = null;
    tooltip.style.display = "none";
  }

  function isVieRuneReliquatItem(it) {
    return it && (it.id === "VIE" || it.id === "RUNE_FORTIFICATION");
  }

  function openGui(id, push) {
    if (id === "leaderboard") {
      chat("§7LeaderboardUI existe encore dans le code. /top S1 répond en chat.");
    }
    if (id === "life" && !state.reliquatsOn) {
      chat("§8[§6Cantale§8] §7LifeUI est un reliquat hors S1. Coche « Démo reliquats vies / runes » pour l'aperçu.");
      return;
    }
    const gui = CantaleGuis.build(id, state);
    if (!gui) {
      chat("§cGUI inconnue : " + id);
      return;
    }
    if (push !== false && state.current) state.history.push(state.current);
    state.current = gui;
    renderGui(gui);
    overlay.classList.add("open");
    document.body.classList.add("gui-open");
    highlightList(gui.id);
    updateInfo(gui);
  }

  function goBack() {
    const prev = state.history.pop();
    if (prev) {
      state.current = prev;
      renderGui(prev);
      updateInfo(prev);
    } else closeGui();
  }

  function updateInfo(gui) {
    $("info-strip").innerHTML =
      "<strong>" + McFormat.stripMc(gui.title) + "</strong><br>" +
      "Source : <code>" + (gui.source || "") + "</code><br>" +
      "Ouverture : " + (gui.open || "—") + "<br>" +
      "Conditions : " + (gui.permission || "—") +
      (gui.deprecated ? "<br><em>Conservé dans le code, plus exposé tel quel en S1.</em>" : "");
  }

  function renderGui(gui) {
    shell.innerHTML = "";
    if (gui.kind === "craft") {
      const box = document.createElement("div");
      box.className = "mc-gui craft";
      const title = document.createElement("div");
      title.className = "mc-title";
      title.innerHTML = McFormat.mcToHtml("§8Crafting");
      box.appendChild(title);
      shell.appendChild(box);
      return;
    }

    const rows = Math.max(1, Math.ceil((gui.size || 54) / 9));
    const box = document.createElement("div");
    box.className = "mc-gui chest";
    const topH = 17 + rows * 18;
    const botH = 97;
    const chestH = 114 + rows * 18;
    box.style.width = "176px";
    box.style.height = chestH + "px";
    box.style.background = "transparent";
    box.style.border = "0";
    box.style.boxShadow = "none";

    const top = document.createElement("div");
    top.className = "mc-chest-part";
    top.style.height = topH + "px";
    top.style.backgroundImage = "url('assets/pack/gui/generic_54.png')";
    top.style.backgroundSize = "176px 222px";
    top.style.backgroundPosition = "top left";
    box.appendChild(top);

    const bot = document.createElement("div");
    bot.className = "mc-chest-part";
    bot.style.top = topH + "px";
    bot.style.height = botH + "px";
    bot.style.backgroundImage = "url('assets/pack/gui/generic_54.png')";
    bot.style.backgroundSize = "176px 222px";
    bot.style.backgroundPosition = "0 -125px";
    box.appendChild(bot);

    const title = document.createElement("div");
    title.className = "mc-title";
    title.innerHTML = McFormat.mcToHtml(gui.title);
    box.appendChild(title);

    const grid = document.createElement("div");
    grid.className = "mc-grid";
    grid.style.top = "17px";
    for (let i = 0; i < gui.size; i++) {
      grid.appendChild(makeSlot(gui, i, gui.slots[i]));
    }
    box.appendChild(grid);

    const invLabel = document.createElement("div");
    invLabel.id = "player-inv-label";
    invLabel.style.top = topH + 4 + "px";
    invLabel.textContent = "Inventaire";
    box.appendChild(invLabel);

    const pgrid = document.createElement("div");
    pgrid.className = "mc-grid";
    pgrid.style.top = topH + 14 + "px";
    const demoInv = playerInvItems();
    for (let i = 0; i < 36; i++) {
      pgrid.appendChild(makeSlot({ clicks: {} }, i, demoInv[i] || null, true));
    }
    box.appendChild(pgrid);

    shell.appendChild(box);
  }

  function playerInvItems() {
    const items = [];
    items[27] = { mat: "DIAMOND_PICKAXE", name: "§fDiamond Pickaxe", lore: [] };
    items[28] = { mat: "COOKED_BEEF", name: "§fSteak", lore: [], count: 16 };
    const custom = CantaleItems.CUSTOM.CANTALAME;
    items[29] = { mat: custom.material, name: custom.name, lore: custom.lore, texture: custom.texture, glint: true };
    return items;
  }

  function makeSlot(gui, index, item, playerSide) {
    const slot = document.createElement("div");
    slot.className = "mc-slot" + (item && item.glint ? " glint" : "");
    if (item) {
      const img = document.createElement("img");
      img.className = "icon";
      bindIcon(img, item);
      slot.appendChild(img);
      if (item.count && item.count > 1) {
        const c = document.createElement("span");
        c.className = "count";
        c.textContent = item.count;
        slot.appendChild(c);
      }
      slot.addEventListener("mousemove", (e) => showTip(e, item));
      slot.addEventListener("mouseleave", hideTip);
    }
    if (!playerSide) {
      slot.addEventListener("click", () => handleClick(gui, index));
    }
    return slot;
  }

  function showTip(e, item) {
    if (!item || (!item.name && !(item.lore && item.lore.length))) {
      tooltip.style.display = "none";
      return;
    }
    let html = "";
    if (item.name && item.name !== " ") html += `<div class="t-name">${McFormat.mcToHtml(item.name)}</div>`;
    (item.lore || []).forEach((line) => {
      html += `<div class="t-lore">${McFormat.mcToHtml(line) || "&nbsp;"}</div>`;
    });
    tooltip.innerHTML = html;
    tooltip.style.display = "block";
    tooltip.style.left = Math.min(e.clientX + 12, window.innerWidth - 300) + "px";
    tooltip.style.top = Math.min(e.clientY + 12, window.innerHeight - 40) + "px";
  }
  function hideTip() { tooltip.style.display = "none"; }

  function handleClick(gui, slot) {
    const action = gui.clicks && gui.clicks[slot];
    if (!action) return;
    if (action === true) return;
    if (typeof action === "string") {
      if (action.startsWith("shop_cat:")) {
        state.shopCat = action.split(":")[1];
        state.shopPage = 0;
        openGui(action);
        return;
      }
      openGui(action);
      return;
    }
    if (action.close) { closeGui(); return; }
    if (action.back) { goBack(); return; }
    if (action.refresh) { renderGui(gui); return; }
    if (action.cmd) { runCommand("/" + action.cmd); return; }
    if (action.chat) { chat(action.chat); return; }
    if (typeof action.page === "number") {
      const next = CantaleGuis.builders.shop_cat(state, gui.catId || state.shopCat, action.page);
      state.current = next;
      renderGui(next);
      updateInfo(next);
    }
  }

  function runCommand(raw) {
    let line = raw.trim();
    if (!line) return;
    chat("§7> " + line);
    if (line.startsWith("/")) line = line.slice(1);
    const parts = line.split(/\s+/);
    const label = (parts[0] || "").toLowerCase();
    const args = parts.slice(1);

    if (label === "help" || label === "?") {
      chat("§6Commandes GUI : §e/cantale /f /r /ah /hdv /shop /quetes /collections /profile /mondes /pc /ec /wanted /trade /recolte");
      chat("§6Items : §e/preview list §7· §e/preview give CANTALAME §7· §e/customitem pickantaxe_iron_3x3 §7· §e/i");
      chat("§6Aperçu : §e/gui <id> §7· §e/map §7· §e/hud");
      chat("§7Boutique Couronnes : §e/boutique §7(chat, site) — pas d'inventaire Paper.");
      return;
    }

    if (label === "preview" || label === "i" || label === "items") {
      handlePreview(label, args);
      return;
    }
    if (label === "gui") {
      if (!args[0]) { chat("§cUsage : /gui <id>"); return; }
      state.history = [];
      openGui(args[0], false);
      return;
    }
    if (label === "hud") {
      $("hud-layer").style.display = $("hud-layer").style.display === "none" ? "" : "none";
      return;
    }
    if (label === "map") {
      $("map-screen").classList.add("open");
      drawMaps();
      return;
    }

    if (label === "customitem") {
      if (!state.staff) { chat("§cVous n'avez pas la permission d'utiliser cette commande. (coche Staff)"); return; }
      if (!args[0]) {
        chat("§8[§6Cantale§8] §7=== Items Custom ===");
        Object.keys(CantaleItems.CUSTOM).forEach((id) => {
          if (id === "VIE" || id === "RUNE_FORTIFICATION" || id === "STATIO_LYTRAS") return;
          chat("§7  - §e" + id.toLowerCase());
        });
        return;
      }
      giveItem(args[0]);
      return;
    }

    if ((label === "r" || label === "f" || label === "faction" || label === "royaume") && args.length) {
      handleFactionSub(args);
      return;
    }
    if ((label === "ah" || label === "hdv" || label === "auction") && args[0]) {
      const sub = args[0].toLowerCase();
      if (sub === "my") { state.history = []; openGui("auction_mine", false); return; }
      if (sub === "list" || sub === "browse") { state.history = []; openGui("auction", false); return; }
      chat("§7/ah sell|buy|cancel — chat. GUI : /ah ou /ah my.");
      return;
    }
    if (label === "quetes" || label === "quests") {
      state.history = [];
      if (args[0] && args[0].toLowerCase().startsWith("royaume")) openGui("quests_faction", false);
      else openGui("quests", false);
      return;
    }
    if (label === "boutique" || label === "store") {
      chat("§8[§6Couronnes§8] §7Solde : §d0 Couronnes");
      chat("§8[§6Couronnes§8] §7La boutique cosmétique est sur §ehttps://cantale.world/boutique");
      chat("§8[§6Couronnes§8] §7Paliers : Commun 10 · Rare 45 · Épique 250 · Mythique 1 000 · Légendaire ticket d'or.");
      chat("§8[§6Couronnes§8] §7Les Cantox ne se vendent jamais. Les Couronnes ne deviennent jamais des Cantox.");
      chat("§8[§6Couronnes§8] §7Légendaire : §e/boutique ticket");
      chat("§8[§6Couronnes§8] §7Abonnement QoL 30 jours : §e/boutique qol §7(250 Couronnes).");
      chat("§8[§6Couronnes§8] §7Roulette hebdo : §e/boutique roulette §7puis §ehttps://cantale.world/boutique");
      chat("§8[§6Couronnes§8] §7Abonnements : Aventurier 2,99 € · VIP 5,99 € · GOAT 13,99 € / mois. Paiement bientôt.");
      return;
    }
    if (label === "crate") {
      chat("§8[§6Cantale§8] §7Aperçu caisses : Cantox, items vanilla, outils Cantale, spawners, Couronnes.");
      chat("§8[§6Cantale§8] §7Plus de vies, plus de runes, plus de Statio-Lytras.");
      openGui("crate_open");
      return;
    }
    if (label === "leaderboard" || label === "top" || label === "lb") {
      chat("§6=== Classements de royaume S1 ===");
      chat("§7/top pvp · build · eco · events  (chat)");
      chat("§7/leaderboard kills|deaths|richest|factions  (chat)");
      chat("§7GUI historique : §e/gui leaderboard");
      return;
    }
    if (label === "balance" || label === "bal" || label === "money") {
      chat("§8[§6Cantale§8] §7Solde : §6" + state.balance + " §7Cantox");
      return;
    }
    if (label === "rshop" || label === "fshop") {
      if (!args[0] || args[0] === "list") {
        chat("§8[§6RShop§8] §7Shops : §e1§7/§e2");
        chat("§7- §eworld_factions 128 64 -64 §8· §fWHEAT §8· §650 Cantox");
        chat("§7Clic sur le coffre → GUI d'achat.");
        return;
      }
      state.history = [];
      openGui("rshop_buy", false);
      return;
    }
    if (label === "shop" && args[0]) {
      chat("§7/shop buy|sell en chat. Sans argument : GUI catégories.");
      return;
    }
    if (label === "trade" && args[0] && args[0] !== "accept") {
      state.history = [];
      openGui("trade_session", false);
      chat("§8[§6Cantale§8] §7Demande envoyée (aperçu : session ouverte).");
      return;
    }
    if (label === "ec") {
      state.history = [];
      openGui(state.ecSize > 27 ? "ec" : "ender_vanilla", false);
      return;
    }
    if (label === "mondes" && args[0]) {
      chat("§8[§6Cantale§8] §7Téléportation vers §e" + args[0] + "§7 (aperçu).");
      return;
    }
    if (label === "wanted" || label === "prime" || label === "primes") {
      const sub = (args[0] || "list").toLowerCase();
      if (!args[0] || sub === "list") {
        state.history = [];
        openGui("wanted", false);
        chat("§7Chasseur : §e/wanted join §7· quitter : §e/wanted leave");
        return;
      }
      chat("§7/wanted " + sub + " — chat. Liste : §e/wanted§7 ou §e/wanted list§7.");
      return;
    }

    const cmd = CantaleCommands.index[label];
    if (!cmd) {
      chat("§cCommande inconnue. /help");
      return;
    }
    if (cmd.perm === "staff" && !state.staff) {
      chat("§cPermission refusée (coche Staff / admin dans la barre d'état).");
      return;
    }
    if (cmd.gui) {
      state.history = [];
      openGui(cmd.gui, false);
      return;
    }
    if (cmd.chat) {
      chat(cmd.chat.replace("{balance}", String(state.balance)));
      return;
    }
    chat("§7" + (cmd.help || "Commande reconnue, pas de GUI."));
  }

  function handleFactionSub(args) {
    const sub = args[0].toLowerCase();
    state.history = [];
    if (sub === "bank") { openGui("faction_bank", false); return; }
    if (sub === "map") { openGui("faction_map", false); return; }
    if (sub === "perms" || sub === "permissions") {
      if (args[1]) { chat("§7/r perms <grade> = chat. Sans grade : GUI."); return; }
      openGui("faction_perms", false); return;
    }
    if (sub === "power" || sub === "pouvoir") {
      chat("§8[§6Cantale§8] §cLe pouvoir est retiré. Les quotas suivent le prestige : §e/r prestige§c.");
      return;
    }
    if (sub === "members" || sub === "membres") {
      chat("§6=== Membres de " + state.faction + " ===");
      chat("§7GUI membres : menu /r → Membres, ou §e/gui faction_members");
      return;
    }
    if (sub === "prestige") {
      chat("§8[§6Prestige§8] §7Royaume §eR" + state.kPrestige);
      return;
    }
    chat("§7Sous-commande /r " + sub + " — voir le menu §e/r§7 pour les GUI.");
  }

  function handlePreview(label, args) {
    if (label === "i" || label === "items" || !args[0] || args[0] === "list") {
      if (args[0] && args[0] !== "list" && label === "preview") {
        /* fallthrough */
      } else if (!args[0] || args[0] === "list" || label === "i" || label === "items") {
        if ((label === "i" || label === "items") && args[0]) {
          giveItem(args[0]);
          return;
        }
        chat("§6Items custom S1 :");
        Object.values(CantaleItems.allCustom()).forEach((it) => {
          if (isVieRuneReliquatItem(it) && !state.reliquatsOn) return;
          chat((it.deprecated ? "§8" : "§e") + it.id + " §7— " + McFormat.stripMc(it.name));
        });
        if (!state.reliquatsOn) {
          chat("§8Vie / Rune : reliquats hors S1 (case démo, ou /preview give VIE).");
        }
        return;
      }
    }
    if (args[0] === "give" || args[0] === "get" || args[0] === "see") {
      giveItem(args[1]);
      return;
    }
    if (args[0] === "gui") {
      openGui(args[1] || "main");
      return;
    }
    if (args[0] === "list") {
      handlePreview("preview", []);
      return;
    }
    giveItem(args[0]);
  }

  function giveItem(id) {
    if (!id) { chat("§cUsage : /preview give <id>"); return; }
    const key = id.toUpperCase();
    const all = CantaleItems.allCustom();
    const it = all[key] || all[id];
    if (!it) { chat("§cItem inconnu : " + id + " — /preview list"); return; }
    if (isVieRuneReliquatItem(it) && !state.reliquatsOn) {
      chat("§8[§6Cantale§8] §cReliquat hors S1. Fiche d'archive, hors gameplay actuel.");
    } else if (it.deprecated) chat("§8[§6Cantale§8] §cCet item est retiré du gameplay Saison 1. Fiche conservée.");
    else chat("§8[§6Cantale§8] §aAperçu : §e" + McFormat.stripMc(it.name));
    state.history = [];
    openGui("item:" + it.id, false);
  }

  function highlightList(id) {
    document.querySelectorAll(".gui-entry").forEach((el) => {
      el.classList.toggle("active", el.dataset.id === id);
    });
  }

  function renderList(filter) {
    const q = (filter || "").toLowerCase();
    const root = $("gui-list");
    root.innerHTML = "";
    CantaleGuis.CATALOG.forEach((g) => {
      if (g.reliquat && !state.reliquatsOn) return;
      const hay = (g.label + " " + g.id + " " + g.group).toLowerCase();
      if (q && !hay.includes(q)) return;
      const btn = document.createElement("button");
      btn.className = "gui-entry" + (g.reliquat || g.label.includes("retiré") || g.label.includes("S1") ? " deprecated" : "");
      btn.dataset.id = g.id;
      btn.innerHTML = g.label + `<span class="meta">${g.group} · ${g.id}</span>`;
      btn.addEventListener("click", () => { state.history = []; openGui(g.id, false); });
      root.appendChild(btn);
    });
    Object.values(CantaleItems.allCustom()).forEach((it) => {
      if (isVieRuneReliquatItem(it) && !state.reliquatsOn) return;
      const hay = (it.id + " " + McFormat.stripMc(it.name)).toLowerCase();
      if (q && !hay.includes(q)) return;
      const btn = document.createElement("button");
      btn.className = "gui-entry" + (it.deprecated ? " deprecated" : "");
      btn.dataset.id = "item:" + it.id;
      const suffix = isVieRuneReliquatItem(it) ? " · hors S1" : "";
      btn.innerHTML = McFormat.stripMc(it.name) + `<span class="meta">Item · ${it.id}${suffix}</span>`;
      btn.addEventListener("click", () => giveItem(it.id));
      root.appendChild(btn);
    });
  }

  function drawMaps() {
    const mini = $("minimap-canvas").getContext("2d");
    mini.fillStyle = "#1d3a22";
    mini.fillRect(0, 0, 120, 120);
    mini.fillStyle = "#3d6b3a";
    for (let i = 0; i < 40; i++) mini.fillRect((i * 17) % 120, (i * 29) % 120, 10, 8);
    mini.fillStyle = "#55ff55";
    mini.fillRect(50, 50, 20, 20);
    mini.fillStyle = "#ffffff";
    mini.fillRect(58, 58, 4, 4);

    const map = $("map-canvas").getContext("2d");
    map.fillStyle = "#1a2a18";
    map.fillRect(0, 0, 640, 400);
    map.fillStyle = "#2f5a32";
    for (let y = 0; y < 400; y += 16) {
      for (let x = 0; x < 640; x += 16) {
        if ((x + y) % 48 === 0) map.fillRect(x, y, 16, 16);
      }
    }
    map.fillStyle = "rgba(80,200,80,.45)";
    map.fillRect(240, 140, 96, 80);
    map.fillStyle = "#fff";
    map.fillRect(286, 176, 6, 6);
  }

  function drawHudBars() {
    const hearts = $("hearts");
    const food = $("food");
    hearts.innerHTML = "";
    food.innerHTML = "";
    for (let i = 0; i < 10; i++) {
      const h = document.createElement("img");
      h.src = "assets/pack/hud/heart_full.png";
      h.onerror = () => { h.src = "assets/pack/hud/cantale_life_full.png"; };
      hearts.appendChild(h);
      const f = document.createElement("img");
      f.src = "assets/pack/hud/food_full.png";
      food.appendChild(f);
    }
    const hotbar = $("hotbar");
    hotbar.innerHTML = "";
    const demo = playerInvItems();
    for (let i = 0; i < 9; i++) {
      const s = document.createElement("div");
      s.className = "hslot";
      const it = demo[27 + i];
      if (it) {
        const img = document.createElement("img");
        bindIcon(img, it);
        s.appendChild(img);
      }
      hotbar.appendChild(s);
    }
  }

  $("chat-form").addEventListener("submit", (e) => {
    e.preventDefault();
    runCommand(input.value);
    input.value = "";
  });

  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape") {
      if ($("map-screen").classList.contains("open")) $("map-screen").classList.remove("open");
      else if (overlay.classList.contains("open")) closeGui();
      return;
    }
    if ((e.key === "t" || e.key === "T" || e.key === "/") && document.activeElement !== input && document.activeElement !== $("search")) {
      e.preventDefault();
      input.focus();
      input.value = e.key === "/" ? "/" : "";
    }
  });

  overlay.addEventListener("click", (e) => {
    if (e.target === overlay) closeGui();
  });

  $("search").addEventListener("input", () => renderList($("search").value));
  $("state-mode").addEventListener("change", () => {
    applyMode($("state-mode").value);
    if (state.current) renderGui(CantaleGuis.build(state.current.id, state) || state.current);
  });
  $("tog-hud").addEventListener("change", () => {
    $("hud-layer").style.display = $("tog-hud").checked ? "" : "none";
  });
  $("tog-staff").addEventListener("change", () => {
    state.staff = $("tog-staff").checked;
    state.pcSize = state.staff ? 54 : 27;
  });
  $("tog-reliquats").addEventListener("change", () => {
    state.reliquatsOn = $("tog-reliquats").checked;
    state.livesOn = state.reliquatsOn;
    renderList($("search").value);
    refreshCounts();
    if (!state.reliquatsOn && state.current && (state.current.id === "life" || state.current.itemId === "VIE" || state.current.itemId === "RUNE_FORTIFICATION")) {
      closeGui();
    } else if (state.current) {
      const rebuilt = CantaleGuis.build(state.current.id, state, state.current.itemId);
      if (rebuilt) {
        state.current = rebuilt;
        renderGui(rebuilt);
        updateInfo(rebuilt);
      }
    }
    chat(state.reliquatsOn
      ? "§8Démo reliquats : LifeUI, item Vie et rune visibles, hors gameplay S1."
      : "§7Aperçu S1 : respawn libre, sans vies ni runes.");
  });
  $("map-close").addEventListener("click", () => $("map-screen").classList.remove("open"));

  function refreshCounts() {
    const guiCount = CantaleGuis.CATALOG.filter((g) => state.reliquatsOn || !g.reliquat).length;
    const cmdCount = CantaleCommands.COMMANDS.length;
    const itemCount = Object.values(CantaleItems.allCustom()).filter((it) => state.reliquatsOn || !isVieRuneReliquatItem(it)).length;
    $("counts").textContent = guiCount + " GUI · " + cmdCount + " commandes · " + itemCount + " items custom/clefs"
      + (state.reliquatsOn ? " · démo reliquats" : " · S1");
  }
  refreshCounts();

  renderList("");
  drawHudBars();
  drawMaps();
  chat("§6Cantale §7— aperçu des interfaces. Tape §e/help§7 ou §e/cantale§7.");
  chat("§7Les soldes / membres affichés sont un état d'aperçu, pas le serveur live.");
})();
