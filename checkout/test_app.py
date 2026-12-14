import json
import unittest
from io import BytesIO
from unittest.mock import Mock

from app import checkout


class CheckoutTest(unittest.TestCase):
    def request(self, payload, status, path="/quote"):
        data = json.dumps(payload).encode()
        start = Mock()
        body = checkout({
            "PATH_INFO": path, "REQUEST_METHOD": "POST",
            "wsgi.input": BytesIO(data), "CONTENT_LENGTH": str(len(data)),
        }, start)
        self.assertEqual(start.call_args.args[0], status)
        self.assertIn("X-Instance-Id", dict(start.call_args.args[1]))
        return json.loads(body[0])

    def test_quote_in_minor_units(self):
        result = self.request({"quantity": 3}, "200 OK")
        self.assertEqual(result, {"totalPaise": 74700, "currency": "INR"})

    def test_invalid_quantities(self):
        for value in [0, -1, 101, True, 1.2, "3", None]:
            with self.subTest(value=value):
                self.request({"quantity": value}, "400 Bad Request")

    def test_readiness(self):
        self.assertTrue(self.request({}, "200 OK", "/health")["ready"])
