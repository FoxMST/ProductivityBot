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

    /**
     * Создает обработчик ожидания.
     */
    public IdleStateHandler() {
    }

    /**
     * Возвращает обрабатываемое состояние.
     * @return состояние диалога
     */
    @Override
    public State state() {
        return State.IDLE;
    }

    /**
     * Обрабатывает ввод пользователя.
     * @param session сессия пользователя
     * @param text    ввод пользователя
     * @return ответы бота
     */
    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        return List.of(new BotResponse(Messages.UNKNOWN));
    }
}
