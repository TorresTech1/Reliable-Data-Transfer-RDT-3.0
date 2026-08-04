/*
 * Alfredo Torres 
 * COP5518 Project 2
 * Reliable Data Transfer 3.0 utilizing User Datagram Protocol Sockets
 * 07/18/2026
 */

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.util.Random;

//Performance Metrics and Traffic Counters
public class Network {
    private static int totalPackets = 0;
    private static int delayedPackets = 0;
    private static int droppedPackets = 0;
    private static int corruptPackets = 0;

// Periodically prints summary every two packets
    public static synchronized void printStats() {
        totalPackets++;
        if (totalPackets % 2 == 0) {
            System.out.println("\n============ NETWORK TRAFFIC STATISTICS ============");
            System.out.println("Total Packets Captured: " + totalPackets);
            System.out.println("Packets Dropped Safely: " + droppedPackets);
            System.out.println("Packets Delayed (Thread):" + delayedPackets);
            System.out.println("Packets Corrupted Tagged:" + corruptPackets);
            System.out.println("====================================================\n");
        }
    }

    public static synchronized void incrementDropped() { droppedPackets++; }
    public static synchronized void incrementDelayed() { delayedPackets++; }
    public static synchronized void incrementCorrupt() { corruptPackets++; }

    // Enforce CLI
    public static void main(String[] args) {
        if (args.length < 4) {
            System.out.println("Usage: java Network <port> <lostPercent> <delayedPercent> <errorPercent>");
            return;
        }

        // Parse operational thresholds
        try {
            int port = Integer.parseInt(args[0]);
            int lostPercent = Integer.parseInt(args[1]);
            int delayedPercent = Integer.parseInt(args[2]);
            int errorPercent = Integer.parseInt(args[3]);

            // Bind socket to host port
            DatagramSocket socket = new DatagramSocket(port);
            System.out.println("Network Simulator active on port " + port);
            System.out.println("Settings -> Drop: " + lostPercent + "%, Delay: " + delayedPercent + "%, Corrupt: " + errorPercent + "%");

            Random rand = new Random();

            // Continuous event loop
            while (true) {
                byte[] buffer = new byte[NetworkHeader.PACKET_SIZE];
                DatagramPacket incoming = new DatagramPacket(buffer, buffer.length);
                socket.receive(incoming);

                printStats();

                // Random drop logic
                if (rand.nextInt(100) < lostPercent) {
                    incrementDropped();
                    System.out.println("[Network] -> CRITICAL: Packet dropped maliciously.");
                    continue; 
                }

                // Corrupt verification logic 
                byte[] finalBuffer = buffer.clone();
                if (rand.nextInt(100) < errorPercent) {
                    incrementCorrupt();
                    
                    // Inject a corruption flag 
                    finalBuffer[NetworkHeader.HEADER_SIZE + 2] = 1; 
                    System.out.println("[Network] -> WARNING: Packet marked as CORRUPTED.");
                }

                // Parse target routing info
                String destIpStr = NetworkHeader.getDestIp(finalBuffer);
                int destPort = NetworkHeader.getDestPort(finalBuffer);
                InetAddress destAddr = InetAddress.getByName(destIpStr);

                // Simulation evaluation
                if (rand.nextInt(100) < delayedPercent) {
                    incrementDelayed();
                    System.out.println("[Network] -> DELAY: Scheduling packet delivery via worker thread...");
                    new Thread(new DelayedSender(socket, finalBuffer, destAddr, destPort)).start();
                } else {
                	
                    // Forward packet to destination
                    DatagramPacket forwardPacket = new DatagramPacket(finalBuffer, finalBuffer.length, destAddr, destPort);
                    socket.send(forwardPacket);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Inner worker thread handling delay tasks 
    private static class DelayedSender implements Runnable {
        private DatagramSocket socket;
        private byte[] packetData;
        private InetAddress targetAddr;
        private int targetPort;

        public DelayedSender(DatagramSocket socket, byte[] data, InetAddress addr, int port) {
            this.socket = socket;
            this.packetData = data;
            this.targetAddr = addr;
            this.targetPort = port;
        }

        @Override
        public void run() {
            try {
            	
                // Simulate network lag
                Thread.sleep(3000); 
                DatagramPacket packet = new DatagramPacket(packetData, packetData.length, targetAddr, targetPort);
                socket.send(packet);
                System.out.println("[Network-Worker] Delayed packet successfully delivered to " + targetPort);
            } catch (Exception e) {
                System.err.println("[Network-Worker] Transmission execution failure: " + e.getMessage());
            }
        }
    }
}