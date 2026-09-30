/* =========================================================
   구독 (상품 목록 / 결제 / 내역)

   결제는 카카오페이(PortOne). 결제가 끝나면 서버가 결제 금액을 확인하고
   결제 내역과 구독을 함께 만들며, 등급은 기간이 남은 구독으로 계산된다.
   ========================================================= */

// TIER_NAMES는 common.js에 있다 (네비게이션의 등급 표시와 값을 맞춘다)

// 등급별 혜택 (서버의 type.SubscriptionTier와 같은 값, Tinder 기준)
const TIER_BENEFITS = {
    BASIC: "채팅 · 좋아요 12시간마다 20개 · 슈퍼 좋아요 주 1개",
    GOLD: "좋아요 무제한 · 슈퍼 좋아요 주 5개 · 받은 좋아요 확인 · 되돌리기 · 부스트 월 1회 · 접속 상태 숨기기",
    PLATINUM: "골드 혜택 + 우선 좋아요 · 매칭 전 메시지 · 보낸 좋아요 7일 보기"
};

// 상품 카드의 혜택 목록은 관리자가 상품 관리에서 적은 설명(mingle_products.description)을 쓴다
// (한 줄 = 혜택 하나, "—" 뒤는 흐린 보조 설명)

// 살 수 있는지, 얼마를 낼지는 서버가 상품마다 계산해서 내려 준다
// (buyable / payAmount / note — SubscriptionService.getProducts)


document.addEventListener("DOMContentLoaded", function () {

    // 로그인하지 않았으면 common.js가 로그인 화면으로 보냄
    if (!userId) {
        return;
    }

    loadMySubscription();
    loadProducts();
    loadHistory();

    resumeRedirectedPayment();
});


/* =========================================================
   현재 등급
   ========================================================= */

function loadMySubscription() {

    fetchJson("/api/subscriptions/me")
        .then(function (subscription) {

            const tierName = document.getElementById("tierName");
            const tierPeriod = document.getElementById("tierPeriod");

            tierName.textContent = TIER_NAMES[subscription.tier] || subscription.tier;

            document.getElementById("tierBox")
                .classList.add("tier-" + subscription.tier.toLowerCase());

            const benefit = TIER_BENEFITS[subscription.tier] || "";

            if (subscription.endDate) {

                tierPeriod.textContent =
                    benefit + " · " + formatDate(subscription.endDate) + "까지 (" + subscription.productName + ")";

            } else {
                tierPeriod.textContent = benefit + " · 구독하면 더 많은 기능을 쓸 수 있어요.";
            }
        })
        .catch(function (error) {

            console.error("구독 조회 오류:", error);
        });
}


/* =========================================================
   상품 목록
   ========================================================= */

function loadProducts() {

    fetchJson("/api/subscriptions/products")
        .then(function (products) {

            const list = document.getElementById("productList");

            if (products.length === 0) {
                list.textContent = "판매 중인 상품이 없습니다.";
                return;
            }

            products.forEach(function (product) {
                list.appendChild(createProductCard(product));
            });
        })
        .catch(function (error) {

            console.error("상품 조회 오류:", error);
        });
}


function createProductCard(product) {

    const card = document.createElement("div");
    card.classList.add("product-card");

    const name = document.createElement("div");
    name.classList.add("product-name");
    name.textContent = product.name;

    const benefits = createBenefitList(product.description || TIER_BENEFITS[product.tier] || "");

    const price = document.createElement("div");
    price.classList.add("product-price");

    // 업그레이드는 기존 상품의 잔여 금액을 정가에서 차감하므로 정가와 다르다
    if (product.buyable && product.payAmount !== product.price) {

        price.textContent =
            formatPrice(product.payAmount) + "원 (정가 " + formatPrice(product.price) + "원)";

    } else {
        price.textContent = formatPrice(product.price) + "원 / " + product.durationDays + "일";
    }

    const button = document.createElement("button");
    button.type = "button";
    button.classList.add("product-buy-btn");

    if (product.buyable) {

        button.textContent = "결제하기";

        button.addEventListener("click", function () {
            pay(product, button);
        });

    } else {

        // 못 사는 이유를 버튼에 그대로 보여 준다 (서버도 같은 규칙으로 막는다)
        button.disabled = true;
        button.textContent = product.note;
    }

    card.appendChild(name);
    card.appendChild(benefits);
    card.appendChild(price);

    // 잔여 크레딧과 새 이용 기간 안내
    if (product.buyable && product.note) {

        const note = document.createElement("div");
        note.classList.add("product-note");
        note.textContent = product.note;

        card.appendChild(note);
    }

    card.appendChild(button);

    return card;
}


/* 상품 설명을 혜택 목록으로 (한 줄 = 혜택 하나, "—" 뒤는 흐린 보조 설명) */
function createBenefitList(text) {

    const list = document.createElement("ul");
    list.classList.add("product-benefits");

    text.split("\n").forEach(function (line) {

        line = line.trim();

        if (!line) {
            return;
        }

        const item = document.createElement("li");

        // 키보드로 치기 쉬운 " - "도 "—"와 같게 본다
        let dash = line.indexOf("—");

        if (dash <= 0) {
            dash = line.indexOf(" - ");
        }

        if (dash > 0) {

            const detail = document.createElement("span");
            detail.classList.add("product-benefit-detail");
            detail.textContent = "— " + line.substring(dash).replace(/^\s*[—-]\s*/, "");

            item.textContent = line.substring(0, dash).trim() + " ";
            item.appendChild(detail);

        } else {
            item.textContent = line;
        }

        list.appendChild(item);
    });

    return list;
}




/* =========================================================
   결제 (카카오페이, PortOne V2)

   1. PortOne 결제창으로 결제 (금액은 서버가 상품마다 계산해 준 payAmount)
   2. POST /api/subscriptions { productId, paymentId }
      → 서버가 PortOne에 결제 금액을 직접 확인한 뒤 결제 내역 + 구독 생성
    0원 업그레이드는 결제창 없이 바로 2번만 한다.
   ========================================================= */

function pay(product, button) {

    // 업그레이드면 잔여 구독 금액이 차감된 최종 금액을 확인시킨다
    if (!confirm(product.name + "을(를) " + formatPrice(product.payAmount) + "원에 결제할까요?")) {
        return;
    }

    if (product.payAmount === 0) {
        button.disabled = true;
        completePayment(product.productId, null, button);
        return;
    }

    if (typeof PortOne === "undefined" || !PORTONE_STORE_ID || !PORTONE_CHANNEL_KEY) {
        alert("결제 설정이 되어 있지 않습니다. 관리자에게 문의해 주세요.");
        return;
    }

    button.disabled = true;

    // 서버가 이 번호로 PortOne에 결제를 조회한다 (회원/상품이 맞는지도 이 번호로 확인)
    const paymentId = "mingle-" + userId + "-" + product.productId + "-" + Date.now();

    PortOne.requestPayment({
        storeId: PORTONE_STORE_ID,
        channelKey: PORTONE_CHANNEL_KEY,
        paymentId: paymentId,
        orderName: product.name,
        totalAmount: product.payAmount,
        currency: "CURRENCY_KRW",
        payMethod: "EASY_PAY",
        // 모바일은 결제창이 페이지를 옮겨 가므로 끝나면 이 화면으로 돌아와 이어서 처리한다
        redirectUrl: location.origin + contextPath + "/subscription?productId=" + product.productId
    })
    .then(function (response) {

        // 취소하거나 실패하면 code가 온다
        if (!response || response.code) {
            button.disabled = false;
            alert((response && response.message) || "결제가 취소되었습니다.");
            return;
        }

        completePayment(product.productId, response.paymentId, button);
    })
    .catch(function (error) {

        console.error("결제창 오류:", error);

        button.disabled = false;
        alert("결제창을 열지 못했습니다.");
    });
}


/* 결제가 끝난 뒤 서버에 구독 생성을 요청한다 (button은 모바일에서 돌아왔을 때 없다) */
function completePayment(productId, paymentId, button) {

    sendJson("POST", "/api/subscriptions", { productId: productId, paymentId: paymentId })
    .then(function () {

        alert("결제가 완료되었습니다.");
        location.replace(contextPath + "/subscription");
    })
    .catch(function (error) {

        console.error("결제 오류:", error);

        if (button) {
            button.disabled = false;
        }
        alert(error.message);
    });
}


/* 모바일 결제창에서 돌아왔을 때 (/subscription?productId=..&paymentId=..&code=..) */
function resumeRedirectedPayment() {

    const params = new URLSearchParams(location.search);
    const paymentId = params.get("paymentId");

    if (!paymentId) {
        return;
    }

    if (params.get("code")) {
        alert(params.get("message") || "결제가 취소되었습니다.");
        history.replaceState(null, "", contextPath + "/subscription");
        return;
    }

    completePayment(Number(params.get("productId")), paymentId, null);
}


/* =========================================================
   결제 내역
   ========================================================= */

function loadHistory() {

    fetchJson("/api/subscriptions/history")
        .then(function (history) {

            const list = document.getElementById("historyList");

            if (history.length === 0) {
                list.textContent = "결제 내역이 없습니다.";
                return;
            }

            history.forEach(function (item) {
                list.appendChild(createHistoryItem(item));
            });
        })
        .catch(function (error) {

            console.error("결제 내역 조회 오류:", error);
        });
}


function createHistoryItem(item) {

    const row = document.createElement("div");
    row.classList.add("history-item");

    const name = document.createElement("div");
    name.classList.add("history-name"); 
    name.textContent = item.productName;

    const period = document.createElement("div");
    period.classList.add("history-period");
    period.textContent = formatDate(item.startDate) + " ~ " + formatDate(item.endDate);

    const amount = document.createElement("div");
    amount.classList.add("history-amount");
    amount.textContent = formatPrice(item.amount) + "원";

    row.appendChild(name);
    row.appendChild(period);
    row.appendChild(amount);

    return row;
}


/* 1000 단위 쉼표 */
function formatPrice(price) {

    return Number(price).toLocaleString("ko-KR");
}
