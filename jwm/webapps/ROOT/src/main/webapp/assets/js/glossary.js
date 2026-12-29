(() => {
  const style = document.querySelector("#glossary-style");
  const bookmarks = document.querySelector("#bookmark-pages");
  const pages = new Map(Array.from(bookmarks.children, node => [node.dataset.key, node.dataset.page]));
  style.disabled = false;
  style.addEventListener("change", () => {
    location.assign(style.value === "az" ? "/glossary.html?view=az" : "/glossary.html");
  });

  // Older links used a fragment alone for both page numbers and terms.
  function followBookmark() {
    document.querySelector(".linked-term")?.classList.remove("linked-term");
    const url = new URL(location.href);
    let key = url.hash.slice(1);
    if (key === "anti-sway-bar") key = "anti-sway-hitch";
    if (key === "blue-boy") key = "honey-wagon";
    const oldPage = /^page-(\d+)$/.exec(key);
    if (!oldPage && !pages.has(key)) return;
    const target = document.getElementById(key);
    if (target) {
      if (target.matches("article")) target.classList.add("linked-term");
      target.focus({preventScroll:true});
      target.scrollIntoView();
      return;
    }
    const n = oldPage ? Math.max(1, Math.min(Number(oldPage[1]), Number(bookmarks.dataset.pages))) : Number(pages.get(key));
    if (key.startsWith("category-")) url.searchParams.delete("view");
    if (n > 1) url.searchParams.set("page", n);
    else url.searchParams.delete("page");
    url.hash = oldPage ? "terms" : key;
    if (url.href !== location.href) location.replace(url);
  }
  window.addEventListener("hashchange", followBookmark);
  followBookmark();
})();
