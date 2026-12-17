package bot.logic.state;

import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Реестр обработчиков состояний.
 */
public class StateHandlerRegistry {

    /**
     * Обработчики по состояниям.
     */
    private final Map<State, StateHandler> handlers = new EnumMap<>(State.class);
    /**
     * Ответы с кнопками.
     */
    private final Button buttons;

    /**
     * Создает объект класса.
     *
     * @param buttons кнопки для fallback-ответа
     */
    public StateHandlerRegistry(Button buttons) {

        this.buttons = buttons;
    }

    /**
     * Регистрирует обработчик.
     *
     * @param handler обработчик
     */
    public void register(StateHandler handler) {

        handlers.put(handler.state(), handler);
    }

    /**
     * Обрабатывает ввод пользователя.
     *
     * @param state   состояние
     * @param session сессия
     * @param text    ввод
     * @return ответы бота
     */
    public List<BotResponse> handle(State state, UserSession session, String text) {
        StateHandler handler = handlers.get(state);
        if (handler == null) {
            return List.of(buttons.cancel(
                    "Выберите действие кнопками или нажмите ❌ Отмена."));
        }
        return handler.handle(session, text);
    }
}