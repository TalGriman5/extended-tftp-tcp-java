package bgu.spl.net.impl.tftp;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

import bgu.spl.net.api.MessagingProtocol;

class clientHolder{
    public static File sharedFile;
    public static boolean transfer;
    public static BlockingQueue<Boolean> messages = new LinkedBlockingQueue<>();
    
    public static BlockingQueue<Boolean> getMessages() {
        return messages;
    }
    
    public static void setSharedFile(File file){
        sharedFile = file;
    }
    public static void setTranfer(boolean msg){
        transfer = msg;
    }
}
public class TftpClientProtocol implements MessagingProtocol<byte[]> {
    private boolean terminate = false;
    private short expectedBlockNumber = 1;
    private ByteArrayOutputStream fileBuffer;

    public byte[] process (byte[] result){
        short opcode = byteToShort(result);

        if (opcode==3){ //DATA
            short blockNumber = byteToShort(Arrays.copyOfRange(result, 4, 6));
            short dataSize = byteToShort(Arrays.copyOfRange(result, 2, 4));
            byte [] data = Arrays.copyOfRange(result, 6, result.length);
            if (blockNumber == expectedBlockNumber) {
                if(clientHolder.sharedFile != null){ //RRQ command
                    writeDatatoFile(data); 
                    expectedBlockNumber++;  
                    return createAckPacket(blockNumber);
                }
                else{ // dirq
                    try {
                        fileBuffer.write(data);
                    } catch (IOException e) {
                        e.printStackTrace();
                    } 
                }
                if (dataSize < 512) {
                    try {
                        clientHolder.messages.put(true);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    } // signal that transfer is complete
                    if (opcode == 6) {
                        printFileNames();
                    }
                }
            }
        }
        if (opcode==4){ //ACK
            short blockNumber = byteToShort(Arrays.copyOfRange(result, 2, 4));
            System.out.println("ACK " + blockNumber);
            if (blockNumber == 0) { 
                if (clientHolder.transfer) { //WRQ
                    sendFileUsingDataPackets(clientHolder.sharedFile); //send first data packet from file
                }else{ //DELRQ,LOGRQ,DISC
                    try {
                        clientHolder.messages.put(true);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }
            if (blockNumber == expectedBlockNumber) {
                sendFileUsingDataPackets(clientHolder.sharedFile); //send first data packet from file 
            }
        
        }
        if (opcode==9){ //BCAST
            short type = result[2];
            if (type == 0) { // Delete
                String fileName = new String(Arrays.copyOfRange(result, 3, result.length ), StandardCharsets.UTF_8);
                System.out.println("BCAST del " + fileName);
            } else if (type == 1) { // Add
                String fileName = new String(Arrays.copyOfRange(result, 3, result.length ), StandardCharsets.UTF_8);
                System.out.println("BCAST add " + fileName);
            }
        }
        if (opcode==5){ //ERROR
            short errorNumber = byteToShort(Arrays.copyOfRange(result, 2, 4));
            String errorMessage = new String(Arrays.copyOfRange(result, 4, result.length), StandardCharsets.UTF_8);
            if (errorNumber == 1) { //hande RRQ error
                File fileToDelete = new File("client" + File.separator + clientHolder.sharedFile);
                fileToDelete.delete();
            }
            if (errorNumber == 5) { //hande WRQ error
                clientHolder.setTranfer(false); //stop transfer
            }
            System.out.println("Error " + errorNumber + " " + errorMessage);
            try {
                clientHolder.messages.put(false);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }
        return null;
    }
    private void sendFileUsingDataPackets(File currFile) {
        int offset = 512 * (expectedBlockNumber - 1);
        long remainingBytes = currFile.length()- offset;
        if (remainingBytes > 0) {
            byte[] buffer = new byte[(int) Math.min(512, remainingBytes)];
            System.arraycopy(currFile, offset, buffer, 0, buffer.length);
    
            byte[] dataPacket = createDataPacket(expectedBlockNumber, buffer.length, buffer);
            expectedBlockNumber++;
        }
        if (remainingBytes < 512) {
            try {
                clientHolder.messages.put(true);
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }        
    }

    private byte[] createDataPacket(short blockNumber, int bytesRead, byte[] data) {
        byte[] dataPacket = new byte[6 + bytesRead];

        // Set opcode for DATA (opcode = 3)
        dataPacket[0] = 0;
        dataPacket[1] = 3;

        // Set block number
        dataPacket[2] = (byte) ((blockNumber >> 8) & 0xFF);
        dataPacket[3] = (byte) (blockNumber & 0xFF);
        
        //Set packetSize 
        dataPacket[4] = (byte) ((bytesRead >> 8) & 0xFF);
        dataPacket[5] =(byte) (bytesRead & 0xFF);

        // Copy data to the packet
        System.arraycopy(data, 0, dataPacket, 6, bytesRead);
        return dataPacket;
    }
    private void printFileNames() {
        byte[] fileNamesBytes = ((ByteArrayOutputStream) fileBuffer).toByteArray();
        int start = 0;
        for (int i = 0; i < fileNamesBytes.length; i++) {
            if (fileNamesBytes[i] == 0) {
                String fileName = new String(fileNamesBytes, start, i - start, StandardCharsets.UTF_8);
                System.out.println(fileName);
                start = i + 1; // Move to the next character after the null byte
            }
        }
        fileBuffer.reset();
    }
    private void writeDatatoFile(byte[] data){
        try (FileOutputStream fos = new FileOutputStream(clientHolder.sharedFile, true)) {
            fos.write(data);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private byte[] createAckPacket(short blockNumber) {
        byte[] ackPacket = new byte[4];
        // Set opcode for ACK (opcode = 4)
        ackPacket[0] = 0;
        ackPacket[1] = 4;
        // Set block number
        ackPacket[2] = (byte) ((blockNumber >> 8) & 0xFF);
        ackPacket[3] = (byte) (blockNumber & 0xFF);
        return ackPacket;
    }

    public boolean shouldTerminate(){
        return terminate;
    }

    public short byteToShort (byte[] message) {
        return (short) ((message[0] << 8) | (message[1] & 0xFF));
    }


}