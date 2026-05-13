# Thiết kế hệ thống Rikkei Flash-Payment

## Phần 1: Thiết kế kiến trúc (Architecture Design)

### 1. Danh sách các Entity và Mối quan hệ
- **Vendor (Nhà cung cấp):** 
    - Thuộc tính: `id`, `name`, `revenue` (Doanh thu).
    - Quan hệ: Một Vendor có nhiều Product.
- **Product (Sản phẩm):**
    - Thuộc tính: `id`, `name`, `price`, `stock` (Số lượng kho), `vendorId`.
    - Quan hệ: Thuộc về một Vendor.
- **Wallet (Ví khách hàng):**
    - Thuộc tính: `id`, `balance` (Số dư).
- **Order (Đơn hàng):**
    - Thuộc tính: `id`, `totalAmount`, `status` (SUCCESS/FAILED), `createdAt`.
    - Quan hệ: Chứa nhiều OrderDetail.
- **OrderDetail (Chi tiết đơn hàng):**
    - Thuộc tính: `id`, `orderId`, `productId`, `quantity`, `priceAtPurchase`, `vendorId`.

### 2. Luồng dữ liệu (Data Flow)
1. **Menu (Console UI):** Người dùng nhập lựa chọn. UI gọi các hàm tương ứng trong Service.
2. **Service Layer:**
   - `WalletService`: Xử lý nạp tiền và trừ tiền.
   - `ProductService`: Quản lý kho hàng và xem danh sách.
   - `PaymentService`: Logic chính xử lý thanh toán đa bên.
3. **Transaction Management:**
   - Sử dụng `@Transactional(propagation = Propagation.REQUIRED)` cho phương thức `processPayment`.
   - Luồng: Kiểm tra số dư -> Kiểm tra kho từng sản phẩm -> Trừ tiền ví -> Cập nhật kho từng sản phẩm -> Cộng doanh thu cho từng Vendor -> Lưu Order & OrderDetail.
   - Nếu bất kỳ bước nào trong chuỗi bị lỗi (VD: một sản phẩm hết hàng), toàn bộ các thao tác trước đó sẽ được Rollback về trạng thái cũ.

---

## Phần 2: Phân tích rủi ro (Edge Cases)

| STT | Kịch bản lỗi | Hậu quả nếu không xử lý | Giải pháp |
|:---:|:---|:---|:---|
| 1 | **Tranh chấp kho (Race Condition)** | Hai khách hàng cùng mua sản phẩm cuối cùng dẫn đến kho bị âm hoặc trừ tiền sai. | Sử dụng Database Lock (Pessimistic/Optimistic Locking) hoặc Transaction Isolation Level cao. |
| 2 | **Lỗi kết nối giữa chừng** | Tiền khách hàng đã trừ nhưng Vendor chưa nhận được hoặc kho chưa cập nhật. | Đảm bảo tính **Atomicity** thông qua Spring Transaction. Toàn bộ fail hoặc toàn bộ thành công. |
| 3 | **Dữ liệu đầu vào không hợp lệ** | Người dùng nhập chữ vào ô số lượng hoặc nhập số âm. | Sử dụng `Scanner.hasNextInt()` và try-catch để validate dữ liệu ngay tại tầng UI. |
| 4 | **Sản phẩm bị xóa/đổi giá** | Khách hàng nhấn mua nhưng Admin vừa xóa sản phẩm hoặc đổi giá. | Kiểm tra lại sự tồn tại và giá của sản phẩm ngay bên trong Transaction trước khi thực hiện trừ tiền. |
