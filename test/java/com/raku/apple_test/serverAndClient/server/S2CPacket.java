package com.raku.apple_test.serverAndClient.server;

import org.jetbrains.annotations.NotNull;

import java.io.*;
import java.util.Objects;

public record S2CPacket(S2CPacketType type, String message) {

    public S2CPacket {
        Objects.requireNonNull(type);
        Objects.requireNonNull(message);
    }

    public byte @NotNull [] encode() throws IOException {
        ByteArrayOutputStream byteStream = new ByteArrayOutputStream();
        DataOutputStream output = new DataOutputStream(byteStream);

        output.writeUTF(type.name());
        output.writeUTF(message);
        output.flush();

        return byteStream.toByteArray();

    }

    public static @NotNull S2CPacket decode(byte [] data) throws IOException {
        ByteArrayInputStream byteStream = new ByteArrayInputStream(data);
        DataInputStream input = new DataInputStream(byteStream);

        String typeName = input.readUTF();
        String message = input.readUTF();
        return new S2CPacket(S2CPacketType.valueOf(typeName), message);
    }
}