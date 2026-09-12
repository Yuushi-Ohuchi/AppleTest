package com.raku.apple_test.serverAndClient.client.main;

import com.raku.apple_test.serverAndClient.client.C2SPacket;
import com.raku.apple_test.serverAndClient.client.ClientMethod;
import com.raku.apple_test.serverAndClient.client.LocalPlayer;
import com.raku.apple_test.serverAndClient.server.network.ServerToClientQueue;
import com.raku.apple_test.serverAndClient.server.thread.ServerGameExecutor;

import java.util.Scanner;

public class ClientToServerQueue implements ClientMethod {
    private final Scanner input = new Scanner(System.in);
    private boolean isRunning = true;

    private final ServerToClientQueue serverToClientQueue;
    private final LocalPlayer player;

    public ClientToServerQueue() {
        this.serverToClientQueue = new ServerToClientQueue();
        this.player = new LocalPlayer("100", "Raku", this);
    }

    public static void main(String[] args) {
        ClientToServerQueue client = new ClientToServerQueue();
        client.run();
    }

    public void run() {
        while (isRunning) {
            String message = input.nextLine();
            player.setProcessMessage(new C2SPacket(message));
            serverToClientQueue.tick();
            ServerGameExecutor.runPendingTasks(10);
            player.checkServerMessage();
        }
    }

    @Override
    public void end() {
        isRunning = false;
        input.close();
    }
}