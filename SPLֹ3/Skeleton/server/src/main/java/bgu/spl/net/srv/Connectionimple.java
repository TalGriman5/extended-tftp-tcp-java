package bgu.spl.net.srv;
import java.util.concurrent.ConcurrentHashMap;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class Connectionimple<T> implements Connections<T> {
    private static Connectionimple instance = null;
    private ConcurrentHashMap<Integer, ConnectionHandler<T>> connectionsMap;
    private ConcurrentHashMap<Integer,Boolean> ids_login;
    //private ConcurrentHashMap<Integer,String> ids_name = new ConcurrentHashMap<>(); 
    private int id = 0;

    private Connectionimple(){
        connectionsMap = new ConcurrentHashMap<>();
        ids_login = new ConcurrentHashMap<>();
    }

    public static synchronized Connectionimple getInstance(){
        if(instance == null){
            instance = new Connectionimple<>();
        }
        return instance;
    }

    public synchronized int getId(){
        int temp = id;
        id++;
        return temp;
    }

    public boolean connect(int connectionId, ConnectionHandler<T> handler){
        connectionsMap.put(connectionId, handler);
        return true; //to check
    }

    public boolean send(int connectionId, T msg){
        ConnectionHandler<T> handler = connectionsMap.get(connectionId);
        if (handler != null) {
            handler.send(msg);
            return true;  // Message sent successfully
        }
        return false;  // Connection not found
    }

    public void disconnect(int connectionId){
        ConnectionHandler<T> handler = connectionsMap.remove(connectionId);
        if (handler != null) {
            try {
                handler.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
}
