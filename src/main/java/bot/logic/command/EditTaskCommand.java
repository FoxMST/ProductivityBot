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

    /**
     * Ответы с кнопками.
     */
    private final Button buttons;
    /**
     * Переходы между шагами.
     */
    private final CommandRegistry.CommandRouter router;

    /**
     * Создает объект класса.
     *
     * @param buttons кнопки
     * @param router  маршрутизатор шагов
     */
    public EditTaskCommand(Button buttons, CommandRegistry.CommandRouter router) {
        this.buttons = buttons;
        this.router = router;
    }

    /**
     * Возвращает имя команды.
     * @return имя команды
     */
    @Override
    public String name() {
        return "/edit_task";
    }

    /**
     * Выполняет команду.
     * @param session сессия пользователя
     * @return ответы бота
     */
    @Override
    public List<BotResponse> execute(UserSession session) {
        return router.ask(session, State.EDIT_TASK_WAIT_ID_OR_DATE,
                buttons.dayChoice(
                        "Отправьте ID задачи или выберите день для редактирования:"));
    }
}
