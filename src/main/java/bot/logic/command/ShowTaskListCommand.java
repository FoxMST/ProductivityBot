package bot.logic.command;

import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.util.List;

/**
 * Команда /show_tasklist.
 */
public class ShowTaskListCommand implements Command {

    private final Button buttons;
    private final CommandRegistry.CommandRouter router;

    /**
     * @param buttons кнопки
     * @param router  маршрутизатор шагов
     */
    public ShowTaskListCommand(Button buttons, CommandRegistry.CommandRouter router) {
        this.buttons = buttons;
        this.router = router;
    }

    @Override
    public String name() {
        return "/show_tasklist";
    }

    @Override
    public List<BotResponse> execute(UserSession session) {
        return router.ask(session, State.SHOW_TASKLIST_WAIT_DATE,
                buttons.showDayChoice("За какой день показать задачи?"));
    }
}