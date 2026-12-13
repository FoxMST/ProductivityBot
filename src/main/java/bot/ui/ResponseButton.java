package bot.ui;

/**
 * Inline-кнопка, которую видит пользователь.
 */
public final class ResponseButton {

    private final String text;
    private final String actionId;

    /**
     * @param text     надпись на кнопке
     * @param actionId идентификатор действия
     */
    public ResponseButton(String text, String actionId) {
        this.text = text;
        this.actionId = actionId;
    }

    /**
     * @return надпись на кнопке
     */
    public String getText() {
        return text;
    }

    /**
     * @return идентификатор действия
     */
    public String getActionId() {
        return actionId;
    }
}