package bot.logic.state;

import bot.logic.Messages;
import bot.model.State;
import bot.model.UserSession;
import bot.storage.TaskNotFoundException;
import bot.ui.BotResponse;

import java.util.List;

/**
 * Ожидание нового текста задачи.
 */
public class EditTaskWaitNewTextHandler implements StateHandler {

    @Override
    public State state() {
        return State.EDIT_TASK_WAIT_NEW_TEXT;
    }

    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        try {
            session.getStorage().updateTaskText(
                    session.getPendingTaskId(), text);
            session.reset();
            return List.of(new BotResponse(Messages.TASK_UPDATED));
        } catch (TaskNotFoundException e) {
            session.reset();
            return List.of(new BotResponse(Messages.NOT_FOUND));
        }
    }
}