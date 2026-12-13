package bot.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ответ логики бота: текст и inline-кнопки.
 */
public final class BotResponse {

    private final String text;
    private final List<List<ResponseButton>> keyboard;

    /**
     * @param text текст сообщения
     */
    public BotResponse(String text) {
        this(text, Collections.emptyList());
    }

    /**
     * @param text     текст сообщения
     * @param keyboard кнопки (список рядов)
     */
    public BotResponse(String text, List<List<ResponseButton>> keyboard) {
        this.text = text;
        this.keyboard = new ArrayList<>(keyboard);
    }

    /**
     * @return текст сообщения
     */
    public String getText() {
        return text;
    }

    /**
     * @return список рядов кнопок (может быть пустым)
     */
    public List<List<ResponseButton>> getKeyboard() {
        return keyboard;
    }
}