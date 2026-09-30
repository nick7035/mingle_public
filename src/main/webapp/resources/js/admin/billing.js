const ADMIN_PRODUCTS_API = "/api/admin/products";

// 상품 설명(혜택 목록) 최대 길이 (서버 AdminProductServiceImpl, DB 컬럼과 같은 값)
const DESCRIPTION_MAX_LENGTH = 1000;


document.addEventListener("DOMContentLoaded", function () {
    loadProducts();
});


function loadProducts() {

    const list = document.getElementById("productList");
    list.setAttribute("aria-busy", "true");

    fetchJson(ADMIN_PRODUCTS_API)
        .then(function (products) {
            list.innerHTML = "";

            if (products.length === 0) {
                const empty = document.createElement("p");
                empty.className = "billing-loading";
                empty.textContent = "등록된 상품이 없습니다.";
                list.appendChild(empty);
                return;
            }

            products.forEach(function (product) {
                list.appendChild(createProductForm(product));
            });
        })
        .catch(function (error) {
            showBillingMessage(error.message, true);
            list.innerHTML = "";
        })
        .finally(function () {
            list.setAttribute("aria-busy", "false");
        });
}


function createProductForm(product) {

    const form = document.createElement("form");
    form.className = "billing-product";
    form.dataset.productId = product.productId;
    form.addEventListener("submit", saveProduct);

    const heading = document.createElement("header");
    heading.className = "product-heading";

    const name = document.createElement("h2");
    name.textContent = product.name;

    const tier = document.createElement("span");
    tier.className = "tier-label tier-" + String(product.tier).toLowerCase();
    tier.textContent = product.tier;
    heading.appendChild(name);
    heading.appendChild(tier);

    const fields = document.createElement("div");
    fields.className = "product-fields";
    fields.appendChild(createNumberField("가격 (원)", "price", product.price, 0, 100));
    fields.appendChild(createNumberField("기간 (일)", "durationDays", product.durationDays, 1, 1));
    fields.appendChild(createDescriptionField(product.description));
    fields.appendChild(createActiveField(product.name, product.active));

    const footer = document.createElement("footer");
    footer.className = "product-footer";

    const feedback = document.createElement("span");
    feedback.className = "save-feedback";
    feedback.setAttribute("aria-live", "polite");

    const button = document.createElement("button");
    button.className = "save-button";
    button.type = "submit";
    button.textContent = "저장";

    footer.appendChild(feedback);
    footer.appendChild(button);
    form.appendChild(heading);
    form.appendChild(fields);
    form.appendChild(footer);

    form.querySelectorAll("input, textarea").forEach(function (field) {
        field.addEventListener("input", clearFeedback);
        field.addEventListener("change", clearFeedback);
    });

    return form;
}


function createNumberField(labelText, name, value, min, step) {

    const field = document.createElement("label");
    field.className = "product-field";

    const label = document.createElement("span");
    label.textContent = labelText;

    const input = document.createElement("input");
    input.type = "number";
    input.name = name;
    input.min = min;
    input.step = step;
    input.value = value;
    input.required = true;

    field.appendChild(label);
    field.appendChild(input);
    return field;
}


function createDescriptionField(description) {

    const field = document.createElement("label");
    field.className = "product-field product-description-field";

    // 구독 화면의 상품 카드가 한 줄씩 ✓ 혜택 목록으로 보여 준다
    const label = document.createElement("span");
    label.textContent = "혜택 목록 ";

    const hint = document.createElement("small");
    hint.className = "product-field-hint";
    hint.textContent = "한 줄에 혜택 하나 · \" - \" 뒤는 보조 설명으로 흐리게 표시돼요";
    label.appendChild(hint);

    const textarea = document.createElement("textarea");
    textarea.name = "description";
    textarea.rows = 7;
    textarea.maxLength = DESCRIPTION_MAX_LENGTH;
    textarea.value = description || "";
    textarea.required = true;

    field.appendChild(label);
    field.appendChild(textarea);
    return field;
}


function createActiveField(productName, active) {

    const field = document.createElement("label");
    field.className = "product-sale";

    const label = document.createElement("span");
    label.textContent = "판매";

    const checkbox = document.createElement("input");
    checkbox.type = "checkbox";
    checkbox.name = "active";
    checkbox.checked = active;
    checkbox.setAttribute("aria-label", productName + " 판매");

    field.appendChild(label);
    field.appendChild(checkbox);
    return field;
}


function saveProduct(event) {

    event.preventDefault();

    const form = event.currentTarget;
    const button = form.querySelector(".save-button");
    const request = {
        price: Number(form.elements.price.value),
        durationDays: Number(form.elements.durationDays.value),
        description: form.elements.description.value.trim(),
        active: form.elements.active.checked
    };

    button.disabled = true;
    showFeedback(form, "저장 중...");
    showBillingMessage("", false);

    sendJson("PUT", ADMIN_PRODUCTS_API + "/" + form.dataset.productId, request)
        .then(function (product) {
            form.elements.price.value = product.price;
            form.elements.durationDays.value = product.durationDays;
            form.elements.description.value = product.description || "";
            form.elements.active.checked = product.active;
            showFeedback(form, "저장되었습니다.");
            showBillingMessage("변경 사항이 구독 구매 화면에 반영됐습니다.", false);
        })
        .catch(function (error) {
            showFeedback(form, error.message);
        })
        .finally(function () {
            button.disabled = false;
        });
}


function clearFeedback(event) {
    event.currentTarget.form.querySelector(".save-feedback").textContent = "";
}


function showFeedback(form, message) {
    form.querySelector(".save-feedback").textContent = message;
}


function showBillingMessage(message, isError) {
    const result = document.getElementById("billingMessage");
    result.textContent = message;
    result.hidden = !message;
    result.classList.toggle("is-error", isError);
}