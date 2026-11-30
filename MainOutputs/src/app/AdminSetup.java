
package app;

import dao.AdminDAO;
import javax.swing.*;
import java.util.Arrays;

public class AdminSetup {

    public static void main(String[] args) {

        String username = JOptionPane.showInputDialog(
                null, "Enter admin username:"
        );

        String fullName = JOptionPane.showInputDialog(
                null, "Enter admin full name:"
        );

        String email = JOptionPane.showInputDialog(
                null, "Enter admin email:"
        );

        JPasswordField passwordField = new JPasswordField();
        int passwordResult = JOptionPane.showConfirmDialog(
                null, passwordField, "Enter admin password:",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (passwordResult != JOptionPane.OK_OPTION) return;

        char[] passwordChars = passwordField.getPassword();

        JPasswordField confirmField = new JPasswordField();
        int confirmResult = JOptionPane.showConfirmDialog(
                null, confirmField, "Confirm admin password:",
                JOptionPane.OK_CANCEL_OPTION
        );

        if (confirmResult != JOptionPane.OK_OPTION) {
            Arrays.fill(passwordChars, '\0');
            return;
        }

        char[] confirmChars = confirmField.getPassword();

        if (!Arrays.equals(passwordChars, confirmChars)) {
            JOptionPane.showMessageDialog(null, "Passwords do not match!");
            Arrays.fill(passwordChars, '\0');
            Arrays.fill(confirmChars, '\0');
            return;
        }

        String password = new String(passwordChars);

        Arrays.fill(passwordChars, '\0');
        Arrays.fill(confirmChars, '\0');

        AdminDAO adminDAO = new AdminDAO();

        boolean success = adminDAO.createAdmin(
                username, password, fullName, email
        );

        if (success) {
            JOptionPane.showMessageDialog(
                    null, "Admin account created successfully!"
            );
        } else {
            JOptionPane.showMessageDialog(
                    null, "Failed to create admin account. Check your database connection and inputs."
            );
        }
    }
}
