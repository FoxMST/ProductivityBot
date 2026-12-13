package bot.logic.state;

import bot.logic.DateTimeParser;
import bot.logic.Messages;
import bot.model.Flow;
import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Ожидание даты для редактирования задачи.
 */
public class EditTaskWaitCustomDateHandler implements StateHandler {

    private final Button buttons;
    private final DateTimeParser parser;
    private final ShowTaskListWaitCustomDateHandler.DayShower dayShower;

    /**
     * @param buttons   кнопки
     * @param parser    парсер
     * @param dayShower колбэк показа дня
     */
    public EditTaskWaitCustomDateHandler(
            Button buttons,
            DateTimeParser parser,
            ShowTaskListWaitCustomDateHandler.DayShower dayShower) {
        this.buttons = buttons;
        this.parser = parser;
        this.dayShower = dayShower;
    }

    @Override
    public State state() {
        return State.EDIT_TASK_WAIT_CUSTOM_DATE;
    }

    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        try {
            return dayShower.show(session, parser.parseDate(text), Flow.EDIT);
        } catch (DateTimeParseException e) {
            return List.of(buttons.cancel(Messages.BAD_DATE));
        }
    }
}