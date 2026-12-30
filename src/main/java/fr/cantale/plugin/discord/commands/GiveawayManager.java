package fr.cantale.plugin.discord.commands;

import fr.cantale.plugin.discord.host.DiscordHost;
import fr.cantale.plugin.discord.BotStore;
import fr.cantale.plugin.discord.GiveawayStore;
import fr.cantale.plugin.discord.GiveawayStore.Reward;
import fr.cantale.plugin.custom.CustomItemType;
import fr.cantale.plugin.rank.PlayerRank;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.MessageEmbed;
import net.dv8tion.jda.api.entities.channel.middleman.GuildMessageChannel;
import net.dv8tion.jda.api.events.interaction.ModalInteractionEvent;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.StringSelectInteractionEvent;
import net.dv8tion.jda.api.interactions.components.ActionRow;
import net.dv8tion.jda.api.interactions.components.buttons.Button;
import net.dv8tion.jda.api.interactions.components.selections.SelectOption;
import net.dv8tion.jda.api.interactions.components.selections.StringSelectMenu;
import net.dv8tion.jda.api.interactions.components.text.TextInput;
import net.dv8tion.jda.api.interactions.components.text.TextInputStyle;
import net.dv8tion.jda.api.interactions.modals.Modal;

import java.awt.Color;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

/**
 * Gestion des giveaways Discord / Minecraft.
 * Permet de configurer un giveaway via menus déroulants et modals, puis de publier
 * un message public avec participation via bouton. Les récompenses sont stockées
 * dans la table pending_rewards pour distribution à la connexion du gagnant.
 */
public class GiveawayManager {

    private final DiscordHost plugin;
    private final Map<String, GiveawayBuilder> builders = new ConcurrentHashMap<>();
    private final BotStore store;

    public GiveawayManager(DiscordHost plugin) {
        this.plugin = plugin;
        this.store = plugin.getDiscordBot().store();
        plugin.runTimerAsync(this::recover,40,200);
    }

    private void recover() {
        var bot = plugin.getDiscordBot();
        if (!bot.isConnected()) return;
        String guild = Long.toString(bot.getConfig().getGuildId());
        long now = System.currentTimeMillis();
        store.submit("reprise concours", db -> GiveawayStore.due(db,guild,now), ids -> {
            for (String id : ids) store.submit("tirage", db -> GiveawayStore.close(db,id,now), draw -> {
                if (draw == null) return;
                var channel = bot.getJda().getChannelById(GuildMessageChannel.class,draw.channel());
                if (channel == null || !channel.getGuild().getId().equals(guild)) {
                    plugin.getLogger().warning("[Discord] Salon du tirage indisponible · " + id);
                    return;
                }
                String winners = draw.winners().isEmpty() ? "Aucune participation."
                        : draw.winners().stream().map(user -> "<@" + user + ">").collect(java.util.stream.Collectors.joining(", "));
                var embed = new EmbedBuilder().setTitle("Tirage terminé").setDescription(winners)
                        .addField("Participants",String.valueOf(draw.participants()),true)
                        .addField("Récompenses",formatRewards(draw.rewards()),false)
                        .setFooter("Lie ton compte puis reconnecte-toi au jeu pour recevoir tes lots.").build();
                channel.editMessageEmbedsById(id,embed).setContent("Résultat du concours").setComponents(List.of()).queue(
                        ok -> store.write("publication tirage", c -> BotStore.update(c,
                                "UPDATE bot_draw SET published=1 WHERE message_id=?",id)),
                        error -> plugin.getLogger().warning("[Discord] Tirage conservé, publication refusée · " + id));
            }, () -> {});
        }, () -> {});
        store.write("remises concours", db -> GiveawayStore.deliver(db,guild,now));
    }

    public void handleGiveaway(SlashCommandInteractionEvent event, Member member) {
        String durationStr = event.getOption("temps").getAsString();
        int winners = event.getOption("gagnants").getAsInt();
        long durationSeconds = parseDuration(durationStr);

        if (durationSeconds <= 0) {
            event.reply("❌ Durée invalide. Utilise un format comme `10m`, `1h` ou `2h30m`.").setEphemeral(true).queue();
            return;
        }
        if (winners < 1 || winners > 100) {
            event.reply("❌ Choisis entre 1 et 100 gagnants.").setEphemeral(true).queue();
            return;
        }

        String memberId = member.getId();
        GiveawayBuilder builder = new GiveawayBuilder(memberId, durationSeconds, winners);
        builders.put(memberId, builder);

        event.replyEmbeds(configEmbed(builder))
            .addComponents(
                ActionRow.of(rewardSelectMenu()),
                ActionRow.of(Button.success("giveaway:launch:" + memberId, "🚀 Lancer"), Button.danger("giveaway:cancel:" + memberId, "❌ Annuler"))
            )
            .setEphemeral(true)
            .queue();
    }

    // ───────────────────────────────────────────────────────────────────────────
    // Menus déroulants et boutons
    // ───────────────────────────────────────────────────────────────────────────

    public boolean handlesButton(ButtonInteractionEvent event) {
        return event.getComponentId().startsWith("giveaway:");
    }

    public boolean handlesModal(ModalInteractionEvent event) {
        String modalId = event.getModalId();
        return modalId.startsWith("giveaway:cantox:") || modalId.startsWith("giveaway:other:");
    }

    public void handleSelect(StringSelectInteractionEvent event) {
        String componentId = event.getComponentId();

        if (componentId.startsWith("giveaway:reward:")) {
            handleRewardTypeSelect(event);
        } else if (componentId.startsWith("giveaway:rank:")) {
            handleRankSelect(event);
        } else if (componentId.startsWith("giveaway:itemcat:")) {
            handleItemCategorySelect(event);
        } else if (componentId.startsWith("giveaway:item:")) {
            handleItemSelect(event);
        }
    }

    private void handleRewardTypeSelect(StringSelectInteractionEvent event) {
        String memberId = event.getMember() != null ? event.getMember().getId() : event.getUser().getId();
        GiveawayBuilder builder = builders.get(memberId);
        if (builder == null) {
            event.reply("❌ Aucun giveaway en cours de configuration.").setEphemeral(true).queue();
            return;
        }

        String selected = event.getValues().get(0);
        if ("cantox".equals(selected)) {
            TextInput input = TextInput.create("giveaway:cantox_amount", "Montant en Cantox", TextInputStyle.SHORT)
                .setPlaceholder("5000")
                .setRequired(true)
                .setMinLength(1)
                .setMaxLength(12)
                .build();
            Modal modal = Modal.create("giveaway:cantox:" + memberId, "Récompense : Cantox")
                .addActionRow(input)
                .build();
            event.replyModal(modal).queue();
        } else if ("rank".equals(selected)) {
            StringSelectMenu rankMenu = StringSelectMenu.create("giveaway:rank:" + memberId)
                .setPlaceholder("Choisir un grade")
                .addOptions(Arrays.stream(PlayerRank.values())
                    .filter(r -> r != PlayerRank.NONE && !r.isStaff())
                    .map(r -> SelectOption.of(r.getDisplayName(), r.name()))
                    .toList())
                .build();
            event.reply("Sélectionne le grade à offrir :").addComponents(ActionRow.of(rankMenu)).setEphemeral(true).queue();
        } else if ("item".equals(selected)) {
            // Discord limite les StringSelectMenu à 25 options — on passe par des catégories
            // (28 CustomItemType > 25 → crash silencieux sinon, items custom impossibles).
            try {
                StringSelectMenu categoryMenu = StringSelectMenu.create("giveaway:itemcat:" + memberId)
                    .setPlaceholder("Catégorie d'item custom")
                    .addOptions(
                        SelectOption.of("Pickantaxe", "pickantaxe"),
                        SelectOption.of("Cantaxe", "cantaxe"),
                        SelectOption.of("Multi-Cantool", "multicantool"),
                        SelectOption.of("Autres (Cantalame, Vie, Garde…)", "autres")
                    )
                    .build();
                event.reply("Choisis d'abord une catégorie :")
                    .addComponents(ActionRow.of(categoryMenu))
                    .setEphemeral(true)
                    .queue();
            } catch (Exception e) {
                plugin.getLogger().log(Level.SEVERE, "[Giveaway] Impossible d'ouvrir le menu item", e);
                event.reply("❌ Impossible d'ouvrir le menu des items custom.").setEphemeral(true).queue();
            }
        } else if ("other".equals(selected)) {
            TextInput input = TextInput.create("giveaway:other_text", "Description de la récompense", TextInputStyle.PARAGRAPH)
                .setPlaceholder("Ex: 1 kit de démarrage, 64 diamants...")
                .setRequired(true)
                .setMinLength(1)
                .setMaxLength(200)
                .build();
            Modal modal = Modal.create("giveaway:other:" + memberId, "Récompense : Autre")
                .addActionRow(input)
                .build();
            event.replyModal(modal).queue();
        }
    }

    private void handleRankSelect(StringSelectInteractionEvent event) {
        String componentId = event.getComponentId();
        if (!componentId.startsWith("giveaway:rank:")) return;

        String memberId = event.getMember() != null ? event.getMember().getId() : event.getUser().getId();
        GiveawayBuilder builder = builders.get(memberId);
        if (builder == null) {
            event.reply("❌ Aucun giveaway en cours de configuration.").setEphemeral(true).queue();
            return;
        }

        String rankName = event.getValues().get(0);
        PlayerRank rank = PlayerRank.fromString(rankName);
        if (rank != PlayerRank.NONE && !rank.isStaff()) {
            builder.addReward(new Reward("RANK", rank.name(), 1));
        }
        refreshConfigMessage(event, builder);
    }

    private void handleItemCategorySelect(StringSelectInteractionEvent event) {
        String memberId = event.getMember() != null ? event.getMember().getId() : event.getUser().getId();
        GiveawayBuilder builder = builders.get(memberId);
        if (builder == null) {
            event.reply("❌ Aucun giveaway en cours de configuration.").setEphemeral(true).queue();
            return;
        }

        String category = event.getValues().get(0);
        List<CustomItemType> types = switch (category) {
            case "pickantaxe" -> Arrays.stream(CustomItemType.values()).filter(CustomItemType::isPickantise).toList();
            case "cantaxe" -> Arrays.stream(CustomItemType.values()).filter(CustomItemType::isCantaxe).toList();
            case "multicantool" -> Arrays.stream(CustomItemType.values()).filter(CustomItemType::isMultiCantool).toList();
            case "autres" -> Arrays.stream(CustomItemType.values())
                .filter(t -> t.isCantalame() || t.isGardeArmor())
                .toList();
            default -> List.of();
        };

        if (types.isEmpty()) {
            event.reply("❌ Catégorie invalide.").setEphemeral(true).queue();
            return;
        }

        try {
            StringSelectMenu itemMenu = StringSelectMenu.create("giveaway:item:" + memberId)
                .setPlaceholder("Choisir un item custom")
                .addOptions(types.stream()
                    .map(t -> SelectOption.of(t.getDisplayName(), t.name()))
                    .toList())
                .build();
            event.reply("Sélectionne l'item custom à offrir :")
                .addComponents(ActionRow.of(itemMenu))
                .setEphemeral(true)
                .queue();
        } catch (Exception e) {
            plugin.getLogger().log(Level.SEVERE, "[Giveaway] Menu item catégorie=" + category, e);
            event.reply("❌ Impossible d'ouvrir la liste d'items.").setEphemeral(true).queue();
        }
    }

    private void handleItemSelect(StringSelectInteractionEvent event) {
        String componentId = event.getComponentId();
        if (!componentId.startsWith("giveaway:item:")) return;

        String memberId = event.getMember() != null ? event.getMember().getId() : event.getUser().getId();
        GiveawayBuilder builder = builders.get(memberId);
        if (builder == null) {
            event.reply("❌ Aucun giveaway en cours de configuration.").setEphemeral(true).queue();
            return;
        }

        String itemName = event.getValues().get(0);
        try {
            CustomItemType itemType = CustomItemType.valueOf(itemName);
            builder.addReward(new Reward("ITEM", itemType.name(), 1));
            refreshConfigMessage(event, builder);
        } catch (IllegalArgumentException e) {
            event.reply("❌ Item invalide.").setEphemeral(true).queue();
        }
    }

    public void handleButton(ButtonInteractionEvent event) {
        String componentId = event.getComponentId();
        String memberId = event.getMember() != null ? event.getMember().getId() : event.getUser().getId();

        if (componentId.startsWith("giveaway:launch:")) {
            if (event.getMember() == null || !event.getMember().hasPermission(net.dv8tion.jda.api.Permission.MODERATE_MEMBERS)
                    || !componentId.equals("giveaway:launch:" + memberId)) {
                event.reply("Publication non autorisée.").setEphemeral(true).queue();
                return;
            }
            launchGiveaway(event);
        } else if (componentId.startsWith("giveaway:cancel:")) {
            builders.remove(memberId);
            event.reply("❌ Giveaway annulé.").setEphemeral(true).queue();
        } else if (componentId.equals("giveaway:join")) {
            String messageId = event.getMessageId();
            String userId = event.getUser().getId();

            event.deferReply(true).queue(hook -> store.submit("participation",
                    db -> GiveawayStore.join(db,messageId,userId,System.currentTimeMillis()),
                    count -> hook.editOriginal(count < 0 ? "Concours terminé ou indisponible."
                            : count == 0 ? "Tu participes déjà." : "Participation enregistrée · " + count + " participant(s).").queue(),
                    () -> hook.editOriginal("Participation non confirmée. Réessaie.").queue()));
        } else if (componentId.startsWith("giveaway:rank:")) {
            // Handled by StringSelectInteraction, should not reach here
            event.reply("❌ Action non prise en charge.").setEphemeral(true).queue();
        }
    }

    public void handleModal(ModalInteractionEvent event) {
        String modalId = event.getModalId();
        String memberId = event.getMember() != null ? event.getMember().getId() : event.getUser().getId();
        GiveawayBuilder builder = builders.get(memberId);
        if (builder == null) {
            event.reply("❌ Aucun giveaway en cours de configuration.").setEphemeral(true).queue();
            return;
        }

        if (modalId.startsWith("giveaway:cantox:")) {
            String value = event.getValue("giveaway:cantox_amount").getAsString();
            try {
                double amount = Double.parseDouble(value);
                if (!Double.isFinite(amount) || amount <= 0) throw new NumberFormatException();
                builder.addReward(new Reward("CANTOX", String.valueOf(amount), 1));
                event.replyEmbeds(configEmbed(builder)).setEphemeral(true).queue();
            } catch (NumberFormatException e) {
                event.reply("❌ Montant invalide.").setEphemeral(true).queue();
            }
        } else if (modalId.startsWith("giveaway:other:")) {
            String value = event.getValue("giveaway:other_text").getAsString();
            builder.addReward(new Reward("OTHER", value, 1));
            event.replyEmbeds(configEmbed(builder)).setEphemeral(true).queue();
        }
    }

    // ───────────────────────────────────────────────────────────────────────────
    // Logique interne
    // ───────────────────────────────────────────────────────────────────────────

    private void refreshConfigMessage(StringSelectInteractionEvent event, GiveawayBuilder builder) {
        event.editMessageEmbeds(configEmbed(builder)).queue();
    }

    private void launchGiveaway(ButtonInteractionEvent event) {
        String memberId = event.getMember() != null ? event.getMember().getId() : event.getUser().getId();
        GiveawayBuilder builder = builders.remove(memberId);
        if (builder == null) {
            event.reply("❌ Aucun giveaway à lancer.").setEphemeral(true).queue();
            return;
        }
        if (builder.rewards.isEmpty()) {
            event.reply("❌ Ajoute au moins une récompense avant de lancer.").setEphemeral(true).queue();
            builders.put(memberId, builder);
            return;
        }

        // GuildMessageChannel couvre TextChannel ET NewsChannel (salons annonce).
        // asTextChannel() rejetait les salons annonce → IllegalStateException.
        if (!(event.getChannel() instanceof GuildMessageChannel channel)) {
            event.reply("❌ Ce salon ne permet pas de lancer un giveaway.").setEphemeral(true).queue();
            builders.put(memberId, builder);
            return;
        }
        Member member = event.getMember();
        String authorName = member != null ? member.getEffectiveName() : "Anonyme";

        if (formatRewards(builder.rewards).endsWith("…")) {
            event.reply("La liste des lots dépasse la taille d’affichage. Relance /giveaway avec moins de lots.")
                    .setEphemeral(true).queue();
            return;
        }
        List<Reward> rewards = List.copyOf(builder.rewards);
        // Le bouton reste désactivé jusqu'à la confirmation SQL.
        event.deferReply(true).queue(hook -> channel.sendMessage("<@&1504910718338597089>")
                .setEmbeds(publicGiveawayEmbed(builder,authorName))
                .setActionRow(Button.primary("giveaway:join","Préparation").asDisabled()).queue(sent ->
                    store.submit("ouverture concours", db -> GiveawayStore.open(db,channel.getGuild().getId(),
                            channel.getId(),sent.getId(),System.currentTimeMillis()+builder.durationSeconds*1000,
                            builder.winners,rewards), ok ->
                        sent.editMessageEmbeds(publicGiveawayEmbed(builder,authorName))
                                .setActionRow(Button.primary("giveaway:join","Participer")).queue(
                                done -> hook.editOriginal("Concours ouvert dans " + channel.getAsMention()).queue(),
                                error -> hook.editOriginal("Concours enregistré, bouton indisponible.").queue()),
                        () -> {
                            sent.editMessage("Concours inactif").setEmbeds(List.of()).setComponents(List.of()).queue();
                            hook.editOriginal("Enregistrement impossible, concours inactif.").queue();
                        }),
                    error -> hook.editOriginal("Envoi refusé. Vérifie les droits du salon.").queue()));
    }

    private long parseDuration(String input) {
        input = input.trim().toLowerCase();
        if (!input.matches("(?:[0-9]{1,6}[hms]){1,3}")) return 0;
        long totalSeconds = 0;
        int current = 0;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (Character.isDigit(c)) {
                current = current * 10 + (c - '0');
            } else if (c == 'h') {
                totalSeconds += current * 3600L;
                current = 0;
            } else if (c == 'm') {
                totalSeconds += current * 60L;
                current = 0;
            } else if (c == 's') {
                totalSeconds += current;
                current = 0;
            }
        }
        return totalSeconds;
    }

    private StringSelectMenu rewardSelectMenu() {
        return StringSelectMenu.create("giveaway:reward:menu")
            .setPlaceholder("Ajouter une récompense")
            .addOptions(
                SelectOption.of("💰 Cantox", "cantox"),
                SelectOption.of("🏆 Grade", "rank"),
                SelectOption.of("🎁 Item custom", "item"),
                SelectOption.of("📦 Autre", "other")
            )
            .build();
    }

    private MessageEmbed configEmbed(GiveawayBuilder builder) {
        return new EmbedBuilder()
            .setColor(Color.BLUE)
            .setTitle("🎁 Configuration du giveaway")
            .setDescription("Durée : **" + formatDuration(builder.durationSeconds) + "**\nGagnants : **" + builder.winners + "**\n\nRécompenses :")
            .addField("Récompenses actuelles", formatRewards(builder.rewards), false)
            .setFooter("Sélectionne une récompense ci-dessous puis clique sur Lancer", null)
            .setTimestamp(Instant.now())
            .build();
    }

    private MessageEmbed publicGiveawayEmbed(GiveawayBuilder builder, String author) {
        return new EmbedBuilder()
            .setColor(Color.MAGENTA)
            .setTitle("🎉 Giveaway !")
            .setDescription("Lancé par **" + author + "**\nDurée : **" + formatDuration(builder.durationSeconds) + "**\nGagnants : **" + builder.winners + "**")
            .addField("Participation", "Une participation par compte Discord.", true)
            .addField("Récompenses", formatRewards(builder.rewards), false)
            .setFooter("Utilise le bouton Participer", null)
            .setTimestamp(Instant.now())
            .build();
    }

    private String formatRewards(List<Reward> rewards) {
        if (rewards.isEmpty()) return "Aucune";
        StringBuilder sb = new StringBuilder();
        for (Reward reward : rewards) {
            sb.append("• ");
            switch (reward.type()) {
                case "CANTOX" -> sb.append("💰 ").append(String.format("%.0f", Double.parseDouble(reward.value()))).append(" Cantox");
                case "RANK" -> sb.append("🏆 Grade ").append(PlayerRank.fromString(reward.value()).getDisplayName());
                case "ITEM" -> sb.append("🎁 Item ").append(CustomItemType.valueOf(reward.value()).getDisplayName());
                default -> sb.append("📦 ").append(reward.value());
            }
            if (reward.quantity() > 1) {
                sb.append(" x").append(reward.quantity());
            }
            sb.append("\n");
        }
        return sb.length() > 1024 ? sb.substring(0,1000) + "…" : sb.toString();
    }

    private String formatDuration(long seconds) {
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        long s = seconds % 60;
        if (h > 0) return h + "h " + m + "m " + s + "s";
        if (m > 0) return m + "m " + s + "s";
        return s + "s";
    }

    // ───────────────────────────────────────────────────────────────────────────
    // Modèles internes
    // ───────────────────────────────────────────────────────────────────────────

    private static class GiveawayBuilder {
        final String memberId;
        final long durationSeconds;
        final int winners;
        final List<Reward> rewards = new ArrayList<>();

        GiveawayBuilder(String memberId, long durationSeconds, int winners) {
            this.memberId = memberId;
            this.durationSeconds = durationSeconds;
            this.winners = winners;
        }

        void addReward(Reward reward) {
            rewards.add(reward);
        }
    }

}
