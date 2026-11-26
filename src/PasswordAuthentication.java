import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.UUID;

public class PasswordAuthentication {
    private Connection databaseConnection;
    private String currentUser;

    public PasswordAuthentication() {
        try {
            databaseConnection = DriverManager.getConnection("jdbc:sqlite:database.db");
            Statement statement = databaseConnection.createStatement();
            statement.execute("CREATE TABLE IF NOT EXISTS users ("
                    + "username TEXT PRIMARY KEY, salt TEXT NOT NULL, hash TEXT NOT NULL, "
                    + "q1 TEXT NOT NULL, q2 TEXT NOT NULL, face TEXT)");
            statement.close();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean register(String username, String password, String answer1, String answer2) {
        String cleanedUser = cleanUser(username);
        String cleanedAnswer1 = cleanAnswer(answer1);
        String cleanedAnswer2 = cleanAnswer(answer2);
        if (cleanedUser.isEmpty() || password == null || password.isEmpty() || cleanedAnswer1.isEmpty() || cleanedAnswer2.isEmpty()
                || findField("SELECT username FROM users WHERE username = ?", cleanedUser, "username") != null) {
            return false;
        }
        String salt = UUID.randomUUID().toString();
        runUpdate("INSERT INTO users(username, salt, hash, q1, q2, face) VALUES(?, ?, ?, ?, ?, NULL)",
                new String[]{cleanedUser, salt, hashPassword(salt + password), cleanedAnswer1, cleanedAnswer2});
        currentUser = cleanedUser;
        return true;
    }

    public boolean login(String username, String password) {
        String cleanedUser = cleanUser(username);
        String salt = findField("SELECT salt FROM users WHERE username = ?", cleanedUser, "salt");
        String hash = findField("SELECT hash FROM users WHERE username = ?", cleanedUser, "hash");
        if (salt == null || password == null || !hashPassword(salt + password).equals(hash)) {
            return false;
        }
        currentUser = cleanedUser;
        return true;
    }

    public boolean resetPassword(String username, String answer1, String answer2, String newPassword) {
        String cleanedUser = cleanUser(username);
        String cleanedAnswer1 = cleanAnswer(answer1);
        String cleanedAnswer2 = cleanAnswer(answer2);
        String stored1 = findField("SELECT q1 FROM users WHERE username = ?", cleanedUser, "q1");
        String stored2 = findField("SELECT q2 FROM users WHERE username = ?", cleanedUser, "q2");
        if (cleanedUser.isEmpty() || newPassword == null || newPassword.isEmpty()
                || stored1 == null || stored2 == null
                || !stored1.equals(cleanedAnswer1) || !stored2.equals(cleanedAnswer2)) {
            return false;
        }
        String salt = UUID.randomUUID().toString();
        runUpdate("UPDATE users SET salt = ?, hash = ? WHERE username = ?",
                new String[]{salt, hashPassword(salt + newPassword), cleanedUser});
        return true;
    }

    public boolean hasFace(String username) {
        String cleanedUser = cleanUser(username);
        String face = findField("SELECT face FROM users WHERE username = ?", cleanedUser, "face");
        return face != null && !face.trim().isEmpty();
    }

    public void logout() {
        currentUser = null;
    }

    public String getCurrentUser() {
        return currentUser;
    }

    public String findField(String sqlScript, String sqlData, String column) {
        try {
            PreparedStatement statement = databaseConnection.prepareStatement(sqlScript);
            statement.setString(1, sqlData);
            ResultSet result = statement.executeQuery();
            String value = result.next() ? result.getString(column) : null;
            result.close();
            statement.close();
            return value;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    public void runUpdate(String sqlScript, String[] sqlData) {
        try {
            PreparedStatement statement = databaseConnection.prepareStatement(sqlScript);
            for (int i = 0; i < sqlData.length; i++) {
                statement.setString(i + 1, sqlData[i]);
            }
            statement.executeUpdate();
            statement.close();
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String cleanUser(String username) {
        return (username == null) ? "" : username.trim();
    }

    private static String cleanAnswer(String answer) {
        return (answer == null) ? "" : answer.trim().toLowerCase();
    }

    private static String hashPassword(String salted) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(salted.getBytes("UTF-8"));
            StringBuilder hash = new StringBuilder();
            for (byte aByte : bytes) {
                hash.append(String.format("%02x", aByte));
            }
            return hash.toString();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}