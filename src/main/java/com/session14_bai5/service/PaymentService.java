package com.session14_bai5.service;

import com.session14_bai5.exception.PaymentException;
import com.session14_bai5.model.*;
import com.session14_bai5.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PaymentService {
    private final WalletRepository walletRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final VendorRepository vendorRepository;

    @Transactional(propagation = Propagation.REQUIRED, rollbackFor = Exception.class)
    public Order processMultiVendorPayment(Long walletId, Map<Long, Integer> cartItems) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new PaymentException("Không tìm thấy ví khách hàng!"));

        Order order = new Order();
        order.setCreatedAt(LocalDateTime.now());
        order.setStatus("PROCESSING");
        
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (Map.Entry<Long, Integer> entry : cartItems.entrySet()) {
            Long productId = entry.getKey();
            Integer quantity = entry.getValue();

            Product product = productRepository.findById(productId)
                    .orElseThrow(() -> new PaymentException("Sản phẩm ID " + productId + " không tồn tại!"));

            if (product.getStock() < quantity) {
                throw new PaymentException("Sản phẩm " + product.getName() + " không đủ số lượng trong kho!");
            }

            BigDecimal itemTotal = product.getPrice().multiply(new BigDecimal(quantity));
            totalAmount = totalAmount.add(itemTotal);

            // Cập nhật kho và doanh thu Vendor
            updateProductAndVendor(product, quantity, itemTotal);

            OrderDetail detail = OrderDetail.builder()
                    .order(order)
                    .product(product)
                    .quantity(quantity)
                    .priceAtPurchase(product.getPrice())
                    .vendor(product.getVendor())
                    .build();
            order.getDetails().add(detail);
        }

        if (wallet.getBalance().compareTo(totalAmount) < 0) {
            throw new PaymentException("Số dư ví không đủ! Cần: " + totalAmount + ", Hiện có: " + wallet.getBalance());
        }

        // Trừ tiền ví
        wallet.setBalance(wallet.getBalance().subtract(totalAmount));
        walletRepository.save(wallet);

        order.setTotalAmount(totalAmount);
        order.setStatus("SUCCESS");
        return orderRepository.save(order);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void updateProductAndVendor(Product product, Integer quantity, BigDecimal revenue) {
        // Cập nhật kho
        product.setStock(product.getStock() - quantity);
        productRepository.save(product);

        // Cập nhật doanh thu Vendor
        Vendor vendor = product.getVendor();
        vendor.setRevenue(vendor.getRevenue().add(revenue));
        vendorRepository.save(vendor);
    }
}
