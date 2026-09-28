/* =========================================================
   회원 상세 프로필 팝업 (추천 카드 / 좋아요 내역 카드 클릭)

   GET /api/users/{userId}

   화면에 필요한 것 (미리 선언/포함)
   - Tailwind CDN (cdn.tailwindcss.com)
   - common.js (resolveUrl, fetchJson)

   모달 DOM은 이 스크립트가 처음 열릴 때 만들어서 <body>에 붙인다.
   ========================================================= */

const SMOKE_STATUS_LABELS = { NON_SMOKER: "비흡연", SOMETIMES: "가끔 흡연", SMOKER: "흡연" };
const DRINK_STATUS_LABELS = { NEVER: "전혀 안 마심", SOMETIMES: "가끔 마심", OFTEN: "자주 마심" };


function openUserDetailModal(userId) {

    if (!userId) {
        return;
    }

    ensureUserDetailModal();

    fetchJson("/api/users/" + userId)
        .then(renderUserDetailModal)
        .catch(function (error) {
            console.error(error);
            alert("회원 정보를 불러오는 중 오류가 발생했습니다.");
        });
}


function closeUserDetailModal() {

    const modal = document.getElementById("userDetailModal");

    if (modal) {
        modal.classList.add("hidden");
        modal.classList.remove("flex");
    }
}


function ensureUserDetailModal() {

    if (document.getElementById("userDetailModal")) {
        return;
    }

    const modal = document.createElement("div");

    modal.id = "userDetailModal";
    modal.className = "fixed inset-0 bg-black/70 backdrop-blur-sm hidden items-center justify-center z-[1000] p-4";

    modal.innerHTML =
        '<div class="bg-[#16161f] border border-[#262638] w-full max-w-lg rounded-3xl shadow-2xl relative max-h-[90vh] overflow-y-auto">' +
            '<button id="userDetailCloseBtn" type="button" class="absolute top-4 right-4 w-8 h-8 rounded-full bg-black/40 hover:bg-black/60 text-gray-300 hover:text-white font-bold z-10">✕</button>' +
            '<div class="p-6 space-y-5">' +
                '<div id="userDetailPhoto" class="w-full aspect-[4/3] rounded-2xl bg-[#0b0b10] bg-cover bg-center border border-[#262638] flex items-center justify-center"></div>' +

                '<div class="flex items-start justify-between gap-3">' +
                    '<div class="min-w-0">' +
                        '<h2 id="userDetailNameAge" class="text-2xl font-bold font-serif text-white truncate"></h2>' +
                        '<p id="userDetailJobRegion" class="text-sm text-gray-400 mt-0.5 truncate"></p>' +
                    '</div>' +
                    '<span class="shrink-0 bg-[#d4af37]/20 text-[#d4af37] text-[10px] font-bold px-3 py-1 rounded-full">인증된 프로필</span>' +
                '</div>' +

                '<div class="grid grid-cols-2 gap-3 text-xs">' +
                    '<div class="bg-[#0b0b10] border border-[#262638] p-3.5 rounded-2xl"><span class="text-gray-500 block mb-1">학력 / 전공</span><span id="userDetailEducation" class="font-semibold text-white"></span></div>' +
                    '<div class="bg-[#0b0b10] border border-[#262638] p-3.5 rounded-2xl"><span class="text-gray-500 block mb-1">신장</span><span id="userDetailHeight" class="font-semibold text-white"></span></div>' +
                    '<div class="bg-[#0b0b10] border border-[#262638] p-3.5 rounded-2xl"><span class="text-gray-500 block mb-1">흡연 여부</span><span id="userDetailSmoke" class="font-semibold text-white"></span></div>' +
                    '<div class="bg-[#0b0b10] border border-[#262638] p-3.5 rounded-2xl"><span class="text-gray-500 block mb-1">음주 빈도</span><span id="userDetailDrink" class="font-semibold text-white"></span></div>' +
                    '<div class="bg-[#0b0b10] border border-[#262638] p-3.5 rounded-2xl"><span class="text-gray-500 block mb-1">종교</span><span id="userDetailReligion" class="font-semibold text-white"></span></div>' +
                    '<div class="bg-[#0b0b10] border border-[#262638] p-3.5 rounded-2xl"><span class="text-gray-500 block mb-1">MBTI</span><span id="userDetailMbti" class="font-semibold text-[#d4af37]"></span></div>' +
                '</div>' +

                '<div>' +
                    '<span class="text-gray-500 text-xs block mb-2">관심사 태그</span>' +
                    '<div id="userDetailTags" class="flex flex-wrap gap-2"></div>' +
                '</div>' +

                '<div class="bg-[#0b0b10] border border-[#262638] p-4 rounded-2xl">' +
                    '<span class="text-[#d4af37] text-xs font-bold block mb-1">자기소개 및 이상형</span>' +
                    '<p id="userDetailIntroduction" class="text-xs text-gray-300 leading-relaxed pt-1"></p>' +
                '</div>' +
            '</div>' +
        '</div>';

    document.body.appendChild(modal);

    modal.addEventListener("click", function (event) {
        if (event.target === modal) {
            closeUserDetailModal();
        }
    });

    document.getElementById("userDetailCloseBtn")
        .addEventListener("click", closeUserDetailModal);
}


function renderUserDetailModal(user) {

    const photoEl = document.getElementById("userDetailPhoto");

    if (user.photoUrl) {
        photoEl.style.backgroundImage = "url('" + resolveUrl(user.photoUrl) + "')";
        photoEl.innerHTML = "";
    } else {
        photoEl.style.backgroundImage = "none";
        photoEl.innerHTML = '<span class="text-5xl text-gray-700">?</span>';
    }

    document.getElementById("userDetailNameAge").textContent =
        (user.nickname || "") + (user.age ? (", " + user.age) : "");

    document.getElementById("userDetailJobRegion").textContent =
        [user.job, user.region].filter(Boolean).join(" · ") || "정보 미입력";

    document.getElementById("userDetailEducation").textContent = user.education || "미입력";
    document.getElementById("userDetailHeight").textContent = user.height ? (user.height + " cm") : "미입력";
    document.getElementById("userDetailSmoke").textContent = SMOKE_STATUS_LABELS[user.smokeStatus] || "미입력";
    document.getElementById("userDetailDrink").textContent = DRINK_STATUS_LABELS[user.drinkStatus] || "미입력";
    document.getElementById("userDetailReligion").textContent = user.religion || "미입력";
    document.getElementById("userDetailMbti").textContent = user.mbti || "미입력";

    document.getElementById("userDetailTags").innerHTML = user.interests
        ? user.interests.split(",").map(function (t) {
            return '<span class="text-xs bg-[#121218] px-3 py-1.5 rounded-xl text-gray-300 border border-[#262638]">#' + t.trim() + '</span>';
        }).join("")
        : '<span class="text-xs text-gray-500">등록된 관심사가 없습니다</span>';

    document.getElementById("userDetailIntroduction").textContent =
        user.introduction || "자기소개가 없습니다.";

    const modal = document.getElementById("userDetailModal");
    modal.classList.remove("hidden");
    modal.classList.add("flex");
}
