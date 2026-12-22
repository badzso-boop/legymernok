/*
 * A sandboxolt (allow-same-origin nélküli) lejátszó-oldalon a localStorage/sessionStorage elérése kivételt dob — ez a
 * szándékos elszigetelés (a fő oldal JWT-je így elérhetetlen). A H5P-kód viszont olvasná őket (pl. beállításokhoz),
 * ezért egy csak a memóriában élő pótlást adunk: a H5P működik, de semmit nem tud tartósan elmenteni.
 * A h5p-standalone ELŐTT kell betölteni.
 */
(function () {
  "use strict";
  function memoryStorage() {
    var data = Object.create(null);
    return {
      get length() { return Object.keys(data).length; },
      key: function (i) { var k = Object.keys(data); return i < k.length ? k[i] : null; },
      getItem: function (k) { k = String(k); return k in data ? data[k] : null; },
      setItem: function (k, v) { data[String(k)] = String(v); },
      removeItem: function (k) { delete data[String(k)]; },
      clear: function () { data = Object.create(null); },
    };
  }
  ["localStorage", "sessionStorage"].forEach(function (name) {
    var usable = false;
    try { usable = !!window[name]; } catch (e) { usable = false; }
    if (!usable) {
      Object.defineProperty(window, name, { value: memoryStorage(), configurable: true });
    }
  });
})();
