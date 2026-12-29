// Fragments from older Facebook posts are available only in the browser.
// Resolve them against real library links, never a user-supplied destination.
(() => {
  function openLegacyArticle() {
    const fragment = location.hash.slice(1).split(/[?&]/, 1)[0];
    if (!fragment) return;
    const card = document.getElementById(fragment)?.closest(".read-preview");
    const link = card?.querySelector("h2 a");
    if (!link) return;
    const destination = new URL(link.href);
    destination.search = location.search;
    location.replace(destination.href);
  }
  window.addEventListener("hashchange", openLegacyArticle);
  openLegacyArticle();
})();
