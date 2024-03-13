package bgu.spl.net.impl.tftp;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.Socket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class TftpClient {
    public static void main(String[] args) {

        if (args.length == 0) {
            args = new String[]{"localhost", "hello"};
        }

        if (args.length < 2) {
            System.out.println("you must supply two arguments: host, message");
            System.exit(1);
        }
        Thread keyboardThreadObj = null;
        Thread listeningThreadObj = null;
     
        try {
            Socket sock = new Socket(args[0], 7777);
            InputStream in =  sock.getInputStream(); 
            OutputStream outKeyboard = sock.getOutputStream();
            OutputStream outListening = sock.getOutputStream();
            // Initialize and start the threads
            TftpEncDec encDec = new TftpEncDec();
            TftpClientProtocol protocol = new TftpClientProtocol();
            BlockingQueue<Boolean> messages = new LinkedBlockingQueue<Boolean>();
            clientHolder.setShouldTerminate(false);
            KeyboardThread keyboardThread = new KeyboardThread(outKeyboard, protocol, encDec, messages);
            ListeningThread listeningThread = new ListeningThread(in, outListening, protocol, encDec, messages);

            // Start the threads
            keyboardThreadObj = new Thread(keyboardThread);
            listeningThreadObj = new Thread(listeningThread);
            
            keyboardThreadObj.start();
            listeningThreadObj.start();
            
            // Join the threads
            keyboardThreadObj.join();
            listeningThreadObj.join();

        } catch (IOException | InterruptedException ignored) {
            ignored.printStackTrace();
        }
           
    }
}
  


