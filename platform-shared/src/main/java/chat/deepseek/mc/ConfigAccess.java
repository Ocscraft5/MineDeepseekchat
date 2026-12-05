package chat.deepseek.mc;

import chat.deepseek.core.ConfigModel;

/** Read and persist the mod configuration from the command layer. */
public interface ConfigAccess {

    ConfigModel snapshot();

    void save(ConfigModel model);
}
