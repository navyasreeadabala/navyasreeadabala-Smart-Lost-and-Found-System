import java.sql.*;
import java.util.ArrayList;
import java.util.Scanner;

// ---------- Interface (Unit 1) ----------
interface Matchable {
    int matchScore(Item other);
}

// ---------- Custom exceptions (Unit 2) ----------
class InvalidInputException extends Exception {
    public InvalidInputException(String message) {
        super(message);
    }
}

class ItemNotFoundException extends Exception {
    public ItemNotFoundException(String message) {
        super(message);
    }
}

// ---------- Database connection helper (JDBC) ----------
class DBHelper {
    static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/lost_found_db", "root", "YOUR_PASSWORD");
    }
}

// ---------- Abstract parent class (Unit 1) ----------
abstract class Item implements Matchable {
    private int id;
    private String name;
    private String category;
    private String description;
    private String location;
    private String date;
    private String mobile;
    private String proofPath;
    private boolean claimed;

    public Item(String name, String category, String description,
                String location, String date, String mobile, String proofPath)
            throws InvalidInputException {
        if (name == null || name.trim().isEmpty()) {
            throw new InvalidInputException("Item name cannot be empty.");
        }
        if (category == null || category.trim().isEmpty()) {
            throw new InvalidInputException("Category cannot be empty.");
        }
        if (location == null || location.trim().isEmpty()) {
            throw new InvalidInputException("Location cannot be empty.");
        }
        if (!isValidMobile(mobile)) {
            throw new InvalidInputException(
                    "Mobile number must be 10 digits and start with 6, 7, 8 or 9.");
        }
        this.id = 0; // real ID is given by the database
        this.name = name.trim();
        this.category = category.trim();
        this.description = description == null ? "" : description.trim();
        this.location = location.trim();
        this.date = date == null ? "" : date.trim();
        this.mobile = mobile.trim();
        this.proofPath = proofPath == null ? "" : proofPath.trim();
        this.claimed = false;
    }

    private static boolean isValidMobile(String number) {
        if (number == null) {
            return false;
        }
        number = number.trim();
        if (number.length() != 10) {
            return false;
        }
        char first = number.charAt(0);
        if (first < '6' || first > '9') {
            return false;
        }
        for (int i = 0; i < number.length(); i++) {
            char c = number.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    public abstract String getType();
    public abstract String getPersonName();

    public String getDetails() {
        String status = claimed ? "CLAIMED" : "OPEN";
        String proof = proofPath.isEmpty() ? "No photo attached" : proofPath;
        return "[" + id + "] " + getType() + " | " + name + " | " + category
                + " | " + location + " | " + date + " | " + status
                + "\n     Description: " + description
                + "\n     Mobile: " + mobile
                + "\n     Proof photo: " + proof;
    }

    public int matchScore(Item other) {
        int score = 0;
        if (this.category.equalsIgnoreCase(other.category)) {
            score += 40;
        }
        if (this.location.equalsIgnoreCase(other.location)) {
            score += 30;
        }
        if (this.name.equalsIgnoreCase(other.name)) {
            score += 20;
        }
        String[] words = this.description.toLowerCase().split(" ");
        String otherDesc = other.description.toLowerCase();
        for (int i = 0; i < words.length; i++) {
            if (words[i].length() > 3 && otherDesc.contains(words[i])) {
                score += 10;
                break;
            }
        }
        return score;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public String getLocation() { return location; }
    public String getDate() { return date; }
    public String getMobile() { return mobile; }
    public String getProofPath() { return proofPath; }
    public boolean isClaimed() { return claimed; }
    public void setClaimed(boolean claimed) { this.claimed = claimed; }
}

// ---------- Child classes (Unit 1 - inheritance) ----------
class LostItem extends Item {
    private String ownerName;

    public LostItem(String name, String category, String description,
                    String location, String date, String mobile,
                    String proofPath, String ownerName)
            throws InvalidInputException {
        super(name, category, description, location, date, mobile, proofPath);
        if (ownerName == null || ownerName.trim().isEmpty()) {
            throw new InvalidInputException("Owner name cannot be empty.");
        }
        this.ownerName = ownerName.trim();
    }

    @Override
    public String getType() {
        return "LOST ";
    }

    @Override
    public String getPersonName() {
        return ownerName;
    }

    @Override
    public String getDetails() {
        return super.getDetails() + "\n     Reported by owner: " + ownerName;
    }
}

class FoundItem extends Item {
    private String finderName;

    public FoundItem(String name, String category, String description,
                     String location, String date, String mobile,
                     String proofPath, String finderName)
            throws InvalidInputException {
        super(name, category, description, location, date, mobile, proofPath);
        if (finderName == null || finderName.trim().isEmpty()) {
            throw new InvalidInputException("Finder name cannot be empty.");
        }
        this.finderName = finderName.trim();
    }

    @Override
    public String getType() {
        return "FOUND";
    }

    @Override
    public String getPersonName() {
        return finderName;
    }

    @Override
    public String getDetails() {
        return super.getDetails() + "\n     Found by: " + finderName;
    }
}

// ---------- Shared data, synchronized (Unit 3) ----------
class ItemManager {
    private static final int THRESHOLD = 60;

    private ArrayList<Item> items = new ArrayList<Item>();
    private ArrayList<String> seenPairs = new ArrayList<String>();
    private ArrayList<String> allMatches = new ArrayList<String>();

    // Saves the item in MySQL, then keeps a copy in memory
    public synchronized void addItem(Item item) throws SQLException {
        String sql = "INSERT INTO items (type,name,category,description,location,"
                + "item_date,mobile,proof_path,person_name,claimed) "
                + "VALUES (?,?,?,?,?,?,?,?,?,false)";
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, item.getType().trim());
            ps.setString(2, item.getName());
            ps.setString(3, item.getCategory());
            ps.setString(4, item.getDescription());
            ps.setString(5, item.getLocation());
            ps.setString(6, item.getDate());
            ps.setString(7, item.getMobile());
            ps.setString(8, item.getProofPath());
            ps.setString(9, item.getPersonName());
            ps.executeUpdate();
            ResultSet rs = ps.getGeneratedKeys();
            if (rs.next()) {
                item.setId(rs.getInt(1));
            }
        }
        items.add(item);
    }

    // Loads all saved items from MySQL when the program starts
    public synchronized void loadFromDatabase() throws SQLException, InvalidInputException {
        try (Connection c = DBHelper.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM items")) {
            while (rs.next()) {
                Item it;
                if (rs.getString("type").equals("LOST")) {
                    it = new LostItem(rs.getString("name"), rs.getString("category"),
                            rs.getString("description"), rs.getString("location"),
                            rs.getString("item_date"), rs.getString("mobile"),
                            rs.getString("proof_path"), rs.getString("person_name"));
                } else {
                    it = new FoundItem(rs.getString("name"), rs.getString("category"),
                            rs.getString("description"), rs.getString("location"),
                            rs.getString("item_date"), rs.getString("mobile"),
                            rs.getString("proof_path"), rs.getString("person_name"));
                }
                it.setId(rs.getInt("id"));
                it.setClaimed(rs.getBoolean("claimed"));
                items.add(it);
            }
        }
    }

    public synchronized ArrayList<Item> getAllItems() {
        return new ArrayList<Item>(items);
    }

    public synchronized Item findById(int id) throws ItemNotFoundException {
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).getId() == id) {
                return items.get(i);
            }
        }
        throw new ItemNotFoundException("No item found with ID " + id);
    }

    public synchronized void claimItem(int id) throws ItemNotFoundException, SQLException {
        Item item = findById(id);
        if (item.isClaimed()) {
            throw new ItemNotFoundException("Item " + id + " is already claimed.");
        }
        try (Connection c = DBHelper.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE items SET claimed=true WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
        item.setClaimed(true);
    }

    public synchronized ArrayList<String> findNewMatches() {
        ArrayList<String> fresh = new ArrayList<String>();

        for (int i = 0; i < items.size(); i++) {
            Item lost = items.get(i);
            if (!(lost instanceof LostItem) || lost.isClaimed()) {
                continue;
            }
            for (int j = 0; j < items.size(); j++) {
                Item found = items.get(j);
                if (!(found instanceof FoundItem) || found.isClaimed()) {
                    continue;
                }
                int score = lost.matchScore(found);
                if (score >= THRESHOLD) {
                    String key = lost.getId() + "-" + found.getId();
                    if (!seenPairs.contains(key)) {
                        seenPairs.add(key);
                        String msg = "Lost item [" + lost.getId() + "] '" + lost.getName()
                                + "' may match Found item [" + found.getId() + "] '"
                                + found.getName() + "' (score: " + score + "%)"
                                + "\n     Contact finder on: " + found.getMobile();
                        fresh.add(msg);
                        allMatches.add(msg);
                    }
                }
            }
        }
        return fresh;
    }

    public synchronized ArrayList<String> getAllMatches() {
        return new ArrayList<String>(allMatches);
    }
}

// ---------- Background thread (Unit 3) ----------
class MatchingThread extends Thread {
    private ItemManager manager;

    public MatchingThread(ItemManager manager) {
        this.manager = manager;
    }

    @Override
    public void run() {
        while (!isInterrupted()) {
            ArrayList<String> fresh = manager.findNewMatches();
            for (int i = 0; i < fresh.size(); i++) {
                System.out.println("\n>>> POSSIBLE MATCH FOUND! " + fresh.get(i));
            }
            try {
                Thread.sleep(3000);
            } catch (InterruptedException e) {
                break;
            }
        }
    }
}

// ---------- Main program ----------
public class Main {
    static Scanner sc = new Scanner(System.in);
    static ItemManager manager = new ItemManager();

    public static void main(String[] args) {
        // Load old items saved in MySQL
        try {
            manager.loadFromDatabase();
            System.out.println("Loaded " + manager.getAllItems().size() + " saved item(s) from database.");
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        } catch (InvalidInputException e) {
            System.out.println("Bad data in database: " + e.getMessage());
        }

        MatchingThread matcher = new MatchingThread(manager);
        matcher.start();

        boolean running = true;
        while (running) {
            printMenu();
            try {
                int choice = readInt("Enter choice: ");
                switch (choice) {
                    case 1:
                        reportLost();
                        break;
                    case 2:
                        reportFound();
                        break;
                    case 3:
                        viewAll();
                        break;
                    case 4:
                        viewMatches();
                        break;
                    case 5:
                        claim();
                        break;
                    case 6:
                        running = false;
                        break;
                    default:
                        System.out.println("Please choose a number from 1 to 6.");
                }
            } catch (InvalidInputException e) {
                System.out.println("Invalid input: " + e.getMessage());
            } catch (ItemNotFoundException e) {
                System.out.println("Error: " + e.getMessage());
            } catch (SQLException e) {
                System.out.println("Database error: " + e.getMessage());
            } finally {
                System.out.println("----------------------------------");
            }
        }

        matcher.interrupt();
        try {
            matcher.join();
        } catch (InterruptedException e) {
            System.out.println("Interrupted while closing.");
        }
        System.out.println("Thank you for using Smart Lost & Found!");
    }

    static void printMenu() {
        System.out.println("\n===== SMART LOST & FOUND =====");
        System.out.println("1. Report Lost Item");
        System.out.println("2. Report Found Item");
        System.out.println("3. View All Items");
        System.out.println("4. View Matches");
        System.out.println("5. Claim Item");
        System.out.println("6. Exit");
    }

    static int readInt(String prompt) throws InvalidInputException {
        System.out.print(prompt);
        String text = sc.nextLine();
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new InvalidInputException("'" + text + "' is not a valid number.");
        }
    }

    static String readText(String prompt) {
        System.out.print(prompt);
        return sc.nextLine();
    }

    static void reportLost() throws InvalidInputException, SQLException {
        System.out.println("--- Report Lost Item ---");
        String name = readText("Item name: ");
        String category = readText("Category (phone/bag/wallet/keys...): ");
        String desc = readText("Description: ");
        String location = readText("Where was it lost: ");
        String date = readText("Date (dd-mm-yyyy): ");
        String mobile = readText("Your mobile number (10 digits): ");
        String proof = readText("Proof photo path (press Enter to skip): ");
        String owner = readText("Your name: ");

        Item item = new LostItem(name, category, desc, location, date, mobile, proof, owner);
        manager.addItem(item);
        System.out.println("Lost item reported and saved. ID = " + item.getId());
    }

    static void reportFound() throws InvalidInputException, SQLException {
        System.out.println("--- Report Found Item ---");
        String name = readText("Item name: ");
        String category = readText("Category (phone/bag/wallet/keys...): ");
        String desc = readText("Description: ");
        String location = readText("Where was it found: ");
        String date = readText("Date (dd-mm-yyyy): ");
        String mobile = readText("Your mobile number (10 digits): ");
        String proof = readText("Proof photo path (press Enter to skip): ");
        String finder = readText("Your name: ");

        Item item = new FoundItem(name, category, desc, location, date, mobile, proof, finder);
        manager.addItem(item);
        System.out.println("Found item reported and saved. ID = " + item.getId());
    }

    static void viewAll() {
        ArrayList<Item> list = manager.getAllItems();
        if (list.isEmpty()) {
            System.out.println("No items reported yet.");
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            System.out.println(list.get(i).getDetails());
        }
    }

    static void viewMatches() {
        ArrayList<String> matches = manager.getAllMatches();
        if (matches.isEmpty()) {
            System.out.println("No matches found yet.");
            return;
        }
        for (int i = 0; i < matches.size(); i++) {
            System.out.println((i + 1) + ". " + matches.get(i));
        }
    }

    static void claim() throws InvalidInputException, ItemNotFoundException, SQLException {
        int id = readInt("Enter item ID to mark as claimed: ");
        manager.claimItem(id);
        System.out.println("Item " + id + " marked as claimed.");
    }
}