import java.sql.DriverManager;

/** Local development bootstrap; credentials come only from environment, never command-line arguments. */
public class CreateLocalDatabase {
    public static void main(String[] args) throws Exception {
        try (var connection=DriverManager.getConnection("jdbc:postgresql://127.0.0.1:54329/postgres",System.getenv("DB_USERNAME"),System.getenv("DB_PASSWORD"));
             var statement=connection.createStatement()) {
            boolean exists;
            try(var rows=statement.executeQuery("SELECT 1 FROM pg_database WHERE datname='qltbyt'")) { exists=rows.next(); }
            if(!exists) statement.executeUpdate("CREATE DATABASE qltbyt");
        }
        System.out.println("Local database qltbyt is available.");
    }
}
