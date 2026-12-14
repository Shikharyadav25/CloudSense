import json
import os
import uuid
from wsgiref.simple_server import make_server

INSTANCE = str(uuid.uuid4())


def checkout(environ, start_response):
    def respond(status, result):
        body = json.dumps(result).encode()
        start_response(status, [
            ("Content-Type", "application/json"),
            ("Content-Length", str(len(body))),
            ("X-Instance-Id", INSTANCE),
        ])
        return [body]

    if environ["PATH_INFO"] == "/health":
        return respond("200 OK", {"ready": True})
    if environ["PATH_INFO"] != "/quote":
        return respond("404 Not Found", {"error": "Unknown route"})
    if environ["REQUEST_METHOD"] != "POST":
        return respond("405 Method Not Allowed", {"error": "Use POST"})

    try:
        size = int(environ.get("CONTENT_LENGTH") or 0)
        if not 0 < size <= 1024:
            raise ValueError
        order = json.loads(environ["wsgi.input"].read(size))
        quantity = order["quantity"]
        if type(quantity) is not int or not 1 <= quantity <= 100:
            raise ValueError
    except (ValueError, TypeError, KeyError, RecursionError):
        return respond("400 Bad Request", {"error": "Expected quantity from 1 to 100"})

    return respond("200 OK", {"totalPaise": 24900 * quantity, "currency": "INR"})


if __name__ == "__main__":
    with make_server("0.0.0.0", int(os.getenv("PORT", "8080")), checkout) as server:
        server.serve_forever()
