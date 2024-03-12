package bgu.spl.net.impl.tftp;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;

public class ListeningThread implements Runnable {
    private BufferedReader in;
    private BufferedWriter out;
    private TftpClientProtocol protocol;
    private TftpEncDec encdec;
    BlockingQueue<Boolean> messages;

    public ListeningThread(BufferedReader in,BufferedWriter out, TftpClientProtocol protocol, TftpEncDec encdec, BlockingQueue<Boolean> messages) {
        this.in = in;
        this.out = out;
        this.protocol = protocol;
        this.encdec = encdec;
        this.messages = messages;
    }

    @Override
    public void run() {
        try {
            int read;
            while (!protocol.shouldTerminate()&& (read = in.read()) >= 0) {
                byte[] result = encdec.decodeNextByte((byte) read);
                if (result != null) { 
                    byte[] packet = protocol.process(result);
                    if(packet != null){
                    out.write(new String(packet, StandardCharsets.UTF_8));
                    out.flush();
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        } 
    }
}