/*
 * Alfredo Torres 
 * COP5518 Project 2
 * Reliable Data Transfer 3.0 utilizing User Datagram Protocol Sockets
 * 07/18/2026
 */

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;

// Timeout window 
public class Sender {
    private static final int TIMEOUT_MS = 2000; 

    public static void main(String[] args) {
        if (args.length < 5) {
            System.out.println("Usage: java Sender <senderPort> <rcvHost> <rcvPort> <networkHost> <networkPort>");
            return;
        }

        // Parse command line and read message
        try {
            int senderPort = Integer.parseInt(args[0]);
            String rcvHost = args[1];
            int rcvPort = Integer.parseInt(args[2]);
            String networkHost = args[3];
            int networkPort = Integer.parseInt(args[4]);

            DatagramSocket socket = new DatagramSocket(senderPort);
            String localIp = InetAddress.getLocalHost().getHostAddress();
            String nHostIp = InetAddress.getByName(networkHost).getHostAddress();
            String rHostIp = InetAddress.getByName(rcvHost).getHostAddress();

            System.out.println("Sender started on host: " + InetAddress.getLocalHost().getHostName() + " (" + localIp + ") port: " + senderPort);

            BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
            System.out.print("Enter message to send: ");
            String message = reader.readLine();
            byte[] msgBytes = message.getBytes();

            int currentSeq = 0;
            int offset = 0;

            // RDT loop
            while (offset < msgBytes.length) {
            	
                // Package <=7 bytes into 10 byte segment
                int payloadLen = Math.min(7, msgBytes.length - offset);
                byte[] segment = new byte[10];
                segment[0] = (byte) currentSeq;
                
                // Data Flag
                segment[1] = 0; 
                
                // Set uncorrupted
                segment[2] = 0; 
                System.arraycopy(msgBytes, offset, segment, 3, payloadLen);

                // Build network header
                byte[] rawPacket = NetworkHeader.createPacket(localIp, senderPort, rHostIp, rcvPort, segment);
                DatagramPacket outPacket = new DatagramPacket(rawPacket, rawPacket.length, InetAddress.getByName(networkHost), networkPort);

                boolean ackReceived = false;
                socket.setSoTimeout(TIMEOUT_MS);

                while (!ackReceived) {
                    System.out.println("[Sender] Sending segment with Seq=" + currentSeq + ", payload size=" + payloadLen);
                    socket.send(outPacket);

                    byte[] rxBuffer = new byte[NetworkHeader.PACKET_SIZE];
                    DatagramPacket inPacket = new DatagramPacket(rxBuffer, rxBuffer.length);

                    try {
                        socket.receive(inPacket);
                        byte[] rxSeg = NetworkHeader.getSegment(rxBuffer);

                        int rxSeq = rxSeg[0];
                        int rxType = rxSeg[1];
                        int rxCorrupt = rxSeg[2];

                        if (rxCorrupt == 1) {
                            System.out.println("[Sender] Received CORRUPTED Ack packet. Ignoring.");
                        } else if (rxType == 1 && rxSeq == currentSeq) {
                            System.out.println("[Sender] Valid ACK " + currentSeq + " received safely.");
                            ackReceived = true;
                        } else {
                            System.out.println("[Sender] Mismatched/Unexpected ACK (" + rxSeq + ") received. Ignoring.");
                        }
                    } catch (java.net.SocketTimeoutException e) {
                        System.out.println("[Sender] TIMEOUT! Resending current segment.");
                    }
                }
                offset += payloadLen;
                
                // Toggle 
                currentSeq = 1 - currentSeq; 
            }

            // Signal end of message
            byte[] eofSegment = new byte[10];
            eofSegment[0] = (byte) currentSeq;
            
            // EOF Flag
            eofSegment[1] = 2; 
            byte[] eofPacket = NetworkHeader.createPacket(localIp, senderPort, rHostIp, rcvPort, eofSegment);
            socket.send(new DatagramPacket(eofPacket, eofPacket.length, InetAddress.getByName(networkHost), networkPort));
            System.out.println("[Sender] All segments transmitted successfully.");
            socket.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}