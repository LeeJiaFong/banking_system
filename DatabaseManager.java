import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseManager {
    private static final String URL = "jdbc:mysql://localhost:3306/bank_db";
    private static final String USER = "root";
    private static final String PASSWORD = System.getenv("MYSQL_PASSWORD"); // Fetch password from environment variable, command: export MYSQL_PASSWORD='your_password'.

    public static Connection getConnection() {
        if (PASSWORD == null) { // Check if the environment variable is set.
            System.err.println("CRITICAL ERROR: MYSQL_PASSWORD environment variable is not set.");
            return null;
        }
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return DriverManager.getConnection(URL, USER, PASSWORD);
        } catch (ClassNotFoundException | SQLException e) {
            e.printStackTrace();
            return null;
        }
    }
}