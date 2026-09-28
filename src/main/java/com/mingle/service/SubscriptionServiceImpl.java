package com.mingle.service;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mingle.dto.PaymentHistoryResponse;
import com.mingle.dto.PaymentRequest;
import com.mingle.dto.ProductResponse;
import com.mingle.dto.SubscriptionResponse;
import com.mingle.mapper.SubscriptionMapper;
import com.mingle.type.SubscriptionTier;
import com.mingle.vo.PaymentVO;
import com.mingle.vo.ProductVO;
import com.mingle.vo.SubscriptionVO;

import lombok.extern.log4j.Log4j;

@Service
@Log4j
public class SubscriptionServiceImpl implements SubscriptionService {

    private static final long DAY_MILLIS = 24L * 60 * 60 * 1000;

    @Autowired
    private SubscriptionMapper subscriptionMapper;

    @Autowired
    private PortOneApiClient portOneApiClient;

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> getProducts(int userId) {

        SubscriptionResponse current = getMySubscription(userId);
        List<ProductResponse> products = subscriptionMapper.selectActiveProducts();

        // 상품마다 이 회원이 살 수 있는지와 낼 금액을 채운다 (화면 버튼 문구에 쓴다)
        for (ProductResponse product : products) {

            Purchase purchase = plan(current, product.getTier(), product.getPrice(), product.getDurationDays());

            product.setBuyable(purchase.buyable);
            product.setPayAmount(purchase.amount);
            product.setNote(purchase.note);
        }

        return products;
    }

    @Override
    @Transactional(readOnly = true)
    public SubscriptionResponse getMySubscription(int userId) {

        SubscriptionResponse subscription = subscriptionMapper.selectCurrentSubscription(userId);

        // 유효한 구독이 없으면 무료 등급
        return (subscription == null) ? SubscriptionResponse.basic() : subscription;
    }

    @Override
    @Transactional(readOnly = true)
    public String getCurrentTier(int userId) {
        return getMySubscription(userId).getTier();
    }

    @Override
    @Transactional(readOnly = true)
    public SubscriptionTier getTier(int userId) {
        return SubscriptionTier.of(getCurrentTier(userId));
    }

    @Override
    @Transactional
    public SubscriptionResponse pay(int userId, PaymentRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("상품을 선택해 주세요.");
        }

        // 금액과 기간은 화면에서 받지 않고 DB의 상품에서 읽는다 (금액 조작 방지)
        ProductVO product = subscriptionMapper.selectActiveProduct(request.getProductId());

        if (product == null) {
            throw new IllegalArgumentException("판매 중인 상품이 아닙니다.");
        }

        String paymentId = request.getPaymentId();

        if (paymentId != null) {

            // 화면이 만든 결제 번호라 다른 회원 / 다른 상품의 결제를 가져다 쓰지 못하게 막는다
            if (!paymentId.startsWith("mingle-" + userId + "-" + product.getId() + "-")) {
                throw new IllegalArgumentException("주문 정보가 올바르지 않습니다.");
            }

            // 이미 구독을 만든 결제면 다시 만들지 않는다 (새로고침 / 중복 요청)
            if (subscriptionMapper.selectPaymentByPortonePaymentId(paymentId) != null) {
                return getMySubscription(userId);
            }
        }

        SubscriptionResponse current = getMySubscription(userId);

        Purchase purchase = plan(current, product.getTier(), product.getPrice(), product.getDurationDays());

        // 낼 돈이 있으면 PortOne에서 실제로 그 금액이 결제됐는지 확인한다
        // (0원 업그레이드는 결제창 없이 바로 처리)
        int paidAmount = (paymentId == null) ? 0 : portOneApiClient.getPaidAmount(paymentId);

        if (!purchase.buyable || paidAmount != purchase.amount) {

            // 돈은 나갔는데 구독을 만들 수 없으면 결제를 되돌린다
            if (paidAmount > 0) {
                portOneApiClient.cancel(paymentId, purchase.buyable ? "결제 금액 불일치" : purchase.note);
            }

            throw new IllegalArgumentException(
                    purchase.buyable ? "결제 금액이 상품 금액과 맞지 않습니다." : purchase.note);
        }

        try {
            // 업그레이드는 잔여 금액을 차감해 새 상품을 구매하므로 기존 구독을 끝낸다
            if (purchase.endCurrent) {
                subscriptionMapper.updateSubscriptionEnded(userId);
            }

            insertPaymentAndSubscription(userId, product, purchase.amount, paymentId, purchase.startDate, purchase.endDate);

        } catch (DuplicateKeyException e) {
            // 같은 결제로 동시에 두 번 들어와 다른 요청이 먼저 처리했다 (그 결제는 살아 있어야 한다)
            throw new IllegalStateException("이미 처리된 결제입니다.");

        } catch (RuntimeException e) {

            if (paidAmount > 0) {
                portOneApiClient.cancel(paymentId, "구독 생성 실패");
            }
            throw e;
        }

        log.info("구독 결제 - userId: " + userId
                + ", product: " + product.getName()
                + ", amount: " + purchase.amount
                + ", paymentId: " + paymentId
                + ", 기간: " + purchase.startDate + " ~ " + purchase.endDate);

        return getMySubscription(userId);
    }

    @Override
    @Transactional
    public Date grantBonusSubscription(int userId, String productName) {

        ProductVO product = subscriptionMapper.selectProductByName(productName);

        if (product == null) {
            throw new IllegalStateException("보상 상품이 없습니다: " + productName);
        }

        // 남은 구독이 있으면 그 뒤부터, 없으면 지금부터
        Date lastEndDate = subscriptionMapper.selectLastSubscriptionEndDate(userId);
        Date startDate = (lastEndDate == null) ? new Date() : lastEndDate;
        Date endDate = plusDays(startDate, product.getDurationDays());

        insertPaymentAndSubscription(userId, product, 0, null, startDate, endDate);

        log.info("보상 구독 지급 - userId: " + userId
                + ", product: " + product.getName()
                + ", 기간: " + startDate + " ~ " + endDate);

        return endDate;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentHistoryResponse> getPaymentHistory(int userId) {
        return subscriptionMapper.selectPaymentHistory(userId);
    }


    /**
     * 결제 내역 + 구독 (항상 같은 트랜잭션 안에서 부른다)
     * 결제만 남고 구독이 없는 상태가 생기지 않는다.
     */
    private void insertPaymentAndSubscription(int userId, ProductVO product, int amount, String portonePaymentId,
            Date startDate, Date endDate) {

        PaymentVO payment = new PaymentVO();
        payment.setUserId(userId);
        payment.setProductId(product.getId());
        payment.setProductName(product.getName());
        payment.setAmount(amount);
        payment.setPortonePaymentId(portonePaymentId);

        subscriptionMapper.insertPayment(payment);   // selectKey로 payment.id가 채워진다

        SubscriptionVO subscription = new SubscriptionVO();
        subscription.setUserId(userId);
        subscription.setProductId(product.getId());
        subscription.setPaymentId(payment.getId());
        subscription.setStartDate(startDate);
        subscription.setEndDate(endDate);

        subscriptionMapper.insertSubscription(subscription);
    }


    /* ================================================================
       구매 계산 (상품 목록 표시와 실제 결제가 같은 규칙을 쓴다)
       ================================================================ */

    private Purchase plan(SubscriptionResponse current, String productTier, int price, int durationDays) {

        SubscriptionTier currentTier = SubscriptionTier.of(current.getTier());
        SubscriptionTier newTier = SubscriptionTier.of(productTier);

        Date now = new Date();

        // 1. 구독이 없으면 오늘부터 상품 기간만큼, 정가
        if (current.getEndDate() == null) {
            return Purchase.ok(price, now, plusDays(now, durationDays), false, null);
        }

        // 2. 같은 등급 / 하위 등급은 이용이 끝난 뒤에 (여러 개를 이어 사지 않는다)
        if (!currentTier.isLowerThan(newTier)) {
            return Purchase.no(currentTier.getDisplayName() + " 이용이 끝난 뒤에 구매할 수 있어요.");
        }

        // 3. 업그레이드는 이용 중인 상품과 같은 기간만 (골드 1개월 → 플래티넘 1개월, 골드 3개월 → 플래티넘 3개월)
        if (durationDays != current.getDurationDays()) {
            return Purchase.no(current.getProductName() + " 이용 중에는 같은 기간 상품으로만 올릴 수 있어요.");
        }

        // 남은 골드 이용 금액을 크레딧으로 빼고 플래티넘 전체 기간을 새로 시작한다
        int remainingDays = remainingDays(current.getEndDate(), now);
        int amount = calculateUpgradeAmount(
            price, current.getPrice(), current.getDurationDays(), remainingDays);

        return Purchase.ok(
                amount,
                now,
            plusDays(now, durationDays),
                true,
            "남은 " + remainingDays + "일의 " + currentTier.getDisplayName()
                + " 이용 금액을 차감하고 " + durationDays + "일을 새로 시작합니다.");
    }

        static int calculateUpgradeAmount(int newPrice, int currentPrice, int currentDurationDays, int remainingDays) {
        double remainingCredit = (double) currentPrice / currentDurationDays * remainingDays;
        return (int) Math.max(0, Math.round(newPrice - remainingCredit));
        }

    /** 남은 일수 (하루가 안 남아도 1일로 쳐 준다) */
    private int remainingDays(Date endDate, Date now) {

        long millis = endDate.getTime() - now.getTime();

        if (millis <= 0) {
            return 0;
        }

        return (int) Math.ceil((double) millis / DAY_MILLIS);
    }

    private Date plusDays(Date from, int days) {

        Calendar calendar = Calendar.getInstance();
        calendar.setTime(from);
        calendar.add(Calendar.DAY_OF_MONTH, days);

        return calendar.getTime();
    }


    /** 이 회원이 이 상품을 어떻게 사게 되는지 */
    private static class Purchase {

        private boolean buyable;
        private int amount;
        private Date startDate;
        private Date endDate;
        private boolean endCurrent;   // 기존 구독을 끝내야 하는지 (업그레이드)
        private String note;

        static Purchase ok(int amount, Date startDate, Date endDate, boolean endCurrent, String note) {

            Purchase purchase = new Purchase();
            purchase.buyable = true;
            purchase.amount = amount;
            purchase.startDate = startDate;
            purchase.endDate = endDate;
            purchase.endCurrent = endCurrent;
            purchase.note = note;

            return purchase;
        }

        static Purchase no(String note) {

            Purchase purchase = new Purchase();
            purchase.buyable = false;
            purchase.note = note;

            return purchase;
        }
    }
}
