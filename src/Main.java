import java.io.*;
import java.util.*;

public class Main {
    public static void main(String[] args) {
        String path = "config.properties";
        Properties properties = new Properties();
        String url, user, pass;
        try(FileInputStream stream = new FileInputStream(path)) {
            properties.load(stream);
            url = properties.getProperty("db.url");
            user = properties.getProperty("db.user");
            pass = properties.getProperty("db.password");
        } catch (IOException e) {
            System.out.println("Couldn't read config: " + e.getMessage());
            return;
        }
        BankUI bank = new BankUI(url, user, pass);
        if(!bank.isReady) return;

        bank.run();
    }
}
