import java.sql.*;

public class DatabaseSetup {
    public static void main(String[] args) {
        System.out.println("Starting database initialization...");
        try (Connection c = DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/", "root", "YOUR_PASSWORD");
             Statement st = c.createStatement()) {
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS lost_found_db");
            st.executeUpdate("USE lost_found_db");
            st.executeUpdate("CREATE TABLE IF NOT EXISTS items ("
                + "id INT AUTO_INCREMENT PRIMARY KEY,"
                + "type VARCHAR(5), name VARCHAR(100), category VARCHAR(50),"
                + "description VARCHAR(255), location VARCHAR(100),"
                + "item_date VARCHAR(20), mobile VARCHAR(10),"
                + "proof_path VARCHAR(255), person_name VARCHAR(100),"
                + "claimed BOOLEAN DEFAULT FALSE)");
            System.out.println("SUCCESS: Database setup complete.");
        } catch (SQLException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}