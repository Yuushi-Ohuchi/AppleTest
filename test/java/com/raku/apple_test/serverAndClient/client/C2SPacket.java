package com.raku.apple_test.serverAndClient.client;

import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.io.*;

public record C2SPacket(String command) {

    public byte @NotNull [] encode() throws IOException {
        ByteArrayOutputStream byteStream = new ByteArrayOutputStream();

        DataOutputStream output = new DataOutputStream(byteStream);

        output.writeUTF(command);
        output.flush();

        return byteStream.toByteArray();
    }

    @Contract("_ -> new")
    public static @NotNull C2SPacket decode(byte[] data) throws IOException {
        ByteArrayInputStream byteStream = new ByteArrayInputStream(data);
        DataInputStream input = new DataInputStream(byteStream);

        String command = input.readUTF();
        return new C2SPacket(command);
    }
}
