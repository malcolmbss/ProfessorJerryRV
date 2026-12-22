(async () => {
  const style = document.querySelector("#glossary-style");
  const container = document.querySelector("#glossary");

  async function read(file) {
    const response = await fetch("assets/" + file);
    if (!response.ok) throw new Error(file + " unavailable");
    return response.json();
  }

  function element(tag, text, className) {
    const node = document.createElement(tag);
    node.textContent = text;
    if (className) node.className = className;
    return node;
  }

  function card(term, grouped) {
    const article = element("article", "", "quick-read-card");
    article.id = term.id;
    article.tabIndex = -1;
    const title = element(grouped ? "h3" : "h2", term.name);
    if (term.recentlyAdded) title.append(element("span", "Recently Added", "new-term"));
    article.append(title);
    if (term.descriptor) article.append(element("p", term.descriptor, "descriptor"));
    const definition = element("p", term.definition);
    if (term.quickRead) {
      const link = element("a", term.quickRead.title);
      link.href = "quick-reads.html#" + term.quickRead.id;
      definition.append(" Read my article, ", link);
    }
    if (term.images?.length) {
      const gallery = element("div", "", "term-images");
      for (const { src, alt } of term.images) {
        const image = new Image();
        image.alt = alt || "";
        image.loading = "lazy";
        image.src = src;
        gallery.append(image);
      }
      article.append(gallery);
    }
    article.append(definition);
    if (term.services?.length) {
      const services = element("p", (term.serviceIntro || "See my services and pricing for") + " ");
      term.services.forEach(({ id, label }, index) => {
        if (index) services.append(" and ");
        const link = element("a", label);
        link.href = "services.html#" + id;
        services.append(link);
      });
      services.append(".");
      article.append(services);
    }
    return article;
  }

  try {
    const [terms, categories] = await Promise.all([
      read("glossary.json"), read("glossary-categories.json")
    ]);
    const byName = (a, b) => a.name.localeCompare(b.name, "en");
    terms.sort(byName);
    categories.sort(byName);

    const categoryIndex = document.querySelector("#category-index");
    const categoryList = categoryIndex.querySelector("ul");
    function categoryId(category) {
      return "category-" + category.name.toLowerCase().replace(/[^a-z0-9]+/g, "-");
    }

    function addIndexLink(list, label, id) {
      const link = element("a", label);
      link.href = "#" + id;
      const item = element("li", "");
      item.append(link);
      list.append(item);
    }
    for (const category of categories) {
      if (terms.some(term => term.category === category.name)) {
        addIndexLink(categoryList, category.name, categoryId(category));
      }
    }

    const recent = document.querySelector("#recent-terms");
    const list = recent.querySelector("ul");
    for (const term of terms) {
      if (!term.recentlyAdded) continue;
      addIndexLink(list, term.name, term.id);
    }
    recent.hidden = !list.childElementCount;

    const pageSize = 10;
    const pages = Math.max(1, Math.ceil(terms.length / pageSize));
    const pagers = document.querySelectorAll(".glossary-pages");
    const groupedTerms = categories.flatMap(category =>
      terms.filter(term => term.category === category.name)
    );

    function renderPager(nav, page, start, count) {
      nav.hidden = pages === 1;
      nav.replaceChildren(element("span", "Terms " + (start + 1) + "–" + (start + count) + " of " + terms.length));
      function addLink(label, number) {
        const link = element("a", label);
        link.href = "#page-" + number;
        if (number === page) {
          link.setAttribute("aria-current", "page");
          link.addEventListener("click", event => {
            if (location.hash !== link.hash) return;
            event.preventDefault();
            const top = categoryIndex.hidden ? pagers[0] : categoryIndex;
            top.focus({ preventScroll: true });
            top.scrollIntoView();
          });
        }
        nav.append(link);
      }
      if (page > 1) addLink("Previous", page - 1);
      for (let number = 1; number <= pages; number++) addLink(String(number), number);
      if (page < pages) addLink("Next", page + 1);
    }

    function render() {
      const grouped = new URLSearchParams(location.search).get("view") !== "az";
      style.value = grouped ? "category" : "az";
      const ordered = grouped ? groupedTerms : terms;
      // Resolve stable term links against the current ordering, even before a card exists.
      let hash = location.hash.slice(1);
      if (hash === "anti-sway-bar") hash = "anti-sway-hitch";
      if (hash === "blue-boy") hash = "honey-wagon";
      const group = grouped && categories.find(category => categoryId(category) === hash);
      const index = ordered.findIndex(term => group ? term.category === group.name : term.id === hash);
      const requested = /^page-(\d+)$/.exec(hash);
      const page = index >= 0 ? Math.floor(index / pageSize) + 1
        : Math.min(pages, Math.max(1, Number(requested?.[1]) || 1));
      categoryIndex.hidden = !grouped || page !== 1;
      const start = (page - 1) * pageSize;
      const visible = ordered.slice(start, start + pageSize);
      for (const nav of pagers) renderPager(nav, page, start, visible.length);

      container.replaceChildren();
      if (grouped) {
        for (const category of categories) {
          const members = visible.filter(term => term.category === category.name);
          if (!members.length) continue;
          const section = element("section", "", "term-group");
          section.id = categoryId(category);
          section.tabIndex = -1;
          section.append(element("h2", category.name), element("p", category.description));
          section.append(...members.map(term => card(term, true)));
          container.append(section);
        }
      } else {
        container.append(...visible.map(term => card(term, false)));
      }

      const pageTop = categoryIndex.hidden ? pagers[0] : categoryIndex;
      const target = index >= 0 ? document.getElementById(hash) : requested && pageTop;
      if (target) {
        if (index >= 0 && !group) target.classList.add("linked-term");
        target.focus({ preventScroll: true });
        target.scrollIntoView();
      }
    }

    style.disabled = false;
    style.addEventListener("change", () => {
      const url = new URL(location.href);
      if (style.value === "az") url.searchParams.set("view", "az");
      else url.searchParams.delete("view");
      url.hash = "page-1";
      history.pushState(null, "", url);
      render();
    });
    window.addEventListener("popstate", render);
    render();
  } catch (error) {
    console.error(error);
    container.querySelector("[role=status]").textContent = "The glossary couldn’t load. Please refresh to try again.";
  }
})();
