package com.desk2dine.controller;

import com.desk2dine.model.CanteenOrder;
import com.desk2dine.model.OrderStatus;
import com.desk2dine.model.User;
import com.desk2dine.service.MenuService;
import com.desk2dine.service.OrderService;
import com.desk2dine.service.UserService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;

@Controller
@RequestMapping("/staff")
public class StaffController {

    private final OrderService orderService;
    private final MenuService menuService;
    private final UserService userService;

    public StaffController(OrderService orderService, MenuService menuService, UserService userService) {
        this.orderService = orderService;
        this.menuService = menuService;
        this.userService = userService;
    }

    // ---------------------------------------------------------------- orders

    @GetMapping("/dashboard")
    public String dashboard(@RequestParam(defaultValue = "action") String status,
                            @RequestParam(required = false) String q, Model model) {
        List<CanteenOrder> all = orderService.listAll();
        model.addAttribute("orders", orderService.filterForStaff(all, status, q));
        model.addAttribute("stats", orderService.staffStats(all));
        model.addAttribute("status", status);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("statuses", OrderStatus.values());
        model.addAttribute("activePage", "orders");
        return "staff/dashboard";
    }

    @GetMapping("/orders/{id}")
    public String detail(@PathVariable Long id, Principal principal, Model model) {
        User me = userService.require(principal.getName());
        CanteenOrder order = orderService.getForUser(id, me);
        model.addAttribute("order", order);
        model.addAttribute("basePath", "/staff/orders/" + id);
        model.addAttribute("staffView", true);
        model.addAttribute("activePage", "orders");
        return "orders/detail";
    }

    @PostMapping("/orders/{id}/deliver")
    public String deliver(@PathVariable Long id, @RequestParam(defaultValue = "detail") String from,
                          Principal principal, RedirectAttributes redirect) {
        User me = userService.require(principal.getName());
        return run(id, from, redirect, "Order marked as delivered.", () -> orderService.markDelivered(id, me));
    }

    @PostMapping("/orders/{id}/bill")
    public String bill(@PathVariable Long id, @RequestParam BigDecimal amount,
                       @RequestParam(required = false) String note, Principal principal,
                       RedirectAttributes redirect) {
        User me = userService.require(principal.getName());
        return run(id, "detail", redirect, "Bill generated and sent to the faculty member.",
                () -> orderService.generateBill(id, me, amount, note));
    }

    @PostMapping("/orders/{id}/complete")
    public String complete(@PathVariable Long id, @RequestParam(defaultValue = "detail") String from,
                           Principal principal, RedirectAttributes redirect) {
        User me = userService.require(principal.getName());
        return run(id, from, redirect, "Order completed.", () -> orderService.complete(id, me));
    }

    private String run(Long id, String from, RedirectAttributes redirect, String successMessage, Runnable action) {
        try {
            action.run();
            redirect.addFlashAttribute("success", successMessage);
        } catch (IllegalStateException | IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "dashboard".equals(from) ? "redirect:/staff/dashboard" : "redirect:/staff/orders/" + id;
    }

    // ---------------------------------------------------------------- menu management

    @GetMapping("/menu")
    public String menu(Model model) {
        model.addAttribute("items", menuService.all());
        model.addAttribute("activePage", "menu");
        return "staff/menu";
    }

    @PostMapping("/menu")
    public String addMenuItem(@RequestParam String name, @RequestParam String category,
                              @RequestParam BigDecimal price, RedirectAttributes redirect) {
        try {
            menuService.add(name, category, price);
            redirect.addFlashAttribute("success", "'" + name.trim() + "' added to the menu.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/staff/menu";
    }

    @PostMapping("/menu/{id}/price")
    public String updatePrice(@PathVariable Long id, @RequestParam BigDecimal price, RedirectAttributes redirect) {
        try {
            menuService.updatePrice(id, price);
            redirect.addFlashAttribute("success", "Price updated. Existing orders keep their old price.");
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/staff/menu";
    }

    @PostMapping("/menu/{id}/toggle")
    public String toggle(@PathVariable Long id, RedirectAttributes redirect) {
        boolean available = menuService.toggleAvailability(id).isAvailable();
        redirect.addFlashAttribute("success", available ? "Item is available again." : "Item marked as sold out.");
        return "redirect:/staff/menu";
    }
}
