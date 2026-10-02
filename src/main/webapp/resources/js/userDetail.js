/* =========================================================
   회원 상세 모달 (공용: 스와이프 카드 / 채팅 상대 사진)

   GET /api/users/{userId}

   화면에 필요한 것
   - include/userDetailModal.jsp (마크업), css/userDetail.css
   - common.js (fetchJson, avatarUrl)

   openUserDetail(userId) 로 연다.
   ========================================================= */

// profileOptionFields.jsp의 <select> 문구와 맞춘다
const SMOKE_STATUS_LABEL = {
    NON_SMOKER: "비흡연",
    SOMETIMES: "가끔",
    SMOKER: "흡연"
};

const DRINK_STATUS_LABEL = {
    NEVER: "마시지 않아요",
    SOMETIMES: "가끔",
    OFTEN: "자주"
};


/* badges: 이름 아래에 붙일 표시 문구 (선택, 예: ["✦ 오늘의 추천", "공통 관심사 4개"]) */
function openUserDetail(targetUserId, badges) {

    if (!targetUserId) {
        return;
    }

    fetchJson("/api/users/" + targetUserId)
        .then(function (user) {

            showUserDetail(user);
            renderUserDetailBadges(badges);
        })
        .catch(function (error) {

            // 404: 정지 / 탈퇴한 회원 (UserMapper.selectUser는 ACTIVE 회원만 돌려준다)
            if (error.status === 404) {
                alert("이용이 정지되었거나 탈퇴한 회원이라 프로필을 볼 수 없습니다.");
                return;
            }

            console.error(error);

            // 404는 서버가 이유를 알려 준다 ("정지된 유저의 프로필입니다." 등)
            alert(error.status === 404
                ? error.message
                : "유저 정보를 불러오는 중 오류가 발생했습니다.");
        });
}


function renderUserDetailBadges(badges) {

    const box =
        document.getElementById("userDetailBadges");

    if (!box) {
        return;
    }

    box.innerHTML = "";

    (badges || []).filter(Boolean).forEach(function (text) {

        const badge =
            document.createElement("span");

        badge.classList.add("user-detail-badge");
        badge.textContent = text;

        box.appendChild(badge);
    });

    box.hidden = box.childElementCount === 0;
}


function closeUserDetail() {
    document.getElementById("userDetailModal").classList.remove("show");
}


function showUserDetail(user) {

    document.getElementById("userDetailNickname").textContent =
        [user.nickname, user.age ? user.age + "세" : null]
        .filter(Boolean)
        .join(", ");

    document.getElementById("userDetailJobRegion").textContent =
        [user.job, user.region].filter(Boolean).join(" · ");

    renderUserDetailPhotos(user);
    renderUserDetailInfoGrid(user);
    renderUserDetailInterests(user.interests);

    const introBox =
        document.getElementById("userDetailIntroBox");

    introBox.style.display = user.introduction ? "" : "none";

    document.getElementById("userDetailIntroduction").textContent =
        user.introduction || "";

    document.getElementById("userDetailModal").classList.add("show");
}


// 사진 갤러리 (최대 3장, 대표 사진이 맨 앞 → 가장 크게 보이도록 count-1/2/3 클래스로 배치를 바꾼다)
function renderUserDetailPhotos(user) {

    const wrap =
        document.getElementById("userDetailPhotos");

    const urls = (user.photoUrls || "")
        .split("||")
        .map(function (url) { return url.trim(); })
        .filter(Boolean)
        .slice(0, 3);

    // 등록된 사진이 없으면 이니셜 아바타 한 장을 보여 준다
    const list = urls.length ? urls : [null];

    wrap.className = "user-detail-photos count-" + list.length;
    wrap.innerHTML = "";

    list.forEach(function (url) {

        const img = document.createElement("img");

        img.className = "user-detail-photo";
        img.src = avatarUrl(url, user.nickname);
        img.alt = user.nickname ? user.nickname + " 프로필 사진" : "프로필 사진";

        wrap.appendChild(img);
    });
}


// 학력 / 신장 / 흡연 여부 / 음주 빈도 / 종교 / MBTI (입력된 항목만 보여 준다)
function renderUserDetailInfoGrid(user) {

    const items = [
        { label: "학력 / 전공", value: user.education },
        { label: "신장", value: user.height ? user.height + " cm" : null },
        { label: "흡연 여부", value: SMOKE_STATUS_LABEL[user.smokeStatus] },
        { label: "음주 빈도", value: DRINK_STATUS_LABEL[user.drinkStatus] },
        { label: "종교", value: user.religion },
        { label: "MBTI", value: user.mbti, gold: true }
    ].filter(function (item) { return item.value; });

    const grid =
        document.getElementById("userDetailInfoGrid");

    grid.style.display = items.length ? "" : "none";
    grid.innerHTML = "";

    items.forEach(function (item) {

        const box = document.createElement("div");
        box.className = "user-detail-info-box";

        const label = document.createElement("div");
        label.className = "user-detail-info-label";
        label.textContent = item.label;

        const value = document.createElement("div");
        value.className = "user-detail-info-value" + (item.gold ? " gold" : "");
        value.textContent = item.value;

        box.appendChild(label);
        box.appendChild(value);
        grid.appendChild(box);
    });
}


// 관심사 태그 (서버가 ", "로 이어 붙여 보낸다, UserMapper.xml의 LISTAGG 참고)
function renderUserDetailInterests(interests) {

    const section =
        document.getElementById("userDetailInterestsSection");

    const wrap =
        document.getElementById("userDetailInterests");

    const tags = (interests || "")
        .split(",")
        .map(function (tag) { return tag.trim(); })
        .filter(Boolean);

    section.style.display = tags.length ? "" : "none";
    wrap.innerHTML = "";

    tags.forEach(function (tag) {

        const chip = document.createElement("span");
        chip.className = "user-tag-chip";
        chip.textContent = "#" + tag;

        wrap.appendChild(chip);
    });
}


/* 닫기 버튼 / 모달 바깥쪽 클릭 / Esc */
document.addEventListener("DOMContentLoaded", function () {

    const modal =
        document.getElementById("userDetailModal");

    if (!modal) {
        return;
    }

    document.getElementById("userDetailCloseBtn")
        .addEventListener("click", closeUserDetail);

    modal.addEventListener("click", function (event) {

        if (event.target === modal) {
            closeUserDetail();
        }
    });

    document.addEventListener("keydown", function (event) {

        if (event.key === "Escape" && modal.classList.contains("show")) {
            closeUserDetail();
        }
    });
});
