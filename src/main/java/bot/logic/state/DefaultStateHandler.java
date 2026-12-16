package bot.logic.state;

import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;

import java.util.List;

/**
 * Заглушка для состояний без собственного обработчика.
 */
public class DefaultStateHandler implements StateHandler {

    @Override
    public State state() {

        return State.IDLE;
    }

    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        return List.of(new BotResponse(
                "Выберите действие кнопками или нажмите ❌ Отмена."));
    }
}