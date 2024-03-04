package bgu.spl.net.impl.tftp;
import java.io.File;
import java.util.concurrent.ConcurrentHashMap;
import bgu.spl.net.api.BidiMessagingProtocol;
import bgu.spl.net.srv.Connections;

class holder{
    static ConcurrentHashMap<Integer,Boolean> ids_login = ConcurrentHashMap<>(); 
}

public class TftpProtocol implements BidiMessagingProtocol<byte[]>  {
    private boolean shouldTerminate;
    private int connectionId;
    private Connections<byte[]> connections;

    @Override
    public void start(int connectionId, Connections<byte[]> connections) {
        this.shouldTerminate = false;
        this.connectionId = connectionId;
        this.connections = connections;
        holder.ids_login.put(connectionId,true);
    }

    @Override
    public void process(byte[] message) {
        short opcode = byteToShort(message);
        if (opcode == 1) { //RRQ 
            String filename = extractFilename(message);
            File file = new File(filename);
            if (file.exists()) { //Error packet to listening thread
                
            }
            else{
                byte[] errorPacket = createErrorPacket("File not found: " + filename);
                connections.send(connectionId, errorPacket);
                shouldTerminate = true;
            }


2
        } else if (opcode == 2) { //WRQ
            
            // handleWRQ(message);
        } else if (opcode == 3) {//DATA

            //sendAck
            blockNumbersMap.put(connectionId, blockNumber);
            byte[] ackPacket = createAckPacket(blockNumber);
        2   connections.send(connectionId, ackPacket);
    }
            
        } else if (opcode == 4) { //ACK
           
        } else if (opcode == 5) { //ERROR
            ;
        } else if (opcode == 6) {
          
        }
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
