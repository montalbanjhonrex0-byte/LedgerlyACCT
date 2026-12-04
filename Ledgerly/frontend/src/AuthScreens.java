import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.util.*;

class AuthScreens {
    private final LedgerlyAccounting app;
    private static final Color GREEN = LedgerlyAccounting.GREEN;
    private static final Color CREAM = LedgerlyAccounting.CREAM;
    private static final Color INK = LedgerlyAccounting.INK;
    private static final Color MUTED = LedgerlyAccounting.MUTED;
    private static final Color LINE = LedgerlyAccounting.LINE;

    AuthScreens(LedgerlyAccounting app) { this.app = app; }

    void showLogin() {
        JPanel split = new JPanel(new GridLayout(1, 2));
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(CREAM);
        split.add(AuthStyle.brandPanel());
        split.add(outer);

        JPanel card = AuthStyle.accentCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new CompoundBorder(
            new LineBorder(new Color(222, 230, 222)),
            new EmptyBorder(38, 40, 34, 40)
        ));
        card.setPreferredSize(new Dimension(455, 540));
        card.setMaximumSize(new Dimension(455, 540));

        JLabel brand = AuthStyle.label("LEDGERLY  /  ACCOUNTING", 11, true, GREEN);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(brand);
        card.add(Box.createVerticalStrut(26));

        JLabel title = AuthStyle.label("Welcome back", 30, true, INK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(title);
        card.add(Box.createVerticalStrut(8));
        JLabel subtitle = AuthStyle.label("Sign in to continue to your workspace.", 12, false, MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(subtitle);
        card.add(Box.createVerticalStrut(34));

        JTextField email = AuthStyle.field();
        JPasswordField pass = AuthStyle.passwordField();
        email.setPreferredSize(new Dimension(350, 46));
        email.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        pass.setPreferredSize(new Dimension(350, 46));
        pass.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        card.add(AuthStyle.formField("EMAIL ADDRESS", email));
        card.add(Box.createVerticalStrut(14));
        card.add(AuthStyle.formField("PASSWORD", AuthStyle.passwordWithToggle(pass)));
        card.add(Box.createVerticalStrut(8));
        JCheckBox keep = new JCheckBox("Keep me signed in", false);
        keep.setBackground(Color.WHITE);
        keep.setForeground(MUTED);
        keep.setFont(new Font(AuthStyle.BODY_FONT, Font.PLAIN, 12));
        keep.setFocusPainted(false);
        keep.setBorder(new EmptyBorder(0, 0, 0, 0));
        keep.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(keep);
        card.add(Box.createVerticalStrut(16));

        Runnable doLogin = () -> {
            String em = email.getText().trim().toLowerCase(Locale.ROOT);
            User u = app.users.get(em);
            if (u != null && u.hash.equals(app.store.hash(new String(pass.getPassword())))) {
                app.current = u;
                app.store.audit("LOGIN", "", "User logged in");
                app.activeBook = null;
                app.activeTab = "Dashboard";
                if (keep.isSelected()) app.store.saveSession(em); else app.store.clearSession();
                app.showMain();
            } else {
                app.store.logAudit( em.isEmpty() ? "(unknown)" : em, "LOGIN_FAILED", "", "Incorrect email or password");
                app.error("Email or password is incorrect. Sign up first if needed.");
            }
        };
        JButton login = AuthStyle.button("SIGN IN", doLogin, true);
        login.setAlignmentX(Component.LEFT_ALIGNMENT);
        login.setPreferredSize(new Dimension(350, 46));
        login.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        card.add(login);

        JPanel links = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 18));
        links.setBackground(Color.WHITE);
        links.setAlignmentX(Component.LEFT_ALIGNMENT);
        links.add(AuthStyle.label("New to Ledgerly?  ", 11, false, MUTED));
        links.add(AuthStyle.button("Create account", this::showSignup, false));
        card.add(links);
        JSeparator loginSep = new JSeparator();
        loginSep.setForeground(LINE);
        loginSep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 2));
        card.add(loginSep);
        card.add(Box.createVerticalStrut(10));
        card.add(AuthStyle.label("Your records are stored securely on this device.", 10, false, MUTED));

        for (Component c : card.getComponents()) if (c instanceof JComponent) ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
        outer.add(card);
        app.screen(split);
        AuthStyle.enterKey(split, doLogin);

        email.addActionListener(e -> pass.requestFocusInWindow());
        pass.addActionListener(e -> doLogin.run());
        SwingUtilities.invokeLater(() -> email.requestFocusInWindow());
    }

    void showSignup() {
        JPanel split = new JPanel(new GridLayout(1, 2));
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(CREAM);
        split.add(AuthStyle.brandPanel());
        split.add(outer);

        JPanel card = AuthStyle.accentCard();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new CompoundBorder(new LineBorder(new Color(222, 230, 222)), new EmptyBorder(24, 30, 20, 30)));
        card.setPreferredSize(new Dimension(450, 640));
        card.add(AuthStyle.label("Create Your Account", 24, true, INK));
        card.add(Box.createVerticalStrut(5));
        card.add(AuthStyle.label("Set up your profile and preferred currency.", 12, false, MUTED));

        JTextField name = AuthStyle.field(), email = AuthStyle.field();
        JPasswordField pass = AuthStyle.passwordField(), confirm = AuthStyle.passwordField();
        card.add(Box.createVerticalStrut(10));
        card.add(AuthStyle.formField("Full name", name));
        card.add(AuthStyle.formField("Email address", email));
        card.add(AuthStyle.formField("Password (minimum 8 characters)", AuthStyle.passwordWithToggle(pass)));
        card.add(AuthStyle.formField("Confirm password", AuthStyle.passwordWithToggle(confirm)));

        JComboBox<String> country = new JComboBox<>(app.countries.keySet().toArray(new String[0]));
        country.setSelectedItem("Philippines");
        country.setBackground(Color.WHITE);
        country.setPreferredSize(new Dimension(250, 38));
        card.add(AuthStyle.formField("Country", country));

        JLabel hint = AuthStyle.label("", 11, true, GREEN);
        Runnable updateHint = () -> {
            CurrencyInfo ci = app.countries.get((String) country.getSelectedItem());
            hint.setText("Default currency: " + ci.code + " (" + ci.symbol + ") — " + ci.name);
        };
        country.addActionListener(e -> updateHint.run());
        updateHint.run();
        card.add(hint);
        card.add(Box.createVerticalStrut(12));

        JButton signup = AuthStyle.button("Create account", () -> {
            String n = name.getText().trim(), em = email.getText().trim().toLowerCase(Locale.ROOT);
            String pw = new String(pass.getPassword()), cpw = new String(confirm.getPassword());
            String c = (String) country.getSelectedItem();
            if (n.isEmpty()) { app.error("Enter your full name."); return; }
            if (!em.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) { app.error("Enter a valid email address."); return; }
            if (pw.length() < 8) { app.error("Password must contain at least 8 characters."); return; }
            if (!pw.equals(cpw)) { app.error("Passwords do not match."); return; }
            if (app.users.containsKey(em)) { app.error("This email is already registered."); return; }
            app.users.put(em, new User(n, em, app.store.hash(pw), c, app.countries.get(c)));
            app.store.saveUsers();
            app.store.logAudit(em, "ACCOUNT_CREATED", "", "Account created for " + n + " (" + app.countries.get(c).code + ")" );
            JOptionPane.showMessageDialog(app, "Account created successfully!");
            showLogin();
        }, true);
        signup.setAlignmentX(Component.LEFT_ALIGNMENT);
        signup.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        card.add(signup);
        card.add(Box.createVerticalStrut(8));
        card.add(AuthStyle.button("Back to log in", this::showLogin, false));

        for (Component c : card.getComponents()) if (c instanceof JComponent) ((JComponent) c).setAlignmentX(Component.LEFT_ALIGNMENT);
        outer.add(card);
        app.screen(split);
        AuthStyle.enterKey(split, signup::doClick);
    }
}
