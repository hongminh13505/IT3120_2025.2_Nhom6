package com.bookstore.controller;

import com.bookstore.entity.Coupon;
import com.bookstore.entity.DiscountType;
import com.bookstore.repository.CouponRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/admin/coupons")
public class AdminCouponController {

    @Autowired
    private CouponRepository couponRepository;

    @Autowired
    private com.bookstore.repository.NotificationRepository notificationRepository;

    @GetMapping
    public String couponsList(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            Model model) {

        if (keyword == null || keyword.trim().isEmpty()) {
            keyword = "";
        }
        if (status == null || status.trim().isEmpty()) {
            status = "";
        }

        Page<Coupon> couponsPage = couponRepository.findByFilters(
                keyword, status, PageRequest.of(page, 15, Sort.by(Sort.Direction.DESC, "id"))
        );

        model.addAttribute("couponsPage", couponsPage);
        model.addAttribute("allTypes", DiscountType.values());
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("activeMenu", "coupons");

        return "admin/coupons";
    }

    @PostMapping("/save")
    @Transactional
    public String saveCoupon(
            @RequestParam(required = false) Long id,
            @RequestParam String code,
            @RequestParam DiscountType type,
            @RequestParam BigDecimal value,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate,
            @RequestParam(required = false) Integer usageLimit,
            @RequestParam(required = false) BigDecimal minOrderValue,
            @RequestParam(required = false) BigDecimal maxDiscountAmount,
            RedirectAttributes ra) {

        try {
            Coupon coupon;
            if (id != null) {
                coupon = couponRepository.findById(id)
                        .orElseThrow(() -> new IllegalArgumentException("Voucher không tồn tại!"));
            } else {
                coupon = new Coupon();
            }

            coupon.setCode(code.toUpperCase().trim());
            coupon.setType(type);
            coupon.setValue(value);
            coupon.setStartDate(startDate);
            coupon.setEndDate(endDate);
            coupon.setUsageLimit(usageLimit);
            coupon.setMinOrderValue(minOrderValue);
            coupon.setMaxDiscountAmount(maxDiscountAmount);

            boolean isNew = (id == null);
            couponRepository.save(coupon);
            
            if (isNew) {
                com.bookstore.entity.Notification notif = new com.bookstore.entity.Notification(
                    null,
                    "Mã giảm giá mới",
                    "Admin vừa thêm mã giảm giá mới: " + coupon.getCode() + ". Nhanh tay mua sắm nào!"
                );
                notificationRepository.save(notif);
            }
            
            ra.addFlashAttribute("successMsg", (isNew ? "Thêm mới" : "Cập nhật") + " voucher thành công!");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMsg", "Lỗi: " + e.getMessage());
        }

        return "redirect:/admin/coupons";
    }

    @PostMapping("/{id}/toggle-status")
    @Transactional
    public String toggleStatus(@PathVariable Long id, RedirectAttributes ra) {
        couponRepository.findById(id).ifPresent(coupon -> {
            coupon.setIsActive(!coupon.getIsActive());
            couponRepository.save(coupon);
            ra.addFlashAttribute("successMsg", "Đã " + (coupon.getIsActive() ? "kích hoạt" : "vô hiệu hóa") + " voucher " + coupon.getCode());
        });
        return "redirect:/admin/coupons";
    }
}
