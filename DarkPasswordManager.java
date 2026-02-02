import javax.crypto.*;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.security.*;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

public class DarkPasswordManager extends JFrame {

    class RoundedTextField extends JTextField {
        private int arc = 20;

        public RoundedTextField(int size) {
            super(size);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            setForeground(Color.WHITE);
            setCaretColor(Color.WHITE);
        }

        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(60, 60, 60));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            super.paintComponent(g);
        }
    }

    class RoundedPasswordField extends JPasswordField {
        private int arc = 20;

        public RoundedPasswordField(int size) {
            super(size);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            setForeground(Color.WHITE);
            setCaretColor(Color.WHITE);
        }

        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(60, 60, 60));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            super.paintComponent(g);
        }
    }

    private JButton fancyButton(String text, Color bg) {
        JButton btn = new JButton(text) {
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                super.paintComponent(g);
            }
        };

        btn.setOpaque(false);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setForeground(Color.BLACK);
        btn.setFont(new Font("Consolas", Font.BOLD, 14));

        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setBackground(bg.brighter()); }
            public void mouseExited(MouseEvent e) { btn.setBackground(bg); }
        });

        btn.setBackground(bg);
        return btn;
    }

    private static final String ALGORITHM = "AES";
    private static final int ITERATIONS = 65536;
    private static final int KEY_LENGTH = 128;

    private SecretKey secretKey;

    private LinkedHashMap<String, String> passwordMap;

    private String currentUserFile;
    private CardLayout cardLayout;
    private JPanel mainPanel;

    private JPasswordField loginPasswordField;
    private JTextField siteField;
    private JPasswordField passwordField;

    private JPanel sitesPanel;
    private JScrollPane sitesScrollPane;

    public DarkPasswordManager() {

        setTitle("🖤 Dark Password Manager");
        setSize(1000, 550);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        cardLayout = new CardLayout();
        mainPanel = new JPanel(cardLayout);

        Color bg = new Color(25, 25, 25);
        Color neon = new Color(0, 255, 128);
        Color danger = new Color(255, 80, 80);

        // ---------------------------------------------------------
        // LOGIN Panel
        // ---------------------------------------------------------

        JPanel loginPanel = new JPanel(new GridBagLayout());
        loginPanel.setBackground(bg);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(15, 15, 15, 15);

        JLabel title = new JLabel("💻 Dark Password Manager");
        title.setFont(new Font("Consolas", Font.BOLD, 22));
        title.setForeground(neon);
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        loginPanel.add(title, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 1;
        JLabel lbl = new JLabel("Master Password:");
        lbl.setForeground(Color.WHITE);
        loginPanel.add(lbl, gbc);

        gbc.gridx = 1;
        loginPasswordField = new RoundedPasswordField(15);
        loginPanel.add(loginPasswordField, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        JButton loginButton = fancyButton("Login", neon);
        loginPanel.add(loginButton, gbc);

        // ---------------------------------------------------------
        // APP PANEL
        // ---------------------------------------------------------

        JPanel appPanel = new JPanel(new BorderLayout(20, 20));
        appPanel.setBackground(bg);

        JPanel addPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 15));
        addPanel.setBackground(new Color(35, 35, 35));
        addPanel.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(neon, 2),
                "Add New Password",
                0, 0, new Font("Consolas", Font.BOLD, 14), neon));

        JLabel siteLabel = new JLabel("Site:");
        siteLabel.setForeground(Color.WHITE);
        siteField = new RoundedTextField(12);

        JLabel passLabel = new JLabel("Password:");
        passLabel.setForeground(Color.WHITE);
        passwordField = new RoundedPasswordField(12);

        JButton addButton = fancyButton("➕ Add", neon);
        JButton logoutButton = fancyButton("Logout", danger);

        addPanel.add(siteLabel);
        addPanel.add(siteField);
        addPanel.add(passLabel);
        addPanel.add(passwordField);
        addPanel.add(addButton);
        addPanel.add(logoutButton);

        appPanel.add(addPanel, BorderLayout.NORTH);

        sitesPanel = new JPanel();
        sitesPanel.setLayout(new BoxLayout(sitesPanel, BoxLayout.Y_AXIS));
        sitesPanel.setBackground(bg);

        sitesScrollPane = new JScrollPane(sitesPanel);
        sitesScrollPane.getViewport().setBackground(bg);
        sitesScrollPane.setBorder(null);

        appPanel.add(sitesScrollPane, BorderLayout.CENTER);

        mainPanel.add(loginPanel, "login");
        mainPanel.add(appPanel, "app");
        add(mainPanel);

        loginButton.addActionListener(e -> login());
        addButton.addActionListener(e -> addPassword());
        logoutButton.addActionListener(e -> logout());
    }

    class RoundedSiteEntry extends JPanel {

        private String site;
        private String password;
        private JTextArea entryArea;
        private boolean show = false;

        public RoundedSiteEntry(String site, String password) {

            this.site = site;
            this.password = password;

            setOpaque(false);
            setLayout(new GridBagLayout());
            setPreferredSize(new Dimension(700, 70));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));

            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(5, 15, 5, 15);

            entryArea = new JTextArea();
            entryArea.setWrapStyleWord(true);
            entryArea.setLineWrap(true);
            entryArea.setEditable(false);
            entryArea.setOpaque(false);
            entryArea.setBackground(new Color(0, 0, 0, 0)); // Transparent
            entryArea.setForeground(new Color(0, 255, 128));
            entryArea.setFont(new Font("Consolas", Font.BOLD, 16));
            entryArea.setText(formatHidden());

            FontMetrics fm = getFontMetrics(entryArea.getFont());
            int charWidth = fm.charWidth('A');
            int fixedWidth = 80 * charWidth;
            int fixedHeight = fm.getHeight() * 2 + 10;
            entryArea.setPreferredSize(new Dimension(fixedWidth, fixedHeight));

            gbc.gridx = 0;
            gbc.weightx = 0.0;
            gbc.fill = GridBagConstraints.NONE;
            gbc.anchor = GridBagConstraints.WEST;
            add(entryArea, gbc);

            // TOGGLE BUTTON (middle)
            JButton toggleBtn = new JButton("👁");
            toggleBtn.setForeground(Color.WHITE);
            toggleBtn.setBackground(new Color(100, 100, 100));
            toggleBtn.setFocusPainted(false);
            toggleBtn.setBorderPainted(false);
            toggleBtn.addActionListener(e -> togglePassword());

            gbc.gridx = 1;
            gbc.weightx = 0.0;
            gbc.fill = GridBagConstraints.NONE;
            gbc.anchor = GridBagConstraints.CENTER;
            add(toggleBtn, gbc);

            // DELETE BUTTON (right)
            JButton deleteBtn = new JButton("✖");
            deleteBtn.setForeground(Color.WHITE);
            deleteBtn.setBackground(new Color(200, 60, 60));
            deleteBtn.setFocusPainted(false);
            deleteBtn.setBorderPainted(false);

            deleteBtn.addActionListener(e -> deletePassword(site));

            gbc.gridx = 2;
            gbc.weightx = 0.0;
            gbc.fill = GridBagConstraints.NONE;
            gbc.anchor = GridBagConstraints.EAST;
            add(deleteBtn, gbc);

            // Hover effect only
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) { setBackground(new Color(60, 60, 60)); repaint(); }
                public void mouseExited(MouseEvent e) { setBackground(new Color(45, 45, 45)); repaint(); }
            });

            setBackground(new Color(45, 45, 45));
        }

        private String formatHidden() {
            return String.format("%-40s%-40s", site, "*".repeat(password.length()));
        }

        private String formatShown() {
            return String.format("%-40s%-40s", site, password);
        }

        private void togglePassword() {
            show = !show;
            entryArea.setText(show ? formatShown() : formatHidden());
        }

        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getBackground());
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 22, 22);
        }
    }

    // ---------------------------------------------------------
    // DELETE PASSWORD FUNCTION
    // ---------------------------------------------------------

    private void deletePassword(String site) {
        passwordMap.remove(site);

        try { savePasswords(); } catch (Exception ignored) {}

        refreshSites();
    }

    private SecretKey deriveKey(String password) throws Exception {
        byte[] salt = "fixedsalt".getBytes();
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH);
        SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        return new SecretKeySpec(factory.generateSecret(spec).getEncoded(), ALGORITHM);
    }

    private String encrypt(String data) throws Exception {
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);
        return Base64.getEncoder().encodeToString(cipher.doFinal(data.getBytes()));
    }

    private String decrypt(String enc) throws Exception {
        Cipher cipher = Cipher.getInstance(ALGORITHM);
        cipher.init(Cipher.DECRYPT_MODE, secretKey);
        return new String(cipher.doFinal(Base64.getDecoder().decode(enc)));
    }

    private LinkedHashMap<String, String> loadPasswords() {
        LinkedHashMap<String, String> map = new LinkedHashMap<>();

        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(currentUserFile))) {
            @SuppressWarnings("unchecked")
            Map<String, String> encryptedMap = (Map<String, String>) ois.readObject();
            for (Map.Entry<String, String> e : encryptedMap.entrySet())
                map.put(e.getKey(), decrypt(e.getValue()));
        } catch (Exception ignored) {}

        return map;
    }

    private void savePasswords() throws Exception {
        LinkedHashMap<String, String> encryptedMap = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : passwordMap.entrySet())
            encryptedMap.put(e.getKey(), encrypt(e.getValue()));

        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(currentUserFile))) {
            oos.writeObject(encryptedMap);
        }
    }

    private void refreshSites() {
        sitesPanel.removeAll();

        // newest on top
        passwordMap.entrySet().stream()
                .sorted((a, b) -> -1)
                .forEach(entry -> {
                    sitesPanel.add(Box.createVerticalStrut(10));
                    sitesPanel.add(new RoundedSiteEntry(entry.getKey(), entry.getValue()));
                });

        sitesPanel.revalidate();
        sitesPanel.repaint();
    }

    private void login() {
        try {
            String password = new String(loginPasswordField.getPassword());
            if (password.isEmpty()) {
                JOptionPane.showMessageDialog(null, "Enter password!");
                return;
            }

            MessageDigest md = MessageDigest.getInstance("SHA-256");
            String hash = Base64.getEncoder().encodeToString(md.digest(password.getBytes()))
                    .replace("/", "_").replace("=", "");

            currentUserFile = "user_" + hash + ".dat";
            secretKey = deriveKey(password);

            passwordMap = loadPasswords();

            refreshSites();
            cardLayout.show(mainPanel, "app");

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null, "Login Error!");
        }
    }

    private void addPassword() {
        try {
            String site = siteField.getText().trim();
            String pwd = new String(passwordField.getPassword());

            if (site.isEmpty() || pwd.isEmpty()) {
                JOptionPane.showMessageDialog(null, "Fill both fields!");
                return;
            }

            if (passwordMap.containsKey(site)) {
                JOptionPane.showMessageDialog(null, "Site already exists!");
                return;
            }

            LinkedHashMap<String, String> newMap = new LinkedHashMap<>();
            newMap.put(site, pwd);
            newMap.putAll(passwordMap);
            passwordMap = newMap;

            savePasswords();
            refreshSites();

            siteField.setText("");
            passwordField.setText("");

        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null, "Error saving!");
        }
    }

    private void logout() {
        passwordMap = null;
        loginPasswordField.setText("");
        siteField.setText("");
        passwordField.setText("");
        sitesPanel.removeAll();
        cardLayout.show(mainPanel, "login");
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new DarkPasswordManager().setVisible(true));
    }
}
