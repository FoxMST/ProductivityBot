package bot.logic.state;

import bot.logic.Messages;
import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;

import java.util.List;

/**
 * Состояние IDLE: пользователь не в сценарии.
 */
public class IdleStateHandler implements StateHandler {

    @Override
    public State state() {
        return State.IDLE;
    }

    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        return List.of(new BotResponse(Messages.UNKNOWN));
    }
}