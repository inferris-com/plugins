package com.inferris.common.session;

import com.inferris.common.rest.domain.ActorCredential;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Objects;
import java.util.UUID;

public record SessionForwardingMessage(UUID mojangId, ActorCredential credential) {
    public static final String CHANNEL = "inferris:session";

    public SessionForwardingMessage {
        Objects.requireNonNull(mojangId, "mojangId");
        Objects.requireNonNull(credential, "credential");
    }

    public static byte[] encode(UUID mojangId, ActorCredential credential) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(bytes);
            output.writeUTF(mojangId.toString());
            output.writeUTF(credential.token());
            output.flush();
            return bytes.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to encode Inferris session forwarding payload.", exception);
        }
    }

    public static SessionForwardingMessage decode(byte[] payload) throws IOException {
        DataInputStream input = new DataInputStream(new ByteArrayInputStream(payload));
        UUID mojangId = UUID.fromString(input.readUTF());
        ActorCredential credential = new ActorCredential(input.readUTF());
        return new SessionForwardingMessage(mojangId, credential);
    }
}
