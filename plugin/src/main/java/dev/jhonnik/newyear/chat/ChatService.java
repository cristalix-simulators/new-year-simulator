package dev.jhonnik.newyear.chat;

import dev.jhonnik.newyear.chat.config.ChatConfig;
import dev.jhonnik.newyear.chat.config.ChatChannelConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.AppModule;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.component.multichat.IMultiChatManager;
import gg.cristalix.wada.component.multichat.data.ChatData;
import gg.cristalix.wada.component.multichat.event.PlayerMultiChatEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.stream.Collectors;

public final class ChatService implements AppModule, Listener {

    private static final UUID LOCAL_CHAT_ID =
            UUID.nameUUIDFromBytes("new-year:local-chat".getBytes(StandardCharsets.UTF_8));

    private final Plugin plugin;
    private final ConfigSupplier<ChatConfig> config;

    private IMultiChatManager chatManager;
    private ChatData localChat;

    public ChatService(Plugin plugin, ConfigSupplier<ChatConfig> config) {
        this.plugin = plugin;
        this.config = config;
    }

    @Override
    public void init() {
        chatManager = Wada.get().getMultiChatManager();
        localChat = createLocalChat(config.get());
        chatManager.createChats(localChat);
        applyConfig(config.get());
        config.onReload(this::applyConfig);

        Bukkit.getPluginManager().registerEvents(this, plugin);
        Bukkit.getOnlinePlayers().forEach(this::addPlayer);
    }

    private ChatData createLocalChat(ChatConfig chatConfig) {
        ChatChannelConfig local = chatConfig.getLocal();
        return ChatData.builder()
                .chatId(LOCAL_CHAT_ID)
                .tag(local.getTag())
                .displayName(local.getDisplayName())
                .shortName(local.getShortName())
                .priority(local.getPriority())
                .autoModeration(chatConfig.isAutoModeration())
                .build();
    }

    private void applyConfig(ChatConfig chatConfig) {
        ChatData globalChat = chatManager.getGlobalChat();
        chatManager.updateChatDisplayName(globalChat.getChatId(), chatConfig.getGlobalDisplayName());
        chatManager.updateChatShortName(globalChat.getChatId(), chatConfig.getGlobalShortName());

        chatManager.updateChatDisplayName(localChat.getChatId(), chatConfig.getLocal().getDisplayName());
        chatManager.updateChatShortName(localChat.getChatId(), chatConfig.getLocal().getShortName());
        chatManager.updateChatPriority(localChat.getChatId(), chatConfig.getLocal().getPriority());

        globalChat.setAutoModeration(chatConfig.isAutoModeration());
        localChat.setAutoModeration(chatConfig.isAutoModeration());
    }

    private void addPlayer(Player player) {
        chatManager.addPlayerToChats(player, localChat.getChatId());
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        addPlayer(event.getPlayer());
    }

    @EventHandler
    public void onPlayerChat(PlayerMultiChatEvent event) {
        if (!event.getChatData().getChatId().equals(localChat.getChatId())) {
            return;
        }

        event.setRecipients(event.getRecipients().stream()
                .filter(recipient -> recipient.getWorld().equals(event.getPlayer().getWorld()))
                .collect(Collectors.toSet()));
    }

    @Override
    public void destroy() {
        if (chatManager != null && localChat != null) {
            chatManager.removeChats(localChat);
        }
    }
}
