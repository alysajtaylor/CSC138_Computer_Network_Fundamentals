import java.io.*;
import java.net.*;

public class EchoServer {
    private static final int DEFAULT_PORT = 8080;

    public static void main(String[] args) {
        // 1. Use DEFAULT_PORT, or parse args[0] when it is present.
        int port;

        if(args.length == 0){
            port = DEFAULT_PORT;
        }
        else {
            try {
                port = Integer.parseInt(args[0]);
                if(port < 0 || port > 65535)
                    throw new NumberFormatException();
            }
            catch(NumberFormatException e) {
                System.out.println("Illegal port number: " + args[0]);
                return;
            }
        }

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
                    BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                    PrintWriter out = new PrintWriter(socket.getOutputStream());

                    // 5. Read until "exit" or end-of-stream (null).
                    String message;
                    while ((message = in.readLine()) != null) {
                        System.out.println("Received: \"" + message + "\"");
                        if (message.equalsIgnoreCase("exit")) {
                            break;
                        }
                        // 6. Reply with the required prefix.
                        out.println("[ECHO]: \"" + message + "\""); // message prefix or suffix could be done wrong
                        out.flush();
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