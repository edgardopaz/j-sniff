import java.io.*;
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

            while (true) {
                Socket clientSocket = serverSocket.accept();

                executor.submit(() -> handleRequest(clientSocket));
            }
        } catch (IOException e) {
            System.err.println("Server error: "+ e.getMessage());
        }
    }

    private static void handleRequest(Socket clientSocket) {
        try (clientSocket) {
            System.out.println("Caught a request from " + clientSocket.getRemoteSocketAddress());

            BufferedReader reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));

            String firstLine = reader.readLine();
            if (firstLine == null) {
                return;
            }
            
            System.out.println("Request line: :" + firstLine);

            String[] parts = firstLine.split(" ");
            String method = parts[0];
            String target = parts[1];
            String version = parts[2];

            System.out.println("Method: " + method);
            System.out.println("Target: " + target);

            String line;

            while ((line = reader.readLine()) != null) {
                if (line.isEmpty()) {
                    break;
                }
                System.out.println(line);
            }

            PrintWriter writer = new PrintWriter(clientSocket.getOutputStream(), true);

            writer.println("HTTP/1.1 200 OK");
            writer.println("Content-Tyep: text/html");
            writer.println();

            writer.println("<h1> J-Sniff caught the request! </h1>");
            writer.println("<p> You have succesfully sniffed this HTTP request. </p>");
            
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
    
}
