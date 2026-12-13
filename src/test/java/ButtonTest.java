//package bot.ui;

import bot.model.ButtonAction;
import bot.ui.Button;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

/**
 * Тесты для набора готовых ответов Button.
 * Проверяют обратное преобразование идентификатора нажатой кнопки.
 */
public class ButtonTest {

    /**
     * Тестируемый объект.
     */
    private Button buttons;

    /**
     * Создает новый экземпляр набора ответов перед каждым тестом.
     */
    @BeforeEach
    public void setUp() {
        buttons = new Button();
    }

    /**
     * Проверяет, что известные ID корректно преобразуются в действия.
     */
    @Test
    public void fromIdShouldRecognizeKnownActions() {
        Assertions.assertEquals(Optional.of(ButtonAction.CANCEL),
                buttons.fromId("CANCEL"));
        Assertions.assertEquals(Optional.of(ButtonAction.TODAY), buttons.fromId("TODAY"));
        Assertions.assertEquals(Optional.of(ButtonAction.TOMORROW),
                buttons.fromId("TOMORROW"));
        Assertions.assertEquals(Optional.of(ButtonAction.CUSTOM_DATE),
                buttons.fromId("CUSTOM_DATE"));
        Assertions.assertEquals(Optional.of(ButtonAction.DELETE_CONFIRM),
                buttons.fromId("DELETE_CONFIRM"));
        Assertions.assertEquals(Optional.of(ButtonAction.EDIT_TEXT),
                buttons.fromId("EDIT_TEXT"));
    }

    /**
     * Проверяет, что null на входе возвращает пустой Optional.
     */
    @Test
    public void fromIdShouldReturnNullForNullInput() {
        Assertions.assertTrue(buttons.fromId(null).isEmpty());
    }

    /**
     * Проверяет, что неизвестный ID возвращает пустой Optional.
     */
    @Test
    public void fromIdShouldReturnNullForUnknownId() {
        Assertions.assertTrue(buttons.fromId("UNKNOWN").isEmpty());
        Assertions.assertTrue(buttons.fromId("").isEmpty());
        Assertions.assertTrue(buttons.fromId("123").isEmpty());
    }

    /**
     * Проверяет, что преобразование чувствительно к регистру.
     */
    @Test
    public void fromIdShouldBeCaseSensitive() {
        Assertions.assertTrue(buttons.fromId("today").isEmpty());
        Assertions.assertTrue(buttons.fromId("Today").isEmpty());
        Assertions.assertTrue(buttons.fromId("cancel").isEmpty());
    }
}
