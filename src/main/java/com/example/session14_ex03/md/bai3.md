# 1. Phân tích bài toán (I/O)
## Input
- productId: Long (ID sản phẩm Flash Sale)
- walletId: Long (ID ví khách hàng)
- quantity: Integer (Số lượng mua, thường là 1)
- customerName: String (Tên khách hàng)
## Output
1. TH1: Thành công
- Order được tạo, status = "CONFIRMED"
- Product stock giảm từ 5 → 4
- Wallet balance bị trừ tiền
- Message: "Đặt hàng thành công!"

2. TH2: Hết hàng
- Không tạo Order
- Không thay đổi Stock
- Message: "Sản phẩm đã hết hàng!"

3. TH3: Tranh chấp dữ liệu
- Rollback toàn bộ
- Message: "Hệ thống đang bận, vui lòng thử lại sau"

# 2. Giải pháp đề xuất
## Giải pháp 1: Pessimistic Lock (Khóa bi quan) - Khuyến nghị cho Flash Sale
### Ưu điểm:
- Đảm bảo tuyệt đối không bán lố
- Phù hợp với tình huống tranh chấp cao (Flash Sale)
### Nhược điểm:
- Hiệu suất giảm do phải chờ lock
- Dễ deadlock nếu không xử lý đúng
## Giải pháp 2: Optimistic Lock (Khóa lạc quan)
### Ưu điểm:
- Hiệu suất cao hơn khi tranh chấp
- Phù hợp với tình huống ít tranh chấp
### Nhược điểm:
- Có thể bán lố nếu không xử lý tốt
- Cần retry logic khi phát hiện xung đột

# Sơ đồ luồng (Flowchart)
~~~
┌─────────────────────────────────────────────┐
│  BẮT ĐẦU: purchaseFlashSale()               │
│  Input: productId, walletId, quantity       │
└─────────────────┬───────────────────────────┘
                  ↓
┌─────────────────────────────────────────────┐
│  Mở Session & beginTransaction()            │
└─────────────────┬───────────────────────────┘
                  ↓
┌─────────────────────────────────────────────┐
│  Pessimistic Lock:                          │
│  session.get(Product.class, id, LockMode.   │
│  PESSIMISTIC_WRITE)                         │
│  → FOR UPDATE (khóa dòng)                   │
└─────────────────┬───────────────────────────┘
                  ↓
         ┌───────┴───────┐
         ↓               ↓
    [Stock >= qty]?   [Stock < qty]
         ↓               ↓
    ┌────────┐      ┌────────────┐
    │  ĐỦ    │      │  HẾT HÀNG  │
    └────┬───┘      └─────┬──────┘
         ↓                ↓
┌─────────────────┐  ┌─────────────────┐
│ Tạo Order       │  │ Rollback (không  │
│ status=CONFIRMED│  │ có thay đổi)     │
└────────┬────────┘  └────────┬────────┘
         ↓                     ↓
┌─────────────────┐  ┌─────────────────┐
│ Trừ Stock:      │  │ throw Exception │
│ stock-qty       │  │ "Hết hàng"      │
└────────┬────────┘  └────────┬────────┘
         ↓                     ↓
┌─────────────────┐  ┌─────────────────┐
│ Trừ tiền Wallet │  │                 │
└────────┬────────┘  └─────────────────┘
         ↓
┌─────────────────────────────────────────────┐
│  transaction.commit()                       │
│  (Giải phóng lock)                          │
└─────────────────┬───────────────────────────┘
                  ↓
         ┌───────┴───────┐
         ↓               ↓
    [Thành công]    [Lỗi Lock/DB]
         ↓               ↓
┌─────────────────┐  ┌─────────────────┐
│ Return:         │  │ Rollback        │
│ "Thành công"    │  │ Message:        │
│ + Order info    │  │ "Hệ thống bận,  │
└─────────────────┘  │ thử lại sau"    │
                     └─────────────────┘
~~~