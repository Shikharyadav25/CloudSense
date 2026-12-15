"""Run against a fresh local Compose stack using the same ADMIN_PASSWORD."""
import json
import os
import secrets
from http.cookiejar import CookieJar
from urllib.error import HTTPError
from urllib.parse import urlencode
from urllib.request import HTTPCookieProcessor, Request, build_opener

client = build_opener(HTTPCookieProcessor(CookieJar()))


def call(route, status, data=None, csrf=True):
    headers = {}
    body = None
    if data is not None:
        if csrf:
            token = call("csrf", 200)
            headers[token["headerName"]] = token["token"]
        if route == "login":
            body = urlencode(data).encode()
        else:
            headers["Content-Type"] = "application/json"
            body = json.dumps(data).encode()
    request = Request("http://127.0.0.1:8080/api/" + route, body, headers)
    try:
        response = client.open(request, timeout=70)
    except HTTPError as error:
        response = error
    with response:
        if response.status != status:
            raise AssertionError(f"{route}: expected {status}, got {response.status}")
        if status == 200:
            return json.load(response)


if __name__ == "__main__":
    user = {"username": "test_" + secrets.token_hex(5), "password": secrets.token_urlsafe(18)}
    call("me", 401)
    call("register", 403, user, csrf=False)
    call("register", 400, dict(user, password="short"))
    call("register", 409, dict(user, username="ADMIN"))
    call("register", 201, user)
    call("register", 409, dict(user, username=user["username"].upper()))
    call("login", 401, dict(user, password="invalid"))
    call("login", 204, user)
    assert call("me", 200)["role"] == "DEVELOPER"
    call("admin/accounts", 403)
    call("admin/projects", 403)
    project = {"name": "cart", "repository": "example/cart", "branch": "main"}
    call("projects", 400, dict(project, repository="https://invalid"))
    call("projects", 403, project, csrf=False)
    call("projects", 201, dict(project, owner="admin"))
    call("projects", 409, project)
    mine = call("projects", 200)
    assert len(mine) == 1 and mine[0]["owner"] == user["username"]
    assert all(mine[0][field] == value for field, value in project.items())
    call("quote", 400, {"quantity": 0})
    assert call("quote", 200, {"quantity": 2})["totalPaise"] == 49800
    call("logout", 204, {})
    call("me", 401)
    other = dict(user, username="other_" + secrets.token_hex(5))
    call("register", 201, other)
    call("login", 204, other)
    assert call("projects", 200) == []
    call("projects", 201, project)
    call("logout", 204, {})
    call("login", 204, {"username": "admin", "password": os.environ["ADMIN_PASSWORD"]})
    accounts = call("admin/accounts", 200)
    assert all(set(account) == {"username", "role", "joined"} for account in accounts)
    assert any(a["username"] == user["username"] and a["role"] == "DEVELOPER" for a in accounts)
    call("projects", 403, project)
    projects = call("admin/projects", 200)
    assert mine[0] in projects
    assert any(p["owner"] == other["username"] for p in projects)
    call("logout", 204, {})
    print("Authentication, authorization, project isolation and checkout passed.")
