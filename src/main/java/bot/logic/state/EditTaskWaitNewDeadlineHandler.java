package bot.logic.state;

import bot.storage.TaskStorage;
import bot.logic.DateTimeParser;
import bot.logic.Messages;
import bot.logic.ParsedDateTime;
import bot.model.State;
import bot.model.Task;
import bot.model.UserSession;
import bot.storage.TaskNotFoundException;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Ожидание нового дедлайна задачи.
 */
public class EditTaskWaitNewDeadlineHandler implements StateHandler {

    /**
     * Ответы с кнопками.
     */
    private final Button buttons;
    /**
     * Разбор и форматирование даты и времени.
     */
    private final DateTimeParser parser;
    /**
     * Хранилище задач.
     */
    private final TaskStorage storage;

    /**
     * Создает объект класса.
     *
     * @param buttons кнопки
     * @param parser  парсер
     * @param storage хранилище задач
     */
    public EditTaskWaitNewDeadlineHandler(Button buttons, DateTimeParser parser,
            TaskStorage storage) {
        this.storage = storage;
        this.buttons = buttons;
        this.parser = parser;
    }

    /**
     * Возвращает обрабатываемое состояние.
     * @return состояние диалога
     */
    @Override
    public State state() {

        return State.EDIT_TASK_WAIT_NEW_DEADLINE;
    }

    /**
     * Обрабатывает ввод пользователя.
     * @param session сессия пользователя
     * @param text    ввод пользователя
     * @return ответы бота
     */
    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        try {
            Task task = storage.getTaskById(
                    session.getChatId(), session.getPendingTaskId())
                    .orElseThrow(() -> new TaskNotFoundException(
                            session.getPendingTaskId()));
            ParsedDateTime parsed = parser.parse(text);
            if (parsed.isEmpty()) {
                return List.of(buttons.cancel(Messages.BAD_DATETIME));
            }
            LocalDate date = parsed.date() != null
                    ? parsed.date()
                    : task.getDeadlineDate();
            LocalTime time = parsed.time() != null
                    ? parsed.time()
                    : task.getDeadlineTime();
            storage.updateTaskDeadline(
                    session.getChatId(), session.getPendingTaskId(), date, time);
            session.reset();
            return List.of(new BotResponse(Messages.TASK_UPDATED));
        } catch (TaskNotFoundException e) {
            session.reset();
            return List.of(new BotResponse(Messages.NOT_FOUND));
        } catch (DateTimeParseException e) {
            return List.of(buttons.cancel(Messages.BAD_DATETIME));
        }
    }
}