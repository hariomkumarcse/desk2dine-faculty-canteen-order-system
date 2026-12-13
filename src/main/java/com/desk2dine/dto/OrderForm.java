package com.desk2dine.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class OrderForm {

    private List<OrderLineForm> lines = new ArrayList<>();

    @NotBlank(message = "Please tell us where to deliver the order")
    @Size(max = 200, message = "Location is too long (max 200 characters)")
    private String deliveryLocation;

    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime deliverBy;

    @Size(max = 500, message = "Notes are too long (max 500 characters)")
    private String notes;

    public List<OrderLineForm> getLines() { return lines; }
    public void setLines(List<OrderLineForm> lines) { this.lines = lines; }
    public String getDeliveryLocation() { return deliveryLocation; }
    public void setDeliveryLocation(String deliveryLocation) { this.deliveryLocation = deliveryLocation; }
    public LocalTime getDeliverBy() { return deliverBy; }
    public void setDeliverBy(LocalTime deliverBy) { this.deliverBy = deliverBy; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
