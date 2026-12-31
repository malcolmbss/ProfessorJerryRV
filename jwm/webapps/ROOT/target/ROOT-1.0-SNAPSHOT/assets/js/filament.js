// Keep one request in flight per color so rapid edits use successive revisions.
const pendingColors = new Set();
window.addEventListener("beforeunload", event => {
  if (pendingColors.size) {
    event.preventDefault();
    event.returnValue = true;
  }
});

// A redeploy can invalidate the form token while the admin login is still active.
let refreshing;
async function refreshForms() {
  const response = await fetch(location.pathname, {
    headers: {"X-Filament-Refresh": "1"},
    cache: "no-store",
    redirect: "error"
  });
  if (response.status === 401) throw new Error("login");
  if (!response.ok) throw new Error("refresh");
  const token = await response.text();
  if (!/^[a-f0-9-]{36}$/.test(token)) throw new Error("refresh");
  for (const input of document.querySelectorAll("input[name=csrf]")) input.value = token;
}

async function saveColor(form, nextName) {
  function payload() {
    const data = new URLSearchParams(new FormData(form));
    if (nextName) {
      data.set("action", "renameColor");
      data.set("nextName", nextName);
    }
    return data;
  }
  const post = () => fetch(location.pathname, {
    method: "POST",
    headers: {"X-Filament-Autosave": "1"},
    body: payload(),
    redirect: "error"
  });
  let response = await post();
  // Retry only a rejected form, never an ambiguous write.
  if (response.status === 403) {
    refreshing ??= refreshForms().finally(() => { refreshing = null; });
    await refreshing;
    response = await post();
  }
  if (response.status === 401) throw new Error("login");
  if (nextName && response.status === 422) throw new Error("duplicate");
  if (response.status !== 204) throw new Error("refresh");
}

for (const form of document.querySelectorAll("#current-colors form")) {
  const fields = form.elements;
  const notice = form.querySelector("output");
  fields.hex.setAttribute("aria-label", "Choose color for " + fields.namedItem("name").value);
  const remove = form.querySelector(".remove-color");
  remove.hidden = false;
  remove.setAttribute("aria-label", "Delete " + fields.namedItem("name").value);
  remove.addEventListener("click", () => {
    if (pendingColors.size) {
      notice.textContent = "Wait for changes to finish saving.";
      return;
    }
    const name = fields.namedItem("name").value;
    if (!window.confirm("Delete " + name + " from PLA, PETG and TPU inventory? Existing claims will keep this color. This cannot be undone.")) return;
    fields.namedItem("action").value = "deleteColor";
    const confirmed = document.createElement("input");
    confirmed.type = "hidden";
    confirmed.name = "confirmed";
    confirmed.value = "yes";
    form.append(confirmed);
    remove.disabled = true;
    form.submit();
  });
  const edit = form.querySelector(".edit-name");
  const label = form.querySelector("strong");
  const editor = form.querySelector(".name-editor");
  const input = editor.querySelector("input");
  const [save, cancel] = editor.querySelectorAll("button");
  const current = fields.namedItem("name");
  function showEditor(open) {
    label.hidden = edit.hidden = open;
    editor.hidden = input.disabled = !open;
    edit.setAttribute("aria-label", "Edit " + current.value);
    input.value = current.value;
    notice.textContent = "";
    if (open) input.select();
  }
  showEditor(false);
  edit.onclick = () => showEditor(true);
  cancel.onclick = () => { showEditor(false); edit.focus(); };
  input.onkeydown = event => {
    if (event.key === "Enter" || event.key === "Escape") {
      event.preventDefault();
      (event.key === "Enter" ? save : cancel).click();
    }
  };
  save.onclick = async () => {
    if (pendingColors.has(form)) return;
    const next = input.value.trim();
    if (!next) {
      input.value = "";
      input.reportValidity();
      return;
    }
    if (next === current.value) return cancel.click();
    pendingColors.add(form);
    form.inert = true;
    notice.className = "";
    notice.textContent = "Saving…";
    try {
      await saveColor(form, next);
      current.value = label.textContent = next;
      fields.id.value = String(Number(fields.id.value) + 1);
      fields.hex.setAttribute("aria-label", "Choose color for " + next);
      remove.setAttribute("aria-label", "Delete " + next);
      showEditor(false);
      notice.textContent = "Saved";
    } catch (error) {
      notice.className = "error";
      if (error.message === "duplicate") {
        notice.textContent = "That name is already in use.";
      } else {
        notice.textContent = error.message === "login" ? "Reload and sign in again." : "Reload to check this color.";
        for (const control of fields) control.disabled = true;
      }
    } finally {
      form.inert = false;
      pendingColors.delete(form);
      (editor.hidden ? edit : input).focus();
    }
  };
  let dirty = false;

  function updateStockControls() {
    for (const key of ["pla", "petg", "tpu"]) {
      const out = fields[key + "_out"];
      out.disabled = !fields[key].checked;
      if (out.disabled) out.checked = false;
    }
  }
  updateStockControls();
  form.addEventListener("submit", event => event.preventDefault());
  form.addEventListener("change", async event => {
    if (event.target === input) return;
    if (!fields.pla.checked && !fields.petg.checked && !fields.tpu.checked) {
      event.target.checked = true;
      notice.className = "error";
      notice.textContent = "Keep one material. Use Out of stock instead.";
      return;
    }
    updateStockControls();
    dirty = true;
    if (pendingColors.has(form)) return;
    pendingColors.add(form);
    save.disabled = true;
    notice.className = "";
    notice.textContent = "Saving…";
    try {
      while (dirty) {
        dirty = false;
        await saveColor(form);
        fields.namedItem("id").value = String(Number(fields.namedItem("id").value) + 1);
      }
      save.disabled = false;
      notice.textContent = "Saved";
    } catch (error) {
      edit.disabled = true;
      remove.disabled = true;
      for (const input of form.querySelectorAll("input")) input.disabled = true;
      notice.className = "error";
      notice.textContent = error.message === "login"
        ? "Not saved. Reload and sign in again."
        : "Save unconfirmed. Reload to check this color.";
    } finally {
      pendingColors.delete(form);
    }
  });
}
