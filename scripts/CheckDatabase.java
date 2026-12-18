import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Read-only connection diagnostic. Never prints the password or connection URL. */
class CheckDatabase {
    public static void main(String[] args) {
        String url = System.getenv("DB_URL");
        String username = System.getenv("DB_USERNAME");
        String password = System.getenv("DB_PASSWORD");
        if (url == null || !url.matches("jdbc:mysql://[^/]+/student_portal_test(?:\\?.*)?")) {
            System.out.println("STOP: DB_URL must target student_portal_test.");
            System.exit(1);
        }
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            System.out.println("STOP: database username or password is missing in this terminal.");
            System.exit(1);
        }
        for (String key : new String[]{"SPRING_DATASOURCE_URL", "SPRING_DATASOURCE_USERNAME", "SPRING_DATASOURCE_PASSWORD", "SPRING_APPLICATION_JSON"}) {
            if (System.getenv(key) != null)
                System.out.println("NOTICE: " + key + " is set and may override Spring database settings. Value hidden.");
        }
        Properties properties = new Properties();
        properties.setProperty("user", username);
        properties.setProperty("password", password);
        properties.setProperty("connectTimeout", "10000");
        properties.setProperty("socketTimeout", "10000");
        DriverManager.setLoginTimeout(15);
        try (var connection = DriverManager.getConnection(url, properties);
             var statement = connection.createStatement();
             var rows = statement.executeQuery("SELECT DATABASE()")) {
            if (!rows.next() || !"student_portal_test".equals(rows.getString(1))) {
                System.out.println("STOP: connected to an unexpected database.");
                System.exit(1);
            }
            System.out.println("SUCCESS: direct Java connection to student_portal_test works.");
            System.out.println("The DB_* values work. Investigate Spring overrides before changing credentials.");
        } catch (SQLException error) {
            System.out.println("FAILED: SQL error " + error.getErrorCode() + ", SQLState " + error.getSQLState());
            if (error.getErrorCode() == 1045)
                System.out.println("TiDB rejected this terminal's host/username/password combination. Compare all three with the working Workbench connection.");
            else
                System.out.println("Connection failed before Spring started. Check database permissions, TLS and connectivity.");
            System.exit(1);
        }
    }
}
