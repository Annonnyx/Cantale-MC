package fr.cantale.plugin.onboarding;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;

import java.util.ArrayList;
import java.util.List;

/**
 * Kit de première connexion S1, identique Java / Bedrock.
 * Aucun item custom haut tier.
 */
public final class StarterKit {

    private StarterKit() {
    }

    public static void give(Player player) {
        if (player == null) {
            return;
        }
        giveOrDrop(player, new ItemStack(Material.STONE_PICKAXE));
        giveOrDrop(player, new ItemStack(Material.STONE_AXE));
        giveOrDrop(player, new ItemStack(Material.STONE_SHOVEL));
        giveOrDrop(player, new ItemStack(Material.STONE_SWORD));
        giveOrDrop(player, new ItemStack(Material.BREAD, 16));
        giveOrDrop(player, new ItemStack(Material.WHITE_BED));
        giveOrDrop(player, new ItemStack(Material.TORCH, 16));
        giveOrDrop(player, new ItemStack(Material.OAK_BOAT));
        giveOrDrop(player, guideBook());
    }

    public static ItemStack guideBook() {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        BookMeta meta = (BookMeta) book.getItemMeta();
        if (meta != null) {
            meta.setTitle("Guide de Cantale");
            meta.setAuthor("Cantale");
            List<String> pages = new ArrayList<>();
            pages.add("Bienvenue sur Cantale !\n\nSurvie, royaumes, build, PvP et farm.\n\nLe respawn est libre.\nTape /guide pour le tutoriel.");
            pages.add("Pour commencer\n\nQuatre mondes : /mondes.\nRoyaume : /r create.\nFAQ : /faq.\nLangue : /lang fr|en.\n\nBedrock supporté. Java vanilla suffit.");
            pages.add("Mondes\n\nHub : spawn, pas de PvP.\nBuild : claims de royaume.\nRessources : mine et farm.\nWarzone : PvP forcé.\n\nBon jeu.");
            meta.setPages(pages);
            book.setItemMeta(meta);
        }
        return book;
    }

    private static void giveOrDrop(Player player, ItemStack stack) {
        var leftover = player.getInventory().addItem(stack);
        leftover.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));
    }
}
