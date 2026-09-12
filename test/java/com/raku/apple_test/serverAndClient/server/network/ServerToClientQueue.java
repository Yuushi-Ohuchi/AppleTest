package com.raku.apple_test.serverAndClient.server.network;

import com.raku.apple_test.serverAndClient.client.C2SPacket;
import com.raku.apple_test.serverAndClient.server.*;
import com.raku.apple_test.serverAndClient.server.thread.ServerGameExecutor;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.*;

public class ServerToClientQueue {

    private static final Map<String, Queue<byte[]>> serverPackets = new HashMap<>();
    private static final Map<String, ServerPlayer> players = new HashMap<>();
    private static final Queue<IncomingC2SMessage> queue = new ArrayDeque<>();
    private static final Map<String, ClientConnection> connections = new HashMap<>();

    public void tick() {
        IncomingC2SMessage incoming = queue.poll();
        if (incoming == null) return;

        byte[] data = incoming.data();
        if (data == null) return;

        try {
            C2SPacket message = C2SPacket.decode(data);
            handle(incoming.connectionToken(), message);
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    private void handle(@NotNull String connectionToken, @NotNull C2SPacket message) {
        ClientConnection registeredConnection = connections.get(connectionToken);

        if (registeredConnection == null) return;

        String authenticatedPlayerId = registeredConnection.authenticatedPlayerId();
        ServerPlayer player = players.get(authenticatedPlayerId);

        if (player == null) return;

        ServerGameExecutor.enqueue(() -> {
            if (player.getCheckRegistration() == CheckRegistration.END
                    && player.getCheckEating() == CheckEating.END) {
                processMessages(player, message);
            } else {
                processExecutingMessage(player, message);
            }
        });
    }

    private void processExecutingMessage(@NotNull ServerPlayer player, @NotNull C2SPacket message) {
        if (player.getCheckRegistration() != CheckRegistration.END) {
            register(player, message);
            return;
        }

        if (player.getCheckEating() != CheckEating.END) {
            eat(player, message);
        }
    }

    private void processMessages(@NotNull ServerPlayer player, @NotNull C2SPacket message) {
        if (message.command().equalsIgnoreCase("register")) {
            sendToClient(player.getPlayerId(), S2CPacketType.MESSAGE, "\nRegistering started. Enter name.");
            player.setCheckRegistration(CheckRegistration.REGISTERING_ID);
        } else if (message.command().equalsIgnoreCase("quit")) {
            sendToClient(player.getPlayerId(),S2CPacketType.DISCONNECT, "\nQuitting...");
        } else if (message.command().equalsIgnoreCase("listAll")) {
            if (!player.getEntities().isEmpty()){
                sendToClient(player.getPlayerId(), S2CPacketType.MESSAGE, "\nEntities:");
                player.getEntities().forEach((id, color) -> sendToClient(player.getPlayerId(), S2CPacketType.MESSAGE, "\nID: " + id + ", Color: " + color));
            } else sendToClient(player.getPlayerId(), S2CPacketType.MESSAGE, "\nNo Entity can be listed.");
        } else if (message.command().equalsIgnoreCase("eat")) {
            if (player.getEntities().isEmpty()) {
                sendToClient(player.getPlayerId(), S2CPacketType.MESSAGE, "\nNo entities to eat. Please register and try again later.");
            } else {
                sendToClient(player.getPlayerId(), S2CPacketType.MESSAGE, "\nSelect id what you want to eat.");
                player.setCheckEating(CheckEating.SELECTING_ID);
            }
        } else sendToClient(player.getPlayerId(), S2CPacketType.MESSAGE, "\nUnknown command.");
    }

    private void register(@NotNull ServerPlayer player, @NotNull C2SPacket message) {
        if (player.getCheckRegistration() == CheckRegistration.REGISTERING_ID) {
            if (!isValidName(message.command())) {
                sendToClient(player.getPlayerId(), S2CPacketType.MESSAGE, "\nInvalid name. Please enter a valid or shorter name.");
                player.setPendingName(null);
                return;
            }
            if (player.getEntities().containsKey(message.command())) {
                sendToClient(player.getPlayerId(), S2CPacketType.MESSAGE, "\nDuplicate name. Please enter another name.");
                player.setPendingName(null);
                return;
            }
            player.setPendingName(message.command());
            player.setCheckRegistration(CheckRegistration.REGISTERING_COLOR);
            sendToClient(player.getPlayerId(), S2CPacketType.MESSAGE, "\nEnter Color.");
        } else if (player.getCheckRegistration() == CheckRegistration.REGISTERING_COLOR) {
            if (!isValidColor(message.command())) {
                sendToClient(player.getPlayerId(), S2CPacketType.MESSAGE, "\nInvalid color. Please enter a valid or shorter color.");
                return;
            }
            player.getEntities().put(player.getPendingName(), message.command());
            player.setPendingName(null);
            player.setCheckRegistration(CheckRegistration.END);
            sendToClient(player.getPlayerId(), S2CPacketType.MESSAGE, "\nRegister ended. A new entity added.");
        }
    }

    private void eat(@NotNull ServerPlayer player, @NotNull C2SPacket message) {
        if (player.getEntities().containsKey(message.command())) {
            String id = message.command();
            String color = player.getEntities().get(message.command());
            sendToClient(player.getPlayerId(), S2CPacketType.MESSAGE, "\nEating entity with ID: " + id + ", Color: " + color + ". It looks so tasty!");
            player.getEntities().remove(id);
            player.setCheckEating(CheckEating.END);
            sendToClient(player.getPlayerId(), S2CPacketType.MESSAGE, "\nYou ate " + id + ".");
        } else {
            sendToClient(player.getPlayerId(), S2CPacketType.MESSAGE, "\nNo entity with ID: " + message.command() + " found. Please try again.");
        }
    }

    private static void sendToClient(String playerId, S2CPacketType type ,String message) {
        Queue<byte[]> playerQueue = serverPackets.get(playerId); // playerId に対応するS2C 用Queue<byte[]> を取得する。
        if (playerQueue == null) {
            return;
        }
        S2CPacket packet = new S2CPacket(type, message); // 参照先に追加のパケットを書き込み
        try {
            playerQueue.add(packet.encode());
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    public static @Nullable S2CPacket pollServerPacket(String playerId) {
        Queue<byte[]> playerQueue = serverPackets.get(playerId);
        if (playerQueue == null) return null;
        byte[] data = playerQueue.poll();
        if (data == null) return null;
        try {
            return S2CPacket.decode(data); // S2Cキューからエンコード済みデータを取り出し、デコードする。
        } catch (IOException exception) {
            exception.printStackTrace();
            return null;
        }
    }

    @Contract("_ -> new")
    public static @NotNull ClientConnection connect(@NotNull String playerId) {
        players.putIfAbsent(playerId, new ServerPlayer(playerId));
        serverPackets.putIfAbsent(playerId, new ArrayDeque<>());
        ClientConnection connection = new ClientConnection(playerId, UUID.randomUUID().toString());
        connections.put(connection.connectionToken(), connection);
        return connection;
    }

    public static void setClientMessage(@NotNull String connectionToken, @NotNull C2SPacket packet) {
        try {
            byte[] encoded = packet.encode();
            IncomingC2SMessage message = new IncomingC2SMessage(connectionToken, encoded);
            queue.add(message);
        } catch (IOException exception) {
            exception.printStackTrace();
        }
    }

    private boolean isValidName(@NotNull String value) {
        return !value.isBlank() && value.length() <= 64;
    }

    private boolean isValidColor(@NotNull String value) {
        return !value.isBlank() && value.length() <= 32;
    }
}