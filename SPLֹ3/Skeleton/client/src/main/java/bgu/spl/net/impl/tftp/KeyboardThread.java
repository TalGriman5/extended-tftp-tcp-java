package bgu.spl.net.impl.tftp;

import java.io.BufferedReader;

public class KeyboardThread implements Runnable {

    @Override
    public void run() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'run'");
    }

    public void encodeAndSendToServer(String msg){
        String[] msgs = msg.split(" "); //msg = "Hello world", msgs = {"Hello", "world"}
        if(msgs[0].equals("LOGRQ")){
            
        }
        if(msgs[0].equals("DELRQ")){

        }
        if(msgs[0].equals("RRQ")){

        }
        if(msgs[0].equals("WRQ")){

        }
        if(msgs[0].equals("DIRQ")){

        }
        if(msgs[0].equals("DISC")){

        }
    }
}
    