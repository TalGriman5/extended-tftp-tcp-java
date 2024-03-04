package bgu.spl.net.impl.tftp;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.ArrayList;
import bgu.spl.net.api.MessageEncoderDecoder;
import java.util.List;

public class TftpEncoderDecoder implements MessageEncoderDecoder<byte[]> {

    private List<Byte> bytes = new ArrayList<>(); //store incoming line
    private boolean isData = false; //indicates whether the current message being processed is a data message.
    private short sizeData = 0; //store the size of data in case of a Data packet.

    @Override
    public byte[] decodeNextByte(byte nextByte) {
        bytes.add(nextByte);

        if (bytes.size()==2){
            byte[] b = {bytes.get(0), bytes.get(1)};
            if (byteToShort(b)==3) {
                isData = true;
            }
            if (byteToShort(b)==6 || byteToShort(b)==10) {
                byte[] result = copyArray();
                bytes.clear();
                return result;
            }
       }
        else if (isData && bytes.size()==4) {
            byte[] b = {bytes.get(2), bytes.get(3)};
            sizeData = byteToShort(b);
       }
        else if (isData && bytes.size()> 6 && sizeData ==1){ //means error
            byte[] result = copyArray();
            bytes.clear();
            isData = false;
            sizeData = 0;
            return result;
        }
        if (nextByte==0 && bytes.size()!=0 && !isData){ // we reached the end of a message
            byte[]result =copyArray();
            bytes.clear();
            return result;
        }
        return null;
    }

    private short byteToShort(byte[] b) {
        return (short) ((b[0] << 8) | (b[1] & 0xFF)); 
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
