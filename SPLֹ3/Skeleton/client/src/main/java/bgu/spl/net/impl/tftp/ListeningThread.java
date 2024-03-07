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
        if (opcode == 4){
            short blockNumber = byteToShort(bytes, 2);
            System.out.println("Received ACK " + blockNumber);
            return false;
        }  

        else if (opcode == 10){
            return true;
        }
    }

    public short byteToShort (byte[] message) {
        return (short) ((message[0] << 8) | (message[1] & 0xFF));
    }

    public void init(BufferedReader in, sendThread other){

    }
}


