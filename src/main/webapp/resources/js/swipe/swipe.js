/* =========================================================
   스와이프 (추천 회원 카드의 되돌리기 / 패스 / 슈퍼 좋아요 / 좋아요 버튼)

   등급별 혜택과 남은 개수는 userList.js가 가지고 있다
   (swipeLimits, remainingLikes, remainingSuperLikes, lastSwipe)
   ========================================================= */

const SWIPE_ACTIONS = {
    "swipe-pass-btn": "PASS",
    "swipe-super-like-btn": "SUPER_LIKE",
    "swipe-like-btn": "LIKE"
};

// 카드가 날아가는 방향 + 도장 (userList.css)
const SWIPE_ANIMATION_CLASS = {
    PASS: "swiped-pass",
    SUPER_LIKE: "swiped-super-like",
    LIKE: "swiped-like"
};

const SWIPE_ANIMATION_MS = 350;

let swiping = false;


document.addEventListener("click", function (event) {

    const button =
        event.target.closest(".user-card .user-actions button");

    if (!button || swiping) {
        return;
    }

    if (button.classList.contains("swipe-rewind-btn")) {
        rewindLastSwipe();
        return;
    }

    let action = null;

    Object.keys(SWIPE_ACTIONS).forEach(function (className) {

        if (button.classList.contains(className)) {
            action = SWIPE_ACTIONS[className];
        }
    });

    if (!action) {
        return;
    }

    // 다 쓴 개수는 요청하지 않는다 (서버가 다시 확인하고 429를 준다)
    if (action === "LIKE" && remainingLikes === 0) {
        alert("좋아요를 모두 사용했어요. 12시간 안에 다시 충전돼요. 골드 이상은 무제한이에요.");
        return;
    }

    if (action === "SUPER_LIKE" && remainingSuperLikes === 0) {
        alert("이번 주 슈퍼 좋아요를 모두 사용했어요.");
        return;
    }

    // 플래티넘은 슈퍼 좋아요에 메시지를 붙일 수 있다 (매칭 전 메시지)
    let message = null;

    if (action === "SUPER_LIKE" && swipeLimits && swipeLimits.canMessageBeforeMatch) {

        const maxLength = swipeLimits.likeMessageMaxLength;

        message = prompt("슈퍼 좋아요와 함께 보낼 메시지 (선택, " + maxLength + "자까지)", "");

        // 취소를 누르면 보내지 않는다 (빈 값으로 확인하면 메시지 없이 보낸다)
        if (message === null) {
            return;
        }

        if (message.trim().length > maxLength) {
            alert("메시지는 " + maxLength + "자까지 보낼 수 있어요.");
            return;
        }
    }

    swiping = true;

    const card =
        button.closest(".user-card");

    const targetId =
        button.dataset.userId;

    sendSwipe(targetId, action, message)
        .then(function (result) {

            if (action === "LIKE") {
                decreaseRemainingLikes();
            }

            if (action === "SUPER_LIKE") {
                decreaseRemainingSuperLikes();
            }

            // 오늘의 추천에 있는 회원이면 그 카드도 "좋아요 보냄" / "넘김"으로 (topPicks.js)
            if (typeof markTopPickSwiped === "function") {
                markTopPickSwiped(targetId, action);
            }

            // 매칭되면 채팅방이 생기므로 되돌릴 수 없다
            if (result === "MATCHED") {
                forgetLastSwipe();
            } else {
                rememberLastSwipe(card, targetId, action);
            }

            playSwipeAnimation(card, action, function () {

                // 다음 카드 (userList.js)
                showNextCard();

                // 매칭 알림은 서버가 양쪽에 보낸다 (알림함 저장 + 토스트, 누르면 채팅방)

                swiping = false;
            });
        })
        .catch(function (error) {

            console.error("스와이프 오류:", error);

            swiping = false;

            if (error.status === 403) {
                confirmSubscription(error.message);
                return;
            }

            // 다른 탭에서 이미 다 쓴 경우 등 → 개수와 충전 시각을 다시 받는다
            if (error.status === 429) {
                loadSwipeLimits();
            }

            alert(error.message || "처리 중 오류가 발생했습니다.");
        });
});


/* =========================================================
   되돌리기 DELETE /api/swipes/{targetId} (SwipeRestController.rewind)
   ========================================================= */

function rewindLastSwipe() {

    if (swipeLimits && !swipeLimits.canRewind) {
        confirmSubscription("되돌리기는 골드 이상 회원만 이용할 수 있어요.");
        return;
    }

    if (!lastSwipe) {
        alert("되돌릴 카드가 없어요. 방금 넘긴 카드만 되돌릴 수 있어요.");
        return;
    }

    const rewound = lastSwipe;

    swiping = true;

    sendJson("DELETE", "/api/swipes/" + rewound.targetId)
        .then(function () {

            // 지운 스와이프만큼 개수가 돌아온다
            if (rewound.action === "LIKE") {
                increaseRemainingLikes();
            }

            if (rewound.action === "SUPER_LIKE") {
                increaseRemainingSuperLikes();
            }

            forgetLastSwipe();
            showSwipedCardAgain(rewound.card);
        })
        .catch(function (error) {

            console.error("되돌리기 오류:", error);

            if (error.status === 403) {
                confirmSubscription(error.message);
                return;
            }

            // 되돌릴 수 없는 카드면 다시 시도하지 않게 잊는다
            forgetLastSwipe();
            alert(error.message);
        })
        .finally(function () {

            swiping = false;
        });
}


function playSwipeAnimation(card, action, done) {

    if (!card) {
        done();
        return;
    }

    card.classList.add(SWIPE_ANIMATION_CLASS[action]);

    // 날아가는 애니메이션이 끝나면 지운다 (그대로 두면 옆으로 밀려난 뒤에도
    // 블러 카드 자리로 못 돌아가고 화면 밖에 고정돼 버린다)
    setTimeout(function () {

        card.classList.remove(SWIPE_ANIMATION_CLASS[action]);
        done();

    }, SWIPE_ANIMATION_MS);
}
