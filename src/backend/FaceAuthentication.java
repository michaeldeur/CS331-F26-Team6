/**
 * Author: Michael Deur & Jeffery Hanson
 * Date: Sat Nov 21 08:14:43 PM MDT 2026
 * Description: This class is used to authenticate a face using the Euclidean distance formula on
 * an 128 point face measurement. The user is enrolled during registering and verified during
 * future logins.
 */
package backend;

public class FaceAuthentication {
    private final PasswordAuthentication userStorage;

    /** This constructor takes in the current instance of backend.PasswordAuthentication and sets
     * the corresponding property so it can be used in the rest of the class.
     *
     * @param userStorage - An instance of backend.PasswordAuthentication
     */
    public FaceAuthentication(PasswordAuthentication userStorage) {
        this.userStorage = userStorage;
    }

    /** This method enrolls a user's face in the database as a string if the user and descriptor
     * are not null and the descriptor has the required 128 points.
     *
     * @param facePoints - An array of type double containing the detected face as a series of points.
     * @return boolean indicating whether the face was added to the database or not.
     */
    public boolean enroll(double[] facePoints) {
        String user = userStorage.getCurrentUser();
        if (user == null || facePoints == null || facePoints.length != 128) {
            return false;
        }
        StringBuilder result = new StringBuilder();
        for (int i = 0; i < 128; i++) {
            result.append(i > 0 ? "," + facePoints[i] : facePoints[i]);
        }
        userStorage.runUpdate("UPDATE users SET face = ? WHERE username = ?", new String[]{result.toString(), user});
        return true;
    }

    /** This method verifies a user's face against the face already enrolled in the database by
     * comparing the distance between the points in the facePoints arrays. If the difference is
     * greater than 0.55, than the program will return the error code of -1. In order to reduce
     * false positives, lower the value for acceptedTolerance.
     *
     * @param facePoints - An array of type double containing the detected face as a series of points.
     * @return double containing the Euclidean distance or -1 if an error is encountered.
     */
    public double verify(double[] facePoints) {
        double acceptedTolerance = 0.55;
        double distance = (facePoints == null || facePoints.length != 128) ? -1 : distance(facePoints);
        return (distance < 0 || distance > acceptedTolerance) ? -1 : distance;
    }

    /** This private helper calculates the Euclidean distance between the storedFacePoints array, and
     * the collected liveFacePoints array. The stored points are retrieved from database and compared
     * with the live points. The Euclidean equation used is:
     * sqrt(The sum of i=0->127 foreach ith (storedFacePoint - liveFacePoint)^2)
     *
     * @param liveFacePoints - An array of type double containing the detected face as a series of points.
     * @return double containing the Euclidean distance or -1 if an error is encountered.
     */
    private double distance(double[] liveFacePoints) {
        String user = userStorage.getCurrentUser();
        String stored = (user == null) ? null
                : userStorage.findField("SELECT face FROM users " +
                "WHERE username = ?", user, "face");
        if (stored == null || stored.trim().isEmpty()) {
            return -1;
        }
        String[] storedFacePoints = stored.trim().split(",");
        if (storedFacePoints.length != 128) {
            return -1;
        }
        double sum = 0;
        for (int i = 0; i < 128; i++) {
            double diff =
                    Double.parseDouble(storedFacePoints[i].trim())
                            - liveFacePoints[i];
            sum += diff * diff;
        }
        return Math.sqrt(sum);
    }
}