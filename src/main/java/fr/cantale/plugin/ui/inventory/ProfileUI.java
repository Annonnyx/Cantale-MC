package fr.cantale.plugin.ui.inventory;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.factions.Faction;
import fr.cantale.plugin.rank.PlayerRank;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import org.bukkit.OfflinePlayer;
import fr.cantale.plugin.database.WealthPrivacy;

public class ProfileUI extends BaseUI {

    private final OfflinePlayer target;
    private boolean published;

    public ProfileUI(CantalePlugin plugin, Player player) {
        this(plugin, player, player);
    }

    public ProfileUI(CantalePlugin plugin, Player viewer, OfflinePlayer target) {
        super(plugin, viewer, "§8[§6Cantale§8] §7Profil de " + (target.getName() != null ? target.getName() : "Joueur"), 5);
        this.target = target;
    }

    @Override
    protected void init() {
        fillEmpty();

        boolean isSelf = player.getUniqueId().equals(target.getUniqueId());

        published=WealthPrivacy.visible(plugin,target.getUniqueId());
        boolean allowed=isSelf || published || player.hasPermission("cantale.admin.balance");
        double balance=allowed?plugin.getPlayerDAO().getBalance(target.getUniqueId()):0;
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) head.getItemMeta();
        if (meta != null) {
            meta.setOwningPlayer(target);
            meta.setDisplayName("§6§l" + (target.getName() != null ? target.getName() : "Inconnu"));
            PlayerRank rank = plugin.getRankManager().getRank(target.getUniqueId());
            Faction faction = plugin.getFactionManager().getPlayerFaction(target.getUniqueId());
            java.util.List<String> lore = new java.util.ArrayList<>();
            lore.add("§7Grade: " + formatRank(rank));
            lore.add("§7Royaume: §e" + (faction != null ? faction.getName() : "Aucun"));
            if (plugin.getConfigManager().isLivesGameplayEnabled()) {
                lore.add("§7Vies: §c" + plugin.getLifeManager().getLives(target.getUniqueId()));
            }
            lore.add(allowed?"§7Cantox · §6"+(int)balance:"§7Fortune privée");
            meta.setLore(lore);
            head.setItemMeta(meta);
        }
        setItem(4, head);

        if (isSelf) {
            setItem(11, Material.BOOK, "§eStatistiques", "§7Kills, morts, playtime");
            if (plugin.getConfigManager().isLivesGameplayEnabled()) {
                setItem(13, Material.TOTEM_OF_UNDYING, "§eVies", "§7Gérer vos vies");
            } else {
                setItem(13, Material.COMPASS, "§eMondes", "§7/mondes");
            }
            setIcon(15, MenuIcons.money(), "§eÉconomie", "§7Balance & transactions");
            setItem(17, Material.SHIELD, "§eRoyaume", "§7Votre royaume");

            setItem(21,Material.SPYGLASS,published?"§aFortune publique":"§6Fortune privée",
                    "§7Profil et classement · jeu, site, Discord",published?"§eMasquer":"§ePublier");
            setItem(23,Material.NETHER_STAR,"§6Prestige","§7Progression et paliers");
            setItem(29, Material.RED_BED, "§eHomes", "§7Vos homes");
            setItem(31, Material.ENDER_PEARL, "§eWarps", "§7Warps publics");
            setItem(33, Material.SKELETON_SKULL, "§eWanted", "§7Primes");
            setItem(35, Material.NAME_TAG, "§ePersonnaliser mes Tags", "§7Gérer vos tags et grades affichés");

            boolean bossBarOn = plugin.getPlayerDAO().isBossBarEnabled(player.getUniqueId());
            setItem(27, Material.BEACON,
                    bossBarOn ? "§aBossBar infos" : "§cBossBar infos",
                    "§7Barre d'infos en haut de l'écran",
                    "§7(solde, royaume, events…)",
                    "",
                    bossBarOn ? "§aÉtat : Activée" : "§cÉtat : Désactivée",
                    "§eClic pour " + (bossBarOn ? "désactiver" : "activer"));
        } else {
            PlayerRank rank = plugin.getRankManager().getRank(target.getUniqueId());
            Faction faction = plugin.getFactionManager().getPlayerFaction(target.getUniqueId());

            setItem(11, Material.BOOK, "§eGrade", "§7" + formatRank(rank));
            if (plugin.getConfigManager().isLivesGameplayEnabled()) {
                setItem(13, Material.TOTEM_OF_UNDYING, "§eVies",
                        "§7Vies restantes : §c" + plugin.getLifeManager().getLives(target.getUniqueId()));
            }
            setIcon(15, MenuIcons.money(), "§eÉconomie", allowed?"§7Solde · §6"+(int)balance+" Cantox":"§7Fortune privée");
            setItem(17, Material.SHIELD, "§eRoyaume", "§7" + (faction != null ? faction.getName() : "Aucun"));
        }

        addNavigationBar(true, false);
    }

    @Override
    protected void handleClick(int slot) {
        boolean isSelf = player.getUniqueId().equals(target.getUniqueId());
        if (!isSelf) return;

        NavigationManager nav = plugin.getUIManager().getNavigationManager();
        switch (slot) {
            case 11 -> nav.openUI(player, new StatisticsUI(plugin, player));
            case 13 -> {
                if (plugin.getConfigManager().isLivesGameplayEnabled()) {
                    nav.openUI(player, new LifeUI(plugin, player));
                } else {
                    nav.openUI(player, new MondesUI(plugin, player));
                }
            }
            case 15 -> nav.openUI(player, new EconomyUI(plugin, player));
            case 17 -> nav.openUI(player, new FactionMainUI(plugin, player));
            case 21 -> {
                boolean next=!published;
                nav.openUI(player,new ConfirmDialogUI(plugin,player,"§6Confidentialité",
                        next?"Publier ta fortune sur le profil et les classements ?":"Masquer ta fortune et quitter le classement ?",ok->{
                    if(ok && !WealthPrivacy.change(plugin,player.getUniqueId(),next)) player.sendMessage("§cÉchec de l’enregistrement.");
                    nav.goBack(player);
                }));
            }
            case 23 -> player.performCommand("prestige");
            case 27 -> {
                boolean next = !plugin.getPlayerDAO().isBossBarEnabled(player.getUniqueId());
                plugin.getPlayerDAO().setBossBarEnabled(player.getUniqueId(), next);
                if (plugin.getRotatingBossBarManager() != null) {
                    plugin.getRotatingBossBarManager().setPlayerEnabled(player, next);
                }
                if (next) {
                    player.sendMessage("§8[§6Cantale§8] §aBossBar infos activée.");
                } else {
                    player.sendMessage("§8[§6Cantale§8] §cBossBar infos désactivée.");
                }
                init();
            }
            case 29 -> player.performCommand("home");
            case 31 -> player.performCommand("warp");
            case 33 -> player.performCommand("wanted");
            case 35 -> nav.openUI(player, new TagCustomizationUI(plugin, player));
        }
    }

    private String formatRank(PlayerRank rank) {
        return switch (rank) {
            case AVENTURIER -> "§bAventurier";
            case VIP -> "§aVIP";
            case CHEVRE -> "§6Chèvre";
            case MODERATOR -> "§9Modo";
            case ADMIN -> "§cAdmin";
            case OWNER -> "§4Owner";
            default -> "§7Aucun";
        };
    }
}
