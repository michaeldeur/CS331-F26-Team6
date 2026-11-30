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

    public double verify(double[] facePoints) {
        double acceptedTolerance = 0.55;
        double distance = (facePoints == null || facePoints.length != 128) ? -1 : distance(facePoints);
        return (distance < 0 || distance > acceptedTolerance) ? -1 : distance;
    }

    private double distance(double[] liveFacePoints) {
        String user = userStorage.getCurrentUser();
        String stored = (user == null) ? null
                : userStorage.findField("SELECT face FROM users WHERE username = ?", user, "face");
        if (stored == null || stored.trim().isEmpty()) {
            return -1;
        }
        String[] storedFacePoints = stored.trim().split(",");
        if (storedFacePoints.length != 128) {
            return -1;
        }
        double sum = 0;
        for (int i = 0; i < 128; i++) {
            double diff = Double.parseDouble(storedFacePoints[i].trim()) - liveFacePoints[i];
            sum += diff * diff;
        }
        return Math.sqrt(sum);
    }
}