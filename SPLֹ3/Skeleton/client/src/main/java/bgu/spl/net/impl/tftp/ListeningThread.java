package bgu.spl.net.impl.tftp;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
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
            while (!protocol.shouldTerminate()) {
                int nextByte = in.read();
                byte[] result = encdec.decodeNextByte((byte) nextByte);
                if (result != null) { 
                    byte[] packet = protocol.process(result);
                    out.write(new String(packet, StandardCharsets.UTF_8));
                    out.flush();
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        } 
    }
}