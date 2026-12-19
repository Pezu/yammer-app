package com.yammer.dto;

import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Row edit — the type is fixed at creation (it's baked into the generated name). */
public record OrderPointRequest(
        @NotBlank String name,
        // free label under the name on the waiter's tiles; blank = none
        String nickname,
        // the table's guests paid a downpayment (avans); null = unchanged
        Boolean downpayment,
        // ALLOW / CONFIRM / DISALLOW; null = unchanged
        String selfOrderMode,
        // discount on the table's bills, percent (0–100); null/0 = none
        BigDecimal discountPercent,
        UUID selfPayTypeId,
        boolean allowMultipleUsers,
        boolean keepOpen,
        List<UUID> paymentTypeIds,
        UUID menuId,
        UUID serviceOrderPointId,
        UUID printerId,
        UUID cashRegisterId) {
}
