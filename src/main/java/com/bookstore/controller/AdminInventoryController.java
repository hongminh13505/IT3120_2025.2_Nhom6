package com.bookstore.controller;

import com.bookstore.entity.*;
import com.bookstore.repository.BookRepository;
import com.bookstore.repository.StockLotRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.bookstore.repository.UserRepository;
import org.springframework.web.multipart.MultipartFile;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import java.io.InputStream;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

@Controller
@RequestMapping("/admin/inventory")
public class AdminInventoryController {

    @Autowired
    private StockLotRepository stockLotRepository;
    @Autowired
    private BookRepository bookRepository;
    @Autowired
    private UserRepository userRepository;

    // ===== DANH SÁCH LÔ HÀNG =====
    @GetMapping
    public String list(@RequestParam(defaultValue = "0") int page,
            @RequestParam(required = false, defaultValue = "") String keyword,
            @RequestParam(required = false, defaultValue = "") String status,
            Model model) {

        Page<StockLot> lotsPage = stockLotRepository.findByFilters(
                keyword, status,
                PageRequest.of(page, 15, Sort.by(Sort.Direction.DESC, "id")));

        long totalPending = stockLotRepository.countByStatus(StockLotStatus.PENDING);
        long totalReceived = stockLotRepository.countByStatus(StockLotStatus.RECEIVED);
        long totalCancelled = stockLotRepository.countByStatus(StockLotStatus.CANCELLED);

        model.addAttribute("lotsPage", lotsPage);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("allStatuses", StockLotStatus.values());
        model.addAttribute("allBooks", bookRepository.findAll(Sort.by("title")));
        model.addAttribute("totalPending", totalPending);
        model.addAttribute("totalReceived", totalReceived);
        model.addAttribute("totalCancelled", totalCancelled);
        model.addAttribute("activeMenu", "inventory");
        return "admin/inventory";
    }

    // ===== TẠO LÔ HÀNG MỚI (Thủ công 1 sách) =====
    @PostMapping("/create")
    @Transactional
    public String create(@RequestParam Long bookId,
            @RequestParam Integer quantity,
            @RequestParam(required = false) BigDecimal costPrice,
            @RequestParam(required = false) String supplier,
            @RequestParam(required = false) String note,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expectedDate,
            Authentication auth,
            RedirectAttributes ra) {
        try {
            Optional<Book> bookOpt = bookRepository.findById(bookId);
            if (bookOpt.isEmpty()) {
                ra.addFlashAttribute("errorMsg", "Sách không tồn tại!");
                return "redirect:/admin/inventory";
            }
            
            StockLot lot = new StockLot();
            lot.setSupplier(supplier);
            lot.setNote(note);
            lot.setExpectedDate(expectedDate);
            lot.setStatus(StockLotStatus.PENDING);

            if (auth != null) {
                userRepository.findByEmail(auth.getName()).ifPresent(lot::setCreatedBy);
            }
            
            StockLotItem item = new StockLotItem();
            item.setBook(bookOpt.get());
            item.setQuantity(quantity);
            item.setCostPrice(costPrice);
            lot.addItem(item);

            stockLotRepository.save(lot);
            ra.addFlashAttribute("successMsg", "Tạo phiếu nhập kho thành công! Mã lô: #LOT-" + lot.getId());
        } catch (Exception e) {
            ra.addFlashAttribute("errorMsg", "Lỗi: " + e.getMessage());
        }
        return "redirect:/admin/inventory";
    }

    // ===== XÁC NHẬN NHẬP KHO (PENDING → RECEIVED, cộng tồn kho) =====
    @PostMapping("/{id}/receive")
    @Transactional
    public String receive(@PathVariable Long id, RedirectAttributes ra) {
        stockLotRepository.findById(id).ifPresentOrElse(lot -> {
            if (lot.getStatus() != StockLotStatus.PENDING) {
                ra.addFlashAttribute("errorMsg", "Lô hàng không ở trạng thái Chờ nhập!");
                return;
            }
            
            // Cộng tồn kho cho tất cả sách trong lô
            for (StockLotItem item : lot.getItems()) {
                Book book = item.getBook();
                book.setStockQuantity((book.getStockQuantity() != null ? book.getStockQuantity() : 0) + item.getQuantity());
                bookRepository.save(book);
            }

            lot.setStatus(StockLotStatus.RECEIVED);
            lot.setReceivedAt(LocalDateTime.now());
            stockLotRepository.save(lot);
            ra.addFlashAttribute("successMsg", "Nhập kho thành công! Đã cộng tồn kho cho " + lot.getItems().size() + " loại sách.");
        }, () -> ra.addFlashAttribute("errorMsg", "Không tìm thấy lô hàng!"));
        return "redirect:/admin/inventory";
    }

    // ===== HỦY LÔ HÀNG =====
    @PostMapping("/{id}/cancel")
    @Transactional
    public String cancel(@PathVariable Long id, RedirectAttributes ra) {
        stockLotRepository.findById(id).ifPresentOrElse(lot -> {
            if (lot.getStatus() == StockLotStatus.RECEIVED) {
                ra.addFlashAttribute("errorMsg", "Không thể hủy lô hàng đã nhập kho!");
                return;
            }
            lot.setStatus(StockLotStatus.CANCELLED);
            stockLotRepository.save(lot);
            ra.addFlashAttribute("successMsg", "Đã hủy lô hàng #LOT-" + id);
        }, () -> ra.addFlashAttribute("errorMsg", "Không tìm thấy lô hàng!"));
        return "redirect:/admin/inventory";
    }

    // ===== XÓA LÔ HÀNG (chỉ CANCELLED) =====
    @PostMapping("/{id}/delete")
    @Transactional
    public String delete(@PathVariable Long id, RedirectAttributes ra) {
        stockLotRepository.findById(id).ifPresentOrElse(lot -> {
            if (lot.getStatus() != StockLotStatus.CANCELLED) {
                ra.addFlashAttribute("errorMsg", "Chỉ có thể xóa lô hàng đã hủy!");
                return;
            }
            stockLotRepository.deleteById(id);
            ra.addFlashAttribute("successMsg", "Đã xóa lô hàng #LOT-" + id);
        }, () -> ra.addFlashAttribute("errorMsg", "Không tìm thấy lô hàng!"));
        return "redirect:/admin/inventory";
    }

    // ===== NHẬP LÔ BẰNG EXCEL =====
    @PostMapping("/import-excel")
    @Transactional
    public String importExcel(@RequestParam("file") MultipartFile file, Authentication auth, RedirectAttributes ra) {
        if (file.isEmpty()) {
            ra.addFlashAttribute("errorMsg", "File tải lên trống!");
            return "redirect:/admin/inventory";
        }
        try (InputStream is = file.getInputStream(); Workbook workbook = new XSSFWorkbook(is)) {
            Sheet sheet = workbook.getSheetAt(0);
            
            StockLot lot = new StockLot();
            lot.setSupplier("Nhập từ Excel");
            lot.setStatus(StockLotStatus.RECEIVED);
            lot.setReceivedAt(LocalDateTime.now());
            if (auth != null) {
                userRepository.findByEmail(auth.getName()).ifPresent(lot::setCreatedBy);
            }

            int successCount = 0;
            int errorCount = 0;
            StringBuilder errorLog = new StringBuilder();

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                Cell nameCell = row.getCell(1);
                Cell quantityCell = row.getCell(2);
                Cell totalValueCell = row.getCell(3);

                if (nameCell == null || quantityCell == null) continue;

                String bookTitle = "";
                if (nameCell.getCellType() == CellType.STRING) {
                    bookTitle = nameCell.getStringCellValue().trim();
                } else if (nameCell.getCellType() == CellType.NUMERIC) {
                    bookTitle = String.valueOf((long) nameCell.getNumericCellValue());
                }

                if (bookTitle.isEmpty()) continue;

                int quantity = 0;
                if (quantityCell.getCellType() == CellType.NUMERIC) {
                    quantity = (int) quantityCell.getNumericCellValue();
                } else if (quantityCell.getCellType() == CellType.STRING) {
                    try { quantity = Integer.parseInt(quantityCell.getStringCellValue().trim()); } catch (Exception e) {}
                }
                
                if (quantity <= 0) continue;

                BigDecimal totalValue = BigDecimal.ZERO;
                if (totalValueCell != null) {
                    if (totalValueCell.getCellType() == CellType.NUMERIC) {
                        totalValue = BigDecimal.valueOf(totalValueCell.getNumericCellValue());
                    } else if (totalValueCell.getCellType() == CellType.STRING) {
                        try { totalValue = new BigDecimal(totalValueCell.getStringCellValue().trim()); } catch (Exception e) {}
                    }
                }

                Optional<Book> bookOpt = bookRepository.findFirstByTitleIgnoreCase(bookTitle);
                if (bookOpt.isEmpty()) {
                    errorCount++;
                    errorLog.append("Dòng ").append(i + 1).append(": Không tìm thấy sách '").append(bookTitle).append("'.<br>");
                    continue;
                }

                Book book = bookOpt.get();
                BigDecimal costPrice = BigDecimal.ZERO;
                if (totalValue.compareTo(BigDecimal.ZERO) > 0) {
                    costPrice = totalValue.divide(BigDecimal.valueOf(quantity), 2, java.math.RoundingMode.HALF_UP);
                }

                StockLotItem item = new StockLotItem();
                item.setBook(book);
                item.setQuantity(quantity);
                item.setCostPrice(costPrice);
                lot.addItem(item);

                // Update stock quantity immediately since status is RECEIVED
                book.setStockQuantity((book.getStockQuantity() != null ? book.getStockQuantity() : 0) + quantity);
                bookRepository.save(book);
                
                successCount++;
            }

            if (successCount > 0) {
                stockLotRepository.save(lot);
            }

            if (errorCount == 0 && successCount > 0) {
                ra.addFlashAttribute("successMsg", "Đã tạo 1 lô hàng mới gồm " + successCount + " loại sách từ Excel!");
            } else if (successCount > 0) {
                ra.addFlashAttribute("successMsg", "Tạo 1 lô hàng chứa " + successCount + " sách.");
                ra.addFlashAttribute("errorMsg", "Có " + errorCount + " dòng lỗi bị bỏ qua:<br>" + errorLog.toString());
            } else {
                ra.addFlashAttribute("errorMsg", "Không có dữ liệu hợp lệ nào được nhập! Lỗi:<br>" + errorLog.toString());
            }

        } catch (Exception e) {
            ra.addFlashAttribute("errorMsg", "Lỗi đọc file Excel: " + e.getMessage());
        }
        return "redirect:/admin/inventory";
    }

    // ===== CHI TIẾT LÔ HÀNG =====
    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public String detail(@PathVariable Long id, Model model, RedirectAttributes ra) {
        Optional<StockLot> lotOpt = stockLotRepository.findById(id);
        if (lotOpt.isEmpty()) {
            ra.addFlashAttribute("errorMsg", "Không tìm thấy lô hàng!");
            return "redirect:/admin/inventory";
        }
        
        model.addAttribute("lot", lotOpt.get());
        model.addAttribute("allStatuses", StockLotStatus.values());
        model.addAttribute("activeMenu", "inventory");
        
        return "admin/inventory-detail";
    }

    // ===== CẬP NHẬT LÔ HÀNG (Master Info) =====
    @PostMapping("/{id}/update")
    @Transactional
    public String update(@PathVariable Long id, 
                         @RequestParam String status,
                         @RequestParam(required = false) String supplier,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate expectedDate,
                         @RequestParam(required = false) String note,
                         RedirectAttributes ra) {
        
        Optional<StockLot> lotOpt = stockLotRepository.findById(id);
        if (lotOpt.isEmpty()) {
            ra.addFlashAttribute("errorMsg", "Không tìm thấy lô hàng!");
            return "redirect:/admin/inventory";
        }
        
        StockLot lot = lotOpt.get();

        StockLotStatus oldStatus = lot.getStatus();
        StockLotStatus newStatus;
        try {
            newStatus = StockLotStatus.valueOf(status);
        } catch (Exception e) {
            ra.addFlashAttribute("errorMsg", "Trạng thái không hợp lệ!");
            return "redirect:/admin/inventory/" + id;
        }

        // Nếu thay đổi sang RECEIVED thì cập nhật tồn kho.
        if (oldStatus != StockLotStatus.RECEIVED && newStatus == StockLotStatus.RECEIVED) {
            for (StockLotItem item : lot.getItems()) {
                Book book = item.getBook();
                book.setStockQuantity((book.getStockQuantity() != null ? book.getStockQuantity() : 0) + item.getQuantity());
                bookRepository.save(book);
            }
            lot.setReceivedAt(LocalDateTime.now());
        }

        lot.setStatus(newStatus);
        lot.setSupplier(supplier);
        lot.setExpectedDate(expectedDate);
        lot.setNote(note);

        stockLotRepository.save(lot);
        ra.addFlashAttribute("successMsg", "Đã cập nhật chi tiết lô hàng #LOT-" + id);

        return "redirect:/admin/inventory/" + id;
    }
}
