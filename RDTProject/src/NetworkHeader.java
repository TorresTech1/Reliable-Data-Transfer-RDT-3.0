/*
 * Alfredo Torres 
 * COP5518 Project 2
 * Reliable Data Transfer 3.0 utilizing User Datagram Protocol Sockets
 * 07/18/2026
 */

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

// Constant values
public class NetworkHeader {
    public static final int PACKET_SIZE = 54;
    public static final int HEADER_SIZE = 44;
    public static final int SEGMENT_SIZE = 10;

    // Fixed width 
    private static final int SRC_IP_LEN = 16;
    private static final int SRC_PORT_LEN = 6;
    private static final int DEST_IP_LEN = 16;
    private static final int DEST_PORT_LEN = 6;

    // Pads/truncates a string
    private static String formatField(String val, int length) {
        if (val == null) val = "";
        if (val.length() > length) {
            return val.substring(0, length);
        }
        return String.format("%-" + length + "s", val);
    }

    // Build 54-byte packet array
    public static byte[] createPacket(String srcIp, int srcPort, String destIp, int destPort, byte[] segment) {
        String headerStr = formatField(srcIp, SRC_IP_LEN) +
                           formatField(String.valueOf(srcPort), SRC_PORT_LEN) +
                           formatField(destIp, DEST_IP_LEN) +
                           formatField(String.valueOf(destPort), DEST_PORT_LEN);

        byte[] packet = new byte[PACKET_SIZE];
        byte[] headerBytes = headerStr.getBytes(StandardCharsets.US_ASCII);
        
        System.arraycopy(headerBytes, 0, packet, 0, HEADER_SIZE);
        if (segment != null) {
            System.arraycopy(segment, 0, packet, HEADER_SIZE, Math.min(segment.length, SEGMENT_SIZE));
        }
        return packet;
    }

     // Swaps source and destination
    public static byte[] invertHeader(byte[] originalPacket) {
        String srcIp = new String(originalPacket, 0, 16, StandardCharsets.US_ASCII).trim();
        int srcPort = Integer.parseInt(new String(originalPacket, 16, 6, StandardCharsets.US_ASCII).trim());
        String destIp = new String(originalPacket, 22, 16, StandardCharsets.US_ASCII).trim();
        int destPort = Integer.parseInt(new String(originalPacket, 38, 6, StandardCharsets.US_ASCII).trim());
        
        byte[] segment = Arrays.copyOfRange(originalPacket, HEADER_SIZE, PACKET_SIZE);
        return createPacket(destIp, destPort, srcIp, srcPort, segment);
    }

    // Getters
    public static String getSrcIp(byte[] packet) { return new String(packet, 0, 16, StandardCharsets.US_ASCII).trim(); }
    public static int getSrcPort(byte[] packet) { return Integer.parseInt(new String(packet, 16, 6, StandardCharsets.US_ASCII).trim()); }
    public static String getDestIp(byte[] packet) { return new String(packet, 22, 16, StandardCharsets.US_ASCII).trim(); }
    public static int getDestPort(byte[] packet) { return Integer.parseInt(new String(packet, 38, 6, StandardCharsets.US_ASCII).trim()); }
    public static byte[] getSegment(byte[] packet) { return Arrays.copyOfRange(packet, HEADER_SIZE, PACKET_SIZE); }
}