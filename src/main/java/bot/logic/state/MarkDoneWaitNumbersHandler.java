package bot.logic.state;

import bot.logic.Messages;
import bot.logic.TaskListRenderer;
import bot.model.State;
import bot.model.Task;
import bot.model.TaskListView;
import bot.model.UserSession;
import bot.storage.TaskNotFoundException;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.util.List;
import java.util.Optional;

/**
 * Ожидание номеров задач, которые нужно пометить выполненными.
 * Используется и для списка за день, и для списка с дедлайном.
 */
public class MarkDoneWaitNumbersHandler implements StateHandler {

    /**
     * Журнал обработчика.
     */
    private static final System.Logger LOGGER = System.getLogger(
            MarkDoneWaitNumbersHandler.class.getName());

    /**
     * Обрабатываемое состояние.
     */
    private final State state;
    /**
     * Состояние после пометки.
     */
    private final State afterMark;
    /**
     * Кнопки.
     */
    private final Button buttons;
    /**
     * Вывод списка.
     */
    private final TaskListRenderer renderer;

    /**
     * @param state     обрабатываемое состояние
     * @param afterMark состояние после пометки
     * @param buttons   кнопки
     * @param renderer  вывод списка
     */
    public MarkDoneWaitNumbersHandler(State state, State afterMark,
                                      Button buttons,
                                      TaskListRenderer renderer) {
        this.state = state;
        this.afterMark = afterMark;
        this.buttons = buttons;
        this.renderer = renderer;
    }

    @Override
    public State state() {
        return state;
    }

    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        Optional<TaskListView> view = session.getListView();
        if (view.isEmpty()) {
            session.reset();
            return List.of(new BotResponse(Messages.STALE_LIST));
        }
        List<Task> tasks = view.get().getTasks();
        int count = 0;
        for (String part : text.trim().split("\\s+")) {
            int number;
            try {
                number = Integer.parseInt(part);
            } catch (NumberFormatException e) {
                LOGGER.log(System.Logger.Level.DEBUG,
                        "Пропущено нечисловое значение: " + part, e);
                continue;
            }
            if (number < 1 || number > tasks.size()) {
                continue;
            }
            Task task = tasks.get(number - 1);
            if (task.isDone()) {
                continue;
            }
            try {
                session.getStorage().markTaskDone(task.getId());
                count++;
            } catch (TaskNotFoundException e) {
                LOGGER.log(System.Logger.Level.WARNING,
                        "Задача удалена до пометки: " + task.getId(), e);
            }
        }
        if (count == 0) {
            return List.of(buttons.cancel(
                    "❌ Неверные номера. Попробуйте еще раз:"));
        }
        session.setState(afterMark);
        BotResponse list = renderer.render(session);
        return List.of(new BotResponse(
                "✅ Помечено задач: " + count + ". Список обновлён:\n\n"
                        + list.getText(), list.getKeyboard()));
    }
}
