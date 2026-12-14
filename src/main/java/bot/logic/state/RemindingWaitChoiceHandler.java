package bot.logic.state;

import bot.logic.Messages;
import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;

import java.util.List;

/**
 * Ожидание выбора варианта напоминания.
 * Реагирует на текстовый ввод (вместо нажатия кнопки): подсказывает
 * пользователю выбрать кнопку.
 */
public class RemindingWaitChoiceHandler implements StateHandler {

    /**
     * {@inheritDoc}
     */
    @Override
    public State state() {
        return State.REMINDING_WAIT_CHOICE;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public List<BotResponse> handle(UserSession session, String text) {
        return List.of(new BotResponse(Messages.CHOOSE_REMINDING));
    }
}