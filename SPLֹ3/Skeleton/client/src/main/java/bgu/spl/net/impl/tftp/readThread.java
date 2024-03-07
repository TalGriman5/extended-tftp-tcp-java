package bgu.spl.net.impl.tftp;

import java.io.BufferedReader;

public class readThread implements Runnable {

    @Override
    public void run() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'run'");
    }
    public boolean decodeAndPrint(byte[] bytes){
        //opcode = byteToShort
        //if opcode == 4 -> syso("ACK " + byteToShort) return false;

        //if opcode == 10 -> return true;
        return true;
    }

    public void init(BufferedReader in, sendThread other){

    }
}
