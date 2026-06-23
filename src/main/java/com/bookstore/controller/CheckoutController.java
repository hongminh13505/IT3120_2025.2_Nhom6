package com.bookstore.controller;

import com.bookstore.entity.*;
import com.bookstore.repository.*;
import com.bookstore.service.CartService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.List;
import java.security.Principal;
@Controller
public class CheckoutController {

    @Autowired
    private CartService cartService;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private FlashSaleRepository flashSaleRepository;

    @Autowired
    private com.bookstore.repository.NotificationRepository notificationRepository;

    @GetMapping("/checkout")
    public String viewCheckout(Model model) {
        if (cartService.getItems().isEmpty()) {
            return "redirect:/cart";
        }
        model.addAttribute("cartItems", cartService.getItems());
        model.addAttribute("total", cartService.getTotal());
        model.addAttribute("discount", cartService.getDiscountAmount());
        model.addAttribute("finalTotal", cartService.getFinalTotal());
        return "checkout";
    }

    @PostMapping("/checkout/process")
    @Transactional
    public String processCheckout(
            @RequestParam String fullName,
            @RequestParam String email,
            @RequestParam String phone,
            @RequestParam String city,
            @RequestParam String district,
            @RequestParam String ward,
            @RequestParam String addressLine1,
            @RequestParam String paymentMethod,
            Principal principal) {

        if (cartService.getItems().isEmpty()) {
            return "redirect:/cart";
        }

        // 1. Lưu Address
        Address address = new Address();
        address.setCity(city);
        address.setDistrict(district);
        address.setWard(ward);
        address.setAddressLine1(addressLine1);
        address.setAddressLine2("Người nhận: " + fullName + " - SĐT: " + phone + " - Email: " + email);
        address = addressRepository.save(address);

        // 2. Lưu Order
        Order order = new Order();
        if (principal != null) {
            User user = userRepository.findByEmail(principal.getName()).orElse(null);
            order.setUser(user);
        }
        order.setShippingAddress(address);
        order.setPaymentMethod(PaymentMethod.valueOf(paymentMethod));
        if ("VNPAY".equals(paymentMethod)) {
            order.setStatus(OrderStatus.PROCESSING);
        } else {
            order.setStatus(OrderStatus.PENDING);
        }
        order.setTotalAmount(BigDecimal.valueOf(cartService.getFinalTotal()));

        // 3. Chuyển đổi CartItem thành OrderItem và cập nhật tồn kho
        for (var cartItem : cartService.getItems()) {
            Book book = cartItem.getBook();
            
            if (book.getStockQuantity() == null || book.getStockQuantity() < cartItem.getQuantity()) {
                return "redirect:/cart?error=out_of_stock";
            }

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setBook(book);
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setUnitPrice(cartItem.getCurrentPrice() != null ? cartItem.getCurrentPrice() : book.getSalePrice());
            order.getItems().add(orderItem);
            
            book.setStockQuantity(book.getStockQuantity() - cartItem.getQuantity());
            bookRepository.save(book);

            // Update flash sale item sold count if active
            List<FlashSale> activeFlashSales = flashSaleRepository.findActiveFlashSalesWithItems(java.time.LocalDateTime.now());
            if (!activeFlashSales.isEmpty()) {
                FlashSale fs = activeFlashSales.get(0);
                for (FlashSaleItem fsItem : fs.getItems()) {
                    if (fsItem.getBook().getId().equals(book.getId())) {
                        fsItem.setSoldCount(fsItem.getSoldCount() + cartItem.getQuantity());
                    }
                }
                flashSaleRepository.save(fs);
            }
        }

        orderRepository.save(order);

        Transaction tx = new Transaction();
        tx.setOrder(order);
        tx.setAmount(order.getTotalAmount());
        tx.setPaymentMethod(order.getPaymentMethod());
        tx.setTransactionDate(java.time.LocalDateTime.now());
        if ("VNPAY".equals(paymentMethod)) {
            tx.setStatus(TransactionStatus.SUCCESS);
        } else {
            tx.setStatus(TransactionStatus.PENDING);
        }
        transactionRepository.save(tx);

        // Add Notification
        com.bookstore.entity.Notification notif = new com.bookstore.entity.Notification();
        notif.setUser(order.getUser());
        notif.setTitle("Đặt hàng thành công");
        notif.setMessage("Đơn hàng #" + order.getId() + " của bạn đã được đặt thành công và đang chờ xử lý.");
        notificationRepository.save(notif);

        // 4. Xóa giỏ hàng
        cartService.clearCart();

        // 5. Chuyển hướng theo phương thức thanh toán
        if ("VNPAY".equals(paymentMethod)) {
            return "redirect:/?checkout_success=vnpay";
        } else {
            return "redirect:/?checkout_success=cod";
        }
    }
}
