import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.*;

// =============== MAIN FRAME (UI) ===============
public class HotelReservationUI extends JFrame {

    private HotelStorage storage;
    private HotelService service;
    private java.util.List<User> users;
    private User currentUser;

    private CardLayout cardLayout;
    private JPanel rootPanel;

    // For booking payment
    private Reservation lastCreatedReservation;

    public HotelReservationUI() {
        setTitle("Hotel Reservation System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 600);
        setLocationRelativeTo(null);

        storage = new HotelStorage("rooms.txt", "reservations.txt", "users.txt");

        // Load data
        java.util.List<Room> rooms = storage.loadRooms();
        if (rooms.isEmpty()) {
            rooms = HotelStorage.createDefaultRooms();
            storage.saveRooms(rooms);
        }

        java.util.List<Reservation> reservations = storage.loadReservations();

        users = storage.loadUsers();
        if (users.isEmpty()) {
            users = HotelStorage.createDefaultUsers();
            storage.saveUsers(users);
        }

        service = new HotelService(rooms, reservations, storage);

        cardLayout = new CardLayout();
        rootPanel = new JPanel(cardLayout);

        rootPanel.add(buildLoginPanel(), "LOGIN");
        // APP panel will be built AFTER login
        add(rootPanel);

        cardLayout.show(rootPanel, "LOGIN");
    }

    // ---------- LOGIN PANEL ----------
    private JPanel buildLoginPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(new EmptyBorder(20, 20, 20, 20));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("Hotel Reservation System - Login", SwingConstants.CENTER);
        title.setFont(new Font("Arial", Font.BOLD, 20));

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        panel.add(title, gbc);

        gbc.gridwidth = 1;

        JLabel userLabel = new JLabel("Username:");
        JTextField userField = new JTextField(15);

        JLabel passLabel = new JLabel("Password:");
        JPasswordField passField = new JPasswordField(15);

        JButton loginBtn = new JButton("Login");
        JLabel statusLabel = new JLabel(" ", SwingConstants.CENTER);

        gbc.gridy = 1; gbc.gridx = 0;
        panel.add(userLabel, gbc);
        gbc.gridx = 1;
        panel.add(userField, gbc);

        gbc.gridy = 2; gbc.gridx = 0;
        panel.add(passLabel, gbc);
        gbc.gridx = 1;
        panel.add(passField, gbc);

        gbc.gridy = 3; gbc.gridx = 0; gbc.gridwidth = 2;
        panel.add(loginBtn, gbc);

        gbc.gridy = 4;
        statusLabel.setForeground(Color.RED);
        panel.add(statusLabel, gbc);

        loginBtn.addActionListener((ActionEvent e) -> {
            String username = userField.getText().trim();
            String password = new String(passField.getPassword()).trim();

            User found = null;
            for (User u : users) {
                if (u.getUsername().equals(username) && u.getPassword().equals(password)) {
                    found = u;
                    break;
                }
            }

            if (found == null) {
                statusLabel.setText("Invalid username or password.");
            } else {
                currentUser = found;
                statusLabel.setText("Login successful!");
                buildAppPanel(); // build after knowing role
                cardLayout.show(rootPanel, "APP");
            }
        });

        return panel;
    }

    // ---------- MAIN APP (TABS) ----------
    private void buildAppPanel() {
        JPanel appPanel = new JPanel(new BorderLayout());

        JLabel welcome = new JLabel("Welcome, " + currentUser.getUsername() + " (" + currentUser.getRole() + ")", SwingConstants.CENTER);
        welcome.setBorder(new EmptyBorder(10, 10, 10, 10));
        welcome.setFont(new Font("Arial", Font.BOLD, 16));

        JTabbedPane tabs = new JTabbedPane();

        tabs.addTab("Search Rooms", buildSearchTab());
        tabs.addTab("Make Reservation", buildBookingTab());
        tabs.addTab("View / Cancel Reservation", buildViewCancelTab());

        if (currentUser.getRole() == Role.ADMIN) {
            tabs.addTab("All Reservations (Admin)", buildAllReservationsTab());
            tabs.addTab("Rooms Management (Admin)", buildRoomsTab());
            tabs.addTab("User Management (Admin)", buildUsersTab());
        }

        appPanel.add(welcome, BorderLayout.NORTH);
        appPanel.add(tabs, BorderLayout.CENTER);

        rootPanel.add(appPanel, "APP");
    }

    // ---------- TAB: SEARCH ROOMS ----------
    private JPanel buildSearchTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel form = new JPanel(new GridLayout(4, 2, 10, 10));

        JComboBox<RoomType> typeBox = new JComboBox<>(RoomType.values());
        JTextField checkInField = new JTextField("2025-01-01");
        JTextField checkOutField = new JTextField("2025-01-02");
        JButton searchBtn = new JButton("Search");

        form.add(new JLabel("Room Type:"));
        form.add(typeBox);
        form.add(new JLabel("Check-in (yyyy-MM-dd):"));
        form.add(checkInField);
        form.add(new JLabel("Check-out (yyyy-MM-dd):"));
        form.add(checkOutField);
        form.add(new JLabel(""));
        form.add(searchBtn);

        JTextArea resultArea = new JTextArea();
        resultArea.setEditable(false);
        JScrollPane scroll = new JScrollPane(resultArea);

        panel.add(form, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);

        searchBtn.addActionListener(e -> {
            try {
                RoomType type = (RoomType) typeBox.getSelectedItem();
                LocalDate in = LocalDate.parse(checkInField.getText().trim());
                LocalDate out = LocalDate.parse(checkOutField.getText().trim());

                java.util.List<Room> available = service.searchAvailableRooms(type, in, out);
                StringBuilder sb = new StringBuilder();
                if (available.isEmpty()) {
                    sb.append("No rooms available for the selected dates.\n");
                } else {
                    sb.append("Available rooms:\n");
                    for (Room r : available) {
                        sb.append(r.toString()).append("\n");
                    }
                }
                resultArea.setText(sb.toString());

            } catch (DateTimeParseException ex) {
                JOptionPane.showMessageDialog(panel, "Invalid date format. Use yyyy-MM-dd.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        return panel;
    }

    // ---------- TAB: MAKE RESERVATION ----------
    private JPanel buildBookingTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel form = new JPanel(new GridLayout(6, 2, 10, 10));

        JTextField customerField = new JTextField();
        if (currentUser.getRole() == Role.CUSTOMER) {
            customerField.setText(currentUser.getUsername());
            customerField.setEditable(false);
        }

        JComboBox<RoomType> typeBox = new JComboBox<>(RoomType.values());
        JTextField checkInField = new JTextField("2025-01-01");
        JTextField checkOutField = new JTextField("2025-01-02");
        JTextField roomNumberField = new JTextField();

        JButton createBtn = new JButton("Create Reservation");
        JButton payBtn = new JButton("Pay & Confirm Last Reservation");

        form.add(new JLabel("Customer Name:"));
        form.add(customerField);
        form.add(new JLabel("Room Type:"));
        form.add(typeBox);
        form.add(new JLabel("Check-in (yyyy-MM-dd):"));
        form.add(checkInField);
        form.add(new JLabel("Check-out (yyyy-MM-dd):"));
        form.add(checkOutField);
        form.add(new JLabel("Room Number:"));
        form.add(roomNumberField);
        form.add(createBtn);
        form.add(payBtn);

        JTextArea resultArea = new JTextArea();
        resultArea.setEditable(false);
        JScrollPane scroll = new JScrollPane(resultArea);

        panel.add(form, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);

        createBtn.addActionListener(e -> {
            try {
                String name = customerField.getText().trim();
                if (name.isEmpty()) {
                    JOptionPane.showMessageDialog(panel, "Customer name is required.", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                LocalDate in = LocalDate.parse(checkInField.getText().trim());
                LocalDate out = LocalDate.parse(checkOutField.getText().trim());
                int roomNum = Integer.parseInt(roomNumberField.getText().trim());

                Reservation res = service.createReservation(name, roomNum, in, out);
                if (res == null) {
                    resultArea.setText("Failed to create reservation. Room may not exist or not available.\n");
                } else {
                    lastCreatedReservation = res;
                    resultArea.setText("Reservation created (pending payment):\n" + res.toString());
                }

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(panel, "Invalid room number.", "Error", JOptionPane.ERROR_MESSAGE);
            } catch (DateTimeParseException ex) {
                JOptionPane.showMessageDialog(panel, "Invalid date format. Use yyyy-MM-dd.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        payBtn.addActionListener(e -> {
            if (lastCreatedReservation == null) {
                JOptionPane.showMessageDialog(panel, "No reservation selected to pay.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            if (lastCreatedReservation.isCancelled()) {
                JOptionPane.showMessageDialog(panel, "This reservation is cancelled.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            if (lastCreatedReservation.isPaid()) {
                JOptionPane.showMessageDialog(panel, "This reservation is already paid.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            // Simulate payment
            service.simulatePayment(lastCreatedReservation);
            resultArea.setText("Payment successful (simulated)\n\n" + lastCreatedReservation.toString());
        });

        return panel;
    }

    // ---------- TAB: VIEW / CANCEL RESERVATION ----------
    private JPanel buildViewCancelTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        JTextField idField = new JTextField(15);
        JButton viewBtn = new JButton("View");
        JButton cancelBtn = new JButton("Cancel Reservation");

        top.add(new JLabel("Reservation ID:"));
        top.add(idField);
        top.add(viewBtn);
        top.add(cancelBtn);

        JTextArea resultArea = new JTextArea();
        resultArea.setEditable(false);
        JScrollPane scroll = new JScrollPane(resultArea);

        panel.add(top, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);

        viewBtn.addActionListener(e -> {
            String id = idField.getText().trim();
            if (id.isEmpty()) {
                JOptionPane.showMessageDialog(panel, "Enter reservation ID.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            Reservation r = service.getReservationById(id);
            if (r == null) {
                resultArea.setText("Reservation not found.\n");
            } else {
                resultArea.setText(r.toString());
            }
        });

        cancelBtn.addActionListener(e -> {
            String id = idField.getText().trim();
            if (id.isEmpty()) {
                JOptionPane.showMessageDialog(panel, "Enter reservation ID.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            boolean success = service.cancelReservation(id);
            if (success) {
                resultArea.setText("Reservation cancelled successfully.\n");
            } else {
                resultArea.setText("Unable to cancel. Reservation may not exist or already cancelled.\n");
            }
        });

        return panel;
    }

    // ---------- TAB: ALL RESERVATIONS (ADMIN) ----------
    private JPanel buildAllReservationsTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JButton refreshBtn = new JButton("Refresh");
        JTextArea area = new JTextArea();
        area.setEditable(false);

        refreshBtn.addActionListener(e -> {
            StringBuilder sb = new StringBuilder();
            java.util.List<Reservation> all = service.getReservations();
            if (all.isEmpty()) {
                sb.append("No reservations found.\n");
            } else {
                for (Reservation r : all) {
                    sb.append(r.toString()).append("\n");
                }
            }
            area.setText(sb.toString());
        });

        panel.add(refreshBtn, BorderLayout.NORTH);
        panel.add(new JScrollPane(area), BorderLayout.CENTER);

        return panel;
    }

    // ---------- TAB: ROOMS MANAGEMENT (ADMIN) ----------
    private JPanel buildRoomsTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JTextArea roomsArea = new JTextArea();
        roomsArea.setEditable(false);
        JButton refreshBtn = new JButton("Refresh Rooms");

        JPanel top = new JPanel(new BorderLayout());
        top.add(refreshBtn, BorderLayout.WEST);

        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(roomsArea), BorderLayout.CENTER);

        JPanel addPanel = new JPanel(new GridLayout(4, 2, 10, 10));
        JTextField roomNumField = new JTextField();
        JComboBox<RoomType> typeBox = new JComboBox<>(RoomType.values());
        JTextField priceField = new JTextField();
        JButton addBtn = new JButton("Add Room");

        addPanel.add(new JLabel("Room Number:"));
        addPanel.add(roomNumField);
        addPanel.add(new JLabel("Type:"));
        addPanel.add(typeBox);
        addPanel.add(new JLabel("Price per Night:"));
        addPanel.add(priceField);
        addPanel.add(new JLabel(""));
        addPanel.add(addBtn);

        panel.add(addPanel, BorderLayout.SOUTH);

        refreshBtn.addActionListener(e -> {
            StringBuilder sb = new StringBuilder();
            java.util.List<Room> rooms = service.getRooms();
            if (rooms.isEmpty()) {
                sb.append("No rooms found.\n");
            } else {
                for (Room r : rooms) {
                    sb.append(r.toString()).append("\n");
                }
            }
            roomsArea.setText(sb.toString());
        });

        addBtn.addActionListener(e -> {
            try {
                int roomNum = Integer.parseInt(roomNumField.getText().trim());
                RoomType type = (RoomType) typeBox.getSelectedItem();
                double price = Double.parseDouble(priceField.getText().trim());

                boolean added = service.addRoom(new Room(roomNum, type, price));
                if (added) {
                    storage.saveRooms(service.getRooms());
                    JOptionPane.showMessageDialog(panel, "Room added successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                    roomNumField.setText("");
                    priceField.setText("");
                } else {
                    JOptionPane.showMessageDialog(panel, "Room number already exists.", "Error", JOptionPane.ERROR_MESSAGE);
                }

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(panel, "Invalid number or price.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        return panel;
    }

    // ---------- TAB: USER MANAGEMENT (ADMIN) ----------
    private JPanel buildUsersTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JTextArea usersArea = new JTextArea();
        usersArea.setEditable(false);

        JButton refreshBtn = new JButton("Refresh Users");
        refreshBtn.addActionListener(e -> {
            StringBuilder sb = new StringBuilder();
            if (users.isEmpty()) {
                sb.append("No users found.\n");
            } else {
                for (User u : users) {
                    sb.append(u.getUsername())
                      .append(" (").append(u.getRole()).append(")")
                      .append("\n");
                }
            }
            usersArea.setText(sb.toString());
        });

        panel.add(refreshBtn, BorderLayout.NORTH);
        panel.add(new JScrollPane(usersArea), BorderLayout.CENTER);

        JPanel addPanel = new JPanel(new GridLayout(4, 2, 10, 10));
        JTextField usernameField = new JTextField();
        JPasswordField passwordField = new JPasswordField();
        JComboBox<Role> roleBox = new JComboBox<>(Role.values());
        JButton addBtn = new JButton("Create User");

        addPanel.add(new JLabel("Username:"));
        addPanel.add(usernameField);
        addPanel.add(new JLabel("Password:"));
        addPanel.add(passwordField);
        addPanel.add(new JLabel("Role:"));
        addPanel.add(roleBox);
        addPanel.add(new JLabel(""));
        addPanel.add(addBtn);

        panel.add(addPanel, BorderLayout.SOUTH);

        addBtn.addActionListener(e -> {
            String username = usernameField.getText().trim();
            String password = new String(passwordField.getPassword()).trim();
            Role role = (Role) roleBox.getSelectedItem();

            if (username.isEmpty() || password.isEmpty()) {
                JOptionPane.showMessageDialog(panel, "Username and password are required.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            for (User u : users) {
                if (u.getUsername().equals(username)) {
                    JOptionPane.showMessageDialog(panel, "Username already exists.", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }

            User newUser = new User(username, password, role);
            users.add(newUser);
            storage.saveUsers(users);
            JOptionPane.showMessageDialog(panel, "User created successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            usernameField.setText("");
            passwordField.setText("");
        });

        return panel;
    }

    // ---------- MAIN ----------
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            HotelReservationUI ui = new HotelReservationUI();
            ui.setVisible(true);
        });
    }
}

// =============== ENUMS & MODELS ===============
enum RoomType {
    STANDARD,
    DELUXE,
    SUITE
}

enum Role {
    ADMIN,
    CUSTOMER
}

class Room {
    private int roomNumber;
    private RoomType type;
    private double pricePerNight;

    public Room(int roomNumber, RoomType type, double pricePerNight) {
        this.roomNumber = roomNumber;
        this.type = type;
        this.pricePerNight = pricePerNight;
    }

    public int getRoomNumber() {
        return roomNumber;
    }

    public RoomType getType() {
        return type;
    }

    public double getPricePerNight() {
        return pricePerNight;
    }

    public String toFileString() {
        return roomNumber + ";" + type.name() + ";" + pricePerNight;
    }

    public static Room fromFileString(String line) {
        String[] parts = line.split(";");
        if (parts.length != 3) return null;
        int number = Integer.parseInt(parts[0]);
        RoomType type = RoomType.valueOf(parts[1]);
        double price = Double.parseDouble(parts[2]);
        return new Room(number, type, price);
    }

    @Override
    public String toString() {
        return "Room " + roomNumber +
                " [" + type + "], Price per night = " + pricePerNight;
    }
}

class Reservation {
    private String id;
    private String customerName;
    private int roomNumber;
    private LocalDate checkIn;
    private LocalDate checkOut;
    private double totalAmount;
    private boolean paid;
    private boolean cancelled;

    public Reservation(String id, String customerName, int roomNumber,
                       LocalDate checkIn, LocalDate checkOut,
                       double totalAmount, boolean paid, boolean cancelled) {
        this.id = id;
        this.customerName = customerName;
        this.roomNumber = roomNumber;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.totalAmount = totalAmount;
        this.paid = paid;
        this.cancelled = cancelled;
    }

    public String getId() {
        return id;
    }

    public int getRoomNumber() {
        return roomNumber;
    }

    public LocalDate getCheckIn() {
        return checkIn;
    }

    public LocalDate getCheckOut() {
        return checkOut;
    }

    public boolean isPaid() {
        return paid;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public void setPaid(boolean paid) {
        this.paid = paid;
    }

    public void setCancelled(boolean cancelled) {
        this.cancelled = cancelled;
    }

    public String toFileString() {
        return id + ";" + customerName + ";" + roomNumber + ";" +
                checkIn.toString() + ";" + checkOut.toString() + ";" +
                totalAmount + ";" + paid + ";" + cancelled;
    }

    public static Reservation fromFileString(String line) {
        String[] parts = line.split(";");
        if (parts.length != 8) return null;

        String id = parts[0];
        String name = parts[1];
        int roomNumber = Integer.parseInt(parts[2]);
        LocalDate checkIn = LocalDate.parse(parts[3]);
        LocalDate checkOut = LocalDate.parse(parts[4]);
        double total = Double.parseDouble(parts[5]);
        boolean paid = Boolean.parseBoolean(parts[6]);
        boolean cancelled = Boolean.parseBoolean(parts[7]);

        return new Reservation(id, name, roomNumber, checkIn, checkOut, total, paid, cancelled);
    }

    @Override
    public String toString() {
        return "Reservation ID: " + id +
                "\nCustomer: " + customerName +
                "\nRoom: " + roomNumber +
                "\nCheck-in: " + checkIn +
                "\nCheck-out: " + checkOut +
                "\nTotal: " + totalAmount +
                "\nPaid: " + paid +
                "\nCancelled: " + cancelled +
                "\n------------------------";
    }
}

class User {
    private String username;
    private String password;
    private Role role;

    public User(String username, String password, Role role) {
        this.username = username;
        this.password = password;
        this.role = role;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }

    public Role getRole() {
        return role;
    }

    public String toFileString() {
        return username + ";" + password + ";" + role.name();
    }

    public static User fromFileString(String line) {
        String[] parts = line.split(";");
        if (parts.length != 3) return null;
        String username = parts[0];
        String password = parts[1];
        Role role = Role.valueOf(parts[2]);
        return new User(username, password, role);
    }
}

// =============== SERVICE LAYER ===============
class HotelService {
    private java.util.List<Room> rooms;
    private java.util.List<Reservation> reservations;
    private HotelStorage storage;

    public HotelService(java.util.List<Room> rooms, java.util.List<Reservation> reservations, HotelStorage storage) {
        this.rooms = rooms;
        this.reservations = reservations;
        this.storage = storage;
    }

    public java.util.List<Reservation> getReservations() {
        return reservations;
    }

    public java.util.List<Room> getRooms() {
        return rooms;
    }

    public java.util.List<Room> searchAvailableRooms(RoomType type, LocalDate checkIn, LocalDate checkOut) {
        java.util.List<Room> result = new ArrayList<>();
        for (Room r : rooms) {
            if (r.getType() == type && isRoomAvailable(r.getRoomNumber(), checkIn, checkOut)) {
                result.add(r);
            }
        }
        return result;
    }

    private boolean isRoomAvailable(int roomNumber, LocalDate checkIn, LocalDate checkOut) {
        for (Reservation res : reservations) {
            if (res.getRoomNumber() == roomNumber && !res.isCancelled()) {
                if (datesOverlap(checkIn, checkOut, res.getCheckIn(), res.getCheckOut())) {
                    return false;
                }
            }
        }
        return true;
    }

    private boolean datesOverlap(LocalDate start1, LocalDate end1,
                                 LocalDate start2, LocalDate end2) {
        return (start1.isBefore(end2) && start2.isBefore(end1));
    }

    private Room findRoom(int roomNumber) {
        for (Room r : rooms) {
            if (r.getRoomNumber() == roomNumber) {
                return r;
            }
        }
        return null;
    }

    public Reservation createReservation(String customerName, int roomNumber,
                                         LocalDate checkIn, LocalDate checkOut) {
        Room room = findRoom(roomNumber);
        if (room == null) {
            System.out.println("Room does not exist.");
            return null;
        }

        if (!isRoomAvailable(roomNumber, checkIn, checkOut)) {
            System.out.println("Room is not available for the selected dates.");
            return null;
        }

        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        if (nights <= 0) {
            nights = 1;
        }
        double total = nights * room.getPricePerNight();

        String id = UUID.randomUUID().toString().substring(0, 8);
        Reservation res = new Reservation(id, customerName, roomNumber,
                checkIn, checkOut, total, false, false);
        reservations.add(res);
        storage.saveReservations(reservations);

        return res;
    }

    public void simulatePayment(Reservation reservation) {
        reservation.setPaid(true);
        storage.saveReservations(reservations);
    }

    public Reservation getReservationById(String id) {
        for (Reservation r : reservations) {
            if (r.getId().equals(id)) {
                return r;
            }
        }
        return null;
    }

    public boolean cancelReservation(String id) {
        Reservation r = getReservationById(id);
        if (r == null || r.isCancelled()) {
            return false;
        }
        r.setCancelled(true);
        storage.saveReservations(reservations);
        return true;
    }

    public boolean addRoom(Room room) {
        for (Room r : rooms) {
            if (r.getRoomNumber() == room.getRoomNumber()) {
                return false;
            }
        }
        rooms.add(room);
        return true;
    }
}

// =============== STORAGE LAYER (FILE I/O) ===============
class HotelStorage {
    private String roomsFile;
    private String reservationsFile;
    private String usersFile;

    public HotelStorage(String roomsFile, String reservationsFile, String usersFile) {
        this.roomsFile = roomsFile;
        this.reservationsFile = reservationsFile;
        this.usersFile = usersFile;
    }

    public java.util.List<Room> loadRooms() {
        java.util.List<Room> rooms = new ArrayList<>();
        Path path = Paths.get(roomsFile);
        if (!Files.exists(path)) {
            return rooms;
        }

        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String line;
            while ((line = reader.readLine()) != null) {
                Room r = Room.fromFileString(line);
                if (r != null) {
                    rooms.add(r);
                }
            }
        } catch (IOException e) {
            System.out.println("Error loading rooms: " + e.getMessage());
        }

        return rooms;
    }

    public void saveRooms(java.util.List<Room> rooms) {
        Path path = Paths.get(roomsFile);
        try (BufferedWriter writer = Files.newBufferedWriter(path)) {
            for (Room r : rooms) {
                writer.write(r.toFileString());
                writer.newLine();
            }
        } catch (IOException e) {
            System.out.println("Error saving rooms: " + e.getMessage());
        }
    }

    public java.util.List<Reservation> loadReservations() {
        java.util.List<Reservation> reservations = new ArrayList<>();
        Path path = Paths.get(reservationsFile);
        if (!Files.exists(path)) {
            return reservations;
        }

        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String line;
            while ((line = reader.readLine()) != null) {
                Reservation r = Reservation.fromFileString(line);
                if (r != null) {
                    reservations.add(r);
                }
            }
        } catch (IOException e) {
            System.out.println("Error loading reservations: " + e.getMessage());
        }

        return reservations;
    }

    public void saveReservations(java.util.List<Reservation> reservations) {
        Path path = Paths.get(reservationsFile);
        try (BufferedWriter writer = Files.newBufferedWriter(path)) {
            for (Reservation r : reservations) {
                writer.write(r.toFileString());
                writer.newLine();
            }
        } catch (IOException e) {
            System.out.println("Error saving reservations: " + e.getMessage());
        }
    }

    public java.util.List<User> loadUsers() {
        java.util.List<User> users = new ArrayList<>();
        Path path = Paths.get(usersFile);
        if (!Files.exists(path)) {
            return users;
        }

        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String line;
            while ((line = reader.readLine()) != null) {
                User u = User.fromFileString(line);
                if (u != null) {
                    users.add(u);
                }
            }
        } catch (IOException e) {
            System.out.println("Error loading users: " + e.getMessage());
        }

        return users;
    }

    public void saveUsers(java.util.List<User> users) {
        Path path = Paths.get(usersFile);
        try (BufferedWriter writer = Files.newBufferedWriter(path)) {
            for (User u : users) {
                writer.write(u.toFileString());
                writer.newLine();
            }
        } catch (IOException e) {
            System.out.println("Error saving users: " + e.getMessage());
        }
    }

    public static java.util.List<Room> createDefaultRooms() {
        java.util.List<Room> rooms = new ArrayList<>();
        rooms.add(new Room(101, RoomType.STANDARD, 2000));
        rooms.add(new Room(102, RoomType.STANDARD, 2000));
        rooms.add(new Room(201, RoomType.DELUXE, 3500));
        rooms.add(new Room(202, RoomType.DELUXE, 3500));
        rooms.add(new Room(301, RoomType.SUITE, 5000));
        rooms.add(new Room(302, RoomType.SUITE, 5500));
        return rooms;
    }

    public static java.util.List<User> createDefaultUsers() {
        java.util.List<User> users = new ArrayList<>();
        users.add(new User("admin", "admin123", Role.ADMIN));
        users.add(new User("user", "user123", Role.CUSTOMER));
        return users;
    }
}
