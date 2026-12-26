"use strict";

const root = document.documentElement;
const select = (selector) => document.querySelector(selector);
const theme = select(".theme");
const motion = select(".motion");
const menu = select(".menu");
const reduced = matchMedia("(prefers-reduced-motion: reduce)");

function remember(key, value) {
  try { localStorage.setItem("wave." + key, value); } catch {}
}
function label(button, text) {
  button.setAttribute("aria-label", text);
  button.title = text;
  button.hidden = false;
}
function setTheme(dark) {
  root.dataset.theme = dark ? "dark" : "light";
  select('meta[name="theme-color"]').content = dark ? "#241f2b" : "#fff8e9";
  label(theme, dark ? "Switch to light theme" : "Switch to dark theme");
}
setTheme(root.dataset.theme === "dark");
theme.addEventListener("click", () => {
  setTheme(root.dataset.theme !== "dark");
  remember("theme", root.dataset.theme);
});

function pause(stopped) {
  root.toggleAttribute("data-paused", stopped);
  label(motion, stopped ? "Resume animations" : "Pause animations");
}
let preferStill = false;
try { preferStill = localStorage.getItem("wave.motion") === "off"; } catch {}
pause(preferStill || reduced.matches);
motion.addEventListener("click", () => {
  preferStill = !root.hasAttribute("data-paused");
  remember("motion", preferStill ? "off" : "on");
  pause(preferStill);
});
reduced.addEventListener("change", () => pause(reduced.matches || preferStill));
if ("IntersectionObserver" in window) {
  const observer = new IntersectionObserver(entries => {
    for (const entry of entries) entry.target.classList.toggle("still", !entry.isIntersecting);
  });
  observer.observe(select(".scene"));
}

function showMenu(open) {
  menu.setAttribute("aria-expanded", String(open));
  select("#links").classList.toggle("open", open);
}
menu.hidden = false;
root.classList.add("ready");
menu.addEventListener("click", event => {
  const opening = menu.getAttribute("aria-expanded") !== "true";
  showMenu(opening);
  if (opening && event.detail === 0) select("#links a").focus();
});
document.addEventListener("focusin", event => {
  if (!select("nav").contains(event.target)) showMenu(false);
});
document.addEventListener("click", event => {
  if (!menu.contains(event.target)) showMenu(false);
});
document.addEventListener("keydown", event => {
  if (event.key === "Escape" && menu.getAttribute("aria-expanded") === "true") {
    showMenu(false);
    menu.focus();
  }
});

function showBackup() {
  if (location.hash === "#backup") select("#backup").open = true;
}
window.addEventListener("hashchange", showBackup);
select(".upgrade a").addEventListener("click", () => { select("#backup").open = true; });
showBackup();

// Keep the release page as a working fallback when the GitHub API is unavailable.
async function latestBuilds() {
  const repo = "Against-All-Odds-07/Wave-android";
  const response = await fetch("https://api.github.com/repos/" + repo + "/releases/latest");
  if (!response.ok) return;
  const release = await response.json();
  if (!Array.isArray(release.assets) || typeof release.tag_name !== "string") return;
  const base = "https://github.com/" + repo + "/releases/download/";
  const files = release.assets.filter(file =>
    file && typeof file.name === "string" && Number.isFinite(file.size) && file.size > 0 &&
    typeof file.browser_download_url === "string" && file.browser_download_url.startsWith(base) &&
    file.browser_download_url.endsWith("/" + file.name)
  );
  const version = release.tag_name.replace(/^wave-/i, "").replace(/^v(?=\d)/i, "");
  const apk = files.find(file => file.name === "wave-release.apk");
  const arm64 = files.find(file => file.name.endsWith("-arm64-v8a-release.apk"));
  const arm32 = files.find(file => file.name.endsWith("-armeabi-v7a-release.apk"));
  if (!apk && !(arm64 && arm32)) return;

  function size(file) { return (file.size / 1e6).toFixed(1) + " MB"; }
  function configure(row, file, name, subtitle, action) {
    row.querySelector("strong").textContent = name;
    row.querySelector("small").textContent = subtitle + " · " + size(file);
    const link = row.querySelector("a");
    link.href = file.browser_download_url;
    link.setAttribute("aria-label", "Download " + name + " APK");
    link.querySelector("span").textContent = action;
  }

  const row = select(".build");
  const guidance = select("#guidance");
  const tag = "v" + version;
  select("#release").firstChild.textContent = "Wave " + tag + " on GitHub";
  select("#version").textContent = tag;
  select("#version").hidden = false;
  if (apk) {
    configure(row, apk, "Wave Release", "32-bit and 64-bit ARM", "Download");
    select("#get-apk").href = apk.browser_download_url;
    select("#size").textContent = size(apk);
    select("#size").hidden = false;
    guidance.textContent = "One APK works on both 32-bit and 64-bit ARM phones.";
  } else {
    const next = row.cloneNode(true);
    configure(row, arm64, "ARM 64-bit", "Most Android phones", "arm64-v8a");
    configure(next, arm32, "ARM 32-bit", "Older 32-bit phones", "armeabi-v7a");
    row.after(next);
    guidance.textContent = "Choose the APK that matches your phone.";
    select(".upgrade").hidden = true;
    select("#backup").hidden = true;
  }
}
latestBuilds().catch(() => { /* Keep the original links. */ });
