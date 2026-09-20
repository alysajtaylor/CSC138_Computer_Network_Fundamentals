package TutorialClients;
import java.io.OutputStream;
import java.io.BufferedInputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

public class WhoIsClient {
    private static final int MAX_LINE = 8192;
    public static void main(String[] args) throws Exception {
        try(var socket = new Socket("127.0.0.1", 21043);
        OutputStream out = socket.getOutputStream();
        var input = new BufferedInputStream(socket.getInputStream());) {
            socket.setSoTimeout(3000);
            // send query
            out.write("alice\r\n".getBytes(java.nio.charset.StandardCharsets.US_ASCII));
            out.flush();
            
            // print WhoIs response looking for CRLF
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[1024];
            int bytesRead;
            while ((bytesRead = input.read(chunk)) != -1) {
                buffer.write(chunk, 0, bytesRead);
                    if (buffer.size() > MAX_LINE) {
                        throw new IOException("WHOIS response too large");
                    }
            }
            String response = buffer.toString(StandardCharsets.US_ASCII);
            System.out.print(response);
            socket.close();
        }
    }
}
