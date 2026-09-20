package TutorialClients;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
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
            var buffer = new ByteArrayOutputStream();
            int b;

            while(b = in.read() != -1) {
                if(b == '\r'){
                    if (b = in.read() == '\n'){
                        break;
                    }
                }
                buffer.write(b);
            }
            String reply = buffer.toString(StandardCharsets.US_ASCII);
        }
    }
}
