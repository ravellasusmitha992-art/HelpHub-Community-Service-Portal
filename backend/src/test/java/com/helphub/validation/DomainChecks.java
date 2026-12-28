package com.helphub.validation;

import com.helphub.security.SigningKeys;
import java.math.BigDecimal;

/** Dependency-free checks for environments where Maven is not yet installed. */
public final class DomainChecks {
    private static int checks;

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError(label);
        checks++;
    }

    public static void main(String[] args) {
        check(InputRules.email(" A@Example.test ").equals("a@example.test"), "email normalization");
        check(!InputRules.validPassword("é".repeat(37)), "BCrypt byte limit");
        check(InputRules.publicRole(null).equals("USER"), "default role");
        check(HelpRequestInput.from(" Food ", " Details ", " Guntur ").location().equals("Guntur"), "request normalization");
        check(HelpRequestWorkflow.ngoTransition("PENDING","APPROVED"), "request approval");
        check(!HelpRequestWorkflow.ngoTransition("PENDING","COMPLETED"), "no skipped request state");
        check(DonationRules.validMoney(new BigDecimal("999999999.99")), "maximum donation");
        check(!DonationRules.validMoney(new BigDecimal("1.001")), "monetary precision");
        check(!DonationRules.validMoney(new BigDecimal("1E+1000")), "monetary overflow");
        check(VolunteerTaskInput.from(" Task ",null," Guntur ",null).volunteerName().isEmpty(), "unassigned task");
        check(VolunteerTaskWorkflow.administratorTransition("AVAILABLE","IN_PROGRESS"), "admin task start");
        check(!VolunteerTaskWorkflow.administratorTransition("AVAILABLE","COMPLETED"), "no skipped task state");
        check(SigningKeys.keyBytes("").length == 32, "random signing key size");
        check(!java.util.Arrays.equals(SigningKeys.keyBytes(""),SigningKeys.keyBytes("")), "random key uniqueness");
        check(VolunteerAvailability.isActive("ASSIGNED"), "assigned volunteer busy");
        check(!VolunteerAvailability.isActive("COMPLETED"), "completed volunteer available");
        check(!VolunteerAvailability.isActive(null), "missing task status");
        check(PickupInput.from(" Address ",java.time.LocalDate.of(2027,1,2),java.time.LocalTime.NOON,java.time.LocalDateTime.of(2027,1,1,12,0)).address().equals("Address"), "pickup address normalization");
        check(DonationWorkflow.canWithdraw("PENDING") && !DonationWorkflow.transition("CANCELLED","APPROVED"), "withdrawal terminal state");
        System.out.println("Passed " + checks + " domain checks.");
    }
}
