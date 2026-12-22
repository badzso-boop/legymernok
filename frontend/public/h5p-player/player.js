/*
 * Sandboxolt H5P-lejátszó (plans/h5p_fejlesztesi_terv.md PR 6). Protokoll a szülővel (FallbackH5PPlayer.tsx):
 *   → szülő:  { type: "h5p-ready" }
 *   ← szülő:  { type: "h5p-init", h5pJson, contentJson, contentPath, librariesPath }
 *   → szülő:  { type: "h5p-loaded" } | { type: "h5p-error", message }
 *   → szülő:  { type: "h5p-xapi", verb, score: { raw, max } | null, success, completion, root }
 *   → szülő:  { type: "h5p-resize", height }
 * Csak a szülőtől (window.parent) jövő üzenetet fogadunk el. A h5p.json-t és a content.json-t a szülő adja (a JWT
 * itt nincs meg), a library-k és a média a /h5p-files/ alól jönnek (nginx, csak olvasható, CORS).
 */
(function () {
  "use strict";
  var parentWindow = window.parent;
  var initialized = false;

  function post(message) {
    // A szülő originje lehet bármi (pl. dev/éles), az üzenet nem titkos: pont és esemény.
    parentWindow.postMessage(message, "*");
  }

  function endsWithPath(url, suffix) {
    try {
      return new URL(url, document.baseURI).pathname.endsWith(suffix);
    } catch (e) {
      return false;
    }
  }

  function jsonResponse(text) {
    return new Response(text, { status: 200, headers: { "Content-Type": "application/json" } });
  }

  function verbOf(statement) {
    var id = statement && statement.verb && statement.verb.id;
    return id ? id.substring(id.lastIndexOf("/") + 1) : "";
  }

  function init(data) {
    if (initialized) return;
    initialized = true;
    var h5pJsonText = JSON.stringify(data.h5pJson);
    var contentJsonText = JSON.stringify(data.contentJson);
    var contentPath = data.contentPath;

    // A tartalom két JSON-ját a szülőtől kapott példányból szolgáljuk ki, minden mást a valódi hálózatról.
    var realFetch = window.fetch.bind(window);
    window.fetch = function (input, init) {
      var url = typeof input === "string" ? input : input.url;
      if (endsWithPath(url, contentPath + "/h5p.json")) return Promise.resolve(jsonResponse(h5pJsonText));
      if (endsWithPath(url, contentPath + "/content.json")) return Promise.resolve(jsonResponse(contentJsonText));
      return realFetch(input, init);
    };

    var options = {
      h5pJsonPath: contentPath,
      contentJsonPath: contentPath,
      librariesPath: data.librariesPath,
      frameJs: "/h5p-player/standalone/frame.bundle.js",
      frameCss: "/h5p-player/standalone/styles/h5p.css",
      customCss: "/h5p-player/retro.css",
      // div: a H5P közvetlenül ebbe az oldalba renderel. Az alapértelmezett "iframe" egy beágyazott iframe-be írna
      // (contentDocument.open()), de sandbox alatt (átlátszatlan origin) annak a dokumentuma nem érhető el.
      embedType: "div",
      frame: false,
      copyright: false,
      export: false,
      icon: false,
      fullScreen: false,
    };

    var el = document.getElementById("h5p-container");
    new H5PStandalone.H5P(el, options)
      .then(function () {
        post({ type: "h5p-loaded" });
        H5P.externalDispatcher.on("xAPI", function (event) {
          var s = event.data && event.data.statement;
          if (!s) return;
          var result = s.result || {};
          var score = result.score && typeof result.score.raw === "number" && typeof result.score.max === "number"
            ? { raw: result.score.raw, max: result.score.max } : null;
          var context = s.context && s.context.contextActivities;
          post({
            type: "h5p-xapi",
            verb: verbOf(s),
            score: score,
            success: typeof result.success === "boolean" ? result.success : null,
            completion: typeof result.completion === "boolean" ? result.completion : null,
            // A fő tartalom eseménye (nem egy al-tartalomé): nincs „parent” kontextus.
            root: !(context && context.parent && context.parent.length),
          });
        });
      })
      .catch(function (e) {
        post({ type: "h5p-error", message: String((e && e.message) || e) });
      });

    if (window.ResizeObserver) {
      // a H5P-konténer magassága (nem a dokumentumé: az az iframe aktuális magasságánál sosem lenne kisebb)
      new ResizeObserver(function () {
        post({ type: "h5p-resize", height: el.scrollHeight });
      }).observe(el);
    }
  }

  window.addEventListener("message", function (event) {
    if (event.source !== parentWindow) return;
    var data = event.data;
    if (data && data.type === "h5p-init") init(data);
  });

  post({ type: "h5p-ready" });
})();
