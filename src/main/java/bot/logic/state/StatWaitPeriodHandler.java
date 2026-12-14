package bot.logic.state;

import bot.logic.Messages;
import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.util.List;

/**
 * Текст, введенный вместо выбора периода статистики кнопкой.
 */
public class StatWaitPeriodHandler implements StateHandler {

    /**
     * Кнопки.
     */
    private final Button buttons;

    /**
     * @param buttons кнопки
     */
    public StatWaitPeriodHandler(Button buttons) {
        this.buttons = buttons;
    }

    @Override
    public State state() {
        return State.STAT_WAIT_PERIOD;
    }

    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        return List.of(buttons.statPeriodChoice(Messages.CHOOSE_STAT_PERIOD));
    }
}
