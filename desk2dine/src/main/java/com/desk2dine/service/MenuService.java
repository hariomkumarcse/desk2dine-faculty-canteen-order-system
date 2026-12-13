package com.desk2dine.service;

import com.desk2dine.model.MenuItem;
import com.desk2dine.repository.MenuItemRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class MenuService {

    private static final BigDecimal MAX_PRICE = new BigDecimal("100000");

    private final MenuItemRepository repo;

    public MenuService(MenuItemRepository repo) {
        this.repo = repo;
    }

    @Transactional(readOnly = true)
    public List<MenuItem> all() {
        return repo.findAllByOrderByCategoryAscNameAsc();
    }

    /** Items faculty can order right now, grouped by category (insertion ordered). */
    @Transactional(readOnly = true)
    public Map<String, List<MenuItem>> availableByCategory() {
        Map<String, List<MenuItem>> grouped = new LinkedHashMap<>();
        for (MenuItem m : repo.findByAvailableTrueOrderByCategoryAscNameAsc()) {
            grouped.computeIfAbsent(m.getCategory(), k -> new java.util.ArrayList<>()).add(m);
        }
        return grouped;
    }

    @Transactional(readOnly = true)
    public Optional<MenuItem> findAvailableByName(String name) {
        return repo.findFirstByNameIgnoreCase(name).filter(MenuItem::isAvailable);
    }

    @Transactional
    public MenuItem add(String name, String category, BigDecimal price) {
        String n = name == null ? "" : name.trim();
        String c = category == null ? "" : category.trim();
        if (n.isEmpty() || n.length() > 100) {
            throw new IllegalArgumentException("Item name is required (max 100 characters).");
        }
        if (c.isEmpty() || c.length() > 60) {
            throw new IllegalArgumentException("Category is required (max 60 characters).");
        }
        if (repo.existsByNameIgnoreCase(n)) {
            throw new IllegalArgumentException("'" + n + "' is already on the menu.");
        }
        return repo.save(new MenuItem(n, c, validPrice(price)));
    }

    @Transactional
    public MenuItem updatePrice(Long id, BigDecimal price) {
        MenuItem m = find(id);
        m.setPrice(validPrice(price));
        return m;
    }

    @Transactional
    public MenuItem toggleAvailability(Long id) {
        MenuItem m = find(id);
        m.setAvailable(!m.isAvailable());
        return m;
    }

    private MenuItem find(Long id) {
        return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private BigDecimal validPrice(BigDecimal price) {
        if (price == null || price.signum() <= 0 || price.compareTo(MAX_PRICE) > 0) {
            throw new IllegalArgumentException("Enter a price greater than 0.");
        }
        return price.setScale(2, RoundingMode.HALF_UP);
    }
}
