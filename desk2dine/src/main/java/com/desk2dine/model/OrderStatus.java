package com.desk2dine.model;

import java.util.List;

/**
 * Order life cycle:  Placed -> Delivered -> Received -> Billed -> Paid -> Completed
 * (CANCELLED is a side exit that is only possible while the order is still PLACED.)
 */
public enum OrderStatus {

    PLACED("Placed", "bi-bag-check", 0, Role.STAFF,
            "The canteen is preparing your order.",
            "Prepare this order and deliver it to the faculty member."),
    DELIVERED("Delivered", "bi-truck", 1, Role.FACULTY,
            "Your order has been delivered. Please confirm that you received it.",
            "Delivered. Waiting for the faculty member to acknowledge receipt."),
    RECEIVED("Received", "bi-box-seam", 2, Role.STAFF,
            "Receipt confirmed. The canteen is preparing your bill.",
            "Receipt acknowledged. Generate the bill for this order."),
    BILLED("Billed", "bi-receipt", 3, Role.FACULTY,
            "Your bill is ready. Pay the canteen, then confirm the payment here.",
            "Bill sent. Waiting for the faculty member to pay and confirm."),
    PAID("Paid", "bi-wallet2", 4, Role.STAFF,
            "Payment confirmed. Waiting for the canteen to close the order.",
            "Faculty confirmed payment. Check that you received it, then mark the order completed."),
    COMPLETED("Completed", "bi-patch-check", 5, null,
            "This order is complete. Thank you!",
            "This order is complete."),
    CANCELLED("Cancelled", "bi-x-circle", -1, null,
            "This order was cancelled.",
            "This order was cancelled.");

    private final String label;
    private final String icon;
    private final int step;
    private final Role awaiting;
    private final String facultyHint;
    private final String staffHint;

    OrderStatus(String label, String icon, int step, Role awaiting, String facultyHint, String staffHint) {
        this.label = label;
        this.icon = icon;
        this.step = step;
        this.awaiting = awaiting;
        this.facultyHint = facultyHint;
        this.staffHint = staffHint;
    }

    /** The six steps shown in the progress tracker. */
    public static List<OrderStatus> flow() {
        return List.of(PLACED, DELIVERED, RECEIVED, BILLED, PAID, COMPLETED);
    }

    public String getLabel() {
        return label;
    }

    public String getIcon() {
        return icon;
    }

    public int getStep() {
        return step;
    }

    public String getFacultyHint() {
        return facultyHint;
    }

    public String getStaffHint() {
        return staffHint;
    }

    public String getCssClass() {
        return name().toLowerCase();
    }

    /** Order is still moving through the workflow. */
    public boolean isOpen() {
        return this != COMPLETED && this != CANCELLED;
    }

    public boolean isAwaitingFaculty() {
        return awaiting == Role.FACULTY;
    }

    public boolean isAwaitingStaff() {
        return awaiting == Role.STAFF;
    }
}
