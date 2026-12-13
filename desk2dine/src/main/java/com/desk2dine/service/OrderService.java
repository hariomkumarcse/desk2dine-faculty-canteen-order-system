package com.desk2dine.service;

import com.desk2dine.dto.OrderForm;
import com.desk2dine.dto.OrderLineForm;
import com.desk2dine.model.CanteenOrder;
import com.desk2dine.model.MenuItem;
import com.desk2dine.model.OrderItem;
import com.desk2dine.model.OrderStatus;
import com.desk2dine.model.PaymentMethod;
import com.desk2dine.model.Role;
import com.desk2dine.model.User;
import com.desk2dine.repository.MenuItemRepository;
import com.desk2dine.repository.OrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * All business rules of the order workflow live here:
 * Placed -> Delivered -> Received -> Billed -> Paid -> Completed.
 * Every transition checks the current status and who is allowed to perform it.
 */
@Service
public class OrderService {

    private static final BigDecimal MAX_BILL = new BigDecimal("1000000");
    private static final int MAX_ROWS_ON_DASHBOARD = 300;

    private final OrderRepository orders;
    private final MenuItemRepository menuItems;

    public OrderService(OrderRepository orders, MenuItemRepository menuItems) {
        this.orders = orders;
        this.menuItems = menuItems;
    }

    // =====================================================================
    // Faculty actions
    // =====================================================================

    @Transactional
    public CanteenOrder placeOrder(User faculty, OrderForm form) {
        Map<Long, Integer> merged = new LinkedHashMap<>();
        for (OrderLineForm line : form.getLines()) {
            if (line == null || line.getMenuItemId() == null) {
                continue;
            }
            int qty = line.getQuantity() == null ? 0 : line.getQuantity();
            if (qty < 1 || qty > 100) {
                throw new IllegalArgumentException("Quantity must be between 1 and 100.");
            }
            merged.merge(line.getMenuItemId(), qty, Integer::sum);
        }
        if (merged.isEmpty()) {
            throw new IllegalArgumentException("Please add at least one item to your order.");
        }

        CanteenOrder order = new CanteenOrder();
        order.setFaculty(faculty);
        order.setDeliveryLocation(form.getDeliveryLocation().trim());
        order.setDeliverBy(form.getDeliverBy());
        String notes = form.getNotes() == null ? "" : form.getNotes().trim();
        order.setNotes(notes.isEmpty() ? null : notes);

        for (Map.Entry<Long, Integer> e : merged.entrySet()) {
            MenuItem m = menuItems.findById(e.getKey())
                    .orElseThrow(() -> new IllegalArgumentException("One of the selected items no longer exists."));
            if (!m.isAvailable()) {
                throw new IllegalArgumentException(m.getName() + " is currently unavailable.");
            }
            if (e.getValue() > 100) {
                throw new IllegalArgumentException("Quantity must be between 1 and 100.");
            }
            order.addItem(new OrderItem(m.getName(), m.getPrice(), e.getValue()));
        }

        order.setStatus(OrderStatus.PLACED);
        order.setPlacedAt(LocalDateTime.now());
        order.addHistory(OrderStatus.PLACED, faculty.getFullName(), "Order placed for " + order.getDeliveryLocation());
        return orders.save(order);
    }

    /** Faculty acknowledges that the delivered order reached them. DELIVERED -> RECEIVED */
    @Transactional
    public CanteenOrder acknowledgeReceipt(Long id, User faculty) {
        CanteenOrder o = findOwned(id, faculty);
        require(o, OrderStatus.DELIVERED, "acknowledge receipt");
        o.setStatus(OrderStatus.RECEIVED);
        o.setReceivedAt(LocalDateTime.now());
        o.addHistory(OrderStatus.RECEIVED, faculty.getFullName(), "Receipt acknowledged by faculty");
        return o;
    }

    /** Faculty confirms they have paid the billed amount. BILLED -> PAID */
    @Transactional
    public CanteenOrder confirmPayment(Long id, User faculty, PaymentMethod method) {
        CanteenOrder o = findOwned(id, faculty);
        require(o, OrderStatus.BILLED, "confirm payment");
        if (method == null) {
            throw new IllegalArgumentException("Please choose how you paid.");
        }
        o.setStatus(OrderStatus.PAID);
        o.setPaymentMethod(method);
        o.setPaidAt(LocalDateTime.now());
        o.addHistory(OrderStatus.PAID, faculty.getFullName(),
                "Payment of ₹" + o.getBillAmount().toPlainString() + " confirmed via " + method.getLabel());
        return o;
    }

    /** Faculty may withdraw an order until the canteen has delivered it. PLACED -> CANCELLED */
    @Transactional
    public CanteenOrder cancel(Long id, User faculty) {
        CanteenOrder o = findOwned(id, faculty);
        require(o, OrderStatus.PLACED, "cancel");
        o.setStatus(OrderStatus.CANCELLED);
        o.setCancelledAt(LocalDateTime.now());
        o.addHistory(OrderStatus.CANCELLED, faculty.getFullName(), "Cancelled by faculty before delivery");
        return o;
    }

    // =====================================================================
    // Canteen staff actions
    // =====================================================================

    /** PLACED -> DELIVERED */
    @Transactional
    public CanteenOrder markDelivered(Long id, User staff) {
        CanteenOrder o = find(id);
        require(o, OrderStatus.PLACED, "mark as delivered");
        o.setStatus(OrderStatus.DELIVERED);
        o.setDeliveredAt(LocalDateTime.now());
        o.addHistory(OrderStatus.DELIVERED, staff.getFullName(), "Delivered to " + o.getDeliveryLocation());
        return o;
    }

    /** Staff records the bill amount. RECEIVED -> BILLED */
    @Transactional
    public CanteenOrder generateBill(Long id, User staff, BigDecimal amount, String note) {
        CanteenOrder o = find(id);
        require(o, OrderStatus.RECEIVED, "generate a bill");
        if (amount == null || amount.signum() <= 0 || amount.compareTo(MAX_BILL) > 0) {
            throw new IllegalArgumentException("Enter a bill amount greater than 0.");
        }
        BigDecimal bill = amount.setScale(2, RoundingMode.HALF_UP);
        String cleanNote = note == null ? "" : note.trim();
        if (cleanNote.length() > 500) {
            throw new IllegalArgumentException("Bill note is too long (max 500 characters).");
        }
        o.setBillAmount(bill);
        o.setBillNote(cleanNote.isEmpty() ? null : cleanNote);
        o.setStatus(OrderStatus.BILLED);
        o.setBilledAt(LocalDateTime.now());
        o.addHistory(OrderStatus.BILLED, staff.getFullName(), "Bill generated: ₹" + bill.toPlainString());
        return o;
    }

    /** Staff has verified the payment and closes the order. PAID -> COMPLETED */
    @Transactional
    public CanteenOrder complete(Long id, User staff) {
        CanteenOrder o = find(id);
        require(o, OrderStatus.PAID, "complete");
        o.setStatus(OrderStatus.COMPLETED);
        o.setCompletedAt(LocalDateTime.now());
        o.addHistory(OrderStatus.COMPLETED, staff.getFullName(), "Payment received - order closed");
        return o;
    }

    // =====================================================================
    // Queries
    // =====================================================================

    /** Faculty can only open their own orders; staff can open any. Wrong id and wrong owner both give 404. */
    @Transactional(readOnly = true)
    public CanteenOrder getForUser(Long id, User user) {
        CanteenOrder o = find(id);
        if (user.getRole() == Role.FACULTY && !o.getFaculty().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return o;
    }

    @Transactional(readOnly = true)
    public List<CanteenOrder> listForFaculty(User faculty) {
        return orders.findByFacultyOrderByPlacedAtDesc(faculty);
    }

    @Transactional(readOnly = true)
    public List<CanteenOrder> listAll() {
        return orders.findAllByOrderByPlacedAtDesc();
    }

    public List<CanteenOrder> filterForFaculty(List<CanteenOrder> all, String filter) {
        String f = filter == null ? "open" : filter;
        return all.stream().filter(o -> switch (f) {
            case "all" -> true;
            case "action" -> o.getStatus().isAwaitingFaculty();
            case "closed" -> !o.getStatus().isOpen();
            default -> o.getStatus().isOpen();
        }).limit(MAX_ROWS_ON_DASHBOARD).toList();
    }

    public List<CanteenOrder> filterForStaff(List<CanteenOrder> all, String status, String query) {
        String s = status == null ? "action" : status;
        OrderStatus specific = null;
        if (!s.equals("all") && !s.equals("open") && !s.equals("action")) {
            try {
                specific = OrderStatus.valueOf(s.toUpperCase());
            } catch (IllegalArgumentException ex) {
                s = "action";
            }
        }
        final String mode = s;
        final OrderStatus wanted = specific;
        final String needle = query == null ? "" : query.trim().toLowerCase();

        return all.stream()
                .filter(o -> {
                    if (wanted != null) return o.getStatus() == wanted;
                    return switch (mode) {
                        case "all" -> true;
                        case "open" -> o.getStatus().isOpen();
                        default -> o.getStatus().isAwaitingStaff();
                    };
                })
                .filter(o -> needle.isEmpty() || matches(o, needle))
                .limit(MAX_ROWS_ON_DASHBOARD)
                .toList();
    }

    public Map<String, Object> facultyStats(List<CanteenOrder> mine) {
        YearMonth thisMonth = YearMonth.now();
        long open = mine.stream().filter(o -> o.getStatus().isOpen()).count();
        long needsAction = mine.stream().filter(o -> o.getStatus().isAwaitingFaculty()).count();
        BigDecimal due = mine.stream()
                .filter(o -> o.getStatus() == OrderStatus.BILLED)
                .map(CanteenOrder::getBillAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal spent = mine.stream()
                .filter(o -> o.getStatus() == OrderStatus.PAID || o.getStatus() == OrderStatus.COMPLETED)
                .filter(o -> o.getPaidAt() != null && YearMonth.from(o.getPaidAt()).equals(thisMonth))
                .map(CanteenOrder::getBillAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("open", open);
        stats.put("needsAction", needsAction);
        stats.put("due", due);
        stats.put("spent", spent);
        return stats;
    }

    public Map<String, Object> staffStats(List<CanteenOrder> all) {
        LocalDate today = LocalDate.now();
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("toDeliver", countStatus(all, OrderStatus.PLACED));
        stats.put("toBill", countStatus(all, OrderStatus.RECEIVED));
        stats.put("toComplete", countStatus(all, OrderStatus.PAID));
        stats.put("waitingOnFaculty", countStatus(all, OrderStatus.DELIVERED) + countStatus(all, OrderStatus.BILLED));
        stats.put("collectedToday", all.stream()
                .filter(o -> o.getStatus() == OrderStatus.PAID || o.getStatus() == OrderStatus.COMPLETED)
                .filter(o -> o.getPaidAt() != null && o.getPaidAt().toLocalDate().equals(today))
                .map(CanteenOrder::getBillAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        return stats;
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private long countStatus(List<CanteenOrder> all, OrderStatus status) {
        return all.stream().filter(o -> o.getStatus() == status).count();
    }

    private boolean matches(CanteenOrder o, String needle) {
        return contains(o.getOrderNumber(), needle)
                || contains(o.getFaculty().getFullName(), needle)
                || contains(o.getFaculty().getDepartment(), needle)
                || contains(o.getDeliveryLocation(), needle)
                || contains(o.getItemSummary(), needle);
    }

    private boolean contains(String haystack, String needle) {
        return haystack != null && haystack.toLowerCase().contains(needle);
    }

    private CanteenOrder find(Long id) {
        return orders.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private CanteenOrder findOwned(Long id, User faculty) {
        CanteenOrder o = find(id);
        if (!o.getFaculty().getId().equals(faculty.getId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return o;
    }

    private void require(CanteenOrder o, OrderStatus expected, String action) {
        if (o.getStatus() != expected) {
            throw new IllegalStateException("Cannot " + action + ": order " + o.getOrderNumber()
                    + " is already '" + o.getStatus().getLabel() + "'. Please refresh the page.");
        }
    }
}
