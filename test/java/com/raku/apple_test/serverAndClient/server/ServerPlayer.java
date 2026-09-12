package com.raku.apple_test.serverAndClient.server;

import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

public class ServerPlayer {
    private final String playerId;
    private String pendingName;
    private CheckRegistration checkRegistration = CheckRegistration.END;
    private CheckEating checkEating = CheckEating.END;
    private final Map<String, String> entities = new HashMap<>();

    public ServerPlayer(@NotNull String playerId) {
        this.playerId = playerId;
    }

    public String getPendingName() {
        return pendingName;
    }

    public void setPendingName(String pendingName) {
        this.pendingName = pendingName;
    }

    public void setCheckRegistration(CheckRegistration checkRegistration) {
        this.checkRegistration = checkRegistration;
    }

    public void setCheckEating(CheckEating checkEating) {
        if (checkEating == null) {
            throw new NullPointerException("CheckEating is null");
        } else{
            this.checkEating = checkEating;
        }
    }

    public CheckRegistration getCheckRegistration() {
        return checkRegistration;
    }

    public CheckEating getCheckEating() {
        return checkEating;
    }

    public Map<String, String> getEntities() {
        return entities;
    }

    public String getPlayerId() {
        return playerId;
    }
}
