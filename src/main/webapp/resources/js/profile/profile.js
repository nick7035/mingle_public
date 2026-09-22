/* =========================================================
   내 프로필 화면 (모두 JSON API로 처리하고 페이지는 이동하지 않는다)

   - 내 프로필 / 관심사 불러오기  : GET /api/profile, GET /api/interests
   - 등록된 사진 삭제 / 대표 지정 : /api/profile-photos
   - 프로필 저장                 : PUT /api/profile

   비밀번호 변경 / 휴면 / 탈퇴는 환경설정 화면으로 옮겼다 (js/settings.js)

   사진 추가는 photoUpload.js가 temp에 올리고, 저장할 때 tempFileNames로 함께 보낸다.
   요청은 common.js의 sendJson (실패하면 서버의 { message }로 Error)
   폼 읽기 / 결과 문구는 profileForm.js
   ========================================================= */

const MAX_PHOTOS = 3;

const PHOTO_API = "/api/profile-photos";
const PROFILE_API = "/api/profile";


document.addEventListener("DOMContentLoaded", function () {

    const profileForm = document.getElementById("profileForm");

    profileForm.addEventListener("submit", function (event) {
        event.preventDefault();
        saveProfile(profileForm);
    });

    loadProfile();
});


/* =========================================================
   불러오기 (관심사 체크박스를 먼저 그리고 저장된 값을 채운다)
   ========================================================= */

function loadProfile() {

    return fetchJson(PROFILE_API)
        .then(function (profile) {

            return renderInterests(profile.interestIds).then(function () {
                renderProfile(profile);
            });
        })
        .catch(function (error) {

            console.error("프로필 오류:", error);
            showFormResult("profileResult", error.message, false);
        });
}


function renderProfile(profile) {

    const form = document.getElementById("profileForm");

    fillProfileForm(form, profile);

    document.getElementById("email").value = profile.email || "";
    document.getElementById("birthGender").value =
        formatDateKey(profile.birthDate) + " / " + (profile.gender === "MALE" ? "남성" : "여성");

    renderCustomInterests(profile.customInterestNames || []);

    renderPhotos(profile.photos || []);
}


/* 예전에 직접 입력해서 만든 관심사는 목록에 없으므로 체크된 칩으로 따로 그린다 (저장하면 이름으로 다시 보낸다) */
function renderCustomInterests(names) {

    const list = document.getElementById("interestList");

    names.forEach(function (name) {

        const checkbox = document.createElement("input");
        checkbox.type = "checkbox";
        checkbox.name = "customInterestNames";
        checkbox.value = name;
        checkbox.checked = true;

        const chip = buildInterestChip(checkbox, name);
        chip.classList.add("interest-item-custom");

        list.appendChild(chip);
    });

    updateInterestCountHint();
}


/* 등록된 사진 (대표 사진이 먼저) */
function renderPhotos(photos) {

    const list = document.getElementById("photoList");
    list.innerHTML = "";

    photos.forEach(function (photo) {

        const primary = photo.isPrimary === 1;

        const item = document.createElement("div");
        item.className = "photo-item" + (primary ? " primary" : "");

        const image = document.createElement("img");
        image.src = contextPath + photo.photoUrl;
        image.alt = "프로필 사진";
        item.appendChild(image);

        if (primary) {
            const badge = document.createElement("span");
            badge.className = "photo-badge";
            badge.textContent = "대표";
            item.appendChild(badge);
        }

        const actions = document.createElement("div");
        actions.className = "photo-actions";

        if (!primary) {
            actions.appendChild(photoButton("photo-primary-btn", "대표로", photo.id));
        }
        actions.appendChild(photoButton("photo-delete-btn", "삭제", photo.id));

        item.appendChild(actions);
        list.appendChild(item);
    });

    document.getElementById("photoEmpty").hidden = photos.length > 0;

    // 더 올릴 수 있는 장수 (photoUpload.js가 읽는다)
    photoLimit = MAX_PHOTOS - photos.length;
}


function photoButton(className, text, photoId) {

    const button = document.createElement("button");
    button.type = "button";
    button.className = className;
    button.textContent = text;
    button.dataset.photoId = photoId;

    return button;
}


/* =========================================================
   등록된 사진
   ========================================================= */

document.addEventListener("click", function (event) {

    const deleteButton = event.target.closest(".photo-delete-btn");

    if (deleteButton) {
        deletePhoto(deleteButton.dataset.photoId);
        return;
    }

    const primaryButton = event.target.closest(".photo-primary-btn");

    if (primaryButton) {
        setPrimaryPhoto(primaryButton.dataset.photoId);
    }
});


function deletePhoto(photoId) {

    if (!confirm("이 사진을 삭제할까요?")) {
        return;
    }

    refreshAfter(sendJson("DELETE", PHOTO_API + "/" + photoId));
}


function setPrimaryPhoto(photoId) {

    refreshAfter(sendJson("PUT", PHOTO_API + "/" + photoId + "/primary"));
}


/* 성공하면 프로필을 다시 불러와 사진 목록 / 휴면 안내를 맞춘다 */
function refreshAfter(request) {

    request
        .then(function () {
            loadProfile();
        })
        .catch(function (error) {
            console.error("처리 오류:", error);
            alert(error.message);
        });
}


/* =========================================================
   프로필 저장
   ========================================================= */

function saveProfile(form) {

    const body = readProfileForm(form);

    const saveButton = document.getElementById("profileSaveBtn");
    saveButton.disabled = true;

    sendJson("PUT", PROFILE_API, body)
        .then(function () {

            // 새 사진은 등록되었으니 임시 미리보기를 비우고 사진 목록을 다시 불러온다
            document.getElementById("tempPhotoList").innerHTML = "";

            showFormResult("profileResult", "프로필을 저장했습니다.", true);

            return loadProfile();
        })
        .catch(function (error) {

            showFormResult("profileResult", error.message, false);
        })
        .finally(function () {

            saveButton.disabled = false;
        });
}
