package com.session14_bai5;

import com.session14_bai5.exception.PaymentException;
import com.session14_bai5.model.*;
import com.session14_bai5.repository.*;
import com.session14_bai5.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.math.BigDecimal;
import java.util.*;

@SpringBootApplication
@RequiredArgsConstructor
public class Session14Bai5Application implements CommandLineRunner {

    private final WalletService walletService;
    private final ProductService productService;
    private final PaymentService paymentService;
    private final VendorService vendorService;
    private final VendorRepository vendorRepository;
    private final ProductRepository productRepository;
    private final WalletRepository walletRepository;

    public static void main(String[] args) {
        SpringApplication.run(Session14Bai5Application.class, args);
    }

    @Override
    public void run(String... args) {
        seedData();
        Scanner scanner = new Scanner(System.in);
        Long currentWalletId = 1L; // Giả định ví ID 1 là của người dùng hiện tại

        while (true) {
            System.out.println("\n==============================================");
            System.out.println("   HỆ THỐNG THANH TOÁN RIKKEI FLASH-PAYMENT   ");
            System.out.println("==============================================");
            System.out.println("1. Nạp tiền vào ví");
            System.out.println("2. Xem danh sách sản phẩm & Kho");
            System.out.println("3. Thanh toán đơn hàng đa bên");
            System.out.println("4. Thống kê doanh thu Vendor");
            System.out.println("5. Xem số dư ví hiện tại");
            System.out.println("0. Thoát");
            System.out.print("Chọn chức năng: ");

            String choiceStr = scanner.nextLine();
            int choice;
            try {
                choice = Integer.parseInt(choiceStr);
            } catch (NumberFormatException e) {
                System.err.println("Lỗi: Vui lòng nhập số!");
                continue;
            }

            switch (choice) {
                case 1:
                    handleDeposit(scanner, currentWalletId);
                    break;
                case 2:
                    handleShowProducts();
                    break;
                case 3:
                    handlePayment(scanner, currentWalletId);
                    break;
                case 4:
                    handleShowRevenue();
                    break;
                case 5:
                    handleShowBalance(currentWalletId);
                    break;
                case 0:
                    System.out.println("Cảm ơn bạn đã sử dụng hệ thống!");
                    System.exit(0);
                default:
                    System.out.println("Lựa chọn không hợp lệ!");
            }
        }
    }

    private void seedData() {
        if (vendorRepository.count() == 0) {
            Vendor v1 = vendorRepository.save(Vendor.builder().name("Apple Store").revenue(BigDecimal.ZERO).build());
            Vendor v2 = vendorRepository.save(Vendor.builder().name("Samsung Official").revenue(BigDecimal.ZERO).build());
            Vendor v3 = vendorRepository.save(Vendor.builder().name("Xiaomi Global").revenue(BigDecimal.ZERO).build());

            productRepository.save(Product.builder().name("iPhone 15 Pro").price(new BigDecimal("30000000")).stock(10).vendor(v1).build());
            productRepository.save(Product.builder().name("MacBook M3").price(new BigDecimal("45000000")).stock(5).vendor(v1).build());
            
            productRepository.save(Product.builder().name("Galaxy S24 Ultra").price(new BigDecimal("28000000")).stock(15).vendor(v2).build());
            productRepository.save(Product.builder().name("Galaxy Buds Pro").price(new BigDecimal("3000000")).stock(50).vendor(v2).build());

            productRepository.save(Product.builder().name("Redmi Note 13").price(new BigDecimal("5000000")).stock(20).vendor(v3).build());
        }
        
        if (walletRepository.count() == 0) {
            walletRepository.save(Wallet.builder().id(1L).balance(new BigDecimal("100000000")).build());
        }
    }

    private void handleDeposit(Scanner scanner, Long walletId) {
        System.out.print("Nhập số tiền muốn nạp: ");
        try {
            BigDecimal amount = new BigDecimal(scanner.nextLine());
            walletService.deposit(walletId, amount);
            System.out.println("Nạp tiền thành công!");
        } catch (Exception e) {
            System.err.println("Lỗi: " + e.getMessage());
        }
    }

    private void handleShowProducts() {
        List<Product> products = productService.getAllProducts();
        System.out.println("\nDANH SÁCH SẢN PHẨM TRONG KHO:");
        System.out.printf("%-5s | %-20s | %-15s | %-10s | %-20s\n", "ID", "Tên SP", "Giá", "Kho", "Nhà cung cấp");
        System.out.println("-----------------------------------------------------------------------------------");
        for (Product p : products) {
            System.out.printf("%-5d | %-20s | %-15s | %-10d | %-20s\n", 
                    p.getId(), p.getName(), p.getPrice(), p.getStock(), p.getVendor().getName());
        }
    }

    private void handlePayment(Scanner scanner, Long walletId) {
        Map<Long, Integer> cart = new HashMap<>();
        while (true) {
            handleShowProducts();
            System.out.print("Nhập ID sản phẩm muốn mua (hoặc 0 để thanh toán, -1 để hủy): ");
            try {
                long productId = Long.parseLong(scanner.nextLine());
                if (productId == 0) break;
                if (productId == -1) return;

                System.out.print("Nhập số lượng: ");
                int qty = Integer.parseInt(scanner.nextLine());
                if (qty <= 0) {
                    System.err.println("Số lượng phải lớn hơn 0!");
                    continue;
                }
                cart.put(productId, cart.getOrDefault(productId, 0) + qty);
                System.out.println("Đã thêm vào giỏ hàng.");
            } catch (Exception e) {
                System.err.println("Lỗi: Nhập liệu không hợp lệ!");
            }
        }

        if (cart.isEmpty()) {
            System.out.println("Giỏ hàng trống!");
            return;
        }

        System.out.println("\nĐang xử lý thanh toán đơn hàng đa bên...");
        try {
            Order order = paymentService.processMultiVendorPayment(walletId, cart);
            System.out.println("------------------------------------------");
            System.out.println("TRẠNG THÁI: THANH TOÁN THÀNH CÔNG!");
            System.out.println("Mã đơn hàng: " + order.getId());
            System.out.println("Tổng tiền: " + order.getTotalAmount());
            System.out.println("------------------------------------------");
        } catch (PaymentException e) {
            System.err.println("------------------------------------------");
            System.err.println("TRẠNG THÁI: THANH TOÁN THẤT BẠI - ROLLBACK");
            System.err.println("Lý do: " + e.getMessage());
            System.err.println("------------------------------------------");
        } catch (Exception e) {
            System.err.println("Lỗi hệ thống không xác định: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void handleShowRevenue() {
        List<Vendor> vendors = vendorService.getAllVendors();
        System.out.println("\nTHỐNG KÊ DOANH THU NHÀ CUNG CẤP:");
        System.out.printf("%-5s | %-20s | %-15s\n", "ID", "Tên Vendor", "Doanh thu");
        System.out.println("--------------------------------------------------");
        for (Vendor v : vendors) {
            System.out.printf("%-5d | %-20s | %-15s\n", v.getId(), v.getName(), v.getRevenue());
        }
    }

    private void handleShowBalance(Long walletId) {
        Wallet wallet = walletService.getWallet(walletId);
        if (wallet != null) {
            System.out.println("Số dư ví hiện tại: " + wallet.getBalance());
        }
    }
}
