#!/usr/bin/env python3
"""Generate bounded traffic for this group's local HPA demonstration."""
import argparse
import collections
import ipaddress
import os
import time
from concurrent.futures import ThreadPoolExecutor
from urllib.error import URLError
from urllib.parse import urlsplit
from urllib.request import Request, urlopen


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("origin", help="Private IPv4 address of the teaching Ingress")
    parser.add_argument("--seconds", type=int, default=120)
    parser.add_argument("--workers", type=int, default=24)
    args = parser.parse_args()
    parsed = urlsplit(args.origin)
    address = ipaddress.ip_address(parsed.hostname or "")
    if parsed.scheme != "http" or not address.is_private or not 10 <= args.seconds <= 300 or not 1 <= args.workers <= 48:
        parser.error("Use a private IP, 10–300 seconds and 1–48 workers")
    url = args.origin.rstrip("/") + "/api/tasks?size=40"
    token = os.environ["T53_TOKEN"]
    until = time.monotonic() + args.seconds

    def load(_):
        counts = collections.Counter()
        while time.monotonic() < until:
            request = Request(url, headers={"Host": "g09.course.local", "Authorization": "Bearer " + token})
            try:
                with urlopen(request, timeout=4) as response:
                    response.read()
                    counts[response.status] += 1
            except (URLError, TimeoutError) as error:
                counts[getattr(error, "code", "timeout")] += 1
        return counts

    with ThreadPoolExecutor(max_workers=args.workers) as pool:
        result = sum(pool.map(load, range(args.workers)), collections.Counter())
    print("HTTP outcomes", dict(result))
    if not result[200]:
        raise SystemExit("No successful requests")


if __name__ == "__main__":
    main()
