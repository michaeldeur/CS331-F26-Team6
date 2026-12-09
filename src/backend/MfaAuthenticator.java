/**
 * Author: Michael Deur
 * Date: Thu Nov 19 09:29:42 AM MDT 2026
 * Description: This class is driver class for running the authenticator application. The
 * application runs on port:8080.
 */
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;

public class MfaAuthenticator {
    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/", new RequestHandler());
        server.start();
    }
}