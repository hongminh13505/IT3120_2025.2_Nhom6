package com.bookstore.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "stock_lots")
public class StockLot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToMany(mappedBy = "stockLot", cascade = CascadeType.ALL, orphanRemoval = true)
    private java.util.List<StockLotItem> items = new java.util.ArrayList<>();

    // Nhà cung cấp (text tự do)
    @Column(name = "supplier", length = 255)
    private String supplier;

    // Ghi chú
    @Column(name = "note", columnDefinition = "TEXT")
    private String note;

    // Ngày dự kiến nhập
    @Column(name = "expected_date")
    private LocalDate expectedDate;

    // Trạng thái lô hàng
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private StockLotStatus status = StockLotStatus.PENDING;

    // Người tạo phiếu (admin)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    // Thời điểm tạo
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    // Thời điểm nhập kho thực tế
    @Column(name = "received_at")
    private LocalDateTime receivedAt;

    @PrePersist
    protected void onCreate() {
        if (createdAt == null)
            createdAt = LocalDateTime.now();
    }

    public StockLot() {
    }

    // ===== Getters / Setters =====
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public java.util.List<StockLotItem> getItems() {
        return items;
    }

    public void setItems(java.util.List<StockLotItem> items) {
        this.items = items;
    }

    public void addItem(StockLotItem item) {
        items.add(item);
        item.setStockLot(this);
    }

    public String getSupplier() {
        return supplier;
    }

    public void setSupplier(String supplier) {
        this.supplier = supplier;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public LocalDate getExpectedDate() {
        return expectedDate;
    }

    public void setExpectedDate(LocalDate expectedDate) {
        this.expectedDate = expectedDate;
    }

    public StockLotStatus getStatus() {
        return status;
    }

    public void setStatus(StockLotStatus status) {
        this.status = status;
    }

    public User getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(User createdBy) {
        this.createdBy = createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }

    public void setReceivedAt(LocalDateTime receivedAt) {
        this.receivedAt = receivedAt;
    }

    // Tổng giá trị lô hàng
    public BigDecimal getTotalValue() {
        if (items == null || items.isEmpty()) return BigDecimal.ZERO;
        BigDecimal total = BigDecimal.ZERO;
        for (StockLotItem item : items) {
            total = total.add(item.getTotal());
        }
        return total;
    }

    // Tổng số lượng sách
    public Integer getTotalQuantity() {
        if (items == null || items.isEmpty()) return 0;
        int total = 0;
        for (StockLotItem item : items) {
            total += item.getQuantity();
        }
        return total;
    }
}
