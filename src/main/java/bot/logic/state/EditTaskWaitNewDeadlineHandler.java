package bot.logic.state;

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

    private final Button buttons;
    private final DateTimeParser parser;

    /**
     * @param buttons кнопки
     * @param parser  парсер
     */
    public EditTaskWaitNewDeadlineHandler(Button buttons, DateTimeParser parser) {
        this.buttons = buttons;
        this.parser = parser;
    }

    @Override
    public State state() {
        return State.EDIT_TASK_WAIT_NEW_DEADLINE;
    }

    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        try {
            Task task = session.getStorage()
                    .getTaskById(session.getPendingTaskId())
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
            session.getStorage().updateTaskDeadline(
                    session.getPendingTaskId(), date, time);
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