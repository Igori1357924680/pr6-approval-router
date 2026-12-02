package ru.edu.pr06;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

public class SelfCheck {

    private static int passed = 0;
    private static int failed = 0;

    public static void main(String[] args) throws Exception {
        runUnitChecks();
        runDataDriven();
        runInteractive();

        System.out.println();
        System.out.println("ИТОГО: PASS=" + passed + ", FAIL=" + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void runUnitChecks() {
        // ВАЖНО: создаем объект класса ApprovalRouter, а не ApprovalRoute!
        ApprovalRouter router = new ApprovalRouter();

        // 1. Базовые сценарии (5)
        check("R1/Security", router.route(10_000, false, RiskLevel.LOW, true) == ApprovalRoute.SECURITY_REVIEW);
        check("R2/Director", router.route(10_000, false, RiskLevel.HIGH, false) == ApprovalRoute.DIRECTOR_REVIEW);
        check("R3/Finance", router.route(500_000, false, RiskLevel.LOW, false) == ApprovalRoute.FINANCE_REVIEW);
        check("R4/FastTrack", router.route(10_000, true, RiskLevel.LOW, false) == ApprovalRoute.FAST_TRACK);
        check("R5/Standard", router.route(10_000, false, RiskLevel.LOW, false) == ApprovalRoute.STANDARD);

        // 2. Пересечения (3)
        check("Intersect/Personal+HIGH", router.route(10_000, false, RiskLevel.HIGH, true) == ApprovalRoute.SECURITY_REVIEW);
        check("Intersect/Urgent+HIGH", router.route(10_000, true, RiskLevel.HIGH, false) == ApprovalRoute.DIRECTOR_REVIEW);
        check("Intersect/Finance+Urgent", router.route(500_000, true, RiskLevel.LOW, false) == ApprovalRoute.FINANCE_REVIEW);

        // 3. Границы R3 (2)
        check("Boundary/R3-1", router.route(499_999, false, RiskLevel.LOW, false) == ApprovalRoute.STANDARD);
        check("Boundary/R3", router.route(500_000, false, RiskLevel.LOW, false) == ApprovalRoute.FINANCE_REVIEW);

        // 4. MEDIUM и защитные условия (2)
        check("Medium/Skip", router.route(10_000, false, RiskLevel.MEDIUM, false) == ApprovalRoute.STANDARD);
        expectThrow("Contract/NegativeAmount", () -> router.route(-100, false, RiskLevel.LOW, false), "amount must be >= 0");

        // 5. Часть А (1 проверка)
        check("PartA/Attention", router.requiresImmediateAttention(true, RiskLevel.LOW) == true);

        // 6. Часть Б (1 проверка)
        check("PartB/Desc", router.getRouteDescription(ApprovalRoute.FINANCE_REVIEW).equals("Финансовый контроль"));
    }

    private static void runDataDriven() {
        Path csv = Path.of("data", "sample.csv");
        if (!Files.exists(csv)) {
            System.out.println("SKIP data-driven: файл " + csv + " не найден");
            return;
        }
        int idx = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(csv.toFile()))) {
            String line;
            boolean isFirstLine = true;
            while ((line = br.readLine()) != null) {
                if (isFirstLine) { isFirstLine = false; continue; } // Пропуск заголовка
                if (line.isBlank()) continue;
                idx++;
                String[] cols = line.split(";", -1);
                if (cols.length != 5) {
                    fail("data/" + idx + ": неверный формат CSV (ожидалось 5 колонок)");
                    continue;
                }
                try {
                    long amount = Long.parseLong(cols[0].trim());
                    boolean urgent = Boolean.parseBoolean(cols[1].trim());
                    RiskLevel risk = RiskLevel.valueOf(cols[2].trim());
                    boolean personal = Boolean.parseBoolean(cols[3].trim());
                    String expect = cols[4].trim();

                    ApprovalRouter router = new ApprovalRouter();
                    ApprovalRoute actual = router.route(amount, urgent, risk, personal);

                    if (actual.name().equals(expect)) {
                        pass("data/" + idx);
                    } else {
                        fail("data/" + idx + ": ожидалось [" + expect + "], получено [" + actual.name() + "]");
                    }
                } catch (Exception e) {
                    fail("data/" + idx + ": ошибка парсинга строки: " + line + " (" + e.getMessage() + ")");
                }
            }
        } catch (IOException e) {
            fail("data-driven: ошибка чтения " + csv + ": " + e.getMessage());
        }
    }

    private static void runInteractive() {
        Scanner sc = new Scanner(System.in);
        ApprovalRouter router = new ApprovalRouter();
        System.out.println();
        System.out.println("Интерактивный режим. Введите параметры заявки (amount urgent risk personal) или 'exit':");
        while (sc.hasNextLine()) {
            String line = sc.nextLine().trim();
            if (line.isEmpty() || "exit".equalsIgnoreCase(line)) {
                break;
            }
            String[] parts = line.split("\\s+");
            if (parts.length != 4) {
                System.out.println("  Ожидается 4 параметра: amount urgent risk personal");
                continue;
            }
            try {
                long amount = Long.parseLong(parts[0]);
                boolean urgent = Boolean.parseBoolean(parts[1]);
                RiskLevel risk = RiskLevel.valueOf(parts[2].toUpperCase());
                boolean personal = Boolean.parseBoolean(parts[3]);

                ApprovalRoute result = router.route(amount, urgent, risk, personal);
                System.out.printf("  Результат: %s%n", result);
            } catch (Exception e) {
                System.out.println("  Ошибка: " + e.getMessage());
            }
        }
    }

    private static void pass(String name) { passed++; System.out.println("PASS " + name); }
    private static void fail(String name) { failed++; System.out.println("FAIL " + name); }
    private static void check(String name, boolean cond) { if (cond) pass(name); else fail(name); }

    private interface ThrowingRunnable { void run() throws Exception; }

    private static void expectThrow(String name, ThrowingRunnable r, String keyword) {
        try {
            r.run();
            fail(name + " (ожидалось исключение)");
        } catch (IllegalArgumentException e) {
            String msg = e.getMessage() == null ? "" : e.getMessage();
            if (msg.contains(keyword)) pass(name);
            else fail(name + " (ожидалось '" + keyword + "', получено: " + msg + ")");
        } catch (Exception e) {
            fail(name + " (ожидался IllegalArgumentException)");
        }
    }
}