import net.dv8tion.jda.api.entities.channel.middleman.MessageChannel;
import net.dv8tion.jda.api.events.interaction.component.ButtonInteractionEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.components.ActionRow;
import net.dv8tion.jda.api.interactions.components.buttons.Button;

import java.util.ArrayList;
import java.util.List;

/**
 * Discord-адаптер для существующей логики ResponseService.
 * Текстовые команды обрабатываются так же, как в Telegram,
 * а ResponseButton преобразуются в кнопки Discord.
 */
public class ProductivityDiscordBot extends ListenerAdapter {

    private final ResponseService botLogic;

    public ProductivityDiscordBot() {
        this.botLogic = new ResponseService();
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) {
            return;
        }

        if (event.getMessage().getContentRaw().isBlank()) {
            return;
        }

        long userId = event.getAuthor().getIdLong();
        send(event.getChannel(), botLogic.handleMessage(userId, event.getMessage().getContentRaw()));
    }

    @Override
    public void onButtonInteraction(ButtonInteractionEvent event) {
        long userId = event.getUser().getIdLong();

        event.deferEdit().queue(hook -> {
            event.getMessage().editMessageComponents().queue();
            send(event.getChannel(), botLogic.handleAction(userId, event.getComponentId()));
        });
    }

    /**
     * Отправляет ответы логики в Discord-канал.
     */
    private void send(MessageChannel channel, List<BotResponse> responses) {
        for (BotResponse response : responses) {
            var action = channel.sendMessage(response.getText());
            List<ActionRow> rows = toActionRows(response);

            if (!rows.isEmpty()) {
                action.setComponents(rows);
            }

            action.queue();
        }
    }

    /**
     * Переводит строки кнопок BotResponse в строки кнопок Discord.
     */
    private List<ActionRow> toActionRows(BotResponse response) {
        List<ActionRow> rows = new ArrayList<>();

        for (List<ResponseButton> responseRow : response.getKeyboard()) {
            List<Button> buttons = new ArrayList<>();

            for (ResponseButton responseButton : responseRow) {
                buttons.add(Button.primary(
                        responseButton.getActionId(),
                        responseButton.getText()));
            }

            if (!buttons.isEmpty()) {
                rows.add(ActionRow.of(buttons));
            }
        }

        return rows;
    }
}
