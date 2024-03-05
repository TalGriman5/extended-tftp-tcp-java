package bgu.spl.net.impl.tftp;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import bgu.spl.net.api.BidiMessagingProtocol;
import bgu.spl.net.srv.Connectionimple;
import bgu.spl.net.srv.Connections;



public class TftpProtocol implements BidiMessagingProtocol<byte[]>  {
    private boolean shouldTerminate;
    private int connectionId;
    private Connections<byte[]> connections;
    private File currentFile;  

    @Override
    public void start(int connectionId, Connections<byte[]> connections) {
        this.shouldTerminate = false;
        this.connectionId = connectionId;
        this.connections = connections;
        Connectionimple<T> connectionImpl = Connectionimple.getInstance();
        connectionImpl.ids_login.put(connectionId,true);
    }

    @Override
    public void process(byte[] message) {
        short opcode = byteToShort(message);
        
        if (opcode == 1) { //RRQ 
            String filename = extractFilename(message);
            File file = new File("Files/" +filename);
            if (file.exists()) { 
                sendFileUsingDataPackets(file, filename); 
            }
            else{
                byte[] errorPacket = createErrorPacket(opcode);
                connections.send(connectionId, errorPacket);
                shouldTerminate = true;
            }
        }
        else if (opcode == 2) { //WRQ
            String filename = extractFilename(message);
            currentFile = new File("Files/" +filename);
            if (!currentFile.exists()) {
                sendAckPacket((short) 0);
            } else {
                byte[] errorPacket = createErrorPacket(opcode);
                connections.send(connectionId, errorPacket);
                shouldTerminate = true;
            } 
        }
         else if (opcode == 3 ) { //DATA
            short blockNumber = getBlockNumber(message);
            byte[] data = extractData(message);   
            try (FileOutputStream fileOutputStream = new FileOutputStream(currentFile, true)) {
                fileOutputStream.write(data);
            } catch (IOException e) {
                e.printStackTrace();
            }
            sendAckPacket(blockNumber);
        }
            
         else if (opcode == 4) { //ACK
          // return createAckPacket();
        }
         else if (opcode == 5) { //ERROR
            
        } 
         else if (opcode == 6) { //DIRQ
          
        }
        else if (opcode == 7) { //LOGRQ

        }
        else if (opcode == 8){ //DELRQ

        }
        else if (opcode == 9){ //Bcast
        }
        else if (opcode == 10){ //DISC
        }
    }
    private byte[] extractData(byte[] dataPacket) {
        int dataStartIndex = 6;
        int dataLength = ((dataPacket[2] & 0xFF) << 8) | (dataPacket[3] & 0xFF);        byte[] extractedData = new byte[dataLength];
        System.arraycopy(dataPacket, dataStartIndex, extractedData, 0, dataLength);
        return extractedData;
    }
    
    private byte[] createErrorPacket(short opcode){
        byte [] errorMsg = null;
        if (opcode == 1) {
            errorMsg = ("file not found" + "/n" ).getBytes();
        }
        if (opcode == 2) {
            errorMsg = ("file already exists" + "/n" ).getBytes();
        }
        if (opcode == 5) {
            errorMsg = ("file not found" + "/n" ).getBytes();
        }

        if (opcode == 7) {
            errorMsg = ("user already loged in" + "/n" ).getBytes();
        }
        if (opcode == 8) {
            errorMsg = ("file not found" + "/n" ).getBytes();
        }
        if (opcode == 10) {
            errorMsg = ("user not logged in" + "/n" ).getBytes();
        }
        return errorMsg;
    }

    private void sendFileUsingDataPackets(File file, String filename) {
        try (FileInputStream fileInputStream = new FileInputStream(file)) {
            byte[] buffer = new byte[512];
            short blockNumber = 1;

            int bytesRead;
            while ((bytesRead = fileInputStream.read(buffer)) != -1) {
                byte[] dataPacket = createDataPacket(blockNumber, bytesRead, buffer);
                connections.send(connectionId, dataPacket);
                // Wait for ACK from the client
                waitForAck(blockNumber);
                blockNumber++;
            }   
            // Print to the terminal when RRQ is complete
            System.out.println("RRQ " + filename + " complete");
        } catch (IOException e) {
            e.printStackTrace();
            // Handle IO exceptions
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

    private void waitForAck(short expectedBlockNumber) {
        // Implement logic to wait for and handle ACK from the client
        // You may need to modify your Connections class to receive and process ACK packets
        // ...
    }


    
    private void sendAckPacket(short blockNumber) {
        byte[] ackPacket = new byte[4];
        // Set opcode for ACK (opcode = 4)
        ackPacket[0] = 0;
        ackPacket[1] = 4;
        // Set block number
        ackPacket[2] = (byte) ((blockNumber >> 8) & 0xFF);
        ackPacket[3] = (byte) (blockNumber & 0xFF);
        connections.send(connectionId, ackPacket);
    }
    private short getBlockNumber(byte[] message) {
        // Extract block number from DATA or ACK packet
        return (short) ((message[2] << 8) | (message[3] & 0xFF));
    }

    private String extractFilename(byte[] message) {
        StringBuilder filenameBuilder = new StringBuilder();
        int index = 2; //first 2 bytes are opcode
        while (index < message.length && message[index] != 0) {
            filenameBuilder.append((char) message[index]);
            index++;
        }
        return filenameBuilder.toString();
    }

    
    public short byteToShort (byte[] message) {
        return (short) ((message[0] << 8) | (message[1] & 0xFF));
    }

    @Override
    public boolean shouldTerminate() {
        this.connections.disconnect(connectionId);
        holder. ids_login.remove(connectionId);
        return shouldTerminate;
    } 


    
}
