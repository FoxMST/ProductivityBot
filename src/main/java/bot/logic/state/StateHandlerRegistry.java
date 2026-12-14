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

    private final Map<State, StateHandler> handlers = new EnumMap<>(State.class);
    private final Button buttons;

    /**
     * @param buttons кнопки для fallback-ответа
     */
    public StateHandlerRegistry(Button buttons) {
        this.buttons = buttons;
    }

    /**
     * @param handler обработчик
     */
    public void register(StateHandler handler) {
        handlers.put(handler.state(), handler);
    }

    /**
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