package bot.logic.state;

import bot.logic.DateTimeParser;
import bot.logic.Messages;
import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * Ожидание времени начала задачи.
 */
public class AddTaskWaitTimeHandler implements StateHandler {

    private final Button buttons;
    private final DateTimeParser parser;

    /**
     * @param buttons кнопки
     * @param parser  парсер времени
     */
    public AddTaskWaitTimeHandler(Button buttons, DateTimeParser parser) {
        this.buttons = buttons;
        this.parser = parser;
    }

    @Override
    public State state() {
        return State.ADD_TASK_WAIT_TIME;
    }

    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        try {
            session.setPendingTime(parser.parseTime(text));
            session.setState(State.ADD_TASK_ASK_DEADLINE);
            return List.of(buttons.yesNo("Добавить дедлайн к задаче?"));
        } catch (DateTimeParseException e) {
            return List.of(buttons.cancel(Messages.BAD_TIME));
        }
    }
}