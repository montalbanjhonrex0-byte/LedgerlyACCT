import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.*;

/** Log in and Sign up screens (moved out of LedgerlyAccounting). */
class AuthScreens {
    private final LedgerlyAccounting app;
    private static final Color NAVY = LedgerlyAccounting.NAVY;
    private static final Color GREEN = LedgerlyAccounting.GREEN;
    private static final Color CREAM = LedgerlyAccounting.CREAM;
    private static final Color INK = LedgerlyAccounting.INK;
    private static final Color MUTED = LedgerlyAccounting.MUTED;
    private static final Color LINE = LedgerlyAccounting.LINE;

    AuthScreens(LedgerlyAccounting app) { this.app = app; }

    void showLogin() {
        JPanel outer = new JPanel(new GridLayout(1, 2));
        outer.setBackground(CREAM);

        JPanel brand = new JPanel(new GridBagLayout());
        brand.setBackground(NAVY);
        brand.setBorder(new EmptyBorder(36, 44, 36, 44));

        JPanel brandContent = new JPanel();
        brandContent.setOpaque(false);
        brandContent.setLayout(new BoxLayout(brandContent, BoxLayout.Y_AXIS));

        JLabel logo = app.label("◆  Ledgerly", 36, true, Color.WHITE);
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel tagline = app.label("Professional Accounting Workspace", 15, false, new Color(210, 230, 220));
        tagline.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel desc = app.label("Manage journals, ledgers, and financial statements effortlessly with precision and clarity.", 13, false, new Color(185, 210, 198));
        desc.setAlignmentX(Component.LEFT_ALIGNMENT);

        brandContent.add(logo);
        brandContent.add(Box.createVerticalStrut(10));
        brandContent.add(tagline);
        brandContent.add(Box.createVerticalStrut(24));
        brandContent.add(desc);

        GridBagConstraints brandGbc = new GridBagConstraints();
        brandGbc.gridx = 0; brandGbc.gridy = 0; brandGbc.weightx = 1; brandGbc.weighty = 1;
        brandGbc.anchor = GridBagConstraints.WEST;
        brand.add(brandContent, brandGbc);

        JPanel right = new JPanel(new GridBagLayout());
        right.setBackground(CREAM);

        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(new CompoundBorder(new LineBorder(new Color(220, 226, 218), 1), new EmptyBorder(30, 36, 30, 36)));
        card.setPreferredSize(new Dimension(440, 430));

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0; c.weightx = 1; c.fill = GridBagConstraints.HORIZONTAL;

        JLabel welcome = app.label("Welcome Back", 26, true, INK);
        welcome.setHorizontalAlignment(SwingConstants.CENTER);
        c.gridy = 0; c.insets = new Insets(0, 0, 6, 0);
        card.add(welcome, c);

        JLabel subtitle = app.label("Log in to access your financial workbooks.", 12, false, MUTED);
        subtitle.setHorizontalAlignment(SwingConstants.CENTER);
        c.gridy = 1; c.insets = new Insets(0, 0, 24, 0);
        card.add(subtitle, c);

        JTextField email = app.field();
        JPasswordField pass = app.passwordField();

        c.gridy = 2; c.insets = new Insets(0, 0, 4, 0);
        card.add(app.label("Email address", 11, true, INK), c);
        c.gridy = 3; c.insets = new Insets(0, 0, 14, 0);
        card.add(email, c);

        c.gridy = 4; c.insets = new Insets(0, 0, 4, 0);
        card.add(app.label("Password", 11, true, INK), c);

        JPanel passwordRow = new JPanel(new BorderLayout(8, 0));
        passwordRow.setBackground(Color.WHITE);
        passwordRow.add(pass, BorderLayout.CENTER);

        JToggleButton showPassword = new JToggleButton("Show");
        showPassword.setFont(new Font("Arial", Font.BOLD, 11));
        showPassword.setForeground(GREEN);
        showPassword.setBackground(Color.WHITE);
        showPassword.setFocusPainted(false);
        showPassword.setCursor(new Cursor(Cursor.HAND_CURSOR));
        showPassword.setBorder(new CompoundBorder(new LineBorder(LINE), new EmptyBorder(8, 11, 8, 11)));
        final char defaultEcho = pass.getEchoChar();
        showPassword.addActionListener(e -> {
            pass.setEchoChar(showPassword.isSelected() ? (char) 0 : defaultEcho);
            showPassword.setText(showPassword.isSelected() ? "Hide" : "Show");
        });
        passwordRow.add(showPassword, BorderLayout.EAST);

        c.gridy = 5; c.insets = new Insets(0, 0, 20, 0);
        card.add(passwordRow, c);

        Runnable doLogin = () -> {
            String em = email.getText().trim().toLowerCase(Locale.ROOT);
            User u = app.users.get(em);
            if (u != null && u.hash.equals(app.store.hash(new String(pass.getPassword())))) {
                app.current = u;
                app.activeBook = null;
                app.activeTab = "Dashboard";
                app.showMain();
            } else {
                app.error("Email or password is incorrect. Sign up first if needed.");
            }
        };

        JButton login = app.button("Log in", doLogin, true);
        login.setPreferredSize(new Dimension(330, 42));
        c.gridy = 6; c.insets = new Insets(0, 0, 12, 0);
        card.add(login, c);

        JPanel createRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 5, 0));
        createRow.setBackground(Color.WHITE);
        createRow.add(app.label("New to Ledgerly?", 11, false, MUTED));
        JButton create = app.button("Create account", this::showSignup, false);
        create.setFont(new Font("Arial", Font.BOLD, 11));
        createRow.add(create);
        c.gridy = 7; c.insets = new Insets(0, 0, 0, 0);
        card.add(createRow, c);

        GridBagConstraints rightGbc = new GridBagConstraints();
        rightGbc.gridx = 0; rightGbc.gridy = 0; rightGbc.weightx = 1; rightGbc.weighty = 1;
        rightGbc.anchor = GridBagConstraints.CENTER;
        right.add(card, rightGbc);

        outer.add(brand);
        outer.add(right);
        app.screen(outer);

        email.addActionListener(e -> pass.requestFocusInWindow());
        pass.addActionListener(e -> doLogin.run());
        SwingUtilities.invokeLater(() -> email.requestFocusInWindow());
    }

    void showSignup() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(CREAM);

        JPanel card = app.whitePanel(24);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new CompoundBorder(new LineBorder(LINE), new EmptyBorder(24, 32, 24, 32)));
        card.setPreferredSize(new Dimension(480, 580));

        JLabel title = app.label("Create Your Account", 22, true, INK);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(4));

        JLabel subtitle = app.label("Set up your profile and preferred currency.", 12, false, MUTED);
        subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
        card.add(subtitle);
        card.add(Box.createVerticalStrut(14));

        JTextField name = app.field(), email = app.field();
        JPasswordField pass = app.passwordField(), confirm = app.passwordField();

        card.add(app.formField("Full name", name));
        card.add(app.formField("Email address", email));
        card.add(app.formField("Password (minimum 8 characters)", pass));
        card.add(app.formField("Confirm password", confirm));

        JComboBox<String> country = new JComboBox<>(app.countries.keySet().toArray(new String[0]));
        country.setSelectedItem("Philippines");
        country.setBackground(Color.WHITE);
        country.setPreferredSize(new Dimension(250, 38));
        card.add(app.formField("Country", country));

        JLabel hint = app.label("", 11, true, GREEN);
        Runnable updateHint = () -> {
            CurrencyInfo ci = app.countries.get((String)country.getSelectedItem());
            hint.setText("Default currency: " + ci.code + " (" + ci.symbol + ") — " + ci.name);
        };
        country.addActionListener(e -> updateHint.run());
        updateHint.run();
        card.add(hint);
        card.add(Box.createVerticalStrut(14));

        JButton signup = app.button("Create account", () -> {
            String n=name.getText().trim(), em=email.getText().trim().toLowerCase(Locale.ROOT);
            String pw=new String(pass.getPassword()), cpw=new String(confirm.getPassword());
            String c=(String)country.getSelectedItem();
            if (n.isEmpty()) { app.error("Enter your full name."); return; }
            if (!em.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) { app.error("Enter a valid email address."); return; }
            if (pw.length()<8) { app.error("Password must contain at least 8 characters."); return; }
            if (!pw.equals(cpw)) { app.error("Passwords do not match."); return; }
            if (app.users.containsKey(em)) { app.error("This email is already registered."); return; }
            app.users.put(em, new User(n, em, app.store.hash(pw), c, app.countries.get(c)));
            app.store.saveUsers();
            JOptionPane.showMessageDialog(app, "Account created successfully!");
            showLogin();
        }, true);
        signup.setAlignmentX(Component.CENTER_ALIGNMENT);
        signup.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        card.add(signup);
        card.add(Box.createVerticalStrut(8));

        JButton backBtn = app.button("Back to log in", this::showLogin, false);
        backBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        backBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        card.add(backBtn);

        outer.add(card);
        app.screen(outer);
    }
}
