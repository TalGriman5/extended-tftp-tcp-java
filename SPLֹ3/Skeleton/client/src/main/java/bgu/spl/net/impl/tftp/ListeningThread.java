package bgu.spl.net.impl.tftp;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

public class ListeningThread implements Runnable {
    private final BufferedReader in;
    public ListeningThread(BufferedReader in) {
        this.in = in;
    }
    @Override
    public void run() {
        try {
            while (true) {
                byte[] buffer = new byte[518];
                    int bytesRead = in.read(buffer);
                if (bytesRead == -1) {
                // End of stream, break the loop
                    break;
                }                
                byte[] packet = Arrays.copyOfRange(buffer, 0, bytesRead);
                    decodeAndPrint(packet);
                    
            }
        } catch (IOException e) {
            e.printStackTrace();
        }   
    }  

    public boolean decodeAndPrint(byte[] bytes){
        short opcode = byteToShort(bytes);
        boolean ans = false;
        if (opcode == 4){ //ACK
            short blockNumber = (short) ((bytes[2] & 0xFF) << 8 | (bytes[3] & 0xFF));;
            System.out.println("ACK" + blockNumber);
            ans = false;
        }  
        else if (opcode == 9){//BCAST
            byte[] fileN = Arrays.copyOfRange(bytes ,3, bytes.length-1);
            String filename = new String(fileN, StandardCharsets.UTF_8);
            if(bytes[2]==0){
                System.out.println("BCAST del " + filename);
            }
            else{
                System.out.println("BCAST add " + filename);
            }
            ans =true;
        }
        else if (opcode == 5){//ERROR
            short errorCode = byteToShort(Arrays.copyOfRange(bytes, 2, 4));
            byte[] errorMsg = Arrays.copyOfRange(bytes, 4, bytes.length-1);
            String error = new String(errorMsg, StandardCharsets.UTF_8);
            System.out.println("Error " + errorCode + " " + error);
            ans = false;
        }
        else if(opcode==3){
            

        }
        return ans;
    }

    public short byteToShort (byte[] message) {
        return (short) ((message[0] << 8) | (message[1] & 0xFF));
    }

    public void init(BufferedReader in, ListeningThread other){

    }
}


