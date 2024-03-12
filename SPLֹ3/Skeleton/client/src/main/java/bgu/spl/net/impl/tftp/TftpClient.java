package bgu.spl.net.impl.tftp;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class TftpClient {
    public static void main(String[] args) {
        System.out.println("implement me!");

        if (args.length == 0) {
            args = new String[]{"localhost", "hello"};
        }

        if (args.length < 2) {
            System.out.println("you must supply two arguments: host, message");
            System.exit(1);
        }
        
        //BufferedReader and BufferedWriter automatically using UTF-8 encoding
        try {
            Socket sock = new Socket(args[0], 7777);
            BufferedReader in = new BufferedReader(new InputStreamReader(sock.getInputStream()));
            BufferedWriter outKeyboard = new BufferedWriter(new OutputStreamWriter(sock.getOutputStream()));
            BufferedWriter outListening = new BufferedWriter(new OutputStreamWriter(sock.getOutputStream()));
            // Initialize and start the threads
            TftpEncDec encDec = new TftpEncDec();
            TftpClientProtocol protocol = new TftpClientProtocol();
            BlockingQueue<Boolean> messages = new LinkedBlockingQueue<Boolean>();
            KeyboardThread keyboardThread = new KeyboardThread(outKeyboard,protocol,encDec,messages);
            ListeningThread listeningThread = new ListeningThread(in,outListening,protocol,encDec,messages);

            // Start the threads
            new Thread(keyboardThread).start();
            new Thread(listeningThread).start();
            
        } catch (IOException ignored) {
            ignored.printStackTrace();
        }            
    }
}
//mvn exec:java -Dexec.mainClass="bgu.spl.net.impl.tftp.TftpClient" -Dexec.args="127.0.0.1 7777"

