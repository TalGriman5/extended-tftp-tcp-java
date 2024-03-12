package bgu.spl.net.impl.tftp;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import bgu.spl.net.api.MessageEncoderDecoder;

public class TftpEncDec implements MessageEncoderDecoder<byte[]> {
    private List<Byte> bytes = new ArrayList<>(); 
    private short opcode = 0;
    
    @Override
    public byte[] decodeNextByte(byte nextByte) {
        if (bytes.size()==1){
            byte[] b = {bytes.get(0), nextByte};
            opcode = byteToShort(b);
            System.out.println("opCode: "+opcode);
        }
        if (opcode==4 && bytes.size()==3){ //handle the case of ACK
            bytes.add(nextByte);
            byte[] result = copyArray();
            bytes.clear();
            return result;
        }
        else if (opcode==3 && bytes.size()>=5 ){ //handle the case of DATA
            byte[] size = {bytes.get(2), bytes.get(3)};
            short PacketSize = byteToShort(size);
            System.out.println("get data");
            if(bytes.size()==PacketSize + 5 ){
                bytes.add(nextByte);
                byte[] result = copyArray();
                bytes.clear();
                System.out.println("return data");
                return result;
            }
        }else if (opcode==5 && bytes.size()>=5){//handle the case of ERROR
            if (nextByte==0){
                byte[] result = copyArray();
                bytes.clear();
                return result;
            }
        }else if (opcode == 9 && bytes.size()>= 4 && nextByte == 0) {
            bytes.add(nextByte);
            byte[] result = copyArray();
            bytes.clear();
            return result;

        }
        bytes.add(nextByte);
        return null;   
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
        System.out.println("message in bytes: "+message);
        String msg = new String(message, 0,message.length, StandardCharsets.UTF_8);
        System.out.println("message in string: "+msg);
        if(msg.equals("DIRQ")){
            return buildDiscOrDirq((short) 6);
        }
        if(msg.equals("DISC")){
            return buildDiscOrDirq((short) 10);
        }
        String[] msgs = msg.split(" "); //msg = "Hello world", msgs = {"Hello", "world"}
        System.out.println("msg[0]: "+msgs[0]);
        System.out.println("msg[1]: "+msgs[1]);
        if(msgs[0].equals("LOGRQ")){ 
            return buildDataPacket((short) 7, msgs[1]);
        }
        if(msgs[0].equals("DELRQ")){
            String filename = msg.substring(6);
            return buildDataPacket((short) 8, filename);
        }
        if(msgs[0].equals("RRQ")){
            String filename = msgs[1];
            File file = new File(filename);
            if (file.exists()) {
                System.out.println("file already exists");
                return null;
            } else {
                try {
                    file.createNewFile();
                    clientHolder.setSharedFile(file);
                    return buildDataPacket((short) 1, filename);
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }
        if(msgs[0].equals("WRQ")){
            String filename = msg.substring(4);
            File file = new File(filename);
            if (file.exists()) {
                clientHolder.setSharedFile(file);
                clientHolder.setTranfer(true);
                return buildDataPacket((short) 2, filename);
            } else {
                System.out.println("file does not exist");
                return null;
            }
        }
        
        return null;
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
    private byte[] buildDiscOrDirq(short opcode){
        byte[] dataPacket = new byte[2];
        dataPacket[0] = 0;
        dataPacket[1] = (byte) (opcode & 0xFF); 
        return dataPacket;
    }   

    public short byteToShort (byte[] message) {
        return (short) ((message[0] << 8) | (message[1] & 0xFF));
    }
    
}
