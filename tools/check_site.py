"""Exercise static Pages layouts in the GitHub runner's Chrome installation."""
import hashlib
import json
import shutil
from pathlib import Path

from playwright.sync_api import sync_playwright

base = Path("docs").resolve()
errors = []
layouts = 0
with sync_playwright() as playwright:
    browser = playwright.chromium.launch(executable_path=shutil.which("google-chrome"))
    page = browser.new_page()
    page.on("pageerror", lambda e: errors.append(str(e)))
    page.on("requestfailed", lambda r: errors.append(r.url) if r.url.startswith("file:") else None)
    page.route("https://**/*", lambda route: route.abort())
    for width, height in [(320, 640), (390, 844), (768, 1024), (1440, 960)]:
        page.set_viewport_size({"width": width, "height": height})
        for path in sorted(base.glob("*.html")):
            page.goto(path.as_uri())
            layouts += 1
            if page.evaluate("document.documentElement.scrollWidth") > width + 1:
                errors.append((width, path.name, "horizontal overflow"))
            assert page.locator("h1").count() == 1, path
            assert page.locator("[rel=canonical]").count() == 1, path
            for block in page.locator('script[type="application/ld+json"]').all():
                json.loads(block.text_content())
            if path.name in ("index.html", "screenshots.html", "themes.html", "download.html", "privacy.html"):
                page.evaluate("""Promise.all(Array.from(document.images, img => {
                    img.loading = 'eager'
                    return img.decode()
                }))""")
            for href in page.locator("a[href]").evaluate_all("els => els.map(a => a.getAttribute('href'))"):
                local = href.split('#')[0].split('?')[0]
                if local and ':' not in local and not (base / local).exists():
                    errors.append((path.name, href))
            if path.name == "download.html":
                apk = page.locator("main a[download]").get_attribute("href")
                assert apk.endswith("-standard.apk")
                version = Path("app/build.gradle").read_text().split("versionName '")[1].split("'")[0]
                assert apk.endswith(f"sahaj-{version}-standard.apk")
                digest = hashlib.sha256((base / apk).read_bytes()).hexdigest()
                assert digest in page.locator("main").inner_text()
            if path.name == "icons.html":
                assert page.locator(".icon-cell .free").count() == 100
                page.select_option("#treatmentFilter", "5")
                assert page.locator(".icon-cell:not([hidden])").count() == 10
            if path.name == "themes.html":
                assert page.locator(".studio-gallery img").count() == 12
            if path.name == "index.html":
                assert page.locator("main .launch-btn").get_attribute("href") == "download.html"
                assert page.locator(".stage").get_attribute("href") == "screenshots.html"
                tile = page.locator(".launch-icon i").first
                page.emulate_media(reduced_motion="reduce")
                assert tile.evaluate("e => getComputedStyle(e).animationName") == "none"
                page.emulate_media(reduced_motion="no-preference")
                assert tile.evaluate("e => getComputedStyle(e).animationName") == "launch-tile"
            if path.name == "screenshots.html":
                for index in (1, 2, 3, 3):
                    page.locator("[data-shot]").nth(index).click()
                    page.locator("#preview").evaluate("img => img.decode()")
                assert page.locator("#preview").get_attribute("src").endswith("home.webp")
            if path.name == "index.html" and width <= 390:
                menu = page.locator(".menu")
                menu.click()
                assert menu.get_attribute("aria-expanded") == "true"
                page.keyboard.press("Escape")
                assert menu.get_attribute("aria-expanded") == "false"
    print(layouts, "layouts checked", errors)
    assert layouts and not errors
    browser.close()
