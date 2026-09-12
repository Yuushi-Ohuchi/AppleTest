package com.raku.apple_test.serverAndClient.server.network;

public record IncomingC2SMessage(String connectionToken, byte[] data) {}
