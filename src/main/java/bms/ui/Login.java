package bms.ui;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import bms.core.BankService;
import bms.core.Models.LoginResult;

public class Login extends JFrame implements ActionListener {
    JLabel l1, l2, l3;
    JTextField tf1;
    JPasswordField pf2;
    JButton b1, b2, b3;

    Login() {
        setTitle("AUTOMATED TELLER MACHINE");

        JLabel l11 = new JLabel(Ui.icon("logo.jpg", 100, 100));
        l11.setBounds(70, 10, 100, 100);
        add(l11);

        l1 = new JLabel("WELCOME TO ATM");
        l1.setFont(new Font("Oswald", Font.BOLD, 38));
        l1.setBounds(200, 40, 450, 40);
        add(l1);

        l2 = new JLabel("Card No:");
        l2.setFont(new Font("Raleway", Font.BOLD, 28));
        l2.setBounds(125, 150, 375, 30);
        add(l2);

        tf1 = new JTextField(15);
        tf1.setBounds(300, 150, 230, 30);
        tf1.setFont(new Font("Arial", Font.BOLD, 14));
        add(tf1);

        l3 = new JLabel("PIN:");
        l3.setFont(new Font("Raleway", Font.BOLD, 28));
        l3.setBounds(125, 220, 375, 30);
        add(l3);

        pf2 = new JPasswordField(15);
        pf2.setFont(new Font("Arial", Font.BOLD, 14));
        pf2.setBounds(300, 220, 230, 30);
        add(pf2);

        b1 = new JButton("SIGN IN");
        b1.setBackground(Color.BLACK);
        b1.setForeground(Color.WHITE);

        b2 = new JButton("CLEAR");
        b2.setBackground(Color.BLACK);
        b2.setForeground(Color.WHITE);

        b3 = new JButton("SIGN UP");
        b3.setBackground(Color.BLACK);
        b3.setForeground(Color.WHITE);

        setLayout(null);

        b1.setFont(new Font("Arial", Font.BOLD, 14));
        b1.setBounds(300, 300, 100, 30);
        add(b1);

        b2.setFont(new Font("Arial", Font.BOLD, 14));
        b2.setBounds(430, 300, 100, 30);
        add(b2);

        b3.setFont(new Font("Arial", Font.BOLD, 14));
        b3.setBounds(300, 350, 230, 30);
        add(b3);

        b1.addActionListener(this);
        b2.addActionListener(this);
        b3.addActionListener(this);

        getContentPane().setBackground(Color.WHITE);

        setSize(800, 480);
        setLocationRelativeTo(null);
        setVisible(true);

    }

    public void actionPerformed(ActionEvent ae) {
        if (ae.getSource() == b1) {
            String cardno = tf1.getText().trim().replace(" ", "").replace("-", "");
            String pin = new String(pf2.getPassword());
            if (cardno.isEmpty() || pin.isEmpty()) {
                Ui.info(this, "Please enter your card number and PIN");
                return;
            }
            try {
                LoginResult result = Ui.service().authenticate(cardno, pin);
                switch (result) {
                    case SUCCESS -> {
                        setVisible(false);
                        new Transactions(cardno).setVisible(true);
                    }
                    case LOCKED -> Ui.info(this, "This card is locked after "
                            + BankService.MAX_FAILED_ATTEMPTS + " wrong PIN attempts. Please contact the bank.");
                    default -> Ui.info(this, "Incorrect Card Number or PIN");
                }
            } catch (Exception e) {
                Ui.error(this, e);
            } finally {
                pf2.setText("");
            }
        } else if (ae.getSource() == b2) {
            tf1.setText("");
            pf2.setText("");
        } else if (ae.getSource() == b3) {
            setVisible(false);
            new Signup().setVisible(true);
        }
    }

    public static void main(String[] args) {
        App.main(args);
    }
}
