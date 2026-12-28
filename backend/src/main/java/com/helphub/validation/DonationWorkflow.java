package com.helphub.validation;

public final class DonationWorkflow {
    private DonationWorkflow() {}
    public static boolean canWithdraw(String status) {
        return "PENDING".equals(status);
    }
    public static boolean transition(String current,String next) {
        return (current==null || "PENDING".equals(current)) && "APPROVED".equals(next)
            || "APPROVED".equals(current) && "RECEIVED".equals(next)
            || "RECEIVED".equals(current) && "COMPLETED".equals(next);
    }
}
