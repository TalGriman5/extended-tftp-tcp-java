package bgu.spl.net.impl.tftp;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;


public class KeyboardThread implements Runnable {
        private final OutputStream out; //used to send messages to the server.

        public KeyboardThread(OutputStream out) {
            this.out = out;
        }

    @Override
    public void run() {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(System.in))){
            while (true) {
                String userInput = reader.readLine();
                if (userInput.equalsIgnoreCase("quit")) { //
                    break;
                }
                encodeAndSendToServer(userInput);
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public void encodeAndSendToServer(String msg){
        String[] msgs = msg.split(" "); //msg = "Hello world", msgs = {"Hello", "world"}
        if(msgs[0].equals("LOGRQ")){ 
            sendDataPacket((short) 7, msgs[1]);
        }
        if(msgs[0].equals("DELRQ")){
            sendDataPacket((short) 8, msgs[1]);
        }
        if(msgs[0].equals("RRQ")){
            String filename = msgs[1];
            File file = new File("client" + File.separator +filename);
            if (file.exists()) {
                System.out.println("file already exists");
            } else {
                try {
                    file.createNewFile();
                    sendDataPacket((short) 8, filename);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
        if(msgs[0].equals("WRQ")){
            String filename = msgs[1];
            File fileToWrite = new File("client" + File.separator + filename);
            if (fileToWrite.exists()) {
                sendDataPacket((short) 2, filename);   
            } else {
                System.out.println("file does not exist");
            }
        }
        if(msgs[0].equals("DIRQ")){
            sendDiscOrDirq((short) 6);
        }
        if(msgs[0].equals("DISC")){
            sendDiscOrDirq((short) 10);
        }
    }

    private byte[] buildDataPacket(short opcode, String data) {
        data += '\0';
        byte[] usernameBytes = data.getBytes(StandardCharsets.UTF_8);
        byte[] dataPacket = new byte[2+ usernameBytes.length];
        dataPacket[0] = 0;
        dataPacket[1] = (byte) (opcode & 0xFF); // Set the lower 8 bits of the opcode        System.arraycopy(usernameBytes, 0, logrqPacket, 2, usernameBytes.length);
        System.arraycopy(usernameBytes, 0, dataPacket, 2, usernameBytes.length);
        return dataPacket;
    }

    private void sendDiscOrDirq (short opcode) {
        byte[] dataPacket = new byte[2];
        dataPacket[0] = 0;
        dataPacket[1] = (byte) (opcode & 0xFF); // Set the lower 8 bits of the opcode        System.arraycopy(usernameBytes, 0, logrqPacket, 2, usernameBytes.length);
        try {
            // Send the packet to the server
            out.write(dataPacket);
            out.flush();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void sendDataPacket(short opcode, String username) {
        try {
            byte[] dataPacket = buildDataPacket(opcode, username);
            // Send the packet to the server
            out.write(dataPacket);
            out.flush();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
    


    