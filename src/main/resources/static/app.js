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
  location.reload();
});

byId("logout").onclick = handle(async () => {
  const response = await post("/api/logout");
  if (!response.ok) throw new Error("Could not sign out. Refresh and try again.");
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

async function load() {
  const response = await fetch("/api/me");
  if (response.status === 401) {
    auth.hidden = false;
    return;
  }
  if (!response.ok) throw new Error("Could not load your session.");
  const user = await response.json();
  byId("identity").textContent = user.username + " · " + user.role;
  byId("workspace").hidden = false;
  byId("logout").hidden = false;
  if (user.role === "ADMIN") {
    const accounts = await fetch("/api/admin/accounts");
    if (!accounts.ok) throw new Error("Could not load accounts.");
    for (const account of await accounts.json()) {
      const item = document.createElement("li");
      item.textContent = account.username + " · " + account.role;
      byId("accounts").append(item);
    }
    byId("admin").hidden = false;
  }
}

load().catch(error => { byId("message").textContent = error.message; });
