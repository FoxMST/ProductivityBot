package bot.logic.command;

import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.util.List;

/**
 * Команда /delete_task.
 */
public class DeleteTaskCommand implements Command {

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
    public DeleteTaskCommand(Button buttons, CommandRegistry.CommandRouter router) {
        this.buttons = buttons;
        this.router = router;
    }

    /**
     * Возвращает имя команды.
     * @return имя команды
     */
    @Override
    public String name() {

        return "/delete_task";
    }

    /**
     * Выполняет команду.
     * @param session сессия пользователя
     * @return ответы бота
     */
    @Override
    public List<BotResponse> execute(UserSession session) {
        return router.ask(session, State.DELETE_TASK_WAIT_ID_OR_DATE,
                buttons.dayChoice(
                        "Отправьте ID задачи или выберите день для удаления:"));
    }
}