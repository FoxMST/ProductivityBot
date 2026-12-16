package bot.logic.state;

import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.util.List;

/**
 * Ожидание текста новой задачи.
 */
public class AddTaskWaitTextHandler implements StateHandler {

    /**
     * Ответы с кнопками.
     */
    private final Button buttons;

    /**
     * Создает объект класса.
     *
     * @param buttons кнопки
     */
    public AddTaskWaitTextHandler(Button buttons) {

        this.buttons = buttons;
    }

    /**
     * Возвращает обрабатываемое состояние.
     * @return состояние диалога
     */
    @Override
    public State state() {

        return State.ADD_TASK_WAIT_TEXT;
    }

    /**
     * Обрабатывает ввод пользователя.
     * @param session сессия пользователя
     * @param text    ввод пользователя
     * @return ответы бота
     */
    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        session.setPendingText(text);
        session.setState(State.ADD_TASK_WAIT_DATE);
        return List.of(buttons.cancel(
                "📅 Введите дату задачи (ДД.ММ.ГГГГ)"));
    }
}