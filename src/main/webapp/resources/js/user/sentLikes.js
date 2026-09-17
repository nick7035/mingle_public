/* =========================================================
   보낸 좋아요 (플래티넘, Tinder의 "보낸 좋아요")

   GET /api/users/likes/sent?page= → { items, page, size, totalCount, hasNext }
   플래티넘이 아니면 403 { message } → 구독 안내
   아래로 스크롤하면 이어서 받는다.
   ========================================================= */

let sentLikePage = 0;

let loadingSentLikes = false;

let hasMoreSentLikes = true;


document.addEventListener("DOMContentLoaded", function () {

    // 로그인하지 않았으면 common.js가 로그인 화면으로 보냄
    if (!userId) {
        return;
    }

    loadSentLikes();

    window.addEventListener("scroll", function () {

        const bottom =
            window.innerHeight + window.scrollY >= document.body.offsetHeight - 100;

        if (bottom) {
            loadSentLikes();
        }
    });
});


function loadSentLikes() {

    if (loadingSentLikes || !hasMoreSentLikes) {
        return;
    }

    loadingSentLikes = true;

    fetch(contextPath + "/api/users/likes/sent?page=" + (sentLikePage + 1))
        .then(function (response) {

            if (response.status === 403) {

                return response.json().then(function (data) {

                    hasMoreSentLikes = false;
                    showLocked(data.message);
                    return null;
                });
            }

            if (!response.ok) {
                throw new Error("보낸 좋아요 조회 실패: " + response.status);
            }

            return response.json();
        })
        .then(function (data) {

            if (!data) {
                return;
            }

            const list = document.getElementById("sentLikeList");

            data.items.forEach(function (user) {
                list.appendChild(createSentLikeItem(user));
            });

            sentLikePage = data.page;
            hasMoreSentLikes = data.hasNext;

            if (data.totalCount === 0) {
                list.classList.add("empty");
                list.textContent = "최근 7일 동안 보낸 좋아요가 없어요.";
            }
        })
        .catch(function (error) {

            console.error(error);
        })
        .finally(function () {

            loadingSentLikes = false;
        });
}


function showLocked(message) {

    document.getElementById("sentLikesLockedMessage").textContent = message;
    document.getElementById("sentLikesLocked").hidden = false;
}


/* 회원 한 명 (사진 + 닉네임/나이 + 슈퍼 좋아요 표시 + 보낸 메시지 + 보낸 날) */
function createSentLikeItem(user) {

    const item =
        document.createElement("div");

    item.classList.add("sent-like-item");

    if (user.superLike) {
        item.classList.add("super-like");
    }

    const image =
        document.createElement("img");

    image.src = user.photoUrl
        ? resolveUrl(user.photoUrl)
        : contextPath + "/resources/images/default-profile.png";

    image.alt = user.nickname || "프로필";

    const info =
        document.createElement("div");

    info.classList.add("sent-like-info");

    const name =
        document.createElement("div");

    name.classList.add("sent-like-name");
    name.textContent = (user.superLike ? "★ " : "")
        + (user.nickname || "")
        + (user.age ? ", " + user.age : "");

    const date =
        document.createElement("div");

    date.classList.add("sent-like-date");
    date.textContent = formatDate(user.likedAt);

    info.appendChild(name);
    info.appendChild(date);

    if (user.likeMessage) {

        const message =
            document.createElement("div");

        message.classList.add("sent-like-message");
        message.textContent = "💬 " + user.likeMessage;

        info.appendChild(message);
    }

    item.appendChild(image);
    item.appendChild(info);

    return item;
}
