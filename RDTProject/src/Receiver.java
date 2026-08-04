/*
 * Alfredo Torres 
 * COP5518 Project 2
 * Reliable Data Transfer 3.0 utilizing User Datagram Protocol Sockets
 * 07/18/2026
 */

import java.io.ByteArrayOutputStream;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;

public class Receiver {
    public static void main(String[] args) {
        if (args.length < 1) {
            System.out.println("Usage: java Receiver <receiverPort>");
            return;
        }

        // Parse port number and print
        try {
            int port = Integer.parseInt(args[0]);
            DatagramSocket socket = new DatagramSocket(port);
            System.out.println("Receiver started on host: " + InetAddress.getLocalHost().getHostName() + " port: " + port);

            ByteArrayOutputStream messageBuffer = new ByteArrayOutputStream();
            int expectedSeq = 0;

            while (true) {
                byte[] rxBuffer = new byte[NetworkHeader.PACKET_SIZE];
                DatagramPacket inPacket = new DatagramPacket(rxBuffer, rxBuffer.length);
                socket.receive(inPacket);

                byte[] rxSeg = NetworkHeader.getSegment(rxBuffer);
                int rxSeq = rxSeg[0];
                int rxType = rxSeg[1];
                int rxCorrupt = rxSeg[2];

                // Network tracking 
                InetAddress networkAddr = inPacket.getAddress();
                int networkPort = inPacket.getPort();

                if (rxCorrupt == 1) {
                    System.out.println("[Receiver] Packet arrived CORRUPTED! Requesting recovery via alternative ACK=" + (1 - expectedSeq));
                    sendAck(socket, rxBuffer, 1 - expectedSeq, networkAddr, networkPort);
                    continue;
                }

                // Received token
                if (rxType == 2) {
                    sendAck(socket, rxBuffer, expectedSeq, networkAddr, networkPort);

                    System.out.println("\n--- [Receiver] Full message reconstructed successfully ---");
                    System.out.println(new String(messageBuffer.toByteArray()));
                    System.out.println("---------------------------------------------------------");
                    break;
                }

                // Extract payload 
                if (rxSeq == expectedSeq) {
                    int payloadLen = 0;
                    while (payloadLen < 7 && rxSeg[3 + payloadLen] != 0) {
                        payloadLen++;
                    }
                    messageBuffer.write(rxSeg, 3, payloadLen);
                    System.out.println("[Receiver] Accepted chunk Seq=" + rxSeq + ". Sending corresponding ACK.");
                    
                    // Update 
                    sendAck(socket, rxBuffer, expectedSeq, networkAddr, networkPort);
                    expectedSeq = 1 - expectedSeq; 
                } else {
                    System.out.println("[Receiver] Duplicate/Mismatched packet index " + rxSeq + " dropped. Resending old ACK.");
                    sendAck(socket, rxBuffer, 1 - expectedSeq, networkAddr, networkPort);
                }
            }
            socket.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void sendAck(DatagramSocket socket, byte[] rxBuffer, int seqNum, InetAddress netAddr, int netPort) throws Exception {
        byte[] txAckSeg = new byte[10];
        txAckSeg[0] = (byte) seqNum;
        
        // Explicit packet
        txAckSeg[1] = 1;  
        
        // Mark clean 
        txAckSeg[2] = 0; 

        byte[] invertedPacket = NetworkHeader.invertHeader(rxBuffer);
        System.arraycopy(txAckSeg, 0, invertedPacket, NetworkHeader.HEADER_SIZE, 10);

        DatagramPacket outPacket = new DatagramPacket(invertedPacket, invertedPacket.length, netAddr, netPort);
        socket.send(outPacket);
    }
}