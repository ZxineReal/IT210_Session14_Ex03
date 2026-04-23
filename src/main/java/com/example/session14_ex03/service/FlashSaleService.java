package com.example.session14_ex03.service;

import com.example.session14_ex03.model.Order;
import com.example.session14_ex03.model.Product;
import com.example.session14_ex03.model.Wallet;
import lombok.RequiredArgsConstructor;
import org.hibernate.LockMode;
import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.Transaction;
import org.springframework.stereotype.Service;
import java.util.Date;

@Service
@RequiredArgsConstructor
public class FlashSaleService {

    private final SessionFactory sessionFactory;

    public String purchase(Long productId, Long walletId, Integer quantity) {
        Session session = null;
        Transaction transaction = null;

        try {
            session = sessionFactory.openSession();
            transaction = session.beginTransaction();

            Product product = session.get(Product.class, productId, LockMode.PESSIMISTIC_WRITE);

            if (product == null) {
                throw new RuntimeException("Không tìm thấy sản phẩm");
            }

            if (product.getStock() < quantity) {
                throw new RuntimeException("Sản phẩm đã hết hàng");
            }

            Wallet wallet = session.get(Wallet.class, walletId);
            if (wallet == null) {
                throw new RuntimeException("Không tìm thấy ví");
            }

            double totalAmount = product.getPrice() * quantity;
            if (wallet.getBalance() < totalAmount) {
                throw new RuntimeException("Số dư không đủ");
            }

            product.setStock(product.getStock() - quantity);
            session.update(product);

            wallet.setBalance(wallet.getBalance() - totalAmount);
            session.update(wallet);

            Order order = new Order();
            order.setProductId(productId);
            order.setWalletId(walletId);
            order.setQuantity(quantity);
            order.setAmount(totalAmount);
            order.setStatus("CONFIRMED");
            order.setCreatedAt(new Date());
            session.persist(order);

            transaction.commit();

            return "Đặt hàng thành công";

        } catch (RuntimeException e) {
            if (transaction != null) {
                transaction.rollback();
            }

            if (e.getMessage().contains("hết hàng")) {
                return "Sản phẩm đã hết hàng";
            }
            if (e.getMessage().contains("Số dư")) {
                return "Số dư không đủ";
            }
            return "Hệ thống đang bận, vui lòng thử lại sau";

        } finally {
            if (session != null && session.isOpen()) {
                session.close();
            }
        }
    }
}