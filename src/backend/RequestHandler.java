/**
 * Author: Michael Deur & Jeffery Hanson
 * Date: Fri Nov 20 07:49:22 AM MDT 2026
 * Description: This class is a request handler that takes in HTTP requests, parses json, and
 * completes actions based on the individual requests.
 */
package backend;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;

public class RequestHandler implements HttpHandler {
    private static final PasswordAuthentication authentication = new PasswordAuthentication();
    private static final FaceAuthentication faceAuthentication = new FaceAuthentication(authentication);

    /** This method uses GET requests to send files and takes incoming HTTP requests.
     * Each item is read from the received json body, and then delegate what action is
     * completed based on requested action.
     *
     * @param channel - HttpExchange channel object.
     * @throws IOException - Exception for if there is a failure working with reading or sending information.
     */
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
                boolean regOk = authentication.register(username, password, q1, q2);
                if (regOk) {
                    send(channel, 200, "{\"ok\":true}");
                } else {
                    String msg = authentication.checkPassword(password);
                    if ("OK".equals(msg)) {
                        send(channel, 200, "{\"ok\":false}");
                    } else {
                        send(channel, 200, "{\"ok\":false,\"message\":\"" + msg + "\"}");
                    }
                }
                break;
            case "login":
                send(channel, 200, "{\"ok\":" + authentication.login(username, password) + ",\"hasFace\":" + authentication.hasFace(username) + "}");
                break;
            case "reset":
                boolean resetOk = authentication.resetPassword(username, q1, q2, password);
                if (resetOk) {
                    send(channel, 200, "{\"ok\":true}");
                } else {
                    String msg = authentication.checkPassword(password);
                    if ("OK".equals(msg)) {
                        send(channel, 200, "{\"ok\":false}");
                    } else {
                        send(channel, 200, "{\"ok\":false,\"message\":\"" + msg + "\"}");
                    }
                }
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

    /** This private void helper sends a file that matches the provided path over the given HttpExchange channel.
     *
     * @param channel - HttpExchange channel object.
     * @param path - String containing a file path.
     * @throws IOException - Exception for if there is a failure working with the FileInputStream.
     */
    private static void sendFile(HttpExchange channel, String path) throws IOException {
        String cleanPath = "/".equals(path) ? "index.html" : path.substring(1);
        if (!cleanPath.startsWith("frontend/") && !cleanPath.startsWith("models/")) {
            cleanPath = "frontend/" + cleanPath;
        }
        File file = new File("src", cleanPath);
        if (!file.exists()) {
            file = new File(cleanPath);
        }
        if (!file.exists()) {
            send(channel, 404, "{\"ok\":false}");
            return;
        }
        String type = cleanPath.endsWith(".css") ? "text/css; charset=utf-8"
                : cleanPath.endsWith(".js") ? "application/javascript; charset=utf-8"
                : "text/html; charset=utf-8";
        FileInputStream in = new FileInputStream(file);
        byte[] data = in.readAllBytes();
        in.close();
        sendRaw(channel, 200, type, data);
    }

    /** This private void helper sends an HTTP response containing a status code and json over
     * the given HttpExchange channel.
     *
     * @param channel - HttpExchange channel object.
     * @param statusCode - An int containing an HTTP status code.
     * @param json - String containing json text.
     * @throws IOException - Exception for if there is a failure working with the OutputStream.
     */
    private static void send(HttpExchange channel, int statusCode, String json) throws IOException {
        sendRaw(channel, statusCode, "application/json; charset=utf-8", json.getBytes("UTF-8"));
    }

    /** This private void helper sends an HTTP response containing a status code, type, and data
     * over the given HttpExchange channel
     *
     * @param channel - HttpExchange channel object.
     * @param statusCode - An int containing an HTTP status code.
     * @param contentType - String containing the response header type.
     * @param data - A byte[] containing the body of data.
     * @throws IOException - Exception for if there is a failure working with the OutputStream.
     */
    private static void sendRaw(HttpExchange channel, int statusCode, String contentType, byte[] data) throws IOException {
        channel.getResponseHeaders().set("Content-Type", contentType);
        channel.sendResponseHeaders(statusCode, data.length);
        OutputStream out = channel.getResponseBody();
        out.write(data);
        out.close();
    }

    /** This private helper finds a key and returns the String full String value between
     * the separators.
     *
     * @param json - String containing frontend json.
     * @param key - String containing distinguishing key.
     * @return String containing the value for a particular field.
     */
    private static String readField(String json, String key) {
        int i = json.indexOf("\"" + key + "\"");
        int startValue = i < 0 ? -1 : json.indexOf('"', json.indexOf(':', i));
        int EndValue = startValue < 0 ? -1 : json.indexOf('"', startValue + 1);
        return (startValue < 0 || EndValue < 0) ? null : json.substring(startValue + 1, EndValue);
    }

    /** This private helper reads in a String containing json from the AI facial
     * recognition component. The descriptor array with 128 points of the face
     * is then parsed from json into a double[] array and returned.
     *
     * @param json - String containing frontend json.
     * @return double[] containing 128 face points.
     */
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