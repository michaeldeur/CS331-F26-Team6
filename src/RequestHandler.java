import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;

public class RequestHandler implements HttpHandler {
    private static final PasswordAuthentication authentication = new PasswordAuthentication();
    private static final FaceAuthentication faceAuthentication = new FaceAuthentication(authentication);

    public void handle(HttpExchange channel) throws IOException {
        if ("GET".equals(channel.getRequestMethod())) {
            sendFile(channel, channel.getRequestURI().getPath());
            return;
        }
        String body = new String(channel.getRequestBody().readAllBytes(), "UTF-8");
        String action = readField(body, "action");
        String username = readField(body, "username");
        String password = readField(body, "password");
        String q1 = readField(body, "q1");
        String q2 = readField(body, "q2");
        if (action == null) {
            send(channel, 200, "{\"ok\":false}");
            return;
        }
        switch (action) {
            case "register":
                send(channel, 200, "{\"ok\":" + authentication.register(username, password, q1, q2) + "}");
                break;
            case "login":
                send(channel, 200, "{\"ok\":" + authentication.login(username, password) + ",\"hasFace\":" + authentication.hasFace(username) + "}");
                break;
            case "reset":
                send(channel, 200, "{\"ok\":" + authentication.resetPassword(username, q1, q2, password) + "}");
                break;
            case "logout":
                authentication.logout();
                send(channel, 200, "{\"ok\":true}");
                break;
            case "enroll":
                boolean enrollOk = authentication.getCurrentUser() != null && faceAuthentication.enroll(readFace(body));
                send(channel, 200, "{\"ok\":" + enrollOk + "}");
                break;
            case "verify":
                double[] face = readFace(body);
                double dist = (face == null || authentication.getCurrentUser() == null) ? -1 : faceAuthentication.verify(face);
                send(channel, 200, "{\"distance\":" + dist + "}");
                break;
            default:
                send(channel, 200, "{\"ok\":false}");
                break;
        }
    }

    private static void sendFile(HttpExchange channel, String path) throws IOException {
        String name = "/".equals(path) ? "index.html" : path.substring(1);
        File file = new File("src", name);
        if (!file.exists()) {
            file = new File(name);
        }
        if (!file.exists()) {
            send(channel, 404, "{\"ok\":false}");
            return;
        }
        String type = name.endsWith(".css") ? "text/css; charset=utf-8"
                : name.endsWith(".js") ? "application/javascript; charset=utf-8"
                : "text/html; charset=utf-8";
        FileInputStream in = new FileInputStream(file);
        byte[] data = in.readAllBytes();
        in.close();
        sendRaw(channel, 200, type, data);
    }

    private static void send(HttpExchange channel, int statusCode, String json) throws IOException {
        sendRaw(channel, statusCode, "application/json; charset=utf-8", json.getBytes("UTF-8"));
    }

    private static void sendRaw(HttpExchange channel, int statusCode, String contentType, byte[] data) throws IOException {
        channel.getResponseHeaders().set("Content-Type", contentType);
        channel.sendResponseHeaders(statusCode, data.length);
        OutputStream out = channel.getResponseBody();
        out.write(data);
        out.close();
    }

    private static String readField(String json, String key) {
        int i = json.indexOf("\"" + key + "\"");
        int startValue = i < 0 ? -1 : json.indexOf('"', json.indexOf(':', i));
        int EndValue = startValue < 0 ? -1 : json.indexOf('"', startValue + 1);
        return (startValue < 0 || EndValue < 0) ? null : json.substring(startValue + 1, EndValue);
    }

    private static double[] readFace(String json) {
        int i = json.indexOf("\"facePoints\"");
        int startArray = i < 0 ? -1 : json.indexOf('[', json.indexOf(':', i));
        int endArray = startArray < 0 ? -1 : json.indexOf(']', startArray + 1);
        if (startArray < 0 || endArray < 0) {
            return null;
        }
        String[] facePointsStringArray = json.substring(startArray + 1, endArray).trim().split(",");
        double[] facePoints = new double[128];
        for (int k = 0; k < 128; k++) {
            facePoints[k] = Double.parseDouble(facePointsStringArray[k].trim());
        }
        return facePoints;
    }
}