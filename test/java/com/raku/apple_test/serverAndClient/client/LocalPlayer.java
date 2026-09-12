package com.raku.apple_test.serverAndClient.client;

import com.raku.apple_test.serverAndClient.server.network.ClientConnection;
import com.raku.apple_test.serverAndClient.server.S2CPacket;
import com.raku.apple_test.serverAndClient.server.S2CPacketType;
import com.raku.apple_test.serverAndClient.server.network.ServerToClientQueue;

public class LocalPlayer {
    private final String playerId;
    private final String playerName;
    private final ClientMethod client;
    private final ClientConnection connection;

    public LocalPlayer(String playerId, String playerName, ClientMethod client) {
        this.playerId = playerId;
        this.playerName = playerName;
        this.client = client;
        this.connection = ServerToClientQueue.connect(playerId);
    }


    public void checkServerMessage() {
        while (true) {
            S2CPacket packet = ServerToClientQueue.pollServerPacket(this.playerId);

            if (packet == null) return;

            System.out.println(packet.message());

            if (packet.type() == S2CPacketType.DISCONNECT) {
                client.end();
                return;
            }
        }
    }

    public void setProcessMessage(C2SPacket c2SPacket) {
        ServerToClientQueue.setClientMessage(connection.connectionToken(), c2SPacket);
    }

    public String getName() {
        return playerName;
    }
}
