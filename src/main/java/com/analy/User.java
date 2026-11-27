package com.analy;

import java.util.Scanner;

public class User {
    String username;
    String password;
    static boolean isLoggedIn = false;

    private static User registeredUser = new User("ChoulongTep", "ChoulongTep@12345");

    public User(String username, String password) {
        this.username = username;
        this.password = password;
    }

    public static boolean isPasswordStrong(String password) {
        /* Should have at least one special character
         * Should have at least five characters long
         * Should have at least one number
         * Should have at least one Capital letter */

        boolean isContainSpecialChar = password.matches(".*[^a-zA-Z0-9\\s].*");
        boolean isContainOneNum = password.matches(".*[0-9].*");
        boolean isContainCapitalChar = password.matches(".*[A-Z].*");
        boolean isFiveCharLong = password.length() >= 5;

        if (isContainSpecialChar && isContainOneNum && isContainCapitalChar && isFiveCharLong) {
            return true;
        } else {
            return false;
        }
    }

    static void register()  {
        Scanner input = new Scanner(System.in);

        System.out.println("==========================");
        System.out.println("       Register Page      ");
        System.out.println("==========================");

        String username = "";
        while (username.isEmpty()) {
            System.out.print("Enter your username: ");
            username = input.nextLine().trim();

            if (username.isEmpty()) {
                System.out.println("Error: Username cannot be empty. Please try again.\n");
            } else {
                System.out.println("\n---- Password requirements ---- ");
                System.out.println("- at least one special character");
                System.out.println("- at least five characters long");
                System.out.println("- at least one number");
                System.out.println("- at least one Capital letter");
            }
        }

        String password = "";
        boolean isStrong = false;
        do {
            System.out.print("Enter your password: ");
            password = input.nextLine().trim();


            if (password.isEmpty()) {
                System.out.println("Error: Please enter your password");
            } else if (!isPasswordStrong(password)) {
                System.out.println("Error: Please enter a strong password");
            } else {
                isStrong = true;
            }
        } while (!isStrong);

        registeredUser = new User(username, password); // Store the user info

        System.out.println("Successfully create an account");

        login();
    }

    static void login() {
        Scanner input = new Scanner(System.in);

        String username = "";
        String password = "";
        boolean isMatch = false;

        System.out.println("==========================");
        System.out.println("         Login Page       ");
        System.out.println("==========================");

        do {
            // Reset the username and password
            username = "";
            password = "";

            while (username.isEmpty()) {
                System.out.print("Enter your username: ");
                username = input.nextLine().trim();

                if (username.isEmpty()) {
                    System.out.println("Error: Username cannot be empty. Please try again.\n");
                }
            }


            while (password.isEmpty()) {
                System.out.print("Enter your password: ");
                password = input.nextLine().trim();

                if (password.isEmpty()) {
                    System.out.println("Error: Password cannot be empty. Please try again.\n");
                }
            }

            // Check if password is match what the user have entered
            if (registeredUser.username.equals(username) && registeredUser.password.equals(password)) {
                isLoggedIn = true;
                isMatch = true;
                System.out.println("Successfully logged in!\n");
            } else {
                isLoggedIn = false;
                isMatch = false;
                System.out.println("Invalid credential. Please enter again");
            }
        } while (!isMatch);
    }
}
