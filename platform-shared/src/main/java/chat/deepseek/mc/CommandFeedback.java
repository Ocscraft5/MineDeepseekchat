package chat.deepseek.mc;

import chat.deepseek.core.Msg;
import net.minecraft.commands.CommandSourceStack;

/** Renders shared messages for a command source in a platform specific way. */
public interface CommandFeedback {

    void success(CommandSourceStack source, Msg msg);

    void failure(CommandSourceStack source, Msg msg);
}
