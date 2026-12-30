package fr.cantale.plugin.commands;

import fr.cantale.plugin.CantalePlugin;
import fr.cantale.plugin.chatbot.faq.FaqCore;
import fr.cantale.plugin.chatbot.faq.FaqEntry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import fr.cantale.plugin.chatbot.faq.FaqFeedback;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import static net.kyori.adventure.text.format.NamedTextColor.*;

public final class FaqCommand implements CommandExecutor, TabCompleter {
    private static final List<String> STAFF = List.of("reload", "preview", "add", "remove");
    private final CantalePlugin plugin;
    private final FaqCore faqCore;

    public FaqCommand(CantalePlugin plugin, FaqCore faqCore) {
        this.plugin = plugin;
        this.faqCore = faqCore;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("avis") && sender instanceof Player player) {
            feedback(player, args);
        } else if (sub.equals("detail") && args.length == 2) {
            var entry = faqCore.lookup(args[1], null).answer();
            if (entry == null) menu(sender, 0);
            else sender.sendMessage(ChatColor.translateAlternateColorCodes('&', entry.getResponse().strip()));
        } else if (sub.equals("stats") && sender.hasPermission("cantale.admin")) {
            faqCore.feedback().totals().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey())
                    .forEach(row -> sender.sendMessage(row.getKey() + " · " + row.getValue()));
        } else if (STAFF.contains(sub)) {
            if (!sender.hasPermission("cantale.admin")) sender.sendMessage("Réservé au staff.");
            else edit(sender, sub, args);
        } else if (sub.isEmpty() || sub.equals("page")) {
            int page = args.length > 1 && args[1].matches("[0-9]{1,5}") ? Integer.parseInt(args[1]) : 0;
            menu(sender, page);
        } else {
            var result = faqCore.lookup(String.join(" ", args), null);
            if (result.clarify()) {
                sender.sendMessage(Component.text("Quel sujet veux-tu consulter ?", GOLD));
                topic(sender, result.first().entry());
                topic(sender, result.second().entry());
            } else if (result.answer() != null) {
                sender.sendMessage(Component.text(result.answer().getTitle(), GOLD));
                var entry = result.answer();
                String text = entry.getResponse().strip();
                String first = text.lines().findFirst().orElse(text);
                sender.sendMessage(ChatColor.translateAlternateColorCodes('&', first));
                if (!first.equals(text)) sender.sendMessage(link("Détail", "/faq detail " + entry.getId()));
                var commandHint = java.util.regex.Pattern.compile("/[a-z]+").matcher(first);
                if (commandHint.find() && !first.contains("://")) {
                    String suggestion = commandHint.group();
                    sender.sendMessage(Component.text("Préparer " + suggestion, YELLOW)
                            .clickEvent(ClickEvent.suggestCommand(suggestion + " ")));
                }
                if (sender instanceof Player player) {
                    var token = faqCore.feedback().open(player.getUniqueId().toString(), "mc", entry.getId());
                    sender.sendMessage(link("Utile", "/faq avis " + token + " utile"));
                    sender.sendMessage(link("Pas résolu", "/faq avis " + token + " non"));
                    sender.sendMessage(link("Contacter le staff", "/faq avis " + token + " staff"));
                }
            } else {
                sender.sendMessage("Je n’ai pas identifié un sujet précis. Choisis une rubrique ou reformule via /faq.");
                faqCore.getEntries().stream().filter(FaqEntry::isEnabled)
                        .filter(e -> java.util.Set.of("ip","link","royaume_create","sell","support").contains(e.getId()))
                        .forEach(e -> topic(sender,e));
            }
            sender.sendMessage(link("Rubriques", "/faq").append(Component.text("  "))
                    .append(link("Aide humaine", "/faq support")));
        }
        return true;
    }

    private void feedback(Player player, String[] args) {
        String token = args.length == 3 ? args[1] : "";
        String action = args.length == 3 ? args[2] : "";
        String topic = faqCore.feedback().act(token, player.getUniqueId().toString(), "mc", action);
        if (topic == null) {
            player.sendMessage("Choix expiré ou déjà utilisé.");
            menu(player, 0);
            return;
        }
        String summary = FaqFeedback.summary(topic, player.getName() + " sur Minecraft");
        switch (action) {
            case "utile" -> player.sendMessage("Merci pour ton retour !");
            case "non" -> {
                player.sendMessage(link("Consulter la réponse complète", "/faq detail " + topic));
                player.sendMessage(link("Contacter le staff", "/faq avis " + token + " staff"));
            }
            case "staff" -> {
                player.sendMessage("Seul ce résumé sera transmis au staff · " + summary);
                player.sendMessage(link("Confirmer", "/faq avis " + token + " confirmer"));
            }
            case "confirmer" -> plugin.getDiscordRelay().staffRequest(summary, ok ->
                    Bukkit.getScheduler().runTask(plugin, () -> {
                        if (player.isOnline()) player.sendMessage(ok ? "Demande transmise au staff."
                                : "Envoi impossible. Ouvre un ticket via /discord.");
                    }));
        }
    }

    private static Component link(String title, String command) {
        return Component.text(title, AQUA).append(Component.text("  " + command, GRAY))
                .clickEvent(ClickEvent.runCommand(command));
    }

    private static void topic(CommandSender sender, FaqEntry entry) {
        sender.sendMessage(link(entry.getTitle(), "/faq " + entry.getId()));
    }

    private void menu(CommandSender sender, int page) {
        var entries = faqCore.getEntries().stream().filter(FaqEntry::isEnabled).toList();
        var groups = entries.stream().map(FaqEntry::getCategory).distinct().toList();
        if (page < 1 || page > groups.size()) {
            sender.sendMessage(Component.text("FAQ · Choisis une rubrique ou tape /faq <question>", GOLD));
            for (int i = 0; i < groups.size(); i++)
                sender.sendMessage(link(groups.get(i), "/faq page " + (i + 1)));
            if (groups.isEmpty()) sender.sendMessage("FAQ indisponible. Consulte /guide ou demande au staff.");
            if (sender.hasPermission("cantale.admin")) sender.sendMessage("/faq reload | preview | add | remove");
            return;
        }
        String group = groups.get(page - 1);
        sender.sendMessage(Component.text(group + " · " + page + "/" + groups.size(), GOLD));
        entries.stream().filter(e -> group.equals(e.getCategory())).forEach(e -> topic(sender, e));
        sender.sendMessage(link("Toutes les rubriques", "/faq"));
    }

    private void edit(CommandSender sender, String action, String[] args) {
        String id = args.length > 1 ? args[1] : "";
        String body = args.length > 2 ? String.join(" ", Arrays.copyOfRange(args, 2, args.length)) : "";
        String[] parts = body.split(body.contains("|") ? "[|]" : " ", 2);
        if ((action.equals("preview") || action.equals("add")) && parts.length < 2) {
            sender.sendMessage("/faq " + action + " <id> <expression 1,expression 2> | <réponse>");
            return;
        }
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String result = faqCore.administer(action, id, parts[0].strip(), parts.length > 1 ? parts[1].strip() : "");
            Bukkit.getScheduler().runTask(plugin, () -> sender.sendMessage(result));
        });
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        boolean staff = sender.hasPermission("cantale.admin");
        if (staff && args.length == 2 && args[0].equalsIgnoreCase("remove"))
            return faqCore.suggestions(args[1], null).stream().map(FaqEntry::getId).toList();
        String query = String.join(" ", args).toLowerCase(Locale.ROOT);
        var values = new java.util.ArrayList<String>();
        if (args.length == 1) {
            if (staff) STAFF.stream().filter(a -> a.startsWith(query)).forEach(values::add);
            if ("page".startsWith(query)) values.add("page");
        }
        int offset = query.lastIndexOf(' ') + 1;
        for (var entry : faqCore.suggestions(query, null)) {
            if (entry.getTitle().toLowerCase(Locale.ROOT).startsWith(query))
                values.add(entry.getTitle().substring(offset));
            else if (args.length == 1) values.add(entry.getId());
        }
        return values;
    }
}
