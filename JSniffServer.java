import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class JSniffServer {
    private static final int PORT = 8080;

    
    public static void main(String[] args) {
        System.out.println("J-Sniff is starting on port " + PORT);
        
        // create a virtual thread executor
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor(); 
        ServerSocket serverSocket = new ServerSocket(PORT)) {
    }
}

    private static void handleRequest(Socket clientSocket) {
        // Handle the client request here
    }
    
}