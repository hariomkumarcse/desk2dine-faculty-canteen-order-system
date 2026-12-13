package com.desk2dine.controller;

import com.desk2dine.dto.OrderForm;
import com.desk2dine.dto.OrderLineForm;
import com.desk2dine.model.CanteenOrder;
import com.desk2dine.model.MenuItem;
import com.desk2dine.model.OrderItem;
import com.desk2dine.model.PaymentMethod;
import com.desk2dine.model.User;
import com.desk2dine.service.MenuService;
import com.desk2dine.service.OrderService;
import com.desk2dine.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/faculty")
public class FacultyController {

    private final OrderService orderService;
    private final MenuService menuService;
    private final UserService userService;

    public FacultyController(OrderService orderService, MenuService menuService, UserService userService) {
        this.orderService = orderService;
        this.menuService = menuService;
        this.userService = userService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(defaultValue = "open") String filter, Principal principal, Model model) {
        User me = userService.require(principal.getName());
        List<CanteenOrder> mine = orderService.listForFaculty(me);
        model.addAttribute("orders", orderService.filterForFaculty(mine, filter));
        model.addAttribute("stats", orderService.facultyStats(mine));
        model.addAttribute("filter", filter);
        model.addAttribute("activePage", "dashboard");
        return "faculty/dashboard";
    }

    // ---------------------------------------------------------------- place an order

    @GetMapping("/orders/new")
    public String newOrder(@RequestParam(required = false) Long reorder, Principal principal, Model model) {
        User me = userService.require(principal.getName());
        OrderForm form = new OrderForm();

        List<CanteenOrder> mine = orderService.listForFaculty(me);
        if (!mine.isEmpty()) {
            form.setDeliveryLocation(mine.get(0).getDeliveryLocation());
        }
        if (reorder != null) {
            CanteenOrder source = orderService.getForUser(reorder, me);
            form.setDeliveryLocation(source.getDeliveryLocation());
            for (OrderItem item : source.getItems()) {
                menuService.findAvailableByName(item.getItemName())
                        .ifPresent(m -> form.getLines().add(new OrderLineForm(m.getId(), item.getQuantity())));
            }
        }
        return prepareOrderForm(model, form);
    }

    @PostMapping("/orders")
    public String createOrder(@Valid @ModelAttribute("orderForm") OrderForm form, BindingResult result,
                              Principal principal, Model model, RedirectAttributes redirect) {
        User me = userService.require(principal.getName());
        if (!result.hasErrors()) {
            try {
                CanteenOrder order = orderService.placeOrder(me, form);
                redirect.addFlashAttribute("success",
                        "Order " + order.getOrderNumber() + " placed. The canteen has been notified.");
                return "redirect:/faculty/orders/" + order.getId();
            } catch (IllegalArgumentException e) {
                model.addAttribute("formError", e.getMessage());
            }
        }
        return prepareOrderForm(model, form);
    }

    private String prepareOrderForm(Model model, OrderForm form) {
        if (!model.containsAttribute("orderForm")) {
            model.addAttribute("orderForm", form);
        }
        model.addAttribute("menuByCategory", menuService.availableByCategory());
        model.addAttribute("initialCart", initialCart(form));
        model.addAttribute("activePage", "new");
        return "faculty/new-order";
    }

    private List<Map<String, Object>> initialCart(OrderForm form) {
        List<Map<String, Object>> cart = new ArrayList<>();
        for (OrderLineForm l : form.getLines()) {
            if (l != null && l.getMenuItemId() != null && l.getQuantity() != null) {
                Map<String, Object> row = new HashMap<>();
                row.put("id", String.valueOf(l.getMenuItemId()));
                row.put("qty", l.getQuantity());
                cart.add(row);
            }
        }
        return cart;
    }

    // ---------------------------------------------------------------- track an order

    @GetMapping("/orders/{id}")
    public String detail(@PathVariable Long id, Principal principal, Model model) {
        User me = userService.require(principal.getName());
        CanteenOrder order = orderService.getForUser(id, me);
        model.addAttribute("order", order);
        model.addAttribute("basePath", "/faculty/orders/" + id);
        model.addAttribute("staffView", false);
        model.addAttribute("paymentMethods", PaymentMethod.values());
        model.addAttribute("activePage", "dashboard");
        return "orders/detail";
    }

    @PostMapping("/orders/{id}/receive")
    public String receive(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        User me = userService.require(principal.getName());
        return run(id, redirect, "Thanks! Receipt confirmed. The canteen will send your bill.",
                () -> orderService.acknowledgeReceipt(id, me));
    }

    @PostMapping("/orders/{id}/pay")
    public String pay(@PathVariable Long id, @RequestParam PaymentMethod method, Principal principal,
                      RedirectAttributes redirect) {
        User me = userService.require(principal.getName());
        return run(id, redirect, "Payment confirmed. The canteen will close the order after verifying it.",
                () -> orderService.confirmPayment(id, me, method));
    }

    @PostMapping("/orders/{id}/cancel")
    public String cancel(@PathVariable Long id, Principal principal, RedirectAttributes redirect) {
        User me = userService.require(principal.getName());
        return run(id, redirect, "Order cancelled.", () -> orderService.cancel(id, me));
    }

    private String run(Long id, RedirectAttributes redirect, String successMessage, Runnable action) {
        try {
            action.run();
            redirect.addFlashAttribute("success", successMessage);
        } catch (IllegalStateException | IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/faculty/orders/" + id;
    }
}
