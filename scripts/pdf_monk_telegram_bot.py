#!/usr/bin/env python3
"""
PDF Monk — Standalone Open-Source Telegram Bot (zero external dependencies).

Works standalone in private DMs and in Telegram groups (no server framework required).
Automatically registers its bot command menu on startup when run.

Commands:
  /start               Warm greeting + interactive button hub
  /bug <description>   Report a bug (attach or reply to screenshot/screen video)
  /suggest <idea>      Suggest a feature (alias: /feature; supports media/replies)
  /latest              Latest PDF Monk release & direct APK download links
  /versions            Recent & older releases (aliases: /old, /releases)
  /info                Full project specs, engines, and links
  /about               Mission, creator, and open-source summary
  /tools               Categorized list of all 30 offline PDF tools
  /privacy             Zero-cloud, zero-ads privacy commitment
  /source              GitHub repository, issues, and releases links
  /help                Full command reference & tips

Environment variables (NEVER hardcode secrets):
  TELEGRAM_BOT_TOKEN   Required. Bot token from @BotFather.
  GITHUB_TOKEN         Optional. Enables auto-creating labeled GitHub Issues.
  GITHUB_REPO          Optional. Defaults to "yNeer/Pdf.Monk".
  BUG_LOG_PATH         Optional. Defaults to "bug_reports.jsonl".
  OFFSET_PATH          Optional. Defaults to ".telegram_bot_offset".

Usage:
  python3 scripts/pdf_monk_telegram_bot.py         # standalone long-polling bot
  python3 scripts/pdf_monk_telegram_bot.py --once  # drain pending backlog & exit
"""

from __future__ import annotations

import json
import os
import sys
import time
import urllib.error
import urllib.request
from datetime import datetime, timezone
from pathlib import Path
from typing import Any

BOT_TOKEN = os.environ.get("TELEGRAM_BOT_TOKEN", "").strip()
GITHUB_TOKEN = os.environ.get("GITHUB_TOKEN", "").strip()
GITHUB_REPO = os.environ.get("GITHUB_REPO", "yNeer/Pdf.Monk").strip()
BUG_LOG_PATH = Path(os.environ.get("BUG_LOG_PATH", "bug_reports.jsonl"))
OFFSET_PATH = Path(os.environ.get("OFFSET_PATH", ".telegram_bot_offset"))

CHANNEL_URL = "https://t.me/PDFmonk"
BOT_URL = "https://t.me/Pdfmonkbot"
REPO_URL = f"https://github.com/{GITHUB_REPO}"
RELEASES_URL = f"{REPO_URL}/releases"
ISSUES_URL = f"{REPO_URL}/issues"
PLAY_STORE_URL = "https://play.google.com/store/apps/details?id=it.applabs.pdf.monk"
PRIVACY_URL = "https://yneer.github.io/Pdf.Monk/privacy-policy.html"

BOT_COMMANDS = [
    {"command": "start", "description": "Welcome menu & quick actions"},
    {"command": "latest", "description": "Latest APK download & release notes"},
    {"command": "versions", "description": "Old & previous PDF Monk releases"},
    {"command": "bug", "description": "Report a bug (attach or reply to photo/video)"},
    {"command": "suggest", "description": "Suggest a new feature or improvement"},
    {"command": "info", "description": "Full app specs, engines & links"},
    {"command": "tools", "description": "List all 30 offline PDF tools"},
    {"command": "about", "description": "About PDF Monk & open-source mission"},
    {"command": "privacy", "description": "Offline privacy & zero-tracking policy"},
    {"command": "source", "description": "GitHub source code, issues & releases"},
    {"command": "help", "description": "Command guide & group tips"},
]

# Lightweight in-memory state for guided DM flows (user_id -> "bug" | "feature")
PENDING_MODE: dict[int, str] = {}


def tg_request(method: str, payload: dict[str, Any] | None = None, timeout: int = 35) -> dict[str, Any]:
    url = f"https://api.telegram.org/bot{BOT_TOKEN}/{method}"
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    headers = {"Content-Type": "application/json"} if data is not None else {}
    req = urllib.request.Request(url, data=data, headers=headers, method="POST" if data else "GET")
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            return json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as exc:
        body = exc.read().decode("utf-8", errors="replace")
        print(f"[telegram] {method} HTTP {exc.code}: {body[:240]}", file=sys.stderr)
        return {"ok": False, "error_code": exc.code, "description": body[:240]}
    except Exception as exc:
        print(f"[telegram] {method} error: {exc}", file=sys.stderr)
        return {"ok": False, "description": str(exc)}


def gh_request(path: str, payload: dict[str, Any] | None = None) -> dict[str, Any]:
    url = f"https://api.github.com{path}"
    headers = {
        "Accept": "application/vnd.github+json",
        "User-Agent": "PDF-Monk-Telegram-Bot",
    }
    if GITHUB_TOKEN:
        headers["Authorization"] = f"Bearer {GITHUB_TOKEN}"
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    if data is not None:
        headers["Content-Type"] = "application/json"
    req = urllib.request.Request(url, data=data, headers=headers, method="POST" if data else "GET")
    try:
        with urllib.request.urlopen(req, timeout=20) as resp:
            return json.loads(resp.read().decode("utf-8"))
    except urllib.error.HTTPError as exc:
        body = exc.read().decode("utf-8", errors="replace")
        print(f"[github] {path} HTTP {exc.code}: {body[:240]}", file=sys.stderr)
        return {"_error": f"HTTP {exc.code}: {body[:240]}"}
    except Exception as exc:
        print(f"[github] {path} error: {exc}", file=sys.stderr)
        return {"_error": str(exc)}


def register_commands() -> None:
    for scope in ({"type": "default"}, {"type": "all_group_chats"}):
        tg_request("setMyCommands", {"commands": BOT_COMMANDS, "scope": scope}, timeout=15)


def load_offset() -> int:
    if OFFSET_PATH.exists():
        try:
            return int(OFFSET_PATH.read_text(encoding="utf-8").strip())
        except ValueError:
            return 0
    return 0


def save_offset(offset: int) -> None:
    OFFSET_PATH.write_text(str(offset), encoding="utf-8")


def escape_html(s: str) -> str:
    return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")


def format_size(num: int | None) -> str:
    if not num:
        return "unknown size"
    if num < 1024:
        return f"{num} B"
    if num < 1024 * 1024:
        return f"{num / 1024:.1f} KB"
    return f"{num / (1024 * 1024):.1f} MB"


def extract_media_info(msg: dict[str, Any]) -> list[dict[str, Any]]:
    items: list[dict[str, Any]] = []
    if msg.get("photo"):
        largest = max(msg["photo"], key=lambda p: p.get("file_size", 0))
        items.append({
            "type": "screenshot (photo)",
            "file_id": largest.get("file_id"),
            "file_unique_id": largest.get("file_unique_id"),
            "width": largest.get("width"),
            "height": largest.get("height"),
            "size_bytes": largest.get("file_size"),
        })
    if msg.get("video"):
        v = msg["video"]
        items.append({
            "type": "screen video",
            "file_id": v.get("file_id"),
            "file_unique_id": v.get("file_unique_id"),
            "file_name": v.get("file_name"),
            "mime_type": v.get("mime_type"),
            "width": v.get("width"),
            "height": v.get("height"),
            "duration_sec": v.get("duration"),
            "size_bytes": v.get("file_size"),
        })
    if msg.get("video_note"):
        vn = msg["video_note"]
        items.append({
            "type": "video note",
            "file_id": vn.get("file_id"),
            "file_unique_id": vn.get("file_unique_id"),
            "duration_sec": vn.get("duration"),
            "size_bytes": vn.get("file_size"),
        })
    if msg.get("animation"):
        a = msg["animation"]
        items.append({
            "type": "animation/gif",
            "file_id": a.get("file_id"),
            "file_name": a.get("file_name"),
            "mime_type": a.get("mime_type"),
            "duration_sec": a.get("duration"),
            "size_bytes": a.get("file_size"),
        })
    if msg.get("document"):
        d = msg["document"]
        items.append({
            "type": "document/attachment",
            "file_id": d.get("file_id"),
            "file_unique_id": d.get("file_unique_id"),
            "file_name": d.get("file_name"),
            "mime_type": d.get("mime_type"),
            "size_bytes": d.get("file_size"),
        })
    return items


def build_message_link(chat: dict[str, Any], message_id: int | None) -> str | None:
    if not message_id:
        return None
    username = chat.get("username")
    if username:
        return f"https://t.me/{username}/{message_id}"
    chat_id = str(chat.get("id", ""))
    if chat_id.startswith("-100"):
        return f"https://t.me/c/{chat_id[4:]}/{message_id}"
    return None


def parse_command(text: str) -> tuple[str | None, str]:
    text = text.strip()
    if not text.startswith("/"):
        return None, ""
    parts = text.split(maxsplit=1)
    cmd_token = parts[0][1:].split("@", 1)[0].lower()
    args = parts[1].strip() if len(parts) > 1 else ""
    return cmd_token, args


def send_reply(
    chat_id: int,
    reply_to_message_id: int | None,
    text: str,
    reply_markup: dict[str, Any] | None = None,
) -> None:
    payload: dict[str, Any] = {
        "chat_id": chat_id,
        "text": text,
        "parse_mode": "HTML",
        "disable_web_page_preview": True,
    }
    if reply_to_message_id:
        payload["reply_parameters"] = {
            "message_id": reply_to_message_id,
            "allow_sending_without_reply": True,
        }
    if reply_markup:
        payload["reply_markup"] = reply_markup
    tg_request("sendMessage", payload)


def home_keyboard() -> dict[str, Any]:
    return {
        "inline_keyboard": [
            [
                {"text": "Latest APK", "callback_data": "cmd_latest"},
                {"text": "Old Versions", "callback_data": "cmd_versions"},
            ],
            [
                {"text": "Report Bug", "callback_data": "cmd_bug_prompt"},
                {"text": "Suggest Feature", "callback_data": "cmd_suggest_prompt"},
            ],
            [
                {"text": "App Info", "callback_data": "cmd_info"},
                {"text": "30 PDF Tools", "callback_data": "cmd_tools"},
            ],
            [
                {"text": "Updates Channel (@PDFmonk)", "url": CHANNEL_URL},
                {"text": "Google Play", "url": PLAY_STORE_URL},
            ],
            [
                {"text": "GitHub Source", "url": REPO_URL},
                {"text": "Privacy Policy", "url": PRIVACY_URL},
            ],
        ]
    }


def greeting_text(first_name: str) -> str:
    safe_name = escape_html(first_name or "friend")
    return (
        f"Namaste, <b>{safe_name}</b>\n\n"
        "<b>Welcome to PDF Monk</b> — one quiet, open-source temple on Android "
        "for reading, scanning, cropping, signing, converting, and securing PDFs.\n\n"
        "<b>100% Free Forever · Open Source · 100% Offline</b>\n"
        "Powered by a native Rust core with zero ads and zero cloud uploads.\n\n"
        "Use the buttons below, or send <code>/bug</code> or <code>/suggest</code> anytime."
    )


def handle_start(chat_id: int, msg_id: int | None, sender: dict[str, Any]) -> None:
    send_reply(chat_id, msg_id, greeting_text(sender.get("first_name", "")), home_keyboard())


def handle_help(chat_id: int, msg_id: int | None) -> None:
    send_reply(
        chat_id,
        msg_id,
        "<b>PDF Monk Bot — Command Guide</b>\n\n"
        "<b>Downloads & Releases</b>\n"
        "• <code>/latest</code> — Latest release &amp; direct APK links\n"
        "• <code>/versions</code> (or <code>/old</code>) — Previous &amp; older versions\n\n"
        "<b>Feedback &amp; Community</b>\n"
        "• <code>/bug &lt;details&gt;</code> — Report a bug (attach or reply to a screenshot or screen video)\n"
        "• <code>/suggest &lt;idea&gt;</code> (or <code>/feature</code>) — Suggest a new feature\n\n"
        "<b>Project Info</b>\n"
        "• <code>/info</code> — Technical specs, engines &amp; links\n"
        "• <code>/tools</code> — Full list of all 30 offline PDF tools\n"
        "• <code>/about</code> — Mission, creator &amp; open-source overview\n"
        "• <code>/privacy</code> — Offline privacy &amp; zero-tracking promise\n"
        "• <code>/source</code> — GitHub repository, releases &amp; issues",
        home_keyboard(),
    )


def handle_info(chat_id: int, msg_id: int | None) -> None:
    send_reply(
        chat_id,
        msg_id,
        "<b>PDF Monk — Project Information</b>\n\n"
        "• <b>Package:</b> <code>it.applabs.pdf.monk</code>\n"
        "• <b>Publisher:</b> PDF Monk · <code>itAppLabs</code>\n"
        "• <b>Platform:</b> Android 7.0+ (<code>minSdk 24</code>, <code>targetSdk 36</code>)\n"
        "• <b>ABIs:</b> <code>arm64-v8a</code> (recommended), <code>armeabi-v7a</code>, <code>x86_64</code>, <code>universal</code>\n"
        "• <b>Core Engine:</b> Native Rust (<code>pdf_monk_core</code>) + PdfBox-Android + Tesseract4Android + ZXing\n"
        "• <b>Toolkit:</b> 30 offline PDF tools + PDF Reader + Local Vault + Local MCP Connector\n"
        "• <b>Privacy:</b> 100% offline · Zero ads · Zero analytics · Zero cloud\n"
        "• <b>License:</b> Open Source · Free Forever",
        {
            "inline_keyboard": [
                [{"text": "Latest APK", "callback_data": "cmd_latest"}, {"text": "Old Versions", "callback_data": "cmd_versions"}],
                [{"text": "GitHub Repo", "url": REPO_URL}, {"text": "Updates (@PDFmonk)", "url": CHANNEL_URL}],
            ]
        },
    )


def handle_about(chat_id: int, msg_id: int | None) -> None:
    send_reply(
        chat_id,
        msg_id,
        "<b>About PDF Monk</b>\n\n"
        "PDF Monk is built with a simple mission: give everyone a fast, private, "
        "studio-grade PDF toolkit that never uploads a file, never shows an ad, "
        "and never locks features behind a subscription.\n\n"
        "• <b>Calm:</b> Warm saffron &amp; obsidian surfaces with zero noise\n"
        "• <b>Private:</b> Every PDF stays on your device\n"
        "• <b>Fast:</b> Single-engine native Rust core with compact per-ABI APKs\n"
        "• <b>Open:</b> Community-auditable source code on GitHub",
        {
            "inline_keyboard": [
                [{"text": "GitHub Repository", "url": REPO_URL}, {"text": "Updates Channel", "url": CHANNEL_URL}],
                [{"text": "Report Bug", "callback_data": "cmd_bug_prompt"}, {"text": "Suggest Feature", "callback_data": "cmd_suggest_prompt"}],
            ]
        },
    )


def handle_tools(chat_id: int, msg_id: int | None) -> None:
    send_reply(
        chat_id,
        msg_id,
        "<b>All 30 Offline PDF Tools</b>\n\n"
        "<b>1. Organize &amp; Pages</b>\n"
        "Merge · Split &amp; Extract · Page Organizer · Resize &amp; N-Up · Booklet &amp; Poster · Crop PDF (Touch + 0°–360° Rotate)\n\n"
        "<b>2. Edit, Annotate &amp; Redact</b>\n"
        "Redact · Watermark Studio · Header/Footer &amp; Numbers · Bookmarks &amp; TOC\n\n"
        "<b>3. Signatures &amp; Forms</b>\n"
        "Sign PDF · Forms Fill &amp; Builder\n\n"
        "<b>4. Convert To &amp; From PDF</b>\n"
        "Images → PDF · PDF → Images/ZIP · Docs → PDF · PDF → Docs · Image Converter\n\n"
        "<b>5. Create &amp; Design</b>\n"
        "Live Camera Scanner · Word &amp; Canvas Studio (with Pure White Page) · Write PDF from Scratch · Passport &amp; Photo Grid · QR Stamp\n\n"
        "<b>6. OCR, Color &amp; Optimize</b>\n"
        "Compress PDF · Offline OCR &amp; Searchable · Color Modes &amp; Flatten\n\n"
        "<b>7. Security &amp; Compare</b>\n"
        "Protect (AES-128) · Unlock · Metadata Inspector · Compare Two PDFs · Verify Digital Signature (PKCS#7 / Green Tick)",
        home_keyboard(),
    )


def handle_privacy(chat_id: int, msg_id: int | None) -> None:
    send_reply(
        chat_id,
        msg_id,
        "<b>Privacy &amp; Offline Guarantee</b>\n\n"
        "• <b>100% On-Device:</b> All reading, scanning, OCR, signing, cropping, and conversions run locally.\n"
        "• <b>Zero Tracking:</b> No analytics SDKs, no ad networks, no telemetry.\n"
        "• <b>Zero Cloud Uploads:</b> Your PDFs never leave your phone.\n"
        "• <b>Scoped Storage:</b> App-scoped folders (no broad all-files access permission).",
        {"inline_keyboard": [[{"text": "Read Full Privacy Policy", "url": PRIVACY_URL}]]},
    )


def handle_source(chat_id: int, msg_id: int | None) -> None:
    send_reply(
        chat_id,
        msg_id,
        "<b>PDF Monk Open Source</b>\n\n"
        f"• <b>Repository:</b> <a href=\"{REPO_URL}\">{GITHUB_REPO}</a>\n"
        f"• <b>Releases:</b> <a href=\"{RELEASES_URL}\">GitHub Releases</a>\n"
        f"• <b>Issue Tracker:</b> <a href=\"{ISSUES_URL}\">Report / Track Issues</a>\n"
        f"• <b>Telegram Channel:</b> <a href=\"{CHANNEL_URL}\">@PDFmonk</a>\n\n"
        "Stars, bug reports, translations, and pull requests are always welcome!",
        {
            "inline_keyboard": [
                [{"text": "GitHub Repo", "url": REPO_URL}, {"text": "Issues", "url": ISSUES_URL}],
                [{"text": "Releases", "url": RELEASES_URL}, {"text": "Updates (@PDFmonk)", "url": CHANNEL_URL}],
            ]
        },
    )


def handle_latest(chat_id: int, msg_id: int | None) -> None:
    rel = gh_request(f"/repos/{GITHUB_REPO}/releases/latest")
    if rel.get("_error") or not rel.get("tag_name"):
        send_reply(
            chat_id,
            msg_id,
            f"Browse the latest builds at <a href=\"{RELEASES_URL}\">GitHub Releases</a>.",
            {"inline_keyboard": [[{"text": "Open GitHub Releases", "url": RELEASES_URL}]]},
        )
        return

    tag = rel["tag_name"]
    published = (rel.get("published_at") or "")[:10]
    rel_url = rel.get("html_url", f"{RELEASES_URL}/tag/{tag}")
    assets = rel.get("assets", [])
    arm64 = next((a for a in assets if "arm64-v8a" in a.get("name", "") and a.get("name", "").endswith(".apk")), None)
    univ = next((a for a in assets if "universal" in a.get("name", "") and a.get("name", "").endswith(".apk")), None)

    buttons: list[list[dict[str, str]]] = [
        [{"text": "Get on Google Play", "url": PLAY_STORE_URL}],
        [{"text": "Release Page", "url": rel_url}],
    ]
    apk_row: list[dict[str, str]] = []
    if arm64 and arm64.get("browser_download_url"):
        apk_row.append({"text": "arm64-v8a APK", "url": arm64["browser_download_url"]})
    if univ and univ.get("browser_download_url"):
        apk_row.append({"text": "Universal APK", "url": univ["browser_download_url"]})
    if apk_row:
        buttons.append(apk_row)
    buttons.append([{"text": "Old Versions", "callback_data": "cmd_versions"}, {"text": "Channel (@PDFmonk)", "url": CHANNEL_URL}])

    date_line = f" · Released <code>{escape_html(published)}</code>" if published else ""
    send_reply(
        chat_id,
        msg_id,
        f"<b>Latest PDF Monk Release:</b> <code>{escape_html(tag)}</code>{date_line}\n"
        "Recommended: <b>arm64-v8a APK</b> for modern Android phones.\n"
        "100% Free · Open Source · Offline-first Rust core",
        {"inline_keyboard": buttons},
    )


def handle_versions(chat_id: int, msg_id: int | None) -> None:
    resp = gh_request(f"/repos/{GITHUB_REPO}/releases?per_page=8")
    if isinstance(resp, dict) and resp.get("_error"):
        send_reply(
            chat_id,
            msg_id,
            f"Browse all older releases on <a href=\"{RELEASES_URL}\">GitHub Releases</a>.",
            {"inline_keyboard": [[{"text": "All Releases on GitHub", "url": RELEASES_URL}]]},
        )
        return

    releases = resp if isinstance(resp, list) else []
    if not releases:
        send_reply(chat_id, msg_id, f"No published releases found yet. Check <a href=\"{RELEASES_URL}\">GitHub Releases</a>.")
        return

    lines = ["<b>PDF Monk — Recent &amp; Older Versions</b>\n"]
    buttons: list[list[dict[str, str]]] = []
    for idx, rel in enumerate(releases[:8]):
        tag = rel.get("tag_name", "unknown")
        date = (rel.get("published_at") or "")[:10]
        url = rel.get("html_url", RELEASES_URL)
        label = " (latest)" if idx == 0 else ""
        lines.append(f"• <a href=\"{escape_html(url)}\"><b>{escape_html(tag)}</b></a>{label} — <code>{date}</code>")
        if idx < 4:
            buttons.append([{"text": f"Download {tag}", "url": url}])
    buttons.append([{"text": "All Releases on GitHub", "url": RELEASES_URL}])
    send_reply(chat_id, msg_id, "\n".join(lines), {"inline_keyboard": buttons})


def handle_report(msg: dict[str, Any], args: str, kind: str = "bug") -> None:
    is_feature = (kind == "feature")
    chat = msg.get("chat", {})
    chat_id = chat["id"]
    msg_id = msg.get("message_id")
    sender = msg.get("from", {})
    user_id = sender.get("id")
    reporter_name = sender.get("username")
    reporter = f"@{reporter_name}" if reporter_name else sender.get("first_name", "Unknown user")
    replied = msg.get("reply_to_message") or {}

    description = args
    if not description and replied:
        description = (replied.get("text") or replied.get("caption") or "").strip()

    media = extract_media_info(msg)
    replied_media = extract_media_info(replied) if replied else []
    all_media = media + replied_media

    if not description and not all_media:
        if user_id and chat.get("type") == "private":
            PENDING_MODE[user_id] = kind
        if is_feature:
            send_reply(
                chat_id,
                msg_id,
                "<b>Suggest a Feature</b>\n"
                "Send your idea now (text, mockup, screenshot, or video), or use:\n"
                "• <code>/suggest Add dark paper mode</code>\n"
                "• Reply to any message/media with <code>/suggest Your note</code>",
            )
        else:
            send_reply(
                chat_id,
                msg_id,
                "<b>Report a Bug</b>\n"
                "Send what went wrong now (attach a screenshot or screen video), or use:\n"
                "• <code>/bug Describe the issue</code>\n"
                "• Reply to an older screenshot/video with <code>/bug Your note</code>",
            )
        return

    if user_id in PENDING_MODE:
        PENDING_MODE.pop(user_id, None)

    default_title = "Feature suggestion with media attachment" if is_feature else "Bug report with media attachment"
    title_text = (description or default_title).splitlines()[0][:80]
    issue_prefix = "[Telegram Suggest]" if is_feature else "[Telegram Bug]"
    issue_label = "enhancement" if is_feature else "bug"
    heading = "### Feature Suggestion from Telegram" if is_feature else "### Bug Report from Telegram"
    reply_noun = "Feature suggestion" if is_feature else "Bug report"
    issue_title = f"{issue_prefix} {title_text}"
    msg_link = build_message_link(chat, msg_id)
    replied_link = build_message_link(chat, replied.get("message_id")) if replied else None
    timestamp = datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M UTC")

    body_lines = [
        heading,
        f"- **Reporter:** {reporter}",
        f"- **Chat:** {chat.get('title') or chat.get('type', 'private')}",
        f"- **Submitted:** {timestamp}",
    ]
    if msg_link:
        body_lines.append(f"- **Message Link:** {msg_link}")
    if replied_link:
        body_lines.append(f"- **Original Media / Message:** {replied_link}")

    body_lines.append("")
    body_lines.append("### Description")
    body_lines.append(description or "_No text description provided (see attached media in Telegram)._")

    if all_media:
        body_lines.append("")
        body_lines.append("### Attached Screenshots / Screen Videos")
        for idx, item in enumerate(all_media, start=1):
            meta_parts = [item["type"], format_size(item.get("size_bytes"))]
            if item.get("width") and item.get("height"):
                meta_parts.append(f"{item['width']}x{item['height']}")
            if item.get("duration_sec"):
                meta_parts.append(f"{item['duration_sec']}s")
            if item.get("file_name"):
                meta_parts.append(str(item["file_name"]))
            body_lines.append(
                f"{idx}. **{' · '.join(meta_parts)}** (Telegram `file_unique_id`: `{item.get('file_unique_id', 'n/a')}`)"
            )

    issue_body = "\n".join(body_lines)

    record = {
        "kind": kind,
        "timestamp": timestamp,
        "chat_id": chat_id,
        "chat_title": chat.get("title"),
        "message_id": msg_id,
        "message_link": msg_link,
        "replied_link": replied_link,
        "reporter": reporter,
        "description": description,
        "media": all_media,
        "github_issue_url": None,
    }

    issue_url = None
    if GITHUB_TOKEN:
        gh_resp = gh_request(
            f"/repos/{GITHUB_REPO}/issues",
            {
                "title": issue_title,
                "body": issue_body,
                "labels": [issue_label],
            },
        )
        if gh_resp.get("html_url"):
            issue_url = gh_resp["html_url"]
            record["github_issue_url"] = issue_url

    with BUG_LOG_PATH.open("a", encoding="utf-8") as fh:
        fh.write(json.dumps(record, ensure_ascii=False) + "\n")

    media_summary = f"\n<b>Attachments captured:</b> {len(all_media)}" if all_media else ""
    if issue_url:
        send_reply(
            chat_id,
            msg_id,
            f"<b>{reply_noun} logged!</b>{media_summary}\n"
            f"Reporter: {escape_html(reporter)}\n"
            f"Issue: <a href=\"{escape_html(issue_url)}\">{escape_html(issue_url)}</a>",
            {"inline_keyboard": [[{"text": "View on GitHub", "url": issue_url}]]},
        )
    else:
        send_reply(
            chat_id,
            msg_id,
            f"<b>Thank you — {reply_noun.lower()} saved!</b>{media_summary}\n"
            f"Reporter: {escape_html(reporter)}\n"
            "Logged locally for review in the next PDF Monk release.",
            {
                "inline_keyboard": [
                    [{"text": "Open GitHub Issues", "url": ISSUES_URL}],
                    [{"text": "Updates Channel (@PDFmonk)", "url": CHANNEL_URL}],
                ]
            },
        )


def handle_callback(cb: dict[str, Any]) -> None:
    cb_id = cb.get("id")
    data = cb.get("data", "")
    msg = cb.get("message") or {}
    chat_id = msg.get("chat", {}).get("id")
    sender = cb.get("from") or {}
    user_id = sender.get("id")

    if cb_id:
        tg_request("answerCallbackQuery", {"callback_query_id": cb_id}, timeout=10)
    if not chat_id:
        return

    if data == "cmd_start":
        handle_start(chat_id, None, sender)
    elif data == "cmd_help":
        handle_help(chat_id, None)
    elif data == "cmd_about":
        handle_about(chat_id, None)
    elif data == "cmd_privacy":
        handle_privacy(chat_id, None)
    elif data == "cmd_source":
        handle_source(chat_id, None)
    elif data == "cmd_latest":
        handle_latest(chat_id, None)
    elif data == "cmd_versions":
        handle_versions(chat_id, None)
    elif data == "cmd_info":
        handle_info(chat_id, None)
    elif data == "cmd_tools":
        handle_tools(chat_id, None)
    elif data == "cmd_bug_prompt":
        if user_id and msg.get("chat", {}).get("type") == "private":
            PENDING_MODE[user_id] = "bug"
        send_reply(
            chat_id,
            None,
            "<b>Report a Bug</b>\n"
            "Reply with what went wrong (screenshots &amp; screen videos welcome), "
            "or use <code>/bug Describe the issue</code>.",
        )
    elif data == "cmd_suggest_prompt":
        if user_id and msg.get("chat", {}).get("type") == "private":
            PENDING_MODE[user_id] = "feature"
        send_reply(
            chat_id,
            None,
            "<b>Suggest a Feature</b>\n"
            "Reply with your idea (mockups &amp; screenshots welcome), "
            "or use <code>/suggest Your feature idea</code>.",
        )


def process_update(update: dict[str, Any]) -> None:
    if update.get("callback_query"):
        handle_callback(update["callback_query"])
        return

    msg = update.get("message") or update.get("edited_message")
    if not msg:
        return

    chat = msg.get("chat", {})
    chat_id = chat.get("id")
    msg_id = msg.get("message_id")
    sender = msg.get("from") or {}
    user_id = sender.get("id")

    # Welcome new members joining a Telegram group
    new_members = msg.get("new_chat_members")
    if new_members and chat_id:
        names = ", ".join(escape_html(m.get("first_name", "friend")) for m in new_members if not m.get("is_bot"))
        if names:
            send_reply(
                chat_id,
                msg_id,
                f"Welcome to the PDF Monk Community, <b>{names}</b>!\n\n"
                "Use <code>/latest</code> for downloads, <code>/bug</code> to report issues (screenshots/videos welcome), "
                "or <code>/suggest</code> to share ideas.",
                {"inline_keyboard": [[{"text": "Updates Channel (@PDFmonk)", "url": CHANNEL_URL}, {"text": "GitHub", "url": REPO_URL}]]},
            )
        return

    raw_text = (msg.get("text") or msg.get("caption") or "").strip()
    cmd, args = parse_command(raw_text)

    if cmd == "start":
        handle_start(chat_id, msg_id, sender)
    elif cmd == "help":
        handle_help(chat_id, msg_id)
    elif cmd == "info":
        handle_info(chat_id, msg_id)
    elif cmd == "about":
        handle_about(chat_id, msg_id)
    elif cmd == "tools":
        handle_tools(chat_id, msg_id)
    elif cmd == "privacy":
        handle_privacy(chat_id, msg_id)
    elif cmd == "source":
        handle_source(chat_id, msg_id)
    elif cmd == "latest":
        handle_latest(chat_id, msg_id)
    elif cmd in ("versions", "old", "releases"):
        handle_versions(chat_id, msg_id)
    elif cmd == "bug":
        handle_report(msg, args, kind="bug")
    elif cmd in ("suggest", "feature"):
        handle_report(msg, args, kind="feature")
    elif not cmd and chat.get("type") == "private":
        # Standalone DM flow: accept direct bug/suggestion messages cleanly
        mode = PENDING_MODE.get(user_id) if user_id else None
        if mode in ("bug", "feature"):
            handle_report(msg, raw_text, kind=mode)
        elif raw_text or extract_media_info(msg):
            send_reply(
                chat_id,
                msg_id,
                "Got it! Would you like to log this as a <b>bug report</b> or a <b>feature suggestion</b>?\n\n"
                "• Use <code>/bug ...</code> for bugs (or tap below)\n"
                "• Use <code>/suggest ...</code> for ideas\n"
                "• Tap <code>/start</code> anytime for the full menu.",
                {
                    "inline_keyboard": [
                        [
                            {"text": "Report Bug", "callback_data": "cmd_bug_prompt"},
                            {"text": "Suggest Feature", "callback_data": "cmd_suggest_prompt"},
                        ],
                        [{"text": "Full Menu (/start)", "callback_data": "cmd_start"}],
                    ]
                },
            )


def poll(once: bool = False) -> None:
    if not BOT_TOKEN:
        print("ERROR: TELEGRAM_BOT_TOKEN environment variable is required.", file=sys.stderr)
        sys.exit(1)

    register_commands()
    offset = load_offset()
    while True:
        res = tg_request(
            "getUpdates",
            {
                "offset": offset,
                "timeout": 0 if once else 25,
                "allowed_updates": ["message", "edited_message", "callback_query"],
            },
            timeout=15 if once else 35,
        )
        if not res.get("ok"):
            if once:
                break
            time.sleep(3)
            continue

        updates = res.get("result", [])
        for upd in updates:
            try:
                process_update(upd)
            except Exception as exc:
                print(f"[bot] failed update {upd.get('update_id')}: {exc}", file=sys.stderr)
            offset = max(offset, upd["update_id"] + 1)
            save_offset(offset)

        if once:
            break


if __name__ == "__main__":
    poll(once="--once" in sys.argv[1:])
