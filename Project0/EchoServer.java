import java.io.*;
import java.net.*;

public class EchoServer {
    private static final int DEFAULT_PORT = 8080;

    public static void main(String[] args) {
                // 1. Use DEFAULT_PORT, or parse args[0] when it is present.
        int port = /* TODO */;

        // 2. Open the listening socket. It stays open for the server's lifetime.
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Server listening on port " + port + "...");

            // 3. Repeatedly accept clients. This project is single-threaded.
            while (true) {
                try (Socket socket = serverSocket.accept()) {
                    System.out.println("Connection established from "
                            + socket.getInetAddress().getHostAddress()
                            + ":" + socket.getPort());

                    // 4. Wrap this connected socket's streams.
                    BufferedReader in = /* TODO */;
                    PrintWriter out = /* TODO */;

                    // 5. Read until "exit" or end-of-stream (null).
                    String message;
                    while ((message = in.readLine()) != null) {
                        System.out.println("Received: \"" + message + "\"");
                        if (/* message is exit, ignoring case */) {
                            break;
                        }
                        // 6. Reply with the required prefix.
                        /* TODO: println [ECHO] response */
                    }
                } catch (IOException e) {
                    // One failed client should not stop the listening server.
                    System.err.println("Client connection error: " + e.getMessage());
                }
                System.out.println("Connection closed.");
            }
        } catch (IOException e) {
            System.err.println("Server error: " + e.getMessage());
        }
    }
}