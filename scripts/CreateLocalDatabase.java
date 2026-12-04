import java.sql.DriverManager;

/** Local development bootstrap; credentials come only from environment, never command-line arguments. */
public class CreateLocalDatabase {
    public static void main(String[] args) throws Exception {
        boolean presentation = "jdbc:postgresql://127.0.0.1:54329/qltbyt_hospital_demo".equals(System.getenv("DB_URL"));
        String database = presentation ? "qltbyt_hospital_demo" : "qltbyt";
        try (var connection=DriverManager.getConnection("jdbc:postgresql://127.0.0.1:54329/postgres",System.getenv("DB_USERNAME"),System.getenv("DB_PASSWORD"));
             var statement=connection.createStatement()) {
            boolean exists;
            try(var check=connection.prepareStatement("SELECT 1 FROM pg_database WHERE datname=?")) {
                check.setString(1,database);
                try(var rows=check.executeQuery()) { exists=rows.next(); }
            }
            if(!exists) statement.executeUpdate("CREATE DATABASE "+database);
        }
        System.out.println("Local database "+database+" is available.");
    }
}
