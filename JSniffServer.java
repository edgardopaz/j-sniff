import java.io.*;
import java.net.*;
import java.net.http.*;
import java.util.concurrent.*;


public class JSniffServer {
    private static final int PORT = 8080;

    // ANSI Color Codes
    private static final String RESET = "\u001B[0m";
    private static final String RED = "\u001B[31m";
    private static final String GREEN = "\u001B[32m";
    private static final String CYAN = "\u001B[36m";
    private static final String YELLOW = "\u001B[33m";
    
    public static void main(String[] args) {
        System.out.println(CYAN + "J-Sniff is starting on port " + PORT + RESET);
        
        // Create a virtual thread executor and bind to a local listening socket.
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor(); 
        ServerSocket serverSocket = new ServerSocket(PORT)) {

            while (true) {
                Socket clientSocket = serverSocket.accept();

                // Handle each incoming connection concurrently.
                executor.submit(() -> handleRequest(clientSocket));
            }
        } catch (IOException e) {
            System.err.println(RED + "Server error: " + e.getMessage() + RESET);
        }
    }

    private static void handleRequest(Socket clientSocket) {
        try {
            

            // Read the initial request line to determine the HTTP method and target.
            BufferedReader reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));

            String firstLine = reader.readLine();
            if (firstLine == null) {
                clientSocket.close();
                return;
            }

            System.out.println(CYAN + ">>> " + firstLine + RESET);

            String[] parts = firstLine.split(" ");
            String method = parts[0];
            String target = parts[1];

            // avoid sites we don't want to proxy

            if (target.contains("tiktok.com") || target.contains("youtube.com")) {
                System.out.println(YELLOW + "Blocked request to " + target + RESET);
                clientSocket.close();
                return;
            }

            // CONNECT means HTTPS tunneling; otherwise proxy a simple HTTP GET.
            if (method.equals("CONNECT")) {
                handleTunnel(clientSocket, target);
            } else {
                handleSimpleProxy(clientSocket, target);
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    
    private static void handleTunnel(Socket clientSocket, String target) {
        String[] parts = target.split(":");
        String host = parts[0];
        int port = Integer.parseInt(parts[1]);

        try {
            System.out.println(CYAN + "Tunneling to " + host + RESET);

            // Open a raw TCP connection to the target host:port.
            Socket serverSocket = new Socket(host, port);

            
            // Signal the client that the tunnel is ready.
            OutputStream clientOut = clientSocket.getOutputStream();
            clientOut.write("HTTP/1.1 200 Connection Established\r\n\r\n".getBytes());
            clientOut.flush();

            var executor = Executors.newVirtualThreadPerTaskExecutor();

            // Bi-directional byte piping keeps the tunnel open in both directions.
            executor.submit(() -> pipe(clientSocket, serverSocket));

            executor.submit(() -> pipe(serverSocket, clientSocket));

        } catch (IOException e) {
            System.err.println(RED + "Tunnel failed: " + e.getMessage() + RESET);
            try { clientSocket.close(); } catch (IOException ignored) {}
        }
    }

    
    private static void handleSimpleProxy(Socket clientSocket, String target) {
        try (clientSocket) { // Auto-close socket when done
            PrintWriter writer = new PrintWriter(clientSocket.getOutputStream(), true);

            if (!target.startsWith("http")) {
                // If the client did not send a full URL, we bail out.
                return; 
            }

            // Fetch the URL on behalf of the client using Java's HTTP client.
            var client = HttpClient.newHttpClient();
            var request = HttpRequest.newBuilder()
                    .uri(URI.create(target))
                    .GET()
                    .build();

            try {
                var response = client.send(request, HttpResponse.BodyHandlers.ofString());

                writer.println("HTTP/1.1 " + response.statusCode() + " OK");

                // Forward a minimal header and the response body.
                response.headers().firstValue("Content-Type")
                        .ifPresent(type -> writer.println("Content-Type: " + type));

                writer.println(); // Blank line
                writer.println(response.body());

                System.out.println(GREEN + "Fetched " + target + " (" + response.body().length() + " bytes)" + RESET);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    
    private static void pipe(Socket inSocket, Socket outSocket) {
        try (InputStream in = inSocket.getInputStream();
             OutputStream out = outSocket.getOutputStream()) {
            
            // Stream bytes until the source socket closes.
            byte[] buffer = new byte[8192];
            int len;
            while ((len = in.read(buffer)) != -1) {
                out.write(buffer, 0, len);
                out.flush();
            }
        } catch (IOException e) {
        }

        System.out.println(RESET + "Tunnel connection closed.");
    }
}
    // testing some dumb shit with github rn

    // private static void handleRequest(Socket clientSocket) {

    //     try (clientSocket) {
    //         PrintWriter writer = new PrintWriter(clientSocket.getOutputStream(), true);

    //         System.out.println("Caught a request from " + clientSocket.getRemoteSocketAddress());

    //         BufferedReader reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));

    //         String firstLine = reader.readLine();
    //         if (firstLine == null) {
    //             return;
    //         }
            
    //         System.out.println("Request line: :" + firstLine);

    //         String[] parts = firstLine.split(" ");
    //         String method = parts[0];
    //         String target = parts[1];
    //         // String version = parts[2];

    //         System.out.println("Method: " + method);
    //         System.out.println("Target: " + target);

    //         if (!target.startsWith("http")) {
    //             writer.println("HTTP/1.1 400 Bad Request");
    //             writer.println();
    //             writer.println("J-Sniff says: Please send a full URL.");
    //             return;
    //         }
            
    //         var client = java.net.http.HttpClient.newHttpClient();
            
    //         try {
    //             var request = java.net.http.HttpRequest.newBuilder()
    //                     .uri(java.net.URI.create(target))
    //                     .GET()
    //                     .build();

    //             System.out.println("Fetching: " + target);


    //             var response = client.send(request, java.net.http.HttpResponse.BodyHandlers.ofString());

    //             writer.println("HTTP/1.1 " + response.statusCode() + " OK");

    //             response.headers().firstValue("Content-Type")
    //                     .ifPresent(contentType -> writer.println("Content-Type: " + contentType));

    //             writer.println();
    //             writer.println(response.body());

    //             System.out.println("Forwarded " + response.body().length() + " bytes.");
    //         } catch (InterruptedException e) {
    //             Thread.currentThread().interrupt();
    //             System.err.println("Request interrupted: " + e.getMessage());
    //         }

    //         // String line;

    //         // while ((line = reader.readLine()) != null) {
    //         //     if (line.isEmpty()) {
    //         //         break;
    //         //     }
    //         //     System.out.println(line);
    //         // }


    //         // writer.println("HTTP/1.1 200 OK");
    //         // writer.println("Content-Tyep: text/html");
    //         // writer.println();

    //         // writer.println("<h1> J-Sniff caught the request! </h1>");
    //         // writer.println("<p> You have succesfully sniffed this HTTP request. </p>");
            
    //     } catch (IOException e) {
    //         e.printStackTrace();
    //     }
    // }
    
// }
