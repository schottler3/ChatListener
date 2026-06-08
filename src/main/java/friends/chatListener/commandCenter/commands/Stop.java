package friends.chatListener.commandCenter.commands;

import friends.chatListener.ChatListener;
import friends.chatListener.commandCenter.SubCommand;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;

import java.util.List;

public class Stop implements SubCommand {
    private final ChatListener plugin;

    public Stop(ChatListener plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {

        if(sender.isOp()) {
            plugin.stopChat();
        } else {
            sender.sendMessage(Component.text("Operator not present."));
        }
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return List.of();
    }
}