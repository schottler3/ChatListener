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

public class Authorize implements SubCommand {
    private final ChatListener plugin;

    public Authorize(ChatListener plugin) {
        this.plugin = plugin;
    }

    @Override
    public void execute(CommandSender sender, String[] args) {

        if(sender.isOp()) {
            String clientId = AuthFlow.getClientId();

            if (clientId == null) {
                sender.sendMessage(Component.text("Please config a client_id!"));
                return;
            }

            String playerUrl = AuthFlow.generateUserAuthCode();

            Component playerMessage = Component.text("Click here to authorize Twitch connectivity to your room: ")
                .clickEvent(ClickEvent.openUrl(playerUrl))
                .color(NamedTextColor.AQUA)
                .decorate(TextDecoration.UNDERLINED);

            sender.sendMessage(playerMessage);

            String botUrl = AuthFlow.generateBotAuthCode();

            Component botMessage = Component.text("Click here to authorize Twitch connectivity to your bot: ")
                    .clickEvent(ClickEvent.openUrl(botUrl))
                    .color(NamedTextColor.AQUA)
                    .decorate(TextDecoration.UNDERLINED);

            sender.sendMessage(botMessage);
        } else {
            sender.sendMessage(Component.text("Operator not present."));
        }
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String[] args) {
        return List.of();
    }
}