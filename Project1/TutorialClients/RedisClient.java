package TutorialClients;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.net.ProtocolException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class RedisClient {
    public static void main(String[] args) throws Exception {
        try(var socket = new Socket("127.0.0.1", 21379);
            var out = new BufferedOutputStream(socket.getOutputStream());
            var in = new BufferedInputStream(socket.getInputStream());) {
            socket.setSoTimeout(3000);
            
            // send output
            String key = "test:myKey";
            String command = "*2\r\n" 
                + "$4\r\n"
                + "INCR\r\n"
                + "$" + key.length() + "\r\n"
                + key + "\r\n"; 
            
                out.write(command.getBytes(StandardCharsets.US_ASCII));
                out.flush();

            // parse server response
          int MAX_LINE = 100;
          var buffer = new ByteArrayOutputStream();

          while(buffer.size() <= MAX_LINE) {
            int b = in.read();
            if(b == -1) throw new EOFException("EOF inside line");
            
            if(b == '\r') {
                if(in.read() != '\n') {
                    throw new IOException("CR not followed by LF");
                }
                break;
            }
            buffer.write(b);
          }
          String reply = buffer.toString(StandardCharsets.US_ASCII);
          if(reply.startsWith(":")) {
            long value = Long.parseLong(reply.substring(1));
            System.out.println("Result: " + value);
          } else {
            throw new ProtocolException("Unexpected prefix: " + reply.substring(1));
          }
          socket.close();
        }
    }
}
