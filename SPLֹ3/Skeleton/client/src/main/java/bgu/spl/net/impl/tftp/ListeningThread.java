package bgu.spl.net.impl.tftp;

import java.io.BufferedReader;

public class ListeningThread implements Runnable {

    @Override
    public void run() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'run'");
    }   
    public boolean decodeAndPrint(byte[] bytes){
        short opcode = byteToShort(bytes);
        boolean ans = false;
        if (opcode == 4){ //ACK
            short blockNumber = (short) ((bytes[2] & 0xFF) << 8 | (bytes[3] & 0xFF));;
            System.out.println("ACK" + blockNumber);
            ans = false;
        }  

        else if (opcode == 10){//DISC
            ans =true;
        }
        return ans;
    }

    public short byteToShort (byte[] message) {
        return (short) ((message[0] << 8) | (message[1] & 0xFF));
    }

    public void init(BufferedReader in, ListeningThread other){

    }
}


