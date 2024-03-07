package bgu.spl.net.impl.tftp;
import java.io.ByteArrayOutputStream;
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
    private boolean loggedIn;
    int expectedBlockNumber ;
    short lastAckBlockNumber;
    private ByteArrayOutputStream fileBuffer;

    @Override
    public void start(int connectionId, Connections<byte[]> connections) {
        this.shouldTerminate = false;
        this.connectionId = connectionId;
        this.connections = connections;
        holder.ids_login.put (connectionId, false);
        this.pathToServerDirectory = "Flies" + File.separator;
        this.loggedIn = false;
        this.fileBuffer = new ByteArrayOutputStream();
    }

    @Override
    public void process(byte[] message) {
        short opcode = byteToShort(message);
        

        if (opcode == 1) { //RRQ 
            byte[] fileN = Arrays.copyOfRange(message ,2, message.length-1);
            String filename = new String(fileN, StandardCharsets.UTF_8);
            currentFile = new File(pathToServerDirectory +filename);
            if (currentFile.exists() && loggedIn) {  //server have the file 
                lastAckBlockNumber = 1;
                try {
                    sendFileUsingDataPackets(readFileToByteArray(currentFile));
                } catch (IOException e) {
                    e.printStackTrace();
                } 
            }
            else if(!currentFile.exists()){
                String msg = "File not found";
                byte[] errorPacket = createErrorPacket(opcode,msg);
                connections.send(connectionId, errorPacket);
            }
            else if(currentFile.exists()&& !loggedIn){
                String msg = "User not logged in";
                byte[] errorPacket = createErrorPacket(opcode,msg);
                connections.send(connectionId, errorPacket);
            }
        }
        else if (opcode == 2) { //WRQ
            byte[] fileN = Arrays.copyOfRange(message ,2, message.length-1);
            String filename = new String(fileN, StandardCharsets.UTF_8);
            currentFile = new File(pathToServerDirectory +filename);
            if (!currentFile.exists() && loggedIn) { //we create a file and next operation will be get data
                sendAckPacket((short) 0);
                expectedBlockNumber = 1;
            } 
            else if(currentFile.exists()) {
                String msg = "File already exists";
                byte[] errorPacket = createErrorPacket(opcode,msg);
                connections.send(connectionId, errorPacket);
            }
            else if(!loggedIn){
                String msg = "User not logged in";
                byte[] errorPacket = createErrorPacket(opcode,msg);
                connections.send(connectionId, errorPacket);
            }
             
        }
        else if (opcode == 3 ) { //DATA
            if (currentFile != null){
                short blockNumber = getBlockNumber(message);
                if (blockNumber == expectedBlockNumber)  {
                    byte[] data = extractData(message);
                    // Write the data to the buffer
                    try {
                        fileBuffer.write(data);
                    } catch (IOException e) {
                        e.printStackTrace();
                    }   
                    sendAckPacket(blockNumber);
                    boolean isLastPacket = data.length < 512;
                    if (isLastPacket) {
                        saveBufferToFile();
                    }
                    if (! isLastPacket) {
                        expectedBlockNumber++;
                    }  
                }
                else{
                    String msg = "Blocknumber unmatch expectedBlockNumber";
                    byte[] errorPacket = createErrorPacket(opcode, msg);
                    connections.send(connectionId, errorPacket);
                }
            }
        }
        else if (opcode == 4) { //ACK
            short blockNumber = getBlockNumber(message);
            if (blockNumber == lastAckBlockNumber-1) { //transfer sucess
                if(currentFile != null){
                try {
                    sendFileUsingDataPackets(readFileToByteArray(currentFile));
                } catch (IOException e) {
                    e.printStackTrace();
                }
                }
                else{
                    sendFileUsingDataPackets(fileBuffer.toByteArray());
                }
            }
             else { // Received an unexpected ACK block number
                String msg = "Unexpected ACK block number";
                byte[] errorPacket = createErrorPacket(opcode, msg);
                connections.send(connectionId, errorPacket);
            }
        }
        else if (opcode == 6) { //DIRQ
            // Create a File object representing the "Files" directory with the updated relative path
            File directory = new File(pathToServerDirectory);
            File[] files = directory.listFiles();
            if(directory.isDirectory() && files.length > 0 && loggedIn){
                sendDirectoryListing(files);
            }
            else if(!directory.isDirectory()|| !(files.length > 0)){
                String msg = "Directory is empty / does not exist";
                byte[] errorPacket = createErrorPacket(opcode,msg);
                connections.send(connectionId, errorPacket);
            }
            else if(!loggedIn){
                String msg = "User not logged in";
                byte[] errorPacket = createErrorPacket(opcode,msg);
                connections.send(connectionId, errorPacket);
            }    
        }
        
        else if (opcode == 7) { //LOGRQ
            byte[] userN = Arrays.copyOfRange(message ,2, message.length-1);
            String username = new String(userN, StandardCharsets.UTF_8);
            if (!holder.ids_login.get(connectionId)) {
                if (!holder.ids_name.containsValue(username)) { //username is valid
                    holder.ids_name.put(connectionId,username);
                    holder.ids_login.replace(connectionId, true);
                    byte [] ack = {0,4,0};
                    connections.send(connectionId, ack);
                    loggedIn = true;
                }
                else{ //not legal username
                    String msg = "username is already taken";
                    byte[] errorPacket = createErrorPacket(opcode, msg);
                    connections.send(connectionId, errorPacket);
                }
            }
            else { //already logged in
                String msg = "already logged in";
                byte[] errorPacket = createErrorPacket(opcode, msg);
                connections.send(connectionId, errorPacket);
            }
        }

        else if (opcode == 8){ //DELRQ
            byte[] fileN = Arrays.copyOfRange(message ,2, message.length-1);
            String filename = new String(fileN, StandardCharsets.UTF_8);
            File fileToDelete = new File(pathToServerDirectory, filename);

            if (fileToDelete.delete() && loggedIn) {
            // File deleted successfully, send ACK with block number 0
                broadcast(false, filename);
                sendAckPacket((short) 0);
            }
             else if(!fileToDelete.exists()) {
            // Failed to delete the file or file doesn't exist, send an ERROR packet
                String msg = "File not found";
                byte[] errorPacket = createErrorPacket(opcode,msg);
                connections.send(connectionId, errorPacket);
            }
            else if(!loggedIn){
                String msg = "User not logged in";
                byte[] errorPacket = createErrorPacket(opcode,msg);
                connections.send(connectionId, errorPacket);
            }
        }
        else if (opcode == 9){ //Bcast


        }
        else if (opcode == 10){ //DISC
            if (holder.ids_login.containsValue(connectionId) && loggedIn) { //client loged in
                sendAckPacket((short)0);
                shouldTerminate();
            }
            else{ //client is not logged in
                String msg = "User not logged in";
                byte[] errorPacket = createErrorPacket(opcode,msg);
                connections.send(connectionId, errorPacket);
            }
        }
    }
    private void saveBufferToFile() {
        try (FileOutputStream fileOutputStream = new FileOutputStream(currentFile, true)) {
            fileBuffer.writeTo(fileOutputStream);
            fileBuffer.reset(); // Clear the buffer after writing to the file
            broadcast(true, currentFile.getName());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private byte[] extractData(byte[] dataPacket) {
        int dataStartIndex = 6;
        int dataLength = ((dataPacket[2] & 0xFF) << 8) | (dataPacket[3] & 0xFF);        
        byte[] extractedData = new byte[dataLength];
        System.arraycopy(dataPacket, dataStartIndex, extractedData, 0, dataLength);
        return extractedData;
    }
    
    private byte[] createErrorPacket(short opcode, String error_msg) {
        short errorCode=0;
        if (opcode==6 | opcode==3) {
            errorCode = 0;
        }
        else if (opcode==1||opcode==8) {
            errorCode = 1;
        }
        else if (opcode==2) {
            errorCode = 5;
        }
        else if (opcode!=7 && !loggedIn) { 
            errorCode = 6;
        }
        else if (opcode==7) {
            errorCode = 7;
        } 
        // Append the zero byte to the error message
        error_msg += '\0';
        // Create the error packet
        byte[] errorPacket = new byte[6 + error_msg.length()];
        errorPacket[0] = 0;
        errorPacket[1] = 5;
        errorPacket[2] = (byte) ((errorCode >> 8) & 0xFF);
        errorPacket[3] = (byte) (errorCode & 0xFF);
        // Copy the error message to the packet
        System.arraycopy(error_msg.getBytes(StandardCharsets.UTF_8), 0, errorPacket, 4, error_msg.length());
        return errorPacket;
    }

    private void sendFileUsingDataPackets(byte[] data) {
        int offset = 512 * (lastAckBlockNumber - 1);
        int remainingBytes = data.length - offset;
    
        if (remainingBytes > 0) {
            byte[] buffer = new byte[Math.min(512, remainingBytes)];
            System.arraycopy(data, offset, buffer, 0, buffer.length);
    
            byte[] dataPacket = createDataPacket(lastAckBlockNumber, buffer.length, buffer);
            connections.send(connectionId, dataPacket);
            lastAckBlockNumber++;
        }
    }

    private void sendDirectoryListing(File[] directoryFiles) {
        StringBuilder directoryListing = new StringBuilder();
        if (directoryFiles != null) {
            for (File file : directoryFiles) {
                if (file.isFile() ){
                    directoryListing.append(file.getName()).append("\0");
                }
            }
        }
    
        // Write the directory listing to the existing buffer
        try {
            fileBuffer.write(directoryListing.toString().getBytes());
        } catch (IOException e) {
            e.printStackTrace();
            return;
        }
        currentFile = null;
        lastAckBlockNumber = 1;
        sendFileUsingDataPackets(fileBuffer.toByteArray());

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

    private byte[] readFileToByteArray(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file);
         ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[512]; 
            int bytesRead;
    
            while ((bytesRead = fis.read(buffer)) != -1) {
                bos.write(buffer, 0, bytesRead);
            }
    
            return bos.toByteArray();
        }
            catch (IOException e) {
                e.printStackTrace();  
                return new byte[0];    // Return an empty byte array or handle the error appropriately
            }
        }
    

    @Override
    public boolean shouldTerminate() {
        holder.ids_login.put(connectionId, false);
        this.connections.disconnect(connectionId);
        shouldTerminate = true;
        return shouldTerminate;
    } 

    //logged in
    public void broadcast(boolean isAdded, String fileName){
        byte[] bytes = new byte[2+1+fileName.length()+1];
        bytes[0] = 0;
        bytes[1] = 9;
        if(isAdded) bytes[2] = 1;
        else  bytes[2] = 0;
        System.arraycopy(fileName.getBytes(StandardCharsets.UTF_8), 0, bytes, 3, fileName.getBytes().length);
        bytes[bytes.length-1] = 0;
        for(Integer id: holder.ids_login.keySet()){
            if(holder.ids_login.get(id))
                connections.send( id,bytes);
        }
    
    }
}
