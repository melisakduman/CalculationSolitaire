package calcsol.gui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import calcsol.logic.SolitaireGame;
import calcsol.model.GameVariant;

/**
 * Modal dialog for starting a game: variant, optional seed and player name.
 * Input is validated when OK is pressed; errors are shown inside the dialog.
 */
public class NewGameDialog extends JDialog {

    private static final long serialVersionUID = 1L;

    /** Largest seed the dialog accepts (9 digits keeps game numbers readable). */
    public static final long MAX_SEED = 999999999L;

    private final JComboBox<GameVariant> variantBox = new JComboBox<GameVariant>(GameVariant.values());
    private final JTextField seedField = new JTextField(12);
    private final JTextField nameField = new JTextField(16);
    private final JLabel errorLabel = new JLabel(" ");
    private final JButton okButton = new JButton("Start");
    private final JButton cancelButton = new JButton("Cancel");

    private boolean confirmed;
    private GameVariant chosenVariant;
    private Long chosenSeed; // null = random
    private String chosenName;

    public NewGameDialog(JFrame owner, String playerName, GameVariant variant) {
        super(owner, "New Game", true);
        variantBox.setSelectedItem(variant);
        nameField.setText(playerName);
        seedField.setToolTipText("Leave empty for a random deal, or enter 0 - " + MAX_SEED + " to replay a deal.");

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 4, 12));
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;

        addRow(form, c, 0, "Rule set:", variantBox);
        addRow(form, c, 1, "Game number (seed):", seedField);
        c.gridx = 1;
        c.gridy = 2;
        JLabel seedHelp = new JLabel("empty = random deal");
        seedHelp.setForeground(Color.GRAY);
        form.add(seedHelp, c);
        addRow(form, c, 3, "Player name:", nameField);

        errorLabel.setForeground(new Color(180, 0, 0));
        c.gridx = 0;
        c.gridy = 4;
        c.gridwidth = 2;
        form.add(errorLabel, c);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(okButton);
        buttons.add(cancelButton);

        DialogHandler handler = new DialogHandler();
        okButton.addActionListener(handler);
        cancelButton.addActionListener(handler);
        seedField.addActionListener(handler); // Enter key = OK
        nameField.addActionListener(handler);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(okButton);
        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private static void addRow(JPanel panel, GridBagConstraints c, int row, String label,
                               java.awt.Component field) {
        c.gridwidth = 1;
        c.gridx = 0;
        c.gridy = row;
        c.fill = GridBagConstraints.NONE;
        panel.add(new JLabel(label), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(field, c);
        c.fill = GridBagConstraints.NONE;
    }

    /** Validates the fields; returns an error message or null if everything is fine. */
    static String validateInput(String seedText, String name) {
        String seed = seedText == null ? "" : seedText.trim();
        if (!seed.isEmpty()) {
            long value;
            try {
                value = Long.parseLong(seed);
            } catch (NumberFormatException e) {
                return "Game number must be a whole number (digits only).";
            }
            if (value < 0 || value > MAX_SEED) {
                return "Game number must be between 0 and " + MAX_SEED + ".";
            }
        }
        try {
            SolitaireGame.validateName(name);
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
        return null;
    }

    public boolean isConfirmed() {
        return confirmed;
    }

    public GameVariant getChosenVariant() {
        return chosenVariant;
    }

    /** The chosen seed, or null for a random deal. */
    public Long getChosenSeed() {
        return chosenSeed;
    }

    public String getChosenName() {
        return chosenName;
    }

    /** Private inner class that handles the buttons and the Enter key. */
    private class DialogHandler implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent event) {
            if (event.getSource() == cancelButton) {
                confirmed = false;
                dispose();
                return;
            }
            String error = validateInput(seedField.getText(), nameField.getText());
            if (error != null) {
                errorLabel.setText(error);
                pack();
                return;
            }
            String seedText = seedField.getText().trim();
            chosenSeed = seedText.isEmpty() ? null : Long.valueOf(seedText);
            chosenVariant = (GameVariant) variantBox.getSelectedItem();
            chosenName = SolitaireGame.validateName(nameField.getText());
            confirmed = true;
            dispose();
        }
    }
}
