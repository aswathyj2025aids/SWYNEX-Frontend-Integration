document.addEventListener("DOMContentLoaded", function () {
    const splitSelect = document.getElementById("splitTypeSelect");
    const unequalBox = document.getElementById("unequalInputs");
    const percentageBox = document.getElementById("percentageInputs");

    function toggleSplitInputs() {
        if (!splitSelect) return;
        const val = splitSelect.value;
        if (unequalBox) unequalBox.classList.toggle("d-none", val !== "UNEQUAL");
        if (percentageBox) percentageBox.classList.toggle("d-none", val !== "PERCENTAGE");
    }

    if (splitSelect) {
        splitSelect.addEventListener("change", toggleSplitInputs);
        toggleSplitInputs();
    }
});
