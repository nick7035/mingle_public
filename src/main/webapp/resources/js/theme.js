/* =========================================================
   화면 테마 (다크 / 파스텔)

   - <head>에서 불러서 화면이 그려지기 전에 저장된 테마를 <html data-theme>에 붙인다 (깜빡임 방지)
   - 상단 네비(.app-nav-right) / 페이지 헤더(.page-header)에 전환 버튼을 넣고, 둘 다 없으면 오른쪽 위에 띄운다
   - 선택은 이 브라우저의 localStorage에만 저장된다
   ========================================================= */

(function () {

    var STORAGE_KEY = "mingle-theme";
    var THEMES = {
        dark:   { label: "🌙 다크",   next: "pastel" },
        pastel: { label: "🌸 파스텔", next: "dark" }
    };

    function loadTheme() {
        try {
            var saved = localStorage.getItem(STORAGE_KEY);
            return THEMES[saved] ? saved : "dark";
        } catch (e) {
            return "dark";
        }
    }

    function applyTheme(theme) {
        if (theme === "dark") {
            document.documentElement.removeAttribute("data-theme");
        } else {
            document.documentElement.setAttribute("data-theme", theme);
        }
    }

    function saveTheme(theme) {
        try {
            localStorage.setItem(STORAGE_KEY, theme);
        } catch (e) {
            // 저장이 막힌 브라우저면 이번 화면에서만 바뀐다
        }
    }

    var current = loadTheme();
    applyTheme(current);

    function addToggleButton() {

        if (document.getElementById("themeToggleBtn")) {
            return;
        }

        // 헤더가 없는 화면(로그인 / 가입)은 body 오른쪽 위에 띄운다
        var target = document.querySelector(".app-nav-right")
                || document.querySelector(".page-header")
                || document.body;

        var btn = document.createElement("button");
        btn.type = "button";
        btn.id = "themeToggleBtn";
        btn.className = "theme-toggle-btn";
        btn.textContent = THEMES[current].label;
        btn.title = "화면 테마 바꾸기";

        btn.addEventListener("click", function () {
            current = THEMES[current].next;
            applyTheme(current);
            saveTheme(current);
            btn.textContent = THEMES[current].label;
        });

        if (target === document.body) {
            btn.classList.add("floating");
            target.appendChild(btn);
        } else if (target.classList.contains("page-header")) {
            btn.classList.add("in-page-header");
            target.appendChild(btn);
        } else {
            target.insertBefore(btn, target.firstChild);
        }
    }

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", addToggleButton);
    } else {
        addToggleButton();
    }
})();
