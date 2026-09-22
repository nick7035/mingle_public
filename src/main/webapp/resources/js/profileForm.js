/* =========================================================
   프로필 입력 폼 공용 (회원가입 / 카카오 가입 / 프로필 수정)

   - readProfileForm(form) : 폼 값을 JSON 요청 본문으로 (SignupRequest / ProfileUpdateRequest)
                             화면에 없는 칸은 null (카카오 가입의 이메일, 프로필 수정의 생년월일 등)
   - renderInterests(checkedIds)  : GET /api/interests로 #interestList 체크박스를 그린다
   - fillProfileForm(form, data)  : 저장된 값으로 입력칸 채우기 (프로필 수정)
   - showFormResult(id, message, success) : 결과 문구 (성공 auth-message / 실패 auth-error)
   ========================================================= */

function readProfileForm(form) {

    const height = fieldValue(form, "height");

    return {
        email: fieldValue(form, "email"),
        password: form.elements["password"] ? form.elements["password"].value : null,
        passwordConfirm: form.elements["passwordConfirm"] ? form.elements["passwordConfirm"].value : null,
        phone: fieldValue(form, "phone"),

        nickname: fieldValue(form, "nickname"),
        birthDate: fieldValue(form, "birthDate"),
        gender: fieldValue(form, "gender"),
        region: fieldValue(form, "region"),

        interestIds: checkedValues(form, "interestIds").map(Number),

        // 목록에 없어서 직접 입력한 관심사 이름 (서버가 찾거나 새로 만들어서 interestIds와 합친다)
        customInterestNames: checkedValues(form, "customInterestNames"),

        // photoUpload.js가 미리보기마다 넣어 둔 hidden 값
        tempFileNames: checkedValues(form, "tempFileNames"),

        job: fieldValue(form, "job"),
        height: height ? Number(height) : null,
        smokeStatus: fieldValue(form, "smokeStatus"),
        drinkStatus: fieldValue(form, "drinkStatus"),
        religion: fieldValue(form, "religion"),
        mbti: fieldValue(form, "mbti"),
        education: fieldValue(form, "education"),
        idealType: fieldValue(form, "idealType")
    };
}


/* 빈 칸 / 없는 칸은 null */
function fieldValue(form, name) {

    const field = form.elements[name];

    if (!field || field.value === undefined) {
        return null;
    }

    const value = field.value.trim();

    return value === "" ? null : value;
}


/* 체크된 체크박스 / hidden 값 목록 */
function checkedValues(form, name) {

    return Array.prototype.map.call(
        form.querySelectorAll("input[name='" + name + "']:checked, input[type='hidden'][name='" + name + "']"),
        function (input) { return input.value; });
}


/* 관심사 체크박스 (로그인 전 가입 화면에서도 쓰므로 fetch를 직접 쓴다) */
function renderInterests(checkedIds) {

    return fetch(contextPath + "/api/interests")
        .then(function (response) {

            if (!response.ok) {
                throw new Error("관심사를 불러오지 못했습니다. (" + response.status + ")");
            }
            return response.json();
        })
        .then(function (interests) {

            const list = document.getElementById("interestList");
            list.innerHTML = "";

            interests.forEach(function (interest) {

                const checkbox = document.createElement("input");
                checkbox.type = "checkbox";
                checkbox.name = "interestIds";
                checkbox.value = interest.id;
                checkbox.checked = (checkedIds || []).indexOf(interest.id) >= 0;

                list.appendChild(buildInterestChip(checkbox, interest.name));
            });

            initCustomInterestAdd();
            updateInterestCountHint();
        })
        .catch(function (error) {

            console.error("관심사 오류:", error);
        });
}


/* 체크박스 한 칸 (이름은 span에 담아 CSS로 선택 상태를 표시할 수 있게 한다) */
function buildInterestChip(checkbox, name) {

    const label = document.createElement("label");
    label.className = "interest-item";

    const span = document.createElement("span");
    span.textContent = name;

    label.appendChild(checkbox);
    label.appendChild(span);

    checkbox.addEventListener("change", updateInterestCountHint);

    return label;
}


/* 목록에 없는 관심사를 직접 입력해서 추가 (서버가 같은 이름이 있으면 재사용하고, 없으면 새로 만든다) */
function initCustomInterestAdd() {

    const input = document.getElementById("customInterestInput");
    const button = document.getElementById("customInterestAddBtn");
    const list = document.getElementById("interestList");

    if (!input || !button || !list || button.dataset.bound === "true") {
        return;
    }
    button.dataset.bound = "true";

    function addCustomInterest() {

        const name = input.value.trim();

        if (!name) {
            return;
        }

        // 이미 목록에 있는 이름(체크박스든 직접 입력했던 것이든)이면 새로 만들지 않고 그것만 체크한다
        const normalized = name.toLowerCase();

        const existing = Array.prototype.find.call(
            list.querySelectorAll(".interest-item"),
            function (item) {
                const span = item.querySelector("span");
                return span && span.textContent.trim().toLowerCase() === normalized;
            }
        );

        if (existing) {

            const existingCheckbox = existing.querySelector("input");
            existingCheckbox.checked = true;

            input.value = "";
            input.focus();
            updateInterestCountHint();
            return;
        }

        const checkbox = document.createElement("input");
        checkbox.type = "checkbox";
        checkbox.name = "customInterestNames"; // interestIds가 아니라 이름으로 보낸다 (service.InterestService가 ID로 바꾼다)
        checkbox.value = name;
        checkbox.checked = true;

        const chip = buildInterestChip(checkbox, name);
        chip.classList.add("interest-item-custom");

        list.appendChild(chip);
        input.value = "";
        input.focus();

        // checked를 코드로 켜면 change 이벤트가 안 일어나 카운터가 그대로라 직접 갱신한다
        updateInterestCountHint();
    }

    button.addEventListener("click", addCustomInterest);
    input.addEventListener("keydown", function (event) {

        if (event.key === "Enter") {
            event.preventDefault();
            addCustomInterest();
        }
    });
}


/* 선택 개수 안내 (목록에서 고른 것 + 직접 입력한 것을 합쳐서 보여 준다, 둘 다 저장된다) */
function updateInterestCountHint() {

    const hint = document.getElementById("interestCountHint");

    if (!hint) {
        return;
    }

    const checkedCount = document.querySelectorAll(
        "#interestList input[name='interestIds']:checked, #interestList input[name='customInterestNames']:checked"
    ).length;
    const min = (typeof INTEREST_MIN_COUNT === "number") ? INTEREST_MIN_COUNT : 3;

    hint.textContent = checkedCount + "개 선택됨 (최소 " + min + "개)";
    hint.classList.toggle("ok", checkedCount >= min);
    hint.classList.toggle("fail", checkedCount < min);
}


/* 저장된 값으로 입력칸 채우기 (data의 키와 입력칸 name이 같은 것만) */
function fillProfileForm(form, data) {

    Object.keys(data).forEach(function (name) {

        const field = form.elements[name];

        // 체크박스 묶음 / 파일 / 없는 칸은 건너뛴다
        if (!field || field instanceof RadioNodeList || field.type === "checkbox" || field.type === "file") {
            return;
        }

        field.value = (data[name] === null || data[name] === undefined) ? "" : data[name];
    });
}


function showFormResult(id, message, success) {

    const box = document.getElementById(id);

    box.textContent = message;
    box.className = success ? "auth-message" : "auth-error";
    box.hidden = false;
}
