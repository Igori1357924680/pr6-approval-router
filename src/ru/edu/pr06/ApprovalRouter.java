package ru.edu.pr06;

public class ApprovalRouter {
    public static final long FINANCE_LIMIT = 500_000L;

    public ApprovalRoute route(long amount, boolean urgent, RiskLevel risk, boolean containsPersonalData) {
        // Защитные условия (контракты)
        if (amount < 0) {
            throw new IllegalArgumentException("amount must be >= 0, got " + amount);
        }
        if (risk == null) {
            throw new IllegalArgumentException("risk is null");
        }

        // R1: Персональные данные (высший приоритет)
        if (containsPersonalData) {
            return ApprovalRoute.SECURITY_REVIEW;
        }
        // R2: Высокий риск
        if (risk == RiskLevel.HIGH) {
            return ApprovalRoute.DIRECTOR_REVIEW;
        }
        // R3: Финансовый контроль (сумма >= лимита)
        if (amount >= FINANCE_LIMIT) {
            return ApprovalRoute.FINANCE_REVIEW;
        }
        // R4: Срочная заявка (и сумма меньше лимита)
        if (urgent && amount < FINANCE_LIMIT) {
            return ApprovalRoute.FAST_TRACK;
        }
        // R5: Стандартный маршрут (fallback)
        return ApprovalRoute.STANDARD;
    }

    // ================= ЧАСТЬ А (Вариант 1) =================
    public boolean requiresImmediateAttention(boolean urgent, RiskLevel risk) {
        if (risk == null) {
            throw new IllegalArgumentException("risk is null");
        }
        return urgent || risk == RiskLevel.HIGH;
    }

    // ================= ЧАСТЬ Б (Вариант 1) =================
    public String getRouteDescription(ApprovalRoute route) {
        if (route == null) {
            throw new IllegalArgumentException("route is null");
        }
        return switch (route) {
            case STANDARD -> "Стандартный маршрут";
            case FAST_TRACK -> "Ускоренный маршрут";
            case FINANCE_REVIEW -> "Финансовый контроль";
            case DIRECTOR_REVIEW -> "Директорский контроль";
            case SECURITY_REVIEW -> "Проверка безопасности";
        };
    }
}