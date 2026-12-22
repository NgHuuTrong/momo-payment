package com.billpayment.cli;

import com.billpayment.Main;
import com.billpayment.domain.enums.BillStatus;
import com.billpayment.domain.enums.ScheduleStatus;
import com.billpayment.domain.model.Bill;
import com.billpayment.domain.model.PaymentSchedule;
import com.billpayment.domain.model.Transaction;
import com.billpayment.domain.result.BatchPaymentResult;
import com.billpayment.domain.result.PaymentResult;
import com.billpayment.exception.BusinessException;
import com.billpayment.exception.ResourceNotFoundException;
import com.billpayment.service.BillSearchCriteria;
import com.billpayment.service.BillService;
import com.billpayment.service.PaymentScheduleService;
import com.billpayment.service.PaymentService;
import com.billpayment.service.TransactionService;
import com.billpayment.service.WalletService;

import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

public class ConsoleApp {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ConsoleInput input;
    private final WalletService walletService;
    private final BillService billService;
    private final PaymentService paymentService;
    private final PaymentScheduleService scheduleService;
    private final TransactionService transactionService;
    private final Scanner scanner;

    private boolean running = true;

    public ConsoleApp(
            WalletService walletService,
            BillService billService,
            PaymentService paymentService,
            PaymentScheduleService scheduleService,
            TransactionService transactionService,
            Scanner scanner
    ) {
        this.walletService = walletService;
        this.billService = billService;
        this.paymentService = paymentService;
        this.scheduleService = scheduleService;
        this.transactionService = transactionService;
        this.scanner = scanner;
        this.input = new ConsoleInput(scanner);
    }

    public void run() {
        printWelcome();

        while (running) {
            printMainMenu();

            int choice = input.readInt("Choose an option: ", 0, 5);

            try {
                switch (choice) {
                    case 1 -> showWalletMenu();
                    case 2 -> showBillMenu();
                    case 3 -> showPaymentMenu();
                    case 4 -> showScheduleMenu();
                    case 5 -> showTransactionHistory();
                    case 0 -> exit();
                    default -> System.out.println("Invalid option.");
                }
            } catch (BusinessException | ResourceNotFoundException e) {
                System.out.println("Operation failed: " + e.getMessage());
            } catch (IllegalArgumentException e) {
                System.out.println("Invalid input: " + e.getMessage());
            } catch (Exception e) {
                System.out.println(
                        "Unexpected error: " + e.getMessage()
                );
            }

            System.out.println();
        }
    }

    private void printWelcome() {
        System.out.println("========================================");
        System.out.println("       BILL PAYMENT SYSTEM");
        System.out.println("========================================");
    }

    private void printMainMenu() {
        System.out.println("--------------- MAIN MENU --------------");
        System.out.println("1. Wallet");
        System.out.println("2. Bill Management");
        System.out.println("3. Payment");
        System.out.println("4. Payment Schedule");
        System.out.println("5. Transaction History");
        System.out.println("0. Exit");
        System.out.println("----------------------------------------");
    }

    private void exit() {
        running = false;
        System.out.println("Thank you for using Bill Payment System!");
    }


    private void showWalletMenu() {
        boolean back = false;

        while (!back) {
            System.out.println("\n--------------- WALLET -----------------");
            System.out.println("1. View balance");
            System.out.println("2. Deposit money");
            System.out.println("0. Back");

            int choice = input.readInt("Choose an option: ", 0, 2);

            switch (choice) {
                case 1 -> viewBalance();
                case 2 -> depositMoney();
                case 0 -> back = true;
            }
        }
    }

    private void viewBalance() {
        long balance = walletService.getBalance(
                Main.WALLET_ID
        );

        System.out.println("Current balance: " + balance + " VND");
    }

    private void depositMoney() {
        long amount = input.readPositiveLong(
                "Enter deposit amount (VND): "
        );

        walletService.deposit(Main.WALLET_ID, amount);

        System.out.println("Deposit successful!");
        viewBalance();
    }


    private void showBillMenu() {
        boolean back = false;

        while (!back) {
            System.out.println("\n------------ BILL MANAGEMENT ------------");
            System.out.println("1. Create Bill");
            System.out.println("2. View all Bills");
            System.out.println("3. Search Bills");
            System.out.println("4. Update Bill");
            System.out.println("5. Cancel Bill");
            System.out.println("6. Delete Bill");
            System.out.println("0. Back");

            int choice = input.readInt("Choose an option: ", 0, 6);

            switch (choice) {
                case 1 -> createBill();
                case 2 -> viewAllBills();
                case 3 -> searchBills();
                case 4 -> updateBill();
                case 5 -> cancelBill();
                case 6 -> deleteBill();
                case 0 -> back = true;
            }
        }
    }

    private void createBill() {
        System.out.println("\n--- Create Bill ---");

        String name = input.readRequiredString("Bill name: ");
        String provider = input.readRequiredString("Provider: ");
        String description = input.readString("Description: ");
        long amount = input.readPositiveLong("Amount (VND): ");

        var dueDate = input.readDateTime(
                "Due date (yyyy-MM-dd HH:mm): "
        );

        Bill bill = billService.createBill(
                name,
                provider,
                description,
                amount,
                dueDate
        );

        System.out.println("Bill created successfully.");
        printBill(bill);
    }

    private void viewAllBills() {
        List<Bill> bills = billService.getAllBills();

        if (bills.isEmpty()) {
            System.out.println("No bills found.");
            return;
        }

        System.out.println("\n--- All Bills ---");

        bills.stream()
                .sorted(
                        java.util.Comparator
                                .comparing(Bill::getDueDate)
                                .thenComparing(Bill::getId)
                )
                .forEach(this::printBill);
    }

    private void searchBills() {
        System.out.println("\n--- Search Bills ---");
        System.out.println("Leave a field empty to ignore it.");

        String id = input.readString("Bill ID: ");
        String name = input.readString("Name keyword: ");
        String provider = input.readString("Provider keyword: ");
        String description = input.readString("Description keyword: ");

        String amountInput = input.readString(
                "Exact amount (VND): "
        );

        Long amount = null;

        if (!amountInput.isBlank()) {
            try {
                amount = Long.parseLong(amountInput);

                if (amount <= 0) {
                    System.out.println("Amount must be positive.");
                    return;
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid amount.");
                return;
            }
        }

        BillStatus status = readOptionalBillStatus();

        BillSearchCriteria criteria = new BillSearchCriteria(
                emptyToNull(id),
                emptyToNull(name),
                emptyToNull(provider),
                emptyToNull(description),
                amount,
                status
        );

        List<Bill> results = billService.searchBills(criteria);

        if (results.isEmpty()) {
            System.out.println("No matching bills found.");
            return;
        }

        System.out.println("Found " + results.size() + " bill(s).");

        results.forEach(this::printBill);
    }

    private BillStatus readOptionalBillStatus() {
        String value = input.readString(
                "Status (PENDING/PAID/CANCELLED): "
        );

        if (value.isBlank()) {
            return null;
        }

        try {
            return BillStatus.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid bill status.");
            return null;
        }
    }

    private void updateBill() {
        System.out.println("\n--- Update Bill ---");

        String billId = input.readRequiredString("Bill ID: ");

        Bill bill = billService.getBillById(billId);

        System.out.println("Current bill information:");
        printBill(bill);

        String name = input.readRequiredString("New name: ");
        String provider = input.readRequiredString("New provider: ");
        String description = input.readString("New description: ");
        long amount = input.readPositiveLong("New amount (VND): ");

        var dueDate = input.readDateTime(
                "New due date (yyyy-MM-dd HH:mm): "
        );

        Bill updated = billService.updateBill(
                billId,
                name,
                provider,
                description,
                amount,
                dueDate
        );

        System.out.println("Bill updated successfully.");
        printBill(updated);
    }

    private void cancelBill() {
        String billId = input.readRequiredString("Bill ID to cancel: ");

        if (!input.readConfirmation("Are you sure you want to cancel this bill?")) {
            System.out.println("Operation cancelled.");
            return;
        }

        billService.cancelBill(billId);

        System.out.println("Bill cancelled successfully.");
    }

    private void deleteBill() {
        String billId = input.readRequiredString("Bill ID to delete: ");

        Bill bill = billService.getBillById(billId);

        long activeScheduleCount = scheduleService
                .getSchedulesByBillId(billId)
                .stream()
                .filter(schedule ->
                        schedule.getStatus() == ScheduleStatus.ACTIVE
                )
                .count();

        System.out.println("Bill to delete:");
        printBill(bill);

        if (activeScheduleCount > 0) {
            System.out.println(
                    "Warning: " + activeScheduleCount
                            + " active schedule(s) will also be deleted."
            );
        }

        if (!input.readConfirmation("Confirm deletion?")) {
            System.out.println("Operation cancelled.");
            return;
        }

        billService.deleteBill(billId);

        System.out.println("Bill deleted successfully.");
    }

    private void printBill(Bill bill) {
        System.out.println("----------------------------------------");
        System.out.println("ID          : " + bill.getId());
        System.out.println("Name        : " + bill.getName());
        System.out.println("Provider    : " + bill.getProvider());
        System.out.println("Description : " + bill.getDescription());
        System.out.println("Amount      : " + bill.getAmount() + " VND");
        System.out.println(
                "Due date    : "
                        + bill.getDueDate().format(DATE_TIME_FORMATTER)
        );
        System.out.println("Status      : " + bill.getStatus());
        System.out.println("----------------------------------------");
    }

    private String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private void showPaymentMenu() {
        boolean back = false;

        while (!back) {
            System.out.println("\n--------------- PAYMENT ----------------");
            System.out.println("1. Pay one Bill");
            System.out.println("2. Pay selected Bills");
            System.out.println("3. Pay all pending Bills");
            System.out.println("0. Back");

            int choice = input.readInt("Choose an option: ", 0, 3);

            switch (choice) {
                case 1 -> payOneBill();
                case 2 -> paySelectedBills();
                case 3 -> payAllPendingBills();
                case 0 -> back = true;
            }
        }
    }

    private void payOneBill() {
        String billId = input.readRequiredString("Bill ID: ");

        PaymentResult result = paymentService.payBill(billId);

        printPaymentResult(result);
    }

    private void paySelectedBills() {
        System.out.println(
                "Enter Bill IDs separated by commas."
        );

        String value = input.readRequiredString("Bill IDs: ");

        List<String> billIds = Arrays.stream(value.split(","))
                .map(String::trim)
                .toList();

        BatchPaymentResult result =
                paymentService.paySelectedBills(billIds);

        printBatchPaymentResult(result);
    }

    private void payAllPendingBills() {
        if (!input.readConfirmation(
                "Pay all pending bills in due-date order?"
        )) {
            System.out.println("Operation cancelled.");
            return;
        }

        BatchPaymentResult result =
                paymentService.payAllPendingBills();

        printBatchPaymentResult(result);
    }

    private void printPaymentResult(PaymentResult result) {
        if (result.isSuccessful()) {
            System.out.println("Payment successful.");
            System.out.println("Bill ID: " + result.getBillId());
            System.out.println(
                    "Transaction ID: " + result.getTransactionId()
            );
        } else {
            System.out.println("Payment failed.");
            System.out.println("Bill ID: " + result.getBillId());
            System.out.println("Reason: " + result.getMessage());
        }
    }

    private void printBatchPaymentResult(BatchPaymentResult result) {
        System.out.println("\n----------- PAYMENT SUMMARY ------------");

        for (PaymentResult paymentResult : result.getResults()) {
            printPaymentResult(paymentResult);
        }

        System.out.println("----------------------------------------");
        System.out.println("Successful: " + result.getSuccessCount());
        System.out.println("Failed    : " + result.getFailureCount());
        System.out.println("Total     : " + result.getResults().size());
        System.out.println("----------------------------------------");
    }


    private void showScheduleMenu() {
        boolean back = false;

        while (!back) {
            System.out.println("\n----------- PAYMENT SCHEDULE ------------");
            System.out.println("1. Create schedule");
            System.out.println("2. View all schedules");
            System.out.println("3. View schedules by Bill");
            System.out.println("4. Cancel schedule");
            System.out.println("5. Run due schedules");
            System.out.println("0. Back");

            int choice = input.readInt("Choose an option: ", 0, 5);

            switch (choice) {
                case 1 -> createSchedule();
                case 2 -> viewAllSchedules();
                case 3 -> viewSchedulesByBill();
                case 4 -> cancelSchedule();
                case 5 -> executeDueSchedules();
                case 0 -> back = true;
            }
        }
    }

    private void createSchedule() {
        String billId = input.readRequiredString("Bill ID: ");

        var scheduledAt = input.readDateTime(
                "Scheduled time (yyyy-MM-dd HH:mm): "
        );

        PaymentSchedule schedule = scheduleService.createSchedule(
                billId,
                scheduledAt
        );

        System.out.println("Schedule created successfully.");
        printSchedule(schedule);
    }

    private void viewAllSchedules() {
        List<PaymentSchedule> schedules =
                scheduleService.getAllSchedules();

        if (schedules.isEmpty()) {
            System.out.println("No schedules found.");
            return;
        }

        schedules.forEach(this::printSchedule);
    }

    private void viewSchedulesByBill() {
        String billId = input.readRequiredString("Bill ID: ");

        List<PaymentSchedule> schedules =
                scheduleService.getSchedulesByBillId(billId);

        if (schedules.isEmpty()) {
            System.out.println("No schedules found for this bill.");
            return;
        }

        schedules.forEach(this::printSchedule);
    }

    private void cancelSchedule() {
        String scheduleId = input.readRequiredString("Schedule ID: ");

        if (!input.readConfirmation("Cancel this schedule?")) {
            System.out.println("Operation cancelled.");
            return;
        }

        scheduleService.cancelSchedule(scheduleId);

        System.out.println("Schedule cancelled successfully.");
    }

    private void executeDueSchedules() {
        if (!input.readConfirmation(
                "Execute all schedules that are due now?"
        )) {
            System.out.println("Operation cancelled.");
            return;
        }

        BatchPaymentResult result =
                scheduleService.executeDueSchedules();

        printBatchPaymentResult(result);
    }

    private void printSchedule(PaymentSchedule schedule) {
        System.out.println("----------------------------------------");
        System.out.println("Schedule ID : " + schedule.getId());
        System.out.println("Bill ID     : " + schedule.getBillId());
        System.out.println(
                "Scheduled at: "
                        + schedule.getScheduledAt()
                        .format(DATE_TIME_FORMATTER)
        );
        System.out.println("Status      : " + schedule.getStatus());
        System.out.println("----------------------------------------");
    }


    private void showTransactionHistory() {
        System.out.println("\n----------- TRANSACTION HISTORY --------");

        // Transaction history is exposed through the service.
        List<Transaction> transactions = transactionService.getAllTransactions();

        if (transactions.isEmpty()) {
            System.out.println("No transactions found.");
            return;
        }

        transactions.stream()
                .sorted(
                        java.util.Comparator
                                .comparing(Transaction::getTimestamp)
                                .reversed()
                )
                .forEach(transaction -> {
                    System.out.println("----------------------------------------");
                    System.out.println("Transaction ID: " + transaction.getId());
                    System.out.println("Type          : " + transaction.getType());
                    System.out.println("Amount        : " + transaction.getAmount());
                    System.out.println(
                            "Balance before: " + transaction.getBalanceBefore()
                    );
                    System.out.println(
                            "Balance after : " + transaction.getBalanceAfter()
                    );
                    System.out.println("Reference ID  : " + transaction.getReferenceId());
                    System.out.println("Timestamp     : " + transaction.getTimestamp());
                    System.out.println("----------------------------------------");
                });
    }
}
