package com.desk2dine.dto;

public class OrderLineForm {

    private Long menuItemId;
    private Integer quantity;

    public OrderLineForm() {
    }

    public OrderLineForm(Long menuItemId, Integer quantity) {
        this.menuItemId = menuItemId;
        this.quantity = quantity;
    }

    public Long getMenuItemId() { return menuItemId; }
    public void setMenuItemId(Long menuItemId) { this.menuItemId = menuItemId; }
    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
}
