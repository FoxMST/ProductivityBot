package bot.logic.command;

import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.util.List;

/**
 * Команда /edit_task.
 */
public class EditTaskCommand implements Command {

    private final Button buttons;
    private final CommandRegistry.CommandRouter router;

    /**
     * @param buttons кнопки
     * @param router  маршрутизатор шагов
     */
    public EditTaskCommand(Button buttons, CommandRegistry.CommandRouter router) {
        this.buttons = buttons;
        this.router = router;
    }

    @Override
    public String name() {
        return "/edit_task";
    }

    @Override
    public List<BotResponse> execute(UserSession session) {
        return router.ask(session, State.EDIT_TASK_WAIT_ID_OR_DATE,
                buttons.dayChoice(
                        "Отправьте ID задачи или выберите день для редактирования:"));
    }
}