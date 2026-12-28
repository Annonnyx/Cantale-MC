/* Codes couleur Minecraft § / & → HTML. */
(function (global) {
  const COLORS = {
    "0": "mc-c0", "1": "mc-c1", "2": "mc-c2", "3": "mc-c3",
    "4": "mc-c4", "5": "mc-c5", "6": "mc-c6", "7": "mc-c7",
    "8": "mc-c8", "9": "mc-c9", a: "mc-ca", b: "mc-cb",
    c: "mc-cc", d: "mc-cd", e: "mc-ce", f: "mc-cf",
  };

  function escapeHtml(s) {
    return String(s)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;");
  }

  function mcToHtml(input) {
    if (input == null) return "";
    const text = String(input).replace(/&([0-9a-fk-or])/gi, "§$1");
    let html = "";
    let cls = ["mc-cf"];
    let buf = "";
    const flush = () => {
      if (!buf) return;
      html += `<span class="${cls.join(" ")}">${escapeHtml(buf)}</span>`;
      buf = "";
    };
    for (let i = 0; i < text.length; i++) {
      if (text[i] === "§" && i + 1 < text.length) {
        flush();
        const code = text[++i].toLowerCase();
        if (COLORS[code]) cls = [COLORS[code]];
        else if (code === "l") cls.push("mc-cl");
        else if (code === "o") cls.push("mc-co");
        else if (code === "n") cls.push("mc-cn");
        else if (code === "m") cls.push("mc-cm");
        else if (code === "r") cls = ["mc-cf"];
        continue;
      }
      buf += text[i];
    }
    flush();
    return html || "";
  }

  function stripMc(input) {
    return String(input || "").replace(/[§&][0-9a-fk-or]/gi, "");
  }

  global.McFormat = { mcToHtml, stripMc, escapeHtml };
})(window);
