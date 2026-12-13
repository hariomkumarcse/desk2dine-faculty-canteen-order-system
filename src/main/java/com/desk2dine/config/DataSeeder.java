package com.desk2dine.config;

import com.desk2dine.dto.OrderForm;
import com.desk2dine.dto.OrderLineForm;
import com.desk2dine.model.CanteenOrder;
import com.desk2dine.model.MenuItem;
import com.desk2dine.model.PaymentMethod;
import com.desk2dine.model.Role;
import com.desk2dine.model.User;
import com.desk2dine.repository.MenuItemRepository;
import com.desk2dine.service.OrderService;
import com.desk2dine.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** First-run setup: staff account, starter menu and (optionally) demo data. Safe to run on every start. */
@Component
public class DataSeeder implements CommandLineRunner {

    private final UserService users;
    private final OrderService orders;
    private final MenuItemRepository menu;

    @Value("${desk2dine.bootstrap.staff-username:canteen}")
    private String staffUsername;
    @Value("${desk2dine.bootstrap.staff-password:canteen123}")
    private String staffPassword;
    @Value("${desk2dine.bootstrap.staff-name:Canteen Counter}")
    private String staffName;
    @Value("${desk2dine.seed-demo-data:false}")
    private boolean seedDemo;

    public DataSeeder(UserService users, OrderService orders, MenuItemRepository menu) {
        this.users = users;
        this.orders = orders;
        this.menu = menu;
    }

    @Override
    public void run(String... args) {
        User staff;
        if (users.usernameTaken(staffUsername)) {
            staff = users.require(staffUsername);
        } else {
            staff = users.createUser(staffUsername, staffName, "Canteen", null, staffPassword, Role.STAFF);
        }

        if (menu.count() == 0) {
            seedMenu();
        }

        if (seedDemo && !users.usernameTaken("faculty")) {
            User faculty = users.createUser("faculty", "Dr. Anita Sharma", "Computer Science",
                    "9876543210", "faculty123", Role.FACULTY);
            seedDemoOrders(faculty, staff);
        }
    }

    private void seedMenu() {
        add("Tea", "Beverages", "15");
        add("Coffee", "Beverages", "20");
        add("Cold Coffee", "Beverages", "45");
        add("Lemon Tea", "Beverages", "20");
        add("Buttermilk", "Beverages", "20");
        add("Samosa", "Snacks", "15");
        add("Bread Pakora", "Snacks", "20");
        add("Veg Sandwich", "Snacks", "40");
        add("Poha", "Snacks", "30");
        add("Maggi", "Snacks", "40");
        add("Pav Bhaji", "Snacks", "60");
        add("Veg Thali", "Meals", "90");
        add("Rajma Chawal", "Meals", "70");
        add("Chole Bhature", "Meals", "70");
        add("Paneer Paratha", "Meals", "60");
        add("Gulab Jamun", "Desserts", "25");
        add("Ice Cream", "Desserts", "30");
    }

    private void add(String name, String category, String price) {
        menu.save(new MenuItem(name, category, new BigDecimal(price)));
    }

    private void seedDemoOrders(User faculty, User staff) {
        // 1) just placed
        CanteenOrder o1 = orders.placeOrder(faculty, form("Room 204, CS Block", "Less sugar in the tea, please",
                line("Tea", 2), line("Samosa", 2)));

        // 2) delivered, waiting for faculty to acknowledge
        CanteenOrder o2 = orders.placeOrder(faculty, form("Staff Room, Main Building", null,
                line("Veg Sandwich", 1), line("Cold Coffee", 1)));
        orders.markDelivered(o2.getId(), staff);

        // 3) billed, waiting for faculty to pay
        CanteenOrder o3 = orders.placeOrder(faculty, form("HOD Office, CS Block", "Meeting at 4 PM",
                line("Tea", 4), line("Bread Pakora", 4)));
        orders.markDelivered(o3.getId(), staff);
        orders.acknowledgeReceipt(o3.getId(), faculty);
        orders.generateBill(o3.getId(), staff, new BigDecimal("140.00"), null);

        // 4) fully completed
        CanteenOrder o4 = orders.placeOrder(faculty, form("Room 204, CS Block", null,
                line("Veg Thali", 1)));
        orders.markDelivered(o4.getId(), staff);
        orders.acknowledgeReceipt(o4.getId(), faculty);
        orders.generateBill(o4.getId(), staff, new BigDecimal("90.00"), "Lunch");
        orders.confirmPayment(o4.getId(), faculty, PaymentMethod.UPI);
        orders.complete(o4.getId(), staff);
    }

    private OrderForm form(String location, String notes, OrderLineForm... lines) {
        OrderForm f = new OrderForm();
        f.setDeliveryLocation(location);
        f.setNotes(notes);
        for (OrderLineForm l : lines) {
            f.getLines().add(l);
        }
        return f;
    }

    private OrderLineForm line(String itemName, int qty) {
        MenuItem m = menu.findFirstByNameIgnoreCase(itemName)
                .orElseThrow(() -> new IllegalStateException("Seed item missing: " + itemName));
        return new OrderLineForm(m.getId(), qty);
    }
}
