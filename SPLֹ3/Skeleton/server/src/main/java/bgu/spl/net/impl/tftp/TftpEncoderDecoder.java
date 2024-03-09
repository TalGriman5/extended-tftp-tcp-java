package bgu.spl.net.impl.tftp;

import java.util.ArrayList;
import java.util.List;

import bgu.spl.net.api.MessageEncoderDecoder;

public class TftpEncoderDecoder implements MessageEncoderDecoder<byte[]> {

    private List<Byte> bytes = new ArrayList<>(); 
    private short opCode=0;

    @Override
    public byte[] decodeNextByte(byte nextByte) {
        if (bytes.size()==2){
            byte[] b = {bytes.get(0), bytes.get(1)};
            opCode = byteToShort(b);
            if (opCode==6 || opCode==10) { //handle the case of DIRQ or DISC
                byte[] result = copyArray();
                bytes.clear();
                return result;
            }
       }
        else if (opCode==4 && bytes.size()==3){ //handle the cas of ACK
            bytes.add(nextByte);
            byte[] result = copyArray();
            bytes.clear();
            return result;
       }
        else if (opCode==3 && bytes.size()>=6){ //handle the case of DATA
            byte[] size = {bytes.get(2), bytes.get(3)};
            int PacketSize = byteToInt(size);
            if(bytes.size()==PacketSize+5){
                bytes.add(nextByte);
                byte[] result = copyArray();
                bytes.clear();
                return result;
            }
        }
        else if ((opCode==1||opCode==2||opCode==7||opCode==8) && bytes.size()>=3 ){ //handle the case of RRQ, WRQ, LOGRQ, DELRQ
            if (nextByte==0){
            byte[]result =copyArray();
            bytes.clear();
            return result;
            }
        }
        else if (opCode==5 && bytes.size()>=5){//handle the case of ERROR
            if (nextByte==0){
                byte[] result = copyArray();
                bytes.clear();
                return result;
            }
        }
        bytes.add(nextByte);
        return null;
    }

    private short byteToShort(byte[] b) {
        return (short) ((b[0] << 8) | (b[1] & 0xFF)); 
    }
    private int byteToInt(byte[] b) {
    return ((b[0] & 0xFF) << 24) | ((b[1] & 0xFF) << 16) | ((b[2] & 0xFF) << 8) | (b[3] & 0xFF);
    }
    
    private byte[] copyArray() {
        byte[] result = new byte[bytes.size()];
        for (int i = 0; i < bytes.size(); i++) {
            result[i] = bytes.get(i);
        }
        return result;
    }
    
    @Override
    public byte[] encode(byte[] message) {
        return message;
    }
}
