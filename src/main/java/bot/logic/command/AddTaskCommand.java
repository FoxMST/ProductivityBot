package bot.logic.command;

import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.util.List;

/**
 * Команда /add_task.
 */
public class AddTaskCommand implements Command {

    private final Button buttons;
    private final CommandRegistry.CommandRouter router;

    /**
     * @param buttons кнопки
     * @param router  маршрутизатор шагов
     */
    public AddTaskCommand(Button buttons, CommandRegistry.CommandRouter router) {
        this.buttons = buttons;
        this.router = router;
    }

    @Override
    public String name() {
        return "/add_task";
    }

    @Override
    public List<BotResponse> execute(UserSession session) {
        return router.ask(session, State.ADD_TASK_WAIT_TEXT,
                buttons.textInputWithVoice("📝 Введите текст задачи"));
    }
}