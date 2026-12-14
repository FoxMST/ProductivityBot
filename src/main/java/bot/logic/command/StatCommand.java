package bot.logic.command;

import bot.logic.Messages;
import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.util.List;

/**
 * Команда /stat.
 */
public class StatCommand implements Command {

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
    public StatCommand(Button buttons, CommandRegistry.CommandRouter router) {
        this.buttons = buttons;
        this.router = router;
    }

    @Override
    public String name() {
        return "/stat";
    }

    @Override
    public List<BotResponse> execute(UserSession session) {
        return router.ask(session, State.STAT_WAIT_PERIOD,
                buttons.statPeriodChoice(Messages.ASK_STAT_PERIOD));
    }
}
