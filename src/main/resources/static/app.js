const byId = id => document.getElementById(id);
const auth = byId("auth");
let registering = false;

async function post(path, data) {
  const csrf = await fetch("/api/csrf").then(response => response.json());
  const headers = { [csrf.headerName]: csrf.token };
  let body = data;
  if (data && !(data instanceof URLSearchParams)) {
    headers["Content-Type"] = "application/json";
    body = JSON.stringify(data);
  }
  return fetch(path, { method: "POST", headers, body });
}

function handle(action) {
  return async event => {
    event.preventDefault();
    const button = event.submitter || event.currentTarget;
    button.disabled = true;
    byId("message").textContent = "";
    try {
      await action();
    } catch (error) {
      byId("message").textContent = error.message;
    } finally {
      button.disabled = false;
    }
  };
}

byId("switch").onclick = () => {
  registering = !registering;
  byId("title").textContent = registering ? "Developer account" : "Sign in";
  byId("submit").textContent = registering ? "Create account" : "Sign in";
  byId("switch").textContent = registering ? "Back to sign in" : "Create developer account";
  auth.elements.password.autocomplete = registering ? "new-password" : "current-password";
  byId("message").textContent = "";
};

auth.onsubmit = handle(async () => {
  const credentials = new URLSearchParams(new FormData(auth));
  if (registering) {
    const response = await post("/api/register", Object.fromEntries(credentials));
    if (response.status === 409) throw new Error("That username is taken.");
    if (!response.ok) throw new Error("Could not create account. Check your details.");
  }
  const login = await post("/api/login", credentials);
  if (!login.ok) throw new Error("Could not sign in. Check your username and password.");
  history.replaceState(null, "", location.pathname);
  location.reload();
});

byId("logout").onclick = handle(async () => {
  const response = await post("/api/logout");
  if (!response.ok) throw new Error("Could not sign out. Refresh and try again.");
  history.replaceState(null, "", location.pathname);
  location.reload();
});

byId("quote").onsubmit = handle(async () => {
  byId("result").textContent = "";
  const quantity = byId("quote").elements.quantity.valueAsNumber;
  const response = await post("/api/quote", { quantity });
  if (response.status === 401) return location.reload();
  if (!response.ok) throw new Error("Checkout unavailable. Try again.");
  const quote = await response.json();
  byId("result").textContent = new Intl.NumberFormat("en-IN", {
    style: "currency", currency: quote.currency
  }).format(quote.totalPaise / 100);
});

const date = new Intl.DateTimeFormat("en-GB", { day: "numeric", month: "short", year: "numeric" });
const roleName = role => role === "ADMIN" ? "Admin" : "Developer";
let admin = false;
let accounts = [];
let projects = [];

function element(tag, text, className) {
  const node = document.createElement(tag);
  if (text !== undefined) node.textContent = text;
  if (className) node.className = className;
  return node;
}

function icon(id) {
  const svg = document.createElementNS("http://www.w3.org/2000/svg", "svg");
  svg.setAttribute("class", "icon");
  svg.setAttribute("aria-hidden", "true");
  const use = document.createElementNS(svg.namespaceURI, "use");
  use.setAttribute("href", "#" + id);
  svg.append(use);
  return svg;
}

function stat(symbol, label, value) {
  const card = element("div", undefined, "panel stat");
  const badge = element("span");
  badge.append(icon(symbol));
  card.append(badge, element("span", label), element("strong", value));
  return card;
}

function directory() {
  const counts = new Map();
  for (const {owner} of projects) counts.set(owner, (counts.get(owner) || 0) + 1);
  byId("stats").replaceChildren(
    stat("users", "Total users", accounts.length),
    stat("code", "Developers", accounts.filter(a => a.role === "DEVELOPER").length),
    stat("box", "Projects", projects.length)
  );
  const query = byId("query").value.trim().toLowerCase();
  const role = byId("role").value;
  const rows = accounts.filter(a => a.username.includes(query) && (!role || a.role === role));
  byId("accounts").replaceChildren(...rows.map(({username, role, joined}) => {
    const row = element("tr");
    const link = element("a", username);
    link.href = "#users/" + username;
    link.setAttribute("aria-label", username);
    link.prepend(element("span", username[0].toUpperCase(), "avatar"));
    row.insertCell().append(link);
    row.insertCell().append(element("span", roleName(role), "pill " + role));
    row.insertCell().textContent = counts.get(username) || 0;
    row.insertCell().textContent = "₹0.00";
    row.insertCell().textContent = date.format(new Date(joined));
    row.insertCell().append(icon("arrow"));
    row.onclick = event => {
      if (!event.target.closest("a")) location.hash = link.hash;
    };
    return row;
  }));
  byId("count").textContent = rows.length
    ? rows.length + (rows.length === 1 ? " user" : " users") + " · Billing inactive"
    : "No matching users. Try a different name or role.";
}

byId("query").oninput = directory;
byId("role").onchange = directory;

function projectRow(project) {
  const details = element("details");
  const header = element("summary");
  const label = element("div");
  label.append(element("b", project.name), element("small", project.owner + " · " + project.branch));
  header.append(icon("box"), label, element("span", "Draft", "pill"), icon("arrow"));
  const info = element("dl");
  for (const [key, value] of [
    ["Repository", project.repository], ["Branch", project.branch],
    ["Created", date.format(new Date(project.created))], ["Deployment", "Not deployed"]
  ]) {
    info.append(element("dt", key), element("dd", value));
  }
  details.append(header, info);
  return details;
}

function render() {
  const [route, username, subpage] = location.hash.slice(1).split("/");
  const account = admin && route === "users" && accounts.find(a => a.username === username);
  const tabs = admin && !account
    ? [["users", "Users", "directory"], ["box", "Projects", "overview"]]
    : [["box", "Overview", "overview"]];
  tabs.push(["chart", "Analytics", "metrics"], ["card", "Billing", "billing"]);
  if (!account) tabs.push(["code", "Sandbox", "quote"]);

  const prefix = account ? "#users/" + username + "/" : "#";
  const selected = account ? subpage : route;
  const active = tabs.find(tab => tab[1].toLowerCase() === selected) || tabs[0];
  const [, title, view] = active;
  byId("nav").replaceChildren(...tabs.map(tab => {
    const [symbol, label] = tab;
    const link = element("a", label);
    link.prepend(icon(symbol));
    link.href = prefix + label.toLowerCase();
    if (tab === active) link.setAttribute("aria-current", "page");
    return link;
  }));
  byId("back").hidden = !account;
  byId("context").textContent = admin ? "Platform admin" : "Developer";
  byId("heading").textContent = account ? username : title;
  if (account) byId("heading").append(element("span", roleName(account.role), "pill " + account.role));
  document.title = (account ? username + " · " : "") + title + " · CloudSense";
  byId("reload").hidden = !admin || view === "quote";
  byId("actions").hidden = admin || view !== "overview";
  byId("message").textContent = "";
  for (const id of ["directory", "overview", "metrics", "billing", "quote"]) {
    byId(id).hidden = view !== id;
  }
  const scoped = account ? projects.filter(p => p.owner === username) : projects;
  if (view === "directory") directory();
  if (view === "overview") {
    byId("total").textContent = scoped.length;
    byId("projects").replaceChildren(...scoped.map(projectRow));
    byId("empty").hidden = scoped.length !== 0;
    byId("start").hidden = admin;
    byId("emptyTitle").textContent = admin ? "No projects yet" : "Create your first project";
    byId("emptyHint").textContent = admin
      ? "Saved projects will appear here."
      : "Start with a GitHub repository and a branch.";
    byId("billLink").href = prefix + "billing";
    byId("analyticsLink").href = prefix + "analytics";
  }
  if (view === "metrics") {
    byId("metricsStats").replaceChildren(
      stat("box", "Project drafts", scoped.length),
      stat("code", "Repositories", new Set(scoped.map(p => p.repository.toLowerCase())).size),
      stat("chart", "Deployments", 0)
    );
  }
}

async function read(path) {
  const response = await fetch(path);
  if (response.status === 401) return location.reload();
  if (!response.ok) throw new Error("Could not load your workspace. Refresh to try again.");
  return response.json();
}

async function refresh() {
  if (admin) {
    [accounts, projects] = await Promise.all([read("/api/admin/accounts"), read("/api/admin/projects")]);
  } else {
    projects = await read("/api/projects");
  }
  render();
}

byId("reload").onclick = handle(refresh);
byId("connect").onclick = () => byId("github").showModal();
for (const cancel of document.querySelectorAll("[data-close]")) {
  cancel.onclick = () => cancel.closest("dialog").close();
}
function openDraft() {
  byId("github").close();
  byId("draftError").textContent = "";
  byId("newProject").showModal();
}
byId("deploy").onclick = byId("start").onclick = byId("manual").onclick = openDraft;
byId("draft").onsubmit = handle(async () => {
  const form = byId("draft");
  try {
    const result = await post("/api/projects", Object.fromEntries(new FormData(form)));
    if (result.status === 401) return location.reload();
    if (result.status === 409) throw new Error("You already have a project with this name.");
    if (!result.ok) throw new Error("Could not save the draft. Check your project details.");
  } catch (error) {
    byId("draftError").textContent = error.message;
    return;
  }
  form.reset();
  byId("newProject").close();
  await refresh();
});

async function load() {
  const response = await fetch("/api/me");
  if (response.status === 401) {
    auth.hidden = false;
    return;
  }
  if (!response.ok) throw new Error("Could not load your session.");
  const user = await response.json();
  admin = user.role === "ADMIN";
  byId("identity").textContent = user.username;
  byId("initial").textContent = user.username[0].toUpperCase();
  byId("session").hidden = byId("context").hidden = false;
  await refresh();
  byId("workspace").hidden = byId("nav").hidden = false;
  window.addEventListener("hashchange", render);
}

load().catch(error => { byId("message").textContent = error.message; });
