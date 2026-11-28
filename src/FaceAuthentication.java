public class FaceAuthentication {
    private final PasswordAuthentication userStorage;

    public FaceAuthentication(PasswordAuthentication userStorage) {
        this.userStorage = userStorage;
    }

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
}