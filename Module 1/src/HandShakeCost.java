import java.net.Socket;

public class HandShakeCost {
    public static void main(String[] args) throws Exception {
        String host = "example.com"; int port = 80;

        long t1 = System.nanoTime();
        Socket reused = new Socket(host, port);   // handshake happens HERE
        long t2 = System.nanoTime();
        System.out.printf("Handshake cost: %.1f ms%n", (t2 - t1) / 1e6);

        long t3 = System.nanoTime();
        reused.getOutputStream().write("HEAD / HTTP/1.0\r\n\r\n".getBytes());
        reused.getInputStream().read();           // reusing open socket
        long t4 = System.nanoTime();
        System.out.printf("Request on open socket: %.1f ms%n", (t4 - t3) / 1e6);

        reused.close();
    }
}