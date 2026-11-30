package com.group10.lostandfound;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.util.List;

/** Starts the Campus Lost and Found Swing application. */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                CsvStorage storage = new CsvStorage();
                List<User> users = storage.loadUsers();
                AuthenticationService authentication =
                        new AuthenticationService(users, storage::saveUsers);
                LostAndFoundSystem system = new LostAndFoundSystem(storage);
                new ApplicationWindow(authentication, system).setVisible(true);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(null,
                        "The application could not load its data files.\n" + ex.getMessage(),
                        "Startup error", JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    /** Lightweight Swing interface; business logic remains in the service classes. */
    private static class ApplicationWindow extends JFrame {
        private final AuthenticationService authentication;
        private final LostAndFoundSystem system;
        private final CardLayout cards = new CardLayout();
        private final JPanel root = new JPanel(cards);
        private User currentUser;

        private ApplicationWindow(AuthenticationService authentication,
                                  LostAndFoundSystem system) {
            super("Campus Lost and Found Coordinator");
            this.authentication = authentication;
            this.system = system;
            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setSize(760, 560);
            setMinimumSize(new Dimension(650, 480));
            setLocationRelativeTo(null);
            root.add(buildWelcomePanel(), "welcome");
            root.add(buildDashboardPanel(), "dashboard");
            setContentPane(root);
            showWelcome();
        }

        private JPanel buildWelcomePanel() {
            JPanel panel = new JPanel(new GridBagLayout());
            JPanel content = new JPanel();
            content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
            content.setBorder(BorderFactory.createEmptyBorder(28, 42, 28, 42));

            JLabel title = new JLabel("CAMPUS LOST AND FOUND");
            title.setFont(new Font("SansSerif", Font.BOLD, 24));
            title.setAlignmentX(Component.CENTER_ALIGNMENT);
            JLabel subtitle = new JLabel("Sign in or create a campus account");
            subtitle.setAlignmentX(Component.CENTER_ALIGNMENT);
            content.add(title);
            content.add(Box.createVerticalStrut(8));
            content.add(subtitle);
            content.add(Box.createVerticalStrut(24));

            if (!authentication.hasApprovedCoordinator()) {
                JButton setup = new JButton("Set up initial administrator");
                setup.setAlignmentX(Component.CENTER_ALIGNMENT);
                setup.addActionListener(e -> showInitialAdminSetup());
                content.add(setup);
                content.add(Box.createVerticalStrut(18));
            }

            JTextField email = new JTextField(22);
            JPasswordField password = new JPasswordField(22);
            content.add(fieldPanel("Email address", email));
            content.add(Box.createVerticalStrut(10));
            content.add(fieldPanel("Password", password));
            content.add(Box.createVerticalStrut(14));

            JButton login = new JButton("Sign in");
            login.setAlignmentX(Component.CENTER_ALIGNMENT);
            login.addActionListener(e -> {
                User user = authentication.login(email.getText(),
                        new String(password.getPassword()));
                if (user == null) {
                    if (authentication.isPendingCoordinator(email.getText())) {
                        message("Your Coordinator/Admin request is awaiting approval.");
                    } else {
                        message("The email or password is incorrect.");
                    }
                    return;
                }
                currentUser = user;
                showDashboard();
            });
            content.add(login);
            content.add(Box.createVerticalStrut(10));

            JButton register = new JButton("Create an account");
            register.setAlignmentX(Component.CENTER_ALIGNMENT);
            register.addActionListener(e -> showRegistration());
            content.add(register);
            panel.add(content);
            return panel;
        }

        private JPanel buildDashboardPanel() {
            JPanel panel = new JPanel(new BorderLayout(12, 12));
            panel.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
            JLabel heading = new JLabel("Campus Lost and Found");
            heading.setFont(new Font("SansSerif", Font.BOLD, 22));
            panel.add(heading, BorderLayout.NORTH);

            JTextArea reportArea = new JTextArea();
            reportArea.setEditable(false);
            reportArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
            JScrollPane scroll = new JScrollPane(reportArea);
            panel.add(scroll, BorderLayout.CENTER);

            JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT));
            JButton lost = new JButton("Report lost item");
            JButton found = new JButton("Report found item");
            JButton refresh = new JButton("View / refresh reports");
            JButton search = new JButton("Search");
            JButton approvals = new JButton("Admin requests");
            JButton updateStatus = new JButton("Update report status");
            JButton logout = new JButton("Sign out");

            lost.addActionListener(e -> showReportForm(true));
            found.addActionListener(e -> showReportForm(false));
            refresh.addActionListener(e -> refreshReports(reportArea, ""));
            search.addActionListener(e -> {
                String keyword = JOptionPane.showInputDialog(this, "Enter a search keyword:");
                if (keyword != null) refreshReports(reportArea, keyword);
            });
            approvals.addActionListener(e -> showPendingApprovals());
            updateStatus.addActionListener(e -> showUpdateReportStatus());
            logout.addActionListener(e -> {
                authentication.logout();
                currentUser = null;
                showWelcome();
            });
            actions.add(lost);
            actions.add(found);
            actions.add(refresh);
            actions.add(search);
            if (currentUser != null
                    && authentication.isApprovedAdmin(currentUser)) {
                actions.add(approvals);
                actions.add(updateStatus);
            }
            actions.add(logout);
            panel.add(actions, BorderLayout.SOUTH);
            return panel;
        }

        private void showWelcome() {
            setContentPane(root);
            cards.show(root, "welcome");
            setTitle("Campus Lost and Found - Sign in");
            revalidate();
            repaint();
        }

        private void showDashboard() {
            root.remove(root.getComponentCount() - 1);
            root.add(buildDashboardPanel(), "dashboard");
            cards.show(root, "dashboard");
            setTitle("Campus Lost and Found - " + currentUser.getFullName());
            refreshReportsFromDashboard();
            revalidate();
            repaint();
        }

        private void refreshReportsFromDashboard() {
            Component[] components = ((JPanel) root.getComponent(1)).getComponents();
            for (Component component : components) {
                if (component instanceof JScrollPane) {
                    Component view = ((JScrollPane) component).getViewport().getView();
                    if (view instanceof JTextArea) refreshReports((JTextArea) view, "");
                }
            }
        }

        private void refreshReports(JTextArea area, String keyword) {
            List<Report> reports = keyword == null || keyword.trim().isEmpty()
                    ? system.getReports() : system.searchReports(keyword);
            StringBuilder output = new StringBuilder();
            output.append("Total reports: ").append(system.getReportCount())
                    .append(" | Lost: ").append(system.getLostReportCount())
                    .append(" | Found: ").append(system.getFoundReportCount())
                    .append("\n\n");
            if (reports.isEmpty()) {
                output.append("No reports found.");
            } else {
                for (Report report : reports) {
                    output.append("-----------------------------------------------\n")
                            .append(report.getReportType()).append(" | ")
                            .append(report.getItemName()).append("\n")
                            .append("Category: ").append(report.getCategory())
                            .append(" | Colour: ").append(report.getColour()).append("\n")
                            .append("Location: ").append(report.getLocation())
                            .append(" | Date: ").append(report.getDate()).append("\n")
                            .append("Description: ").append(report.getDescription()).append("\n")
                            .append("Report ID: ").append(report.getReportId()).append("\n")
                            .append("Owner ID: ").append(report.getOwnerUserId()).append("\n")
                            .append("Status: ").append(report.getStatus()).append("\n\n");
                }
            }
            area.setText(output.toString());
            area.setCaretPosition(0);
        }

        private void showInitialAdminSetup() {
            JTextField name = new JTextField();
            JTextField email = new JTextField();
            JPasswordField password = new JPasswordField();
            JPasswordField confirm = new JPasswordField();
            JPanel form = new JPanel(new GridLayout(0, 1, 5, 5));
            form.add(new JLabel("Administrator's full name"));
            form.add(name);
            form.add(new JLabel("Email"));
            form.add(email);
            form.add(new JLabel("Password (at least 8 characters)"));
            form.add(password);
            form.add(new JLabel("Confirm password"));
            form.add(confirm);
            int result = JOptionPane.showConfirmDialog(this, form,
                    "Initial administrator setup", JOptionPane.OK_CANCEL_OPTION);
            if (result != JOptionPane.OK_OPTION) return;
            if (!new String(password.getPassword()).equals(new String(confirm.getPassword()))) {
                message("The passwords do not match.");
                return;
            }
            try {
                authentication.createInitialCoordinator(name.getText(), email.getText(),
                        new String(password.getPassword()));
                message("Initial administrator created. You can now sign in.");
                showWelcome();
            } catch (Exception ex) {
                message(ex.getMessage());
            }
        }

        private void showRegistration() {
            JTextField name = new JTextField();
            JTextField email = new JTextField();
            JPasswordField password = new JPasswordField();
            JComboBox<User.Role> role = new JComboBox<>(
                    new User.Role[]{User.Role.STUDENT, User.Role.CAMPUS_STAFF,
                            User.Role.COORDINATOR_ADMIN});
            JPanel form = new JPanel(new GridLayout(0, 1, 5, 5));
            form.add(new JLabel("Full name"));
            form.add(name);
            form.add(new JLabel("Email"));
            form.add(email);
            form.add(new JLabel("Password (at least 8 characters)"));
            form.add(password);
            form.add(new JLabel("Account type"));
            form.add(role);
            int result = JOptionPane.showConfirmDialog(this, form,
                    "Create campus account", JOptionPane.OK_CANCEL_OPTION);
            if (result != JOptionPane.OK_OPTION) return;
            try {
                User created = authentication.register(name.getText(), email.getText(),
                        new String(password.getPassword()), (User.Role) role.getSelectedItem());
                if (created.getRole() == User.Role.COORDINATOR_ADMIN) {
                    message("Administrator request submitted. You can sign in after an existing administrator approves it.");
                } else {
                    message("Account created successfully. You can now sign in.");
                }
            } catch (Exception ex) {
                message(ex.getMessage());
            }
        }

        private void showReportForm(boolean lostReport) {
            JTextField item = new JTextField();
            JTextField category = new JTextField();
            JTextField colour = new JTextField();
            JTextField location = new JTextField();
            JTextField date = new JTextField();
            JTextArea description = new JTextArea(3, 20);
            JPanel form = new JPanel(new GridLayout(0, 1, 5, 5));
            form.add(new JLabel("Item name")); form.add(item);
            form.add(new JLabel("Category")); form.add(category);
            form.add(new JLabel("Colour")); form.add(colour);
            form.add(new JLabel(lostReport ? "Where was it lost?" : "Where was it found?"));
            form.add(location);
            form.add(new JLabel("Date (e.g. 30 Nov 2026)")); form.add(date);
            form.add(new JLabel("Description")); form.add(new JScrollPane(description));
            int result = JOptionPane.showConfirmDialog(this, form,
                    lostReport ? "Report a lost item" : "Report a found item",
                    JOptionPane.OK_CANCEL_OPTION);
            if (result != JOptionPane.OK_OPTION) return;
            try {
                if (lostReport) {
                    system.reportLostItem(currentUser, item.getText(), category.getText(),
                            colour.getText(), location.getText(), date.getText(),
                            description.getText());
                } else {
                    system.reportFoundItem(currentUser, item.getText(), category.getText(),
                            colour.getText(), location.getText(), date.getText(),
                            description.getText());
                }
                message("Your report has been saved.");
                refreshReportsFromDashboard();
            } catch (Exception ex) {
                message(ex.getMessage());
            }
        }


        private void showUpdateReportStatus() {
            List<Report> reports = system.getReports();
            if (reports.isEmpty()) {
                message("There are no reports to update.");
                return;
            }
            JComboBox<Report> reportChoices = new JComboBox<>();
            for (Report report : reports) {
                reportChoices.addItem(report);
            }
            reportChoices.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value,
                        int index, boolean selected, boolean focus) {
                    super.getListCellRendererComponent(list, value, index, selected, focus);
                    if (value instanceof Report) {
                        Report report = (Report) value;
                        setText(report.getReportType() + " - " + report.getItemName()
                                + " (" + report.getStatus() + ")");
                    }
                    return this;
                }
            });
            JComboBox<Report.Status> statusChoices =
                    new JComboBox<>(Report.Status.values());
            JPanel form = new JPanel(new GridLayout(0, 1, 5, 5));
            form.add(new JLabel("Select report"));
            form.add(reportChoices);
            form.add(new JLabel("New status"));
            form.add(statusChoices);
            int result = JOptionPane.showConfirmDialog(this, form,
                    "Update report status", JOptionPane.OK_CANCEL_OPTION);
            if (result != JOptionPane.OK_OPTION) return;
            Report selected = (Report) reportChoices.getSelectedItem();
            Report.Status status = (Report.Status) statusChoices.getSelectedItem();
            if (selected == null || status == null) return;
            try {
                system.updateReportStatus(selected.getReportId(), status,
                        currentUser, authentication);
                message("Report status updated.");
                refreshReportsFromDashboard();
            } catch (Exception ex) {
                message(ex.getMessage());
            }
        }

        private void showPendingApprovals() {
            List<User> pending = authentication.getPendingCoordinators();
            if (pending.isEmpty()) {
                message("There are no pending administrator requests.");
                return;
            }
            JComboBox<User> choices = new JComboBox<>();
            for (User user : pending) choices.addItem(user);
            choices.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value,
                        int index, boolean selected, boolean focus) {
                    super.getListCellRendererComponent(list, value, index, selected, focus);
                    if (value instanceof User) {
                        User user = (User) value;
                        setText(user.getFullName() + " - " + user.getEmail());
                    }
                    return this;
                }
            });
            int result = JOptionPane.showConfirmDialog(this, choices,
                    "Select an administrator request to approve",
                    JOptionPane.OK_CANCEL_OPTION);
            if (result != JOptionPane.OK_OPTION) return;
            User selected = (User) choices.getSelectedItem();
            if (selected == null) return;
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Approve " + selected.getFullName() + " as Coordinator/Admin?",
                    "Confirm approval", JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) return;
            try {
                authentication.approveCoordinator(selected.getUserId(), currentUser);
                message("Administrator account approved.");
            } catch (Exception ex) {
                message(ex.getMessage());
            }
        }

        private JPanel fieldPanel(String label, JComponent field) {
            JPanel panel = new JPanel(new BorderLayout(8, 4));
            panel.add(new JLabel(label), BorderLayout.NORTH);
            panel.add(field, BorderLayout.CENTER);
            return panel;
        }

        private void message(String text) {
            JOptionPane.showMessageDialog(this, text, "Campus Lost and Found",
                    JOptionPane.INFORMATION_MESSAGE);
        }
    }
}
