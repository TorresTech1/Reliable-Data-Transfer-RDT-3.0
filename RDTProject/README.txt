COP5518 Project 2
Reliable Data Transfer 3.0

Programmer:
Alfredo Torres

Files Included:
- Sender.java
- Receiver.java
- Network.java
- NetworkHeader.java

Compilation:
Compile all Java source files.

Running the Programs:

1. Start the Receiver:
   java Receiver 60001

2. Start the Network:
   java Network 60002 20 20 20

3. Start the Sender:
   java Sender 60000 localhost 60001 localhost 60002

After the Sender starts, enter a message when prompted.
The Sender divides the message into 10-byte segments and transmits them using the RDT 3.0 alternating-bit protocol.
The Network forwards packets and simulates lost, delayed, and corrupted packets before delivering them to the Receiver.