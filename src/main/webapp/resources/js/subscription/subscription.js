/* =========================================================
   구독 (상품 목록 / 결제 / 내역)

   실제 결제 연동은 없다. 결제 버튼을 누르면 서버가 결제 내역과
   구독을 함께 만들고, 등급은 기간이 남은 구독으로 계산된다.
   ========================================================= */

const TIER_NAMES = {
    BASIC: "무료 회원",
    GOLD: "골드",
    PLATINUM: "플래티넘"
};

// 등급별 혜택 (서버의 type.SubscriptionTier와 같은 값)
const TIER_SUPER_LIKES = {
    BASIC: "슈퍼 좋아요 하루 1개",
    GOLD: "슈퍼 좋아요 하루 3개",
    PLATINUM: "슈퍼 좋아요 무제한"
};


document.addEventListener("DOMContentLoaded", function () {

    // 로그인하지 않았으면 common.js가 로그인 화면으로 보냄
    if (!userId) {
        return;
    }

    loadMySubscription();
    loadProducts();
    loadHistory();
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

            const benefit = TIER_SUPER_LIKES[subscription.tier] || "";

            if (subscription.endDate) {

                tierPeriod.textContent =
                    benefit + " · " + formatDate(subscription.endDate) + "까지 (" + subscription.productName + ")";

            } else {
                tierPeriod.textContent = benefit + " · 구독하면 슈퍼 좋아요를 더 보낼 수 있어요.";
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

    const description = document.createElement("div");
    description.classList.add("product-description");
    description.textContent = TIER_SUPER_LIKES[product.tier] || product.description || "";

    const price = document.createElement("div");
    price.classList.add("product-price");
    price.textContent = formatPrice(product.price) + "원 / " + product.durationDays + "일";

    const button = document.createElement("button");
    button.type = "button";
    button.classList.add("product-buy-btn");
    button.textContent = "결제하기";

    button.addEventListener("click", function () {
        pay(product, button);
    });

    card.appendChild(name);
    card.appendChild(description);
    card.appendChild(price);
    card.appendChild(button);

    return card;
}


/* =========================================================
   결제 (금액과 기간은 서버가 상품에서 읽는다)
   ========================================================= */

function pay(product, button) {

    if (!confirm(product.name + "을(를) " + formatPrice(product.price) + "원에 결제할까요?")) {
        return;
    }

    button.disabled = true;

    fetch(contextPath + "/api/subscriptions/pay", {
        method: "POST",
        headers: {
            "Content-Type": "application/json"
        },
        body: JSON.stringify({ productId: product.productId })
    })
    .then(function (response) {

        return response.json()
            .catch(function () {
                return {};
            })
            .then(function (data) {

                if (!response.ok) {
                    throw new Error(data.message || "결제에 실패했습니다.");
                }
                return data;
            });
    })
    .then(function () {

        alert("결제가 완료되었습니다.");
        location.reload();
    })
    .catch(function (error) {

        console.error("결제 오류:", error);

        button.disabled = false;
        alert(error.message);
    });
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
