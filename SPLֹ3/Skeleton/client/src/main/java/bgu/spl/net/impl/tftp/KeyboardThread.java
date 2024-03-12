package bgu.spl.net.impl.tftp;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;
import java.util.concurrent.BlockingQueue;


public class KeyboardThread implements Runnable {
    private BufferedWriter out; 
    private TftpClientProtocol protocol;
    private BlockingQueue<Boolean> messages;
    private TftpEncDec encdec;

    public KeyboardThread(BufferedWriter out, TftpClientProtocol protocol, TftpEncDec encdec, BlockingQueue<Boolean> messages) {
        this.out = out;
        this.protocol = protocol;
        this.encdec = encdec;
        this.messages = clientHolder.messages;
    }

    @Override
    public void run() {
        Scanner scan = new Scanner(System.in); // get command
        try {
            while (!protocol.shouldTerminate() && scan.hasNextLine()) {
                String line = scan.nextLine();
                System.out.println("Client: " + line);
                byte[] commandPacket = encdec.encode(line.getBytes());
                System.out.println("Client: " + commandPacket);
                if (commandPacket != null) {
                    try {
                        out.write(new String(commandPacket, StandardCharsets.UTF_8));  // Send the command packet to the server
                        out.flush();
                        // wait for a signal from the protocol (acknowledgment or error).
                        try {
                            messages.take();
                        } catch (InterruptedException e) {
                            e.printStackTrace();
                        }
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                } else {
                    System.out.println("Command packet is null. Please check your TftpEncDec implementation.");
                }
            }
        } finally {
            scan.close();
        }
    }
}
    


    