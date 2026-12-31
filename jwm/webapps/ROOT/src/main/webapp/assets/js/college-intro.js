(() => {
  const collegePopup = document.getElementById("college-intro-popup");
  const collegeOpenButton = document.querySelector("[data-college-open]");
  const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)");
  if (!collegePopup) return;

  let collegeAutoClose;
  let collegeExitTimer;

  function dismissCollege() {
    if (!collegePopup.open || collegePopup.classList.contains("is-closing")) return;
    clearTimeout(collegeAutoClose);
    if (reducedMotion.matches) {
      collegePopup.close();
      return;
    }
    collegePopup.classList.add("is-closing");
    collegeExitTimer = setTimeout(() => collegePopup.close(), 750);
  }

  collegePopup.querySelector('form[method="dialog"]').addEventListener("submit", event => {
    event.preventDefault();
    dismissCollege();
  });
  collegePopup.addEventListener("cancel", event => {
    event.preventDefault();
    dismissCollege();
  });
  collegePopup.addEventListener("close", () => {
    clearTimeout(collegeAutoClose);
    clearTimeout(collegeExitTimer);
    collegePopup.classList.remove("is-closing");
  });

  function showCollege() {
    if (collegePopup.open) return;
    collegePopup.showModal();
    const entranceDuration = reducedMotion.matches ? 0 : 1100;
    collegeAutoClose = setTimeout(dismissCollege, entranceDuration + 15000);
  }

  collegeOpenButton?.addEventListener("click", showCollege);
})();
