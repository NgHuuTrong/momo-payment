package com.billpayment;

import com.billpayment.cli.ConsoleApp;
import com.billpayment.domain.model.Wallet;
import com.billpayment.repository.impl.InMemoryBillRepository;
import com.billpayment.repository.impl.InMemoryPaymentScheduleRepository;
import com.billpayment.repository.impl.InMemoryTransactionRepository;
import com.billpayment.repository.impl.InMemoryWalletRepository;
import com.billpayment.service.BillService;
import com.billpayment.service.PaymentScheduleService;
import com.billpayment.service.PaymentService;
import com.billpayment.service.TransactionService;
import com.billpayment.service.WalletService;

import java.time.Clock;
import java.util.Scanner;

public class Main {

    public static final String WALLET_ID = "wallet-1";

    public static void main(String[] args) {
        // 1. Initialize repositories.
        InMemoryWalletRepository walletRepository =
                new InMemoryWalletRepository();

        InMemoryBillRepository billRepository =
                new InMemoryBillRepository();

        InMemoryTransactionRepository transactionRepository =
                new InMemoryTransactionRepository();

        InMemoryPaymentScheduleRepository scheduleRepository =
                new InMemoryPaymentScheduleRepository();

        // 2. Initialize the wallet.
        Wallet wallet = new Wallet(WALLET_ID, 0L);
        walletRepository.save(wallet);

        // 3. Initialize clock.
        Clock clock = Clock.systemDefaultZone();

        // 4. Initialize services.
        WalletService walletService = new WalletService(
                walletRepository,
                transactionRepository,
                clock
        );

        BillService billService = new BillService(
                billRepository,
                scheduleRepository
        );

        PaymentService paymentService = new PaymentService(
                walletRepository,
                billRepository,
                transactionRepository,
                WALLET_ID,
                clock
        );

        PaymentScheduleService scheduleService =
                new PaymentScheduleService(
                        billRepository,
                        scheduleRepository,
                        paymentService,
                        clock
                );

        TransactionService transactionService =
                new TransactionService(transactionRepository);

        // 5. Start CLI.
        Scanner scanner = new Scanner(System.in);

        ConsoleApp app = new ConsoleApp(
                walletService,
                billService,
                paymentService,
                scheduleService,
                transactionService,
                scanner
        );

        app.run();
    }
}
