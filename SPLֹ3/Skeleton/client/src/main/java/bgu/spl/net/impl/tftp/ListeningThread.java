package bgu.spl.net.impl.tftp;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.concurrent.BlockingQueue;

public class ListeningThread implements Runnable {
    private InputStream in;
    private OutputStream out;
    private TftpClientProtocol protocol;
    private TftpEncDec encdec;
    BlockingQueue<Boolean> messages;

    public ListeningThread(InputStream in,OutputStream outListening, TftpClientProtocol protocol, TftpEncDec encdec, BlockingQueue<Boolean> messages) {
        this.in = in;
        this.out = outListening;
        this.protocol = protocol;
        this.encdec = encdec;
        this.messages = messages;
    }

    @Override
    public void run() {
        try {
            int read;
            while (!protocol.shouldTerminate() && (read = in.read()) >= 0) {
                byte[] result = encdec.decodeNextByte((byte) read);
                if (result != null) { 
                     byte[] packet = protocol.process(result);
                    if(packet != null){
                    out.write((byte[])packet);
                    out.flush();
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }finally {
            try {
                in.close();
                out.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        } 
    }
}