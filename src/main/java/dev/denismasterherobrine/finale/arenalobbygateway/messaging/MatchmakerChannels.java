package dev.denismasterherobrine.finale.arenalobbygateway.messaging;

import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;

import java.util.UUID;

/**
 * Constants and wire-format helpers matching arena-matchmaker's PluginMessageHandler.
 *
 * Channel layout (mirrors the Velocity side):
 *   arenamatchmaker:join     — Paper Lobby → Velocity  (JOIN_QUEUE, LEAVE_QUEUE)
 *   arenamatchmaker:response — Velocity → Paper Lobby  (ASSIGNED, QUEUE_STATUS, WAIT)
 */
public final class MatchmakerChannels {

    public static final String CHANNEL_JOIN     = "arenamatchmaker:join";
    public static final String CHANNEL_RESPONSE = "arenamatchmaker:response";

    public static final byte JOIN_QUEUE   = 0x01;
    public static final byte LEAVE_QUEUE  = 0x02;
    public static final byte QUEUE_STATUS = 0x10;
    public static final byte ASSIGNED     = 0x11;
    public static final byte WAIT         = 0x12;

    private MatchmakerChannels() {}

    /**
     * Builds a JOIN_QUEUE payload.
     *
     * Wire format:
     *   byte JOIN_QUEUE | long MSB | long LSB | UTF mode | int priority | byte hasParty
     */
    public static byte[] buildJoinQueue(UUID playerId, String mode) {
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeByte(JOIN_QUEUE);
        writeUUID(out, playerId);
        out.writeUTF(mode);
        out.writeInt(0); // priority
        out.writeByte(0); // hasParty
        return out.toByteArray();
    }

    /**
     * Builds a LEAVE_QUEUE payload.
     *
     * Wire format:
     *   byte LEAVE_QUEUE | long MSB | long LSB
     */
    public static byte[] buildLeaveQueue(UUID playerId) {
        ByteArrayDataOutput out = ByteStreams.newDataOutput();
        out.writeByte(LEAVE_QUEUE);
        writeUUID(out, playerId);
        return out.toByteArray();
    }

    public static void writeUUID(ByteArrayDataOutput out, UUID uuid) {
        out.writeLong(uuid.getMostSignificantBits());
        out.writeLong(uuid.getLeastSignificantBits());
    }
}
