package bot.logic.command;

import bot.logic.Messages;
import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.util.List;

/**
 * Команда /reminding: настройка напоминаний о дедлайнах.
 * Показывает кнопки выбора: за час, за сутки, за неделю, отключить, отмена.
 */
public class RemindingCommand implements Command {

    /**
     * Кнопки.
     */
    private final Button buttons;

    /**
     * Маршрутизатор шагов.
     */
    private final CommandRegistry.CommandRouter router;

    /**
     * @param buttons кнопки
     * @param router  маршрутизатор шагов
     */
    public RemindingCommand(Button buttons, CommandRegistry.CommandRouter router) {
        this.buttons = buttons;
        this.router = router;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String name() {
        return "/reminding";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<BotResponse> execute(UserSession session) {
        return router.ask(session, State.REMINDING_WAIT_CHOICE,
                buttons.remindChoice(Messages.ASK_REMINDING));
    }
}