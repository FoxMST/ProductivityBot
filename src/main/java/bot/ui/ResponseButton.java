package bot.ui;

/**
 * Inline-кнопка, которую видит пользователь.
 */
public final class ResponseButton {

    /**
     * Текст.
     */
    private final String text;
    /**
     * Идентификатор действия кнопки.
     */
    private final String actionId;

    /**
     * Создает объект класса.
     *
     * @param text     надпись на кнопке
     * @param actionId идентификатор действия
     */
    public ResponseButton(String text, String actionId) {
        this.text = text;
        this.actionId = actionId;
    }

    /**
     * Возвращает текст.
     *
     * @return надпись на кнопке
     */
    public String getText() {

        return text;
    }

    /**
     * Возвращает идентификатор действия.
     *
     * @return идентификатор действия
     */
    public String getActionId() {

        return actionId;
    }
}