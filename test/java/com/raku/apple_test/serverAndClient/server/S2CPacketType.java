package com.raku.apple_test.serverAndClient.server;

public enum S2CPacketType {
    MESSAGE,
    DISCONNECT,
    PING // 相手が応答可能か確認する要求
}
