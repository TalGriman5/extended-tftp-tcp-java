package bgu.spl.net.impl.tftp;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;


public class KeyboardThread implements Runnable {

    @Override
    public void run() {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        
    }

    public void encodeAndSendToServer(String msg){
        String[] msgs = msg.split(" "); //msg = "Hello world", msgs = {"Hello", "world"}
        //byte [] Bytemsg = msgs[0].getBytes();
        //short opcode =  byteToShort(Bytemsg);
        if(msgs[0].equals("LOGRQ")){
            byte[] logrqPacket = buildPacket((short) 7, msgs [1]); 
            connections
        }
        if(msgs[0].equals("DELRQ")){
            byte[] DelrqPacket = buildPacket((short) 8, msgs [1]);
        }
        if(msgs[0].equals("RRQ")){
            byte[] RrqPacket = buildPacket((short) 1, msgs [1]);
        }
        if(msgs[0].equals("WRQ")){
            byte[] WrqPacket = buildPacket((short) 2, msgs [1]);
        }
        if(msgs[0].equals("DIRQ")){
            byte[] dirqPacket = {0,6};
        }
        if(msgs[0].equals("DISC")){
            byte[] discPacket = {0,10};
        }
    }
    private byte[] buildPacket(short opcode, String data) {
        data += '\0';
        byte[] usernameBytes = data.getBytes(StandardCharsets.UTF_8);
        byte[] logrqPacket = new byte[2+ usernameBytes.length];
        logrqPacket[0] = 0;
        logrqPacket[1] = (byte) (opcode & 0xFF); // Set the lower 8 bits of the opcode        System.arraycopy(usernameBytes, 0, logrqPacket, 2, usernameBytes.length);
        System.arraycopy(usernameBytes, 0, logrqPacket, 2, usernameBytes.length);
        return logrqPacket;
    }
    public short byteToShort (byte[] message) {
        return (short) ((message[0] << 8) | (message[1] & 0xFF));
    }
}

    