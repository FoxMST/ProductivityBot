package bot.logic;

import bot.model.State;
import bot.model.UserSession;
import bot.ui.BotResponse;
import bot.ui.Button;

import java.util.List;

/**
 * Сценарий голосового ввода текста новой задачи.
 */
public class VoiceInput {

    /**
     * Кнопки.
     */
    private final Button buttons;

    /**
     * @param buttons кнопки
     */
    public VoiceInput(Button buttons) {
        this.buttons = buttons;
    }

    /**
     * @param session    сессия
     * @param recognized распознанный текст
     * @return вопрос о правильности текста, просьба повторить или подсказка
     */
    public List<BotResponse> onText(UserSession session, String recognized) {
        if (!isExpected(session)) {
            return List.of(new BotResponse(Messages.VOICE_NOT_EXPECTED));
        }
        if (recognized == null || recognized.isBlank()) {
            session.setState(State.ADD_TASK_WAIT_VOICE);
            return List.of(buttons.cancel(Messages.VOICE_NO_SPEECH));
        }
        session.setPendingText(recognized.trim());
        session.setState(State.ADD_TASK_CONFIRM_VOICE);
        return List.of(buttons.yesNo(
                String.format(Messages.VOICE_CONFIRM, recognized.trim())));
    }

    /**
     * @param session сессия
     * @param problem что пошло не так
     * @return просьба записать сообщение заново или подсказка
     */
    public List<BotResponse> onError(UserSession session, String problem) {
        if (!isExpected(session)) {
            return List.of(new BotResponse(Messages.VOICE_NOT_EXPECTED));
        }
        session.setState(State.ADD_TASK_WAIT_VOICE);
        return List.of(buttons.cancel("❌ " + problem
                + " Отправьте голосовое сообщение еще раз:"));
    }

    private boolean isExpected(UserSession session) {
        return session.getState() == State.ADD_TASK_WAIT_TEXT
                || session.getState() == State.ADD_TASK_WAIT_VOICE;
    }
}
