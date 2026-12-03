package com.inferris.paper.listener;

import com.google.inject.Inject;
import com.inferris.common.chat.ChatChannel;
import com.inferris.common.domain.actor.Actor;
import com.inferris.common.domain.player.InferrisPlayer;
import com.inferris.common.domain.punishment.Punishment;
import com.inferris.common.domain.server.InferrisServer;
import com.inferris.common.rest.generated.dto.CreateChatMessageRequest;
import com.inferris.common.service.ActorService;
import com.inferris.common.service.CatalogService;
import com.inferris.paper.chat.RankPresentation;
import com.inferris.common.service.ChatMessageService;
import com.inferris.common.service.PlayerService;
import com.inferris.common.service.PunishmentService;
import com.inferris.common.service.ServerService;
import com.inferris.common.service.StaffAuthorizationService;
import com.inferris.paper.chat.ChatModerationPipeline;
import com.inferris.paper.punishment.PunishmentMessages;
import com.inferris.paper.config.InferrisPaperConfig;
import com.inferris.paper.runtime.PaperTaskExecutor;
import com.inferris.paper.staff.PaperStaffBroadcaster;
import io.papermc.paper.event.player.AsyncChatEvent;
import io.papermc.paper.chat.ChatRenderer;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.slf4j.Logger;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

public class PlayerChatListener implements Listener {
    private static final long CHAT_CHECK_TIMEOUT_SECONDS = 5L;

    private final Logger logger;
    private final InferrisPaperConfig config;
    private final PlayerService players;
    private final ActorService actors;
    private final CatalogService catalog;
    private final PunishmentService punishments;
    private final ChatMessageService chatMessages;
    private final ServerService servers;
    private final StaffAuthorizationService staffAuthorization;
    private final PaperStaffBroadcaster staffBroadcaster;
    private final ChatModerationPipeline moderationPipeline;
    private final PaperTaskExecutor executor;

    @Inject
    public PlayerChatListener(
            Logger logger,
            InferrisPaperConfig config,
            PlayerService players,
            ActorService actors,
            CatalogService catalog,
            PunishmentService punishments,
            ChatMessageService chatMessages,
            ServerService servers,
            StaffAuthorizationService staffAuthorization,
            PaperStaffBroadcaster staffBroadcaster,
            ChatModerationPipeline moderationPipeline,
            PaperTaskExecutor executor
    ) {
        this.logger = logger;
        this.config = config;
        this.players = players;
        this.actors = actors;
        this.catalog = catalog;
        this.punishments = punishments;
        this.chatMessages = chatMessages;
        this.servers = servers;
        this.staffAuthorization = staffAuthorization;
        this.staffBroadcaster = staffBroadcaster;
        this.moderationPipeline = moderationPipeline;
        this.executor = executor;
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onAsyncChat(AsyncChatEvent event) {
        Player player = event.getPlayer();

        try {
            PlayerContext context = players.getPlayerByMojangId(player.getUniqueId())
                    .thenCompose(profile -> actors.getActorByPlayer(profile.id())
                            .thenApply(actor -> new PlayerContext(profile, actor)))
                    .get(CHAT_CHECK_TIMEOUT_SECONDS, TimeUnit.SECONDS);

            Optional<Punishment> activeMute = punishments.getActiveMute(context.actor().id())
                    .get(CHAT_CHECK_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (activeMute.isPresent()) {
                event.setCancelled(true);
                executor.execute(() -> player.sendMessage(PunishmentMessages.muteMessage(activeMute.get())));
                return;
            }

            String plainMessage = PlainTextComponentSerializer.plainText().serialize(event.message());
            ChatModerationPipeline.ChatModerationResult moderation = moderationPipeline.evaluate(player, plainMessage);
            if (moderation.denied()) {
                event.setCancelled(true);
                executor.execute(() -> player.sendMessage(Component.text("Your message was blocked.")));
                staffBroadcaster.broadcast(
                        Component.text("[Chat] Blocked message from " + context.player().username() + ": " + moderation.reason()),
                        "chat moderation"
                );
                recordChat(context, plainMessage, moderation);
                return;
            }

            if (ChatChannel.fromStored(context.player().chatChannel()) == ChatChannel.STAFF) {
                routeStaffChannel(event, context);
                recordChat(context, plainMessage, moderation);
                return;
            }

            Component name = formattedName(context.player());
            event.renderer(ChatRenderer.viewerUnaware((source, displayName, message) -> RankPresentation.chat(name, message)));
            recordChat(context, plainMessage, moderation);
        } catch (Exception exception) {
            logger.warn("Failed to verify chat eligibility for {}.", player.getName(), exception);
            if (!config.chatFailOpenOnError()) {
                event.setCancelled(true);
                executor.execute(() -> player.sendMessage(Component.text("Chat could not be verified. Try again shortly.")));
            }
        }
    }

    private void routeStaffChannel(AsyncChatEvent event, PlayerContext context) throws Exception {
        boolean authorized = staffAuthorization.isStaffAuthorized(context.player())
                .get(CHAT_CHECK_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        event.setCancelled(true);

        if (!authorized) {
            executor.execute(() -> event.getPlayer().sendMessage(Component.text("You cannot use the staff channel.")));
            return;
        }

        Component formatted = Component.text("[Staff] ")
                .append(RankPresentation.chat(formattedName(context.player()), event.message()));
        staffBroadcaster.broadcast(formatted, "staff channel");
    }

    private Component formattedName(InferrisPlayer player) {
        try {
            return RankPresentation.name(player.username(), catalog.effectiveRanks(player)
                    .get(CHAT_CHECK_TIMEOUT_SECONDS, TimeUnit.SECONDS));
        } catch (Exception exception) {
            logger.warn("Failed to resolve chat rank presentation for {}.", player.username(), exception);
            return Component.text(player.username(), NamedTextColor.WHITE);
        }
    }

    private void recordChat(
            PlayerContext context,
            String message,
            ChatModerationPipeline.ChatModerationResult moderation
    ) {
        currentServerId().thenCompose(serverId -> chatMessages.createMessage(
                        new CreateChatMessageRequest()
                                .producerMessageId(UUID.randomUUID().toString())
                                .actorId(context.actor().id().toString())
                                .originServerId(serverId.toString())
                                .channelKey(context.player().chatChannel())
                                .message(message)
                                .verdict(CreateChatMessageRequest.VerdictEnum.fromValue(moderation.verdict()))
                                .moderationReason(moderation.reason())
                                .moderationMetadata(Map.of("source", "paper-chat"))
                                .isFlagged(moderation.flagged())
                                .occurredAtMs(String.valueOf(System.currentTimeMillis()))
                ))
                .exceptionallyAsync(exception -> {
                    logger.warn("Failed to record chat message for {}.", context.player().username(), exception);
                    return null;
                }, executor);
    }

    private CompletableFuture<UUID> currentServerId() {
        return servers.getServerByName(config.serverName()).thenApply(InferrisServer::id);
    }

    private record PlayerContext(InferrisPlayer player, Actor actor) {
    }
}
