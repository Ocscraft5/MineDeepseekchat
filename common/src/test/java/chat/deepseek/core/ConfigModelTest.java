package chat.deepseek.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigModelTest {

    @Test
    void defaultsAreValid() {
        new ConfigModel().validate();
    }

    @Test
    void rejectsBadValues() {
        ConfigModel config = new ConfigModel();
        config.temperature = 3.0D;
        assertThrows(IllegalArgumentException.class, config::validate);

        ConfigModel config2 = new ConfigModel();
        config2.baseUrl = "api.deepseek.com";
        assertThrows(IllegalArgumentException.class, config2::validate);

        ConfigModel config3 = new ConfigModel();
        config3.maxTokens = 0;
        assertThrows(IllegalArgumentException.class, config3::validate);
    }

    @Test
    void masksApiKey() {
        ConfigModel config = new ConfigModel();
        assertFalse(config.hasApiKey());
        assertEquals("<unset>", config.maskedApiKey());

        config.apiKey = "sk-1234567890abcdef";
        assertTrue(config.hasApiKey());
        assertEquals("****cdef", config.maskedApiKey());
    }
}