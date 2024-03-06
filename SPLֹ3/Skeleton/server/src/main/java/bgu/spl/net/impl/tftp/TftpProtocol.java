package bgu.spl.net.impl.tftp;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;
import bgu.spl.net.api.BidiMessagingProtocol;
import bgu.spl.net.srv.ConnectionHandler;
import bgu.spl.net.srv.Connectionimple;
import bgu.spl.net.srv.Connections;

class holder{
    static ConcurrentHashMap<Integer,Boolean> ids_login  = new ConcurrentHashMap<>();
    static ConcurrentHashMap<Integer,String> ids_name = new ConcurrentHashMap<>();
}

public class TftpProtocol implements BidiMessagingProtocol<byte[]>  {
    private boolean shouldTerminate;
    private int connectionId;
    private Connections<byte[]> connections;
    private File currentFile;
    private String pathToServerDirectory;

    @Override
    public void start(int connectionId, Connections<byte[]> connections) {
        this.shouldTerminate = false;
        this.connectionId = connectionId;
        this.connections = connections;
        holder.ids_login.put (connectionId, false);
        this.pathToServerDirectory = ".." + File.separator + ".." + File.separator + ".." + File.separator + ".." + File.separator + ".." + File.separator + ".." + File.separator + ".." + File.separator + ".." + File.separator + "Flies";
    }

    @Override
    public void process(byte[] message) {
        short opcode = byteToShort(message);
        
        if (opcode == 1) { //RRQ 
            byte[] fileN = Arrays.copyOfRange(message ,2, message.length-1);
            String filename = new String(fileN, StandardCharsets.UTF_8);
            File file = new File(pathToServerDirectory +filename);
            if (file.exists()) { 
                sendFileUsingDataPackets(file, filename); 
            }
            else{
                byte[] errorPacket = createErrorPacket(opcode);
                connections.send(connectionId, errorPacket);
            }
        }
        else if (opcode == 2) { //WRQ
            byte[] fileN = Arrays.copyOfRange(message ,2, message.length-1);
            String filename = new String(fileN, StandardCharsets.UTF_8);
            currentFile = new File(pathToServerDirectory +filename);
            if (!currentFile.exists()) {
                sendAckPacket((short) 0);
            } else {
                byte[] errorPacket = createErrorPacket(opcode);
                connections.send(connectionId, errorPacket);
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
            // Create a File object representing the "Files" directory with the updated relative path
            File directory = new File(pathToServerDirectory);
            if(directory.isDirectory()&& directory.list().length > 0 ){
                sendDirectoryListing(directory);
            }
            else{
                byte[] errorPacket = createErrorPacket(opcode);
                connections.send(connectionId, errorPacket);
            }
          
        }
        else if (opcode == 7) { //LOGRQ
            byte[] userN = Arrays.copyOfRange(message ,2, message.length-1);
            String username = new String(userN, StandardCharsets.UTF_8);
            if (!holder.ids_login.get(connectionId)) {
                if (! holder.ids_name.containsValue(username)) { //username is valid
                    holder.ids_name.put(connectionId,username);
                    holder.ids_login.replace(connectionId, true);
                    byte [] ack = {0,4,0};
                    connections.send(connectionId, ack);
                }
                else{ //not legal username
                    byte[] mes = "not legal username".getBytes();
                    connections.send(connectionId, mes);
                }
            }
            else { //already loged in
                byte[] mes = "already logedin".getBytes();
                connections.send(connectionId, mes);
            }
        }

        else if (opcode == 8){ //DELRQ
            byte[] fileN = Arrays.copyOfRange(message ,2, message.length-1);
            String filename = new String(fileN, StandardCharsets.UTF_8);
            File fileToDelete = new File(pathToServerDirectory, filename);

            if (fileToDelete.delete()) {
            // File deleted successfully, send ACK with block number 0
            sendAckPacket((short) 0);
            } else {
            // Failed to delete the file or file doesn't exist, send an ERROR packet
                byte[] errorPacket = createErrorPacket(opcode);
                connections.send(connectionId, errorPacket);
            }
        }
        else if (opcode == 9){ //Bcast


        }
        else if (opcode == 10){ //DISC
            if (holder.ids_login.containsValue(connectionId)) { //client loged in
                sendAckPacket((short)0);
                shouldTerminate();
            }
            else{ //client dont logedin
                byte[] errorPacket = createErrorPacket(opcode);
                connections.send(connectionId, errorPacket);
            }
        }
    }

    private byte[] extractData(byte[] dataPacket) {
        int dataStartIndex = 6;
        int dataLength = ((dataPacket[2] & 0xFF) << 8) | (dataPacket[3] & 0xFF);        
        byte[] extractedData = new byte[dataLength];
        System.arraycopy(dataPacket, dataStartIndex, extractedData, 0, dataLength);
        return extractedData;
    }
    
    private String extractUsername(byte[] message) {
        StringBuilder usernameBuilder = new StringBuilder();
        int index = 2; // Skip the first 2 bytes (opcode)
        
        while (index < message.length && message[index] != 0) {
            usernameBuilder.append((char) message[index]);
            index++;
        }
        return usernameBuilder.toString();
    }

    private byte[] createErrorPacket(short opcode) {
        short errorCode;
        String errorMessage;
        // Determine the lowest error code based on your logic
        if (opcode==1||opcode==8) {
            errorCode = 1;
            errorMessage = "File not found";
        }
        else if (opcode==6) {
            errorCode = 2;
            errorMessage = "Access violation";
        }
        else if (opcode==2) {
            errorCode = 5;
            errorMessage = "File already exists";
        }
        else if () { //to change according to LOGRQ implemetation
            errorCode = 6;
            errorMessage = "User not logged in";
        }
        else if (opcode==7) {
            errorCode = 7;
            errorMessage = "User already logged in";
        } 
        // Append the zero byte to the error message
        errorMessage += '\0';
        // Create the error packet
        byte[] errorPacket = new byte[6 + errorMessage.length()];
        errorPacket[0] = 0;
        errorPacket[1] = 5;
        errorPacket[2] = (byte) ((errorCode >> 8) & 0xFF);
        errorPacket[3] = (byte) (errorCode & 0xFF);
        // Copy the error message to the packet
        System.arraycopy(errorMessage.getBytes(StandardCharsets.UTF_8), 0, errorPacket, 4, errorMessage.length());
        return errorPacket;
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

    private void sendDirectoryListing(File directory) {
        File[] files = directory.listFiles();
        StringBuilder directoryListing = new StringBuilder();
    
        if (files != null) {
            for (File file : files) {
                if (file.isFile()) {
                    directoryListing.append(file.getName()).append("\0");
                }
            }
        }
    
        // Convert the directory listing to bytes
        byte[] directoryBytes = directoryListing.toString().getBytes();
        int maxPacketSize = 512;
    
        // If the directory listing is larger than the maximum packet size, send in chunks
        if (directoryBytes.length > maxPacketSize) {
            // Calculate the number of chunks needed
            int numChunks = (int) Math.ceil((double) directoryBytes.length / maxPacketSize);
    
            for (int chunkNumber = 0; chunkNumber < numChunks; chunkNumber++) {
                // Calculate the offset and length for the current chunk
                int startIndex = chunkNumber * maxPacketSize;
                int length = Math.min(maxPacketSize, directoryBytes.length - startIndex);
                
                // Extract the current chunk
                byte[] chunk = Arrays.copyOfRange(directoryBytes, startIndex, startIndex + length);
    
                // Create a DATA packet for DIRQ with the current chunk as payload
                byte[] dataPacket = createDataPacket((short) (chunkNumber + 1), length, chunk);
                
                // Send the DATA packet to the client
                connections.send(connectionId, dataPacket);
            }
        } 
        else {
            // If the directory listing fits in a single packet, send as a single DATA packet
            byte[] dataPacket = createDataPacket((short) 1, 1, directoryBytes);
            connections.send(connectionId, dataPacket);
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

  
    public short byteToShort (byte[] message) {
        return (short) ((message[0] << 8) | (message[1] & 0xFF));
    }

    @Override
    public boolean shouldTerminate() {
        holder.ids_login.remove(connectionId);
        this.connections.disconnect(connectionId);
        shouldTerminate = true;
        return shouldTerminate;
    } 
}
