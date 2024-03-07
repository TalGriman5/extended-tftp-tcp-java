package bgu.spl.net.impl.tftp;

public class sendThread implements Runnable {

    @Override
    public void run() {
        // TODO Auto-generated method stub
        throw new UnsupportedOperationException("Unimplemented method 'run'");
    }   
    public void encodeAndSendToServer(String msg){
        String[] msgs = msg.split(" "); //msg = "Hello world", msgs = {"Hello", "world"}
        if(msgs[0].equals("WRQ")){

        }
    }
}
