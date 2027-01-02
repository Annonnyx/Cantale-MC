package fr.cantale.plugin.crate;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.custom.CustomItemManager;
import fr.cantale.plugin.custom.CustomItemType;
import fr.cantale.plugin.ui.inventory.CrateOpenUI;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class CrateManager {

    private static final NamespacedKey CRATE_TYPE_KEY = new NamespacedKey("cantale", "crate_type");
    private final CantalePlugin plugin;
    private final CustomItemManager itemManager;
    private final CrateRewardTable rewardTable;
    private final CrateConfig crateConfig;
    private final java.util.Map<UUID, CrateOpenUI> openings = new java.util.HashMap<>();

    public CrateManager(CantalePlugin plugin) {
        this.plugin = plugin;
        this.itemManager = plugin.getCustomItemManager();
        this.rewardTable = new CrateRewardTable(plugin, itemManager);
        this.crateConfig = new CrateConfig(plugin);
        this.crateConfig.load();
    }

    public CrateConfig getCrateConfig() {
        return crateConfig;
    }

    public void reloadConfig() {
        crateConfig.load();
    }

    public static Material crateMaterial(CrateType type) {
        return switch (type) {
            case VOTE -> Material.PAPER;
            case RARE -> Material.TRIPWIRE_HOOK;
            case EPIC -> Material.SUNFLOWER;
            case MYTHIC -> Material.GOLD_NUGGET;
            case LEGENDARY -> Material.WRITABLE_BOOK;
        };
    }

    public static int crateModel(CrateType type) {
        return switch (type) {
            case VOTE -> 100;
            case RARE -> 101;
            case EPIC -> 102;
            case MYTHIC -> 103;
            case LEGENDARY -> 104;
        };
    }

    public ItemStack createCrateItem(CrateType type) {
        Material material = crateMaterial(type);
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ChatColor.translateAlternateColorCodes('&', type.getItemName()));

            List<String> lore = new ArrayList<>();
            lore.add(ChatColor.translateAlternateColorCodes('&', type.getDefaultLore()));
            lore.add("");
            for (String line : type.getUsageLore()) {
                lore.add(ChatColor.translateAlternateColorCodes('&', line));
            }
            meta.setLore(lore);

            meta.getPersistentDataContainer().set(CRATE_TYPE_KEY, PersistentDataType.STRING, type.name());

            meta.setCustomModelData(crateModel(type));
            item.setItemMeta(meta);
        }
        return item;
    }

    public CrateType getCrateType(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        String name = item.getItemMeta().getPersistentDataContainer().get(CRATE_TYPE_KEY, PersistentDataType.STRING);
        if (name == null) return null;
        try {
            return CrateType.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    public boolean isCrateItem(ItemStack item) {
        return getCrateType(item) != null;
    }

    public boolean isOpening(Player player) {
        return openings.containsKey(player.getUniqueId());
    }

    public void finishNow(Player player) {
        var ui = openings.get(player.getUniqueId());
        if (ui != null) ui.finishNow();
    }

    public void stop() {
        for (var ui : List.copyOf(openings.values())) ui.finishNow();
    }

    public CrateRewardTable getRewardTable() {
        return rewardTable;
    }

    /** La main principale est relue avant débit. Les autres piles ne participent jamais. */
    public void openStack(Player player, org.bukkit.block.Block station) {
        var inv=player.getInventory();
        int slot=inv.getHeldItemSlot();
        ItemStack held=inv.getItemInMainHand().clone();
        CrateType type=getCrateType(held);
        boolean valid=station!=null && type!=null && switch(type) {
            case VOTE -> crateConfig.isValidMailbox(station);
            case RARE -> crateConfig.hasChestLocations() ? crateConfig.isConfiguredTreasureChest(station)
                    : crateConfig.isTreasureChestMaterial(station);
            case EPIC -> crateConfig.isValidAltar(station);
            default -> false;
        };
        if(!CrateBatch.allowed(type,valid,slot,held.getAmount())) {
            player.sendMessage("§cVise la station correspondant à la clé de ta main principale.");
            return;
        }
        if(isOpening(player) || plugin.getMinigameManager().isInEvent(player.getUniqueId())) {
            player.sendMessage("§eTermine l’ouverture ou la partie en cours.");
            return;
        }
        var rolls=CrateBatch.rolls(held.getAmount(),()->{
            var upgrade=rewardTable.rollUpgrade(type);
            return upgrade==null ? rewardTable.roll(type) :
                    new CrateReward("Ascension · "+upgrade.getDisplayName(),0,0,List.of(createCrateItem(upgrade)),0,null);
        });
        if(inv.getHeldItemSlot()!=slot || !held.equals(inv.getItemInMainHand())) return;
        int coins=rolls.stream().mapToInt(CrateReward::cantox).sum();
        int crowns=rolls.stream().mapToInt(CrateReward::couronnes).sum();
        if(!credit(player,coins,crowns)){
            player.sendMessage("§cBanque indisponible. Ta pile reste intacte.");
            return;
        }
        inv.setItem(slot,null);
        var items=new ArrayList<ItemStack>();
        var names=new java.util.LinkedHashMap<String,Integer>();
        for(var reward:rolls){
            if(reward.hasItems()) for(var item:reward.items()) if(eligible(item))items.add(item);
            names.merge(reward.name(),1,Integer::sum);
        }
        RewardReserve.give(plugin,player,type.getDisplayName(),items);
        if(plugin.getCollectionManager()!=null) for(int i=0;i<rolls.size();i++)
            plugin.getCollectionManager().onCrateOpened(player.getUniqueId(),type);
        String recap=rolls.size()+" ouverture(s) · +"+coins+" Cantox · +"+crowns+" Couronnes · "+
                names.entrySet().stream().map(e->e.getValue()+" × "+e.getKey()).collect(java.util.stream.Collectors.joining(", "));
        if(plugin.getClientMapBridge()==null || !plugin.getClientMapBridge().notice(player,recap,false))
            player.sendMessage("§6"+recap);
    }

    private boolean eligible(ItemStack item){
        return item!=null && (!itemManager.isCustomItem(item)
                || !CrateLootRules.isRetiredGameplayItem(itemManager.getCustomItemType(item)));
    }

    private boolean credit(Player p,int coins,int crowns){
        if(coins==0 && crowns==0)return true;
        try(var conn=plugin.getDatabaseManager().getConnection()){
            fr.cantale.plugin.database.SqlTransaction.execute(conn,()->{
                if(coins>0 && !fr.cantale.plugin.database.PlayerBalanceRepository.applyDelta(conn,p.getUniqueId(),coins))
                    throw new java.sql.SQLException("Crédit Cantox refusé");
                if(crowns>0)try(var ps=conn.prepareStatement("UPDATE players SET couronnes=couronnes+? WHERE uuid=?")){
                    ps.setInt(1,crowns);
                    ps.setString(2,p.getUniqueId().toString());
                    if(ps.executeUpdate()!=1)throw new java.sql.SQLException("Crédit Couronnes refusé");
                }
                return true;
            });
        }catch(java.sql.SQLException ex){
            plugin.getLogger().warning("Caisse de "+p.getUniqueId()+" "+ex.getMessage());
            return false;
        }
        if(coins>0 && plugin.getCollectionManager()!=null)
            plugin.getCollectionManager().set(p.getUniqueId(),"money","PEAK",(long)plugin.getEconomyManager().getBalance(p));
        return true;
    }

    public void openCrate(Player player, CrateType type) {
        if (isOpening(player)) return;
        var id = player.getUniqueId();
        var upgrade = type == CrateType.LEGENDARY ? null : rewardTable.rollUpgrade(type);
        CrateReward reward;
        if (upgrade != null) {
            reward = new CrateReward("Ascension", 0, 0, List.of(createCrateItem(upgrade)), 0,
                    "§dAscension · " + upgrade.getItemName());
        } else if (type == CrateType.LEGENDARY) {
            reward = new CrateReward("Audience royale", 0, 0, List.of(createCrateItem(type)), 0,
                    "§6Audience royale · ticket Discord");
        } else reward = rewardTable.roll(type);
        var ui = new CrateOpenUI(plugin, player, type, reward, () -> {
            try {
                if (type == CrateType.LEGENDARY) {
                    if (!plugin.getLegendaryTicketManager().register(player)) {
                        refund(player, type);
                        return;
                    }
                } else {
                    if (!deliverReward(player, type, reward, player.getLocation())) return;
                    if (upgrade != null) sendUsageHint(player, upgrade);
                }
                if (plugin.getCollectionManager() != null) plugin.getCollectionManager().onCrateOpened(id, type);
            } finally { openings.remove(id); }
        });
        openings.put(id, ui);
        player.sendMessage("§6Ouverture · " + type.getItemName());
        // L’événement de clic ou de jet doit être terminé avant d’ouvrir un autre inventaire.
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (openings.get(id) != ui) return;
            if (player.isOnline()) ui.open();
            else ui.finishNow();
        });
    }

    private void refund(Player player, CrateType type) {
        RewardReserve.give(plugin,player,"Restitution",List.of(createCrateItem(type)));
        player.sendMessage("§cEnregistrement indisponible. Ton objet t’a été rendu.");
    }

    private boolean deliverReward(Player player, CrateType type, CrateReward reward, Location loc) {
        if(!credit(player,reward.cantox(),reward.couronnes())){
            refund(player,type);
            return false;
        }
        if(reward.hasItems())RewardReserve.give(plugin,player,type.getDisplayName(),
                reward.items().stream().filter(this::eligible).toList());
        player.playSound(loc, Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
        loc.getWorld().spawnParticle(Particle.TOTEM_OF_UNDYING, loc.clone().add(0, 1, 0), 50, 0.5, 0.5, 0.5);

        String display = reward.message() != null
                ? reward.message()
                : buildRewardMessage(reward);
        player.sendTitle(
                ChatColor.translateAlternateColorCodes('&', "&6Récompense !"),
                fr.cantale.plugin.ui.inventory.MenuText.rewardSubtitle(reward.name()),
                10, 70, 20
        );
        player.sendMessage("§8[§6Cantale§8] §7Tu as obtenu : §r" + display);

        if (type == CrateType.MYTHIC || type == CrateType.LEGENDARY) {
            Bukkit.broadcastMessage("§8[§6Cantale§8] §e" + player.getName() + " §7a ouvert un §r" + type.getItemName() + " §7et a obtenu : §r" + display);
        }
        return true;
    }

    private String buildRewardMessage(CrateReward reward) {
        StringBuilder sb = new StringBuilder();
        sb.append("§e").append(reward.name());
        if (reward.cantox() > 0) {
            sb.append(" §7(§e").append(reward.cantox()).append(" Cantox§7)");
        }
        if (reward.couronnes() > 0) {
            sb.append(" §d+").append(reward.couronnes()).append(" Couronne(s)");
        }
        if (reward.hasItems()) {
            int quantity = reward.items().stream().mapToInt(ItemStack::getAmount).sum();
            sb.append(" §7+ ").append(quantity).append(quantity == 1 ? " objet" : " objets");
        }
        return sb.toString();
    }

    public void sendUsageHint(Player player, CrateType type) {
        player.sendMessage("§8[§6Cantale§8] " + type.getUsageHint());
    }
}
