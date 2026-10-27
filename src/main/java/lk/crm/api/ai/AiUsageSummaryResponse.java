package lk.crm.api.ai;

public record AiUsageSummaryResponse(String billingPeriod, long inputUnits, long outputUnits,
                                     long totalUnits, long estimatedCostMinor, String currency, String mode) { }
