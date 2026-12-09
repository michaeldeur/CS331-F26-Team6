/**
 * Author: Michael Deur & Jeffery Hanson
 * Date: Fri Nov 19 01:32:12 PM MDT 2026
 * Description: This class contains password authentication methods including actions
 * like register, login, reset password, hashing, and running SQL scripts. The class
 * also creates a table named users if one does not exist.
 */
package backend;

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

    /** This constructor creates an SQL table of users if one doesn't already exist and
     * establishes a connection to the database. The table contains six columns including
     * a username, salt, password hash, answer to q1, answer q2, and face points.
     */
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

    /** This method takes in Strings for a username, password, and two security question answers
     * so that the user can complete the first factor for registering an account. A unique salt
     * is created and the user is then added to the database if all the checks pass.
     *
     * @param username - String containing a username.
     * @param password - String containing a password.
     * @param answer1 - String containing the answer to security question one.
     * @param answer2 - String containing the answer to security question two.
     * @return boolean containing whether the registration was successful or not.
     */
    public boolean register(String username, String password,
                            String answer1, String answer2) {
        String cleanedUser = cleanUser(username);
        String cleanedAnswer1 = cleanAnswer(answer1);
        String cleanedAnswer2 = cleanAnswer(answer2);
        if (cleanedUser.isEmpty() || !"OK".equals(checkPassword(password))
                || cleanedAnswer1.isEmpty() || cleanedAnswer2.isEmpty()
                || findField("SELECT username FROM users " +
                "WHERE username = ?", cleanedUser, "username") != null) {
            return false;
        }
        String salt = UUID.randomUUID().toString();
        runUpdate("INSERT INTO users(username, salt, hash, q1, q2, face) " +
                        "VALUES(?, ?, ?, ?, ?, NULL)",
                new String[]{cleanedUser, salt, hashPassword(salt + password),
                        cleanedAnswer1, cleanedAnswer2});
        currentUser = cleanedUser;
        return true;
    }

    /** This method takes in Strings for a username and password so that the user can complete
     * the first factor for logging in. The username is used to find the salt and hash so the
     * user's password can be compared to the stored hash.
     *
     * @param username - String containing a username.
     * @param password - String containing a password.
     * @return boolean containing whether the login was successful or not.
     */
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

    /** This method takes Strings of a username, two security question answers, and a new password.
     * If the requirements are met, the new password gets salted, hashed, and added to the database
     * for the given username.
     *
     * @param username - String containing a username.
     * @param answer1 - String containing the answer to security question one.
     * @param answer2 - String containing the answer to security question two.
     * @param newPassword - String containing a new password.
     * @return boolean containing whether the password reset was successful or not.
     */
    public boolean resetPassword(String username, String answer1, String answer2, String newPassword) {
        String cleanedUser = cleanUser(username);
        String cleanedAnswer1 = cleanAnswer(answer1);
        String cleanedAnswer2 = cleanAnswer(answer2);
        String stored1 = findField("SELECT q1 FROM users WHERE username = ?", cleanedUser, "q1");
        String stored2 = findField("SELECT q2 FROM users WHERE username = ?", cleanedUser, "q2");
        if (cleanedUser.isEmpty() || !"OK".equals(checkPassword(newPassword))
                || stored1 == null || stored2 == null
                || !stored1.equals(cleanedAnswer1) || !stored2.equals(cleanedAnswer2)) {
            return false;
        }
        String salt = UUID.randomUUID().toString();
        runUpdate("UPDATE users SET salt = ?, hash = ? WHERE username = ?",
                new String[]{salt, hashPassword(salt + newPassword), cleanedUser});
        return true;
    }

    /** This method takes in a username and checks if that user currently has a face stored
     * in the database.
     *
     * @param username - String containing a username.
     * @return boolean containing whether the user has a face store or not.
     */
    public boolean hasFace(String username) {
        String cleanedUser = cleanUser(username);
        String face = findField("SELECT face FROM users WHERE username = ?", cleanedUser, "face");
        return face != null && !face.trim().isEmpty();
    }

    /** This void method logs the user out of the application by setting the current user to null.
     *
     */
    public void logout() {
        currentUser = null;
    }

    /** This getter method returns the current user.
     *
     * @return String containing the current user.
     */
    public String getCurrentUser() {
        return currentUser;
    }

    /** This method takes in Strings containing SQL code, an SQL data value, and a column. It then
     * reads and returns the value that matches the given column for the row matching the provided
     * data.
     *
     * @param sqlScript - String containing an SQL script for selecting data from the database.
     * @param sqlData - String containing data to match what is in the database.
     * @param column - String containing the name of the column to retrieve the value from.
     * @return String containing the value at the matching column corresponding with the data.
     */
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

    /** This void method takes in a String containing SQL code to execute and a String array
     * containing the SQL data to put in the database. The PreparedStatement starts with the
     * sqlScript adds each of the data values to it and executes a database update.
     *
     * @param sqlScript - String containing an SQL script for updating the database.
     * @param sqlData - String[] containing the data to update the database with.
     */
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

    /** This private helper cleans users input by returning an empty string if null, but
     * a trimmed username so whitespace doesn't hinder the username.
     *
     * @param username - String containing the user's username input.
     * @return String containing the cleaned user's username.
     */
    private static String cleanUser(String username) {
        return (username == null) ? "" : username.trim();
    }

    /** This private helper cleans users input by returning an empty string if null, but
     * a trimmed cleaned answer so whitespace and capitalization doesn't hinder security answers.
     *
     * @param answer - String containing user's security answer input.
     * @return String containing the cleaned user's answer.
     */
    private static String cleanAnswer(String answer) {
        return (answer == null) ? "" : answer.trim().toLowerCase();
    }

    /** This private helper checks that the password is at least 8 characters long.
     *
     * @param password - String containing the password to validate.
     * @return String containing whether it's a valid password or not.
     */
    public String checkPassword(String password) {
        if (password == null || password.length() < 8) {
            return "Password must be at least 8 characters.";
        }
        return "OK";
    }

    /** This private helper hashes a given user's password into SHA-256 after it has been salted.
     *
     * @param salted - String containing the salt plus user's password.
     * @return String containing the user's password hash.
     */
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