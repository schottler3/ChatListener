package friends.chatListener.commandCenter.commands;

import friends.chatListener.AuthFlow;
import friends.chatListener.ChatListener;
import friends.chatListener.commandCenter.SubCommand;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.command.CommandSender;

import java.util.List;

public class Start implements SubCommand {
    private final ChatListener plugin;

    public Start(ChatListener plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {

        if(sender.isOp()) {
            plugin.startChat();
        } else {
            sender.sendMessage(Component.text("Operator not present."));
        }
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return List.of();
    }
}