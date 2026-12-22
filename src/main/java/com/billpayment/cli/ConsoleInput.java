
package com.billpayment.cli;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

public class ConsoleInput {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final Scanner scanner;

    public ConsoleInput(Scanner scanner) {
        this.scanner = scanner;
    }

    public String readString(String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    public String readRequiredString(String prompt) {
        while (true) {
            String value = readString(prompt);

            if (!value.isBlank()) {
                return value;
            }

            System.out.println("Input cannot be empty. Please try again.");
        }
    }

    public long readPositiveLong(String prompt) {
        while (true) {
            String input = readString(prompt);

            try {
                long value = Long.parseLong(input);

                if (value > 0) {
                    return value;
                }

                System.out.println("Amount must be greater than zero.");
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid integer.");
            }
        }
    }

    public int readInt(String prompt, int min, int max) {
        while (true) {
            String input = readString(prompt);

            try {
                int value = Integer.parseInt(input);

                if (value >= min && value <= max) {
                    return value;
                }

                System.out.printf(
                        "Please enter a number between %d and %d.%n",
                        min,
                        max
                );
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid integer.");
            }
        }
    }

    public LocalDateTime readDateTime(String prompt) {
        while (true) {
            String input = readString(prompt);

            try {
                return LocalDateTime.parse(
                        input,
                        DATE_TIME_FORMATTER
                );
            } catch (DateTimeParseException e) {
                System.out.println(
                        "Invalid date/time. Expected format: yyyy-MM-dd HH:mm"
                );
            }
        }
    }

    public boolean readConfirmation(String prompt) {
        while (true) {
            String input = readString(prompt + " (y/n): ");

            if (input.equalsIgnoreCase("y")) {
                return true;
            }

            if (input.equalsIgnoreCase("n")) {
                return false;
            }

            System.out.println("Please enter y or n.");
        }
    }
}
