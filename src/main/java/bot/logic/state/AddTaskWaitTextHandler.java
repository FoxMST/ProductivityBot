package bot.logic.state;

import bot.logic.Messages;
import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.util.List;

/**
 * Ожидание текста новой задачи.
 */
public class AddTaskWaitTextHandler implements StateHandler {

    private final Button buttons;

    /**
     * @param buttons кнопки
     */
    public AddTaskWaitTextHandler(Button buttons) {
        this.buttons = buttons;
    }

    @Override
    public State state() {
        return State.ADD_TASK_WAIT_TEXT;
    }

    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        session.setPendingText(text);
        session.setState(State.ADD_TASK_WAIT_DATE);
        return List.of(buttons.cancel(
                Messages.ASK_DATE));
    }
}