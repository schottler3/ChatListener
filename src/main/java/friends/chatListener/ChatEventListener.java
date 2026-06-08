package friends.chatListener;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

public class ChatEventListener implements Listener {

    private final Messages messages;
    private final ChatListener plugin;
    private String broadcasterId;
    private String senderId;
    private String token;

    public ChatEventListener(Messages messages, ChatListener chatListener) {
        this.messages = messages;
        this.plugin = chatListener;
    }

    @EventHandler
    public void onChat(AsyncChatEvent event){

        if(plugin.getIsRunning()) {
            String message = PlainTextComponentSerializer.plainText().serialize(event.message());

            if (broadcasterId == null || senderId == null || token == null) {
                event.getPlayer().sendMessage(Component.text("Chat Listener: First time config load."));
                broadcasterId = plugin.getConfig().getString("twitch_user_id");
                senderId = plugin.getConfig().getString("twitch_bot_id");
                token = plugin.getConfig().getString("twitch_bot_token");
            }

            messages.sendMessage(broadcasterId, senderId, message, token);
        }

    }
}
