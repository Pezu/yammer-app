package com.yammer.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Everything the backoffice dashboard shows for one location and date range. Money is
 * {@code sum(price × quantity)} of order lines; a line is paid when it carries a payment.
 * Payments and tips are attributed by the payment's own time and creator.
 */
public record DashboardResponse(
        Summary summary,
        /* gapless timeline: ordered amount + order count by order time, paid amount by payment time */
        List<Bucket> series,
        int bucketMinutes,
        List<TableRow> tables,
        List<ProductRow> products,
        List<WaiterRow> waiters,
        List<PaymentTypeRow> paymentTypes,
        /* the "final report": per waiter, card/cash takings and tips (CASH/CARD payment types only) */
        List<FinalRow> finalReport) {

    public record Summary(
            BigDecimal ordered, BigDecimal paid, BigDecimal tips, BigDecimal remaining,
            long orders, long payments, BigDecimal averageOrder,
            /* ordered on protocol tables (points that accept the PROTOCOL payment type) */
            BigDecimal orderedProtocol,
            /* settled with the PROTOCOL payment type (comped, no money) */
            BigDecimal paidProtocol,
            /* settled with the PO payment type (invoiced, paid through the bank) */
            BigDecimal paidPo) {
    }

    public record Bucket(String at, BigDecimal ordered, BigDecimal paid, long orders) {
    }

    public record TableRow(String table, boolean protocol, BigDecimal ordered, BigDecimal paidCash,
                           BigDecimal paidCard, BigDecimal paidProtocol, BigDecimal paidPo, BigDecimal paidOther,
                           BigDecimal tips,
                           BigDecimal remaining) {
    }

    public record ProductRow(String product, long quantity, BigDecimal sales) {
    }

    /** {@code username} is the login (the key for per-waiter exports); {@code waiter} is the display name. */
    public record WaiterRow(String username, String waiter, long orders, BigDecimal sales, BigDecimal paidCash,
                            BigDecimal paidCard, BigDecimal paidProtocol, BigDecimal paidPo, BigDecimal paidOther,
                            BigDecimal tipsCash, BigDecimal tipsCard, BigDecimal unsettled) {
    }

    public record PaymentTypeRow(String type, long count, BigDecimal amount, BigDecimal tips) {
    }

    /**
     * One thermal slip per waiter. {@code protocol} is goods given away and {@code po} is paid
     * through the bank, so both are shown but neither is part of {@code total} (what the waiter
     * hands over).
     */
    public record FinalRow(String waiter, BigDecimal paidCard, BigDecimal paidCash, BigDecimal tipCard,
                           BigDecimal tipCash, BigDecimal protocol, BigDecimal po, BigDecimal total) {
    }
}
