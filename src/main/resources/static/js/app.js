/*
 * Suggestions while typing. An input with data-suggest="/api/..." asks that address for matches and shows
 * them in a list under the field. Without JavaScript the field still works as a plain text field.
 */
(function () {
    "use strict";

    const MIN_LETTERS = 2;
    const WAIT_MS = 200;

    /** How one answer of each API is shown and what is put in the field when it is chosen. */
    const KINDS = {
        icd10: item => ({value: item.code, text: item.code + " · " + item.name}),
        patients: item => ({value: item.fullName, text: item.fullName + " · " + item.phone})
    };

    document.querySelectorAll("input[data-suggest]").forEach((input, index) => {
        const describe = KINDS[input.dataset.kind];
        const list = document.createElement("ul");
        let timer;
        let latest = 0;
        let active = -1;

        list.className = "suggestions";
        list.id = "suggestions-" + index;
        list.setAttribute("role", "listbox");
        list.hidden = true;
        input.after(list);
        input.autocomplete = "off";
        input.setAttribute("role", "combobox");
        input.setAttribute("aria-autocomplete", "list");
        input.setAttribute("aria-controls", list.id);
        input.setAttribute("aria-expanded", "false");

        const close = () => {
            latest++; // an answer that is still on its way must not open the list again
            clearTimeout(timer);
            list.hidden = true;
            active = -1;
            input.setAttribute("aria-expanded", "false");
            input.removeAttribute("aria-activedescendant");
        };

        const choose = option => {
            input.value = option.dataset.value;
            close();
            if (input.dataset.submit === "true") {
                input.form.requestSubmit();
            }
        };

        const mark = position => {
            const options = list.children;
            active = (position + options.length) % options.length;
            Array.from(options).forEach((option, i) => option.setAttribute("aria-selected", String(i === active)));
            input.setAttribute("aria-activedescendant", options[active].id);
            options[active].scrollIntoView({block: "nearest"});
        };

        const show = items => {
            list.replaceChildren(...items.map((item, i) => {
                const {value, text} = describe(item);
                const option = document.createElement("li");
                option.id = list.id + "-" + i;
                option.dataset.value = value;
                option.textContent = text;
                option.setAttribute("role", "option");
                option.addEventListener("mousedown", event => {
                    event.preventDefault(); // keeps the field focused, so that blur does not close the list first
                    choose(option);
                });
                return option;
            }));
            active = -1;
            list.hidden = items.length === 0;
            input.setAttribute("aria-expanded", String(items.length > 0));
        };

        input.addEventListener("input", () => {
            clearTimeout(timer);
            const text = input.value.trim();
            // long numbers are not sent: they may be an ЕГН, and it must not end up in an address
            if (text.length < MIN_LETTERS || /^\d{7,}$/.test(text)) {
                close();
                return;
            }
            timer = setTimeout(() => {
                const mine = ++latest;
                fetch(input.dataset.suggest + "?q=" + encodeURIComponent(text), {headers: {Accept: "application/json"}})
                    .then(answer => answer.ok ? answer.json() : [])
                    .then(items => {
                        if (mine === latest) {
                            show(items);
                        }
                    })
                    .catch(() => close());
            }, WAIT_MS);
        });

        input.addEventListener("keydown", event => {
            if (list.hidden) {
                return;
            }
            if (event.key === "ArrowDown" || event.key === "ArrowUp") {
                event.preventDefault();
                mark(event.key === "ArrowDown" ? active + 1 : (active < 0 ? 0 : active) - 1);
            } else if (event.key === "Enter" && active >= 0) {
                event.preventDefault();
                choose(list.children[active]);
            } else if (event.key === "Escape") {
                close();
            }
        });
        input.addEventListener("blur", close);
    });

    /* The prescription form: one more medicine row. */
    document.querySelectorAll("button[data-add-row]").forEach(button => {
        button.hidden = false;
        button.addEventListener("click", () => {
            const rows = button.form.querySelectorAll(".medicine-row");
            const copy = rows[rows.length - 1].cloneNode(true);
            copy.querySelectorAll("input").forEach(field => { field.value = ""; });
            copy.querySelector("select").selectedIndex = 0;
            rows[rows.length - 1].after(copy);
            copy.querySelector("select").focus();
        });
    });
})();
