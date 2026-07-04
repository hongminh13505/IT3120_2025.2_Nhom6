package com.bookstore.controller;

import com.bookstore.entity.FlashSale;
import com.bookstore.entity.FlashSaleItem;
import com.bookstore.entity.Book;
import com.bookstore.repository.FlashSaleRepository;
import com.bookstore.repository.FlashSaleItemRepository;
import com.bookstore.repository.BookRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin/flash-sales")
public class AdminFlashSaleController {

    @Autowired
    private FlashSaleRepository flashSaleRepository;
    @Autowired
    private FlashSaleItemRepository flashSaleItemRepository;
    @Autowired
    private BookRepository bookRepository;
    @Autowired
    private com.bookstore.repository.NotificationRepository notificationRepository;

    @GetMapping
    @Transactional(readOnly = true)
    public String listFlashSales(@RequestParam(defaultValue = "0") int page, 
                                 @RequestParam(required = false) String keyword,
                                 Model model) {
        Page<FlashSale> flashSalesPage;
        if (keyword != null && !keyword.isBlank()) {
            flashSalesPage = flashSaleRepository.findByTitleContainingIgnoreCase(keyword.trim(), PageRequest.of(page, 15, Sort.by(Sort.Direction.DESC, "id")));
        } else {
            flashSalesPage = flashSaleRepository.findAll(PageRequest.of(page, 15, Sort.by(Sort.Direction.DESC, "id")));
        }
        
        for(FlashSale fs : flashSalesPage.getContent()) {
            fs.getItems().size(); 
        }

        List<Book> books = bookRepository.findAll(Sort.by(Sort.Direction.DESC, "id"));
        
        model.addAttribute("flashSalesPage", flashSalesPage);
        model.addAttribute("books", books);
        model.addAttribute("keyword", keyword);
        model.addAttribute("activeMenu", "flash-sales");
        return "admin/flash_sales";
    }

    @PostMapping("/add")
    @Transactional
    public String addFlashSale(@RequestParam String title, 
                               @RequestParam(required = false) List<Long> bookIds,
                               @RequestParam(required = false) List<Integer> discounts,
                               @RequestParam(required = false) List<Integer> stockLimits,
                               RedirectAttributes redirectAttributes) {
        if (bookIds == null || bookIds.size() < 10 || bookIds.size() > 15) {
            redirectAttributes.addFlashAttribute("errorMsg", "Lỗi: Flash sale phải có tối thiểu 10 sách và tối đa 15 sách.");
            return "redirect:/admin/flash-sales";
        }

        try {
            List<FlashSale> activeSales = flashSaleRepository.findAll().stream()
                .filter(fs -> Boolean.TRUE.equals(fs.getIsActive()))
                .collect(Collectors.toList());
            for (FlashSale fs : activeSales) {
                fs.setIsActive(false);
                flashSaleRepository.save(fs);
            }

            FlashSale newFs = new FlashSale();
            newFs.setTitle(title);
            LocalDateTime now = LocalDateTime.now();
            newFs.setStartTime(now);
            newFs.setEndTime(now.plusHours(24));
            newFs.setIsActive(true);
            
            if (bookIds != null && discounts != null && stockLimits != null) {
                for (int i = 0; i < bookIds.size(); i++) {
                    if (i >= discounts.size() || i >= stockLimits.size()) break;
                    Long bId = bookIds.get(i);
                    Integer disc = discounts.get(i);
                    Integer limit = stockLimits.get(i);
                    
                    Optional<Book> bOpt = bookRepository.findById(bId);
                    if (bOpt.isPresent() && disc != null && disc >= 0 && disc <= 100) {
                        Book b = bOpt.get();
                        FlashSaleItem item = new FlashSaleItem();
                        item.setFlashSale(newFs);
                        item.setBook(b);
                        
                        BigDecimal base = b.getBasePrice();
                        if (base != null) {
                            BigDecimal mult = new BigDecimal(100 - disc).divide(new BigDecimal(100), 2, java.math.RoundingMode.HALF_UP);
                            item.setFlashPrice(base.multiply(mult).setScale(2, java.math.RoundingMode.HALF_UP));
                        } else {
                            item.setFlashPrice(BigDecimal.ZERO);
                        }
                        
                        item.setStockLimit(limit != null ? limit : 0);
                        item.setSoldCount(0);
                        newFs.getItems().add(item);
                    }
                }
            }

            flashSaleRepository.save(newFs);

            com.bookstore.entity.Notification notif = new com.bookstore.entity.Notification(
                null,
                "Chương trình Flash Sale",
                "Flash Sale '" + newFs.getTitle() + "' đã bắt đầu. Ưu đãi cực sốc số lượng có hạn!"
            );
            notificationRepository.save(notif);

            redirectAttributes.addFlashAttribute("successMsg", "Tạo Flash Sale mới thành công!");
        } catch (Exception e) {
            e.printStackTrace();
            redirectAttributes.addFlashAttribute("errorMsg", "Lỗi: " + e.getMessage());
        }
        return "redirect:/admin/flash-sales";
    }

    @PostMapping("/{id}/toggle")
    @Transactional
    public String toggleFlashSale(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        flashSaleRepository.findById(id).ifPresent(fs -> {
            if (!Boolean.TRUE.equals(fs.getIsActive())) {
                List<FlashSale> activeSales = flashSaleRepository.findAll().stream()
                    .filter(f -> Boolean.TRUE.equals(f.getIsActive()))
                    .collect(Collectors.toList());
                for (FlashSale activeFs : activeSales) {
                    activeFs.setIsActive(false);
                    flashSaleRepository.save(activeFs);
                }
            }
            fs.setIsActive(!Boolean.TRUE.equals(fs.getIsActive()));
            flashSaleRepository.save(fs);
            
            if (Boolean.TRUE.equals(fs.getIsActive())) {
                com.bookstore.entity.Notification notif = new com.bookstore.entity.Notification(
                    null,
                    "Chương trình Flash Sale",
                    "Flash Sale '" + fs.getTitle() + "' đã quay trở lại. Đừng bỏ lỡ ưu đãi cực khủng!"
                );
                notificationRepository.save(notif);
            }
            
            redirectAttributes.addFlashAttribute("successMsg", Boolean.TRUE.equals(fs.getIsActive()) ? "Đã kích hoạt Flash Sale!" : "Đã vô hiệu hóa Flash Sale!");
        });
        return "redirect:/admin/flash-sales";
    }

    @PostMapping("/{id}/items")
    @Transactional
    public String manageFlashSaleItems(@PathVariable Long id, 
                                       @RequestParam Long bookId,
                                       @RequestParam BigDecimal flashPrice,
                                       @RequestParam Integer stockLimit,
                                       RedirectAttributes redirectAttributes) {
        Optional<FlashSale> fsOpt = flashSaleRepository.findById(id);
        Optional<Book> bookOpt = bookRepository.findById(bookId);
        
        if (fsOpt.isPresent() && bookOpt.isPresent()) {
            FlashSale fs = fsOpt.get();
            Book book = bookOpt.get();
            
            if (flashPrice.compareTo(book.getBasePrice()) >= 0) {
                redirectAttributes.addFlashAttribute("errorMsg", "Lỗi: Giá Flash Sale phải nhỏ hơn giá gốc (" + book.getBasePrice() + " đ).");
                return "redirect:/admin/flash-sales";
            }
            
            Optional<FlashSaleItem> existingItem = fs.getItems().stream()
                .filter(i -> i.getBook().getId().equals(bookId))
                .findFirst();
                
            if (existingItem.isPresent()) {
                FlashSaleItem item = existingItem.get();
                item.setFlashPrice(flashPrice);
                item.setStockLimit(stockLimit);
                flashSaleItemRepository.save(item);
                redirectAttributes.addFlashAttribute("successMsg", "Đã cập nhật sách trong Flash Sale!");
            } else {
                FlashSaleItem newItem = new FlashSaleItem();
                newItem.setFlashSale(fs);
                newItem.setBook(book);
                newItem.setFlashPrice(flashPrice);
                newItem.setStockLimit(stockLimit);
                newItem.setSoldCount(0);
                fs.getItems().add(newItem);
                flashSaleRepository.save(fs);
                redirectAttributes.addFlashAttribute("successMsg", "Đã thêm sách vào Flash Sale!");
            }
        }
        return "redirect:/admin/flash-sales";
    }
    
    @PostMapping("/{id}/items/{itemId}/delete")
    @Transactional
    public String deleteFlashSaleItem(@PathVariable Long id, @PathVariable Long itemId, RedirectAttributes redirectAttributes) {
        flashSaleItemRepository.deleteById(itemId);
        redirectAttributes.addFlashAttribute("successMsg", "Đã xóa sách khỏi Flash Sale!");
        return "redirect:/admin/flash-sales";
    }
}
