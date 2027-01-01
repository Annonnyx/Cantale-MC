package fr.cantale.plugin.discord.commands;

import fr.cantale.plugin.events.Quiz;
import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.interactions.components.buttons.Button;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class QuizCommand {
    private QuizCommand() {}

    static void start(SlashCommandInteractionEvent event) {
        int index = Quiz.randomIndex();
        Quiz quiz = Quiz.BANK.get(index);
        var buttons = new ArrayList<Button>();
        var choices = quiz.choices();
        for (int i = 0; i < choices.size(); i++)
            buttons.add(Button.primary("quiz:" + index + ":" + i, choices.get(i)));
        Collections.shuffle(buttons);
        event.reply("**Entraînement · sans mise ni récompense**\n" + quiz.question())
                .setEphemeral(true).addActionRow(buttons).queue();
    }

    static void answer(ButtonInteractionEvent event, fr.cantale.plugin.discord.DiscordActivity activity) {
        String[] parts = event.getComponentId().split(":");
        try {
            Quiz quiz = Quiz.BANK.get(Integer.parseInt(parts[1]));
            String answer = quiz.choices().get(Integer.parseInt(parts[2]));
            if (!answer.equals(event.getButton().getLabel()) || !event.getMessage().getContentRaw().endsWith(quiz.question()))
                throw new IllegalArgumentException();
            boolean correct = quiz.accepts(answer);
            String result = correct ? "Bravo !" : "La bonne réponse était **" + quiz.answer() + "**.";
            event.editMessage(quiz.question() + "\nTa réponse · " + answer + " · " + result + "\nRejouer avec `/quiz`.")
                    .setComponents(List.of()).queue(ok -> {
                        if (activity != null && event.getGuild() != null && !event.getUser().isBot())
                            activity.quiz(event.getMessageIdLong(), event.getUser().getId(), correct, System.currentTimeMillis());
                    });
        } catch (IllegalArgumentException | IndexOutOfBoundsException error) {
            event.reply("Question expirée. Relance `/quiz`.").setEphemeral(true).queue();
        }
    }
}
