// analysis/web/assets/icons-Byn2R9od.js
function nt(c) {
  return c && c.__esModule && Object.prototype.hasOwnProperty.call(c, "default")
    ? c.default
    : c;
}
var I = { exports: {} };
var n = {};
var K;
function ot() {
  if (K) return n;
  K = 1;
  var c = /* @__PURE__ */ Symbol.for("react.transitional.element"),
    f = /* @__PURE__ */ Symbol.for("react.portal"),
    y2 = /* @__PURE__ */ Symbol.for("react.fragment"),
    _2 = /* @__PURE__ */ Symbol.for("react.strict_mode"),
    C = /* @__PURE__ */ Symbol.for("react.profiler"),
    h = /* @__PURE__ */ Symbol.for("react.consumer"),
    $ = /* @__PURE__ */ Symbol.for("react.context"),
    w = /* @__PURE__ */ Symbol.for("react.forward_ref"),
    S2 = /* @__PURE__ */ Symbol.for("react.suspense"),
    k = /* @__PURE__ */ Symbol.for("react.memo"),
    R = /* @__PURE__ */ Symbol.for("react.lazy"),
    N = /* @__PURE__ */ Symbol.for("react.activity"),
    g = Symbol.iterator;
  function H(t) {
    return t === null || typeof t != "object"
      ? null
      : ((t = (g && t[g]) || t["@@iterator"]),
        typeof t == "function" ? t : null);
  }
  var T2 = {
      isMounted: function () {
        return false;
      },
      enqueueForceUpdate: function () {},
      enqueueReplaceState: function () {},
      enqueueSetState: function () {},
    },
    A = Object.assign,
    x = {};
  function v(t, e, r) {
    ((this.props = t),
      (this.context = e),
      (this.refs = x),
      (this.updater = r || T2));
  }
  ((v.prototype.isReactComponent = {}),
    (v.prototype.setState = function (t, e) {
      if (typeof t != "object" && typeof t != "function" && t != null)
        throw Error(
          "takes an object of state variables to update or a function which returns an object of state variables.",
        );
      this.updater.enqueueSetState(this, t, e, "setState");
    }),
    (v.prototype.forceUpdate = function (t) {
      this.updater.enqueueForceUpdate(this, t, "forceUpdate");
    }));
  function U() {}
  U.prototype = v.prototype;
  function j(t, e, r) {
    ((this.props = t),
      (this.context = e),
      (this.refs = x),
      (this.updater = r || T2));
  }
  var O = (j.prototype = new U());
  ((O.constructor = j), A(O, v.prototype), (O.isPureReactComponent = true));
  var D = Array.isArray;
  function P() {}
  var i = { H: null, A: null, T: null, S: null },
    z = Object.prototype.hasOwnProperty;
  function L(t, e, r) {
    var o2 = r.ref;
    return {
      $$typeof: c,
      type: t,
      key: e,
      ref: o2 !== void 0 ? o2 : null,
      props: r,
    };
  }
  function X(t, e) {
    return L(t.type, e, t.props);
  }
  function b(t) {
    return typeof t == "object" && t !== null && t.$$typeof === c;
  }
  function Q(t) {
    var e = { "=": "=0", ":": "=2" };
    return (
      "$" +
      t.replace(/[=:]/g, function (r) {
        return e[r];
      })
    );
  }
  var W = /\/+/g;
  function q(t, e) {
    return typeof t == "object" && t !== null && t.key != null
      ? Q("" + t.key)
      : e.toString(36);
  }
  function J(t) {
    switch (t.status) {
      case "fulfilled":
        return t.value;
      case "rejected":
        throw t.reason;
      default:
        switch (
          (typeof t.status == "string"
            ? t.then(P, P)
            : ((t.status = "pending"),
              t.then(
                function (e) {
                  t.status === "pending" &&
                    ((t.status = "fulfilled"), (t.value = e));
                },
                function (e) {
                  t.status === "pending" &&
                    ((t.status = "rejected"), (t.reason = e));
                },
              )),
          t.status)
        ) {
          case "fulfilled":
            return t.value;
          case "rejected":
            throw t.reason;
        }
    }
    throw t;
  }
  function m(t, e, r, o2, u) {
    var s2 = typeof t;
    (s2 === "undefined" || s2 === "boolean") && (t = null);
    var a = false;
    if (t === null) a = true;
    else
      switch (s2) {
        case "bigint":
        case "string":
        case "number":
          a = true;
          break;
        case "object":
          switch (t.$$typeof) {
            case c:
            case f:
              a = true;
              break;
            case R:
              return ((a = t._init), m(a(t._payload), e, r, o2, u));
          }
      }
    if (a)
      return (
        (u = u(t)),
        (a = o2 === "" ? "." + q(t, 0) : o2),
        D(u)
          ? ((r = ""),
            a != null && (r = a.replace(W, "$&/") + "/"),
            m(u, e, r, "", function (et) {
              return et;
            }))
          : u != null &&
            (b(u) &&
              (u = X(
                u,
                r +
                  (u.key == null || (t && t.key === u.key)
                    ? ""
                    : ("" + u.key).replace(W, "$&/") + "/") +
                  a,
              )),
            e.push(u)),
        1
      );
    a = 0;
    var d = o2 === "" ? "." : o2 + ":";
    if (D(t))
      for (var l = 0; l < t.length; l++)
        ((o2 = t[l]), (s2 = d + q(o2, l)), (a += m(o2, e, r, s2, u)));
    else if (((l = H(t)), typeof l == "function"))
      for (t = l.call(t), l = 0; !(o2 = t.next()).done;)
        ((o2 = o2.value), (s2 = d + q(o2, l++)), (a += m(o2, e, r, s2, u)));
    else if (s2 === "object") {
      if (typeof t.then == "function") return m(J(t), e, r, o2, u);
      throw (
        (e = String(t)),
        Error(
          "Objects are not valid as a React child (found: " +
            (e === "[object Object]"
              ? "object with keys {" + Object.keys(t).join(", ") + "}"
              : e) +
            "). If you meant to render a collection of children, use an array instead.",
        )
      );
    }
    return a;
  }
  function M(t, e, r) {
    if (t == null) return t;
    var o2 = [],
      u = 0;
    return (
      m(t, o2, "", "", function (s2) {
        return e.call(r, s2, u++);
      }),
      o2
    );
  }
  function F(t) {
    if (t._status === -1) {
      var e = t._result;
      ((e = e()),
        e.then(
          function (r) {
            (t._status === 0 || t._status === -1) &&
              ((t._status = 1), (t._result = r));
          },
          function (r) {
            (t._status === 0 || t._status === -1) &&
              ((t._status = 2), (t._result = r));
          },
        ),
        t._status === -1 && ((t._status = 0), (t._result = e)));
    }
    if (t._status === 1) return t._result.default;
    throw t._result;
  }
  var B =
      typeof reportError == "function"
        ? reportError
        : function (t) {
            if (
              typeof window == "object" &&
              typeof window.ErrorEvent == "function"
            ) {
              var e = new window.ErrorEvent("error", {
                bubbles: true,
                cancelable: true,
                message:
                  typeof t == "object" &&
                  t !== null &&
                  typeof t.message == "string"
                    ? String(t.message)
                    : String(t),
                error: t,
              });
              if (!window.dispatchEvent(e)) return;
            } else if (
              typeof process == "object" &&
              typeof process.emit == "function"
            ) {
              process.emit("uncaughtException", t);
              return;
            }
          },
    tt = {
      map: M,
      forEach: function (t, e, r) {
        M(
          t,
          function () {
            e.apply(this, arguments);
          },
          r,
        );
      },
      count: function (t) {
        var e = 0;
        return (
          M(t, function () {
            e++;
          }),
          e
        );
      },
      toArray: function (t) {
        return (
          M(t, function (e) {
            return e;
          }) || []
        );
      },
      only: function (t) {
        if (!b(t))
          throw Error(
            "React.Children.only expected to receive a single React element child.",
          );
        return t;
      },
    };
  return (
    (n.Activity = N),
    (n.Children = tt),
    (n.Component = v),
    (n.Fragment = y2),
    (n.Profiler = C),
    (n.PureComponent = j),
    (n.StrictMode = _2),
    (n.Suspense = S2),
    (n.__CLIENT_INTERNALS_DO_NOT_USE_OR_WARN_USERS_THEY_CANNOT_UPGRADE = i),
    (n.__COMPILER_RUNTIME = {
      __proto__: null,
      c: function (t) {
        return i.H.useMemoCache(t);
      },
    }),
    (n.cache = function (t) {
      return function () {
        return t.apply(null, arguments);
      };
    }),
    (n.cacheSignal = function () {
      return null;
    }),
    (n.cloneElement = function (t, e, r) {
      if (t == null)
        throw Error(
          "The argument must be a React element, but you passed " + t + ".",
        );
      var o2 = A({}, t.props),
        u = t.key;
      if (e != null)
        for (s2 in (e.key !== void 0 && (u = "" + e.key), e))
          !z.call(e, s2) ||
            s2 === "key" ||
            s2 === "__self" ||
            s2 === "__source" ||
            (s2 === "ref" && e.ref === void 0) ||
            (o2[s2] = e[s2]);
      var s2 = arguments.length - 2;
      if (s2 === 1) o2.children = r;
      else if (1 < s2) {
        for (var a = Array(s2), d = 0; d < s2; d++) a[d] = arguments[d + 2];
        o2.children = a;
      }
      return L(t.type, u, o2);
    }),
    (n.createContext = function (t) {
      return (
        (t = {
          $$typeof: $,
          _currentValue: t,
          _currentValue2: t,
          _threadCount: 0,
          Provider: null,
          Consumer: null,
        }),
        (t.Provider = t),
        (t.Consumer = { $$typeof: h, _context: t }),
        t
      );
    }),
    (n.createElement = function (t, e, r) {
      var o2,
        u = {},
        s2 = null;
      if (e != null)
        for (o2 in (e.key !== void 0 && (s2 = "" + e.key), e))
          z.call(e, o2) &&
            o2 !== "key" &&
            o2 !== "__self" &&
            o2 !== "__source" &&
            (u[o2] = e[o2]);
      var a = arguments.length - 2;
      if (a === 1) u.children = r;
      else if (1 < a) {
        for (var d = Array(a), l = 0; l < a; l++) d[l] = arguments[l + 2];
        u.children = d;
      }
      if (t && t.defaultProps)
        for (o2 in ((a = t.defaultProps), a))
          u[o2] === void 0 && (u[o2] = a[o2]);
      return L(t, s2, u);
    }),
    (n.createRef = function () {
      return { current: null };
    }),
    (n.forwardRef = function (t) {
      return { $$typeof: w, render: t };
    }),
    (n.isValidElement = b),
    (n.lazy = function (t) {
      return { $$typeof: R, _payload: { _status: -1, _result: t }, _init: F };
    }),
    (n.memo = function (t, e) {
      return { $$typeof: k, type: t, compare: e === void 0 ? null : e };
    }),
    (n.startTransition = function (t) {
      var e = i.T,
        r = {};
      i.T = r;
      try {
        var o2 = t(),
          u = i.S;
        (u !== null && u(r, o2),
          typeof o2 == "object" &&
            o2 !== null &&
            typeof o2.then == "function" &&
            o2.then(P, B));
      } catch (s2) {
        B(s2);
      } finally {
        (e !== null && r.types !== null && (e.types = r.types), (i.T = e));
      }
    }),
    (n.unstable_useCacheRefresh = function () {
      return i.H.useCacheRefresh();
    }),
    (n.use = function (t) {
      return i.H.use(t);
    }),
    (n.useActionState = function (t, e, r) {
      return i.H.useActionState(t, e, r);
    }),
    (n.useCallback = function (t, e) {
      return i.H.useCallback(t, e);
    }),
    (n.useContext = function (t) {
      return i.H.useContext(t);
    }),
    (n.useDebugValue = function () {}),
    (n.useDeferredValue = function (t, e) {
      return i.H.useDeferredValue(t, e);
    }),
    (n.useEffect = function (t, e) {
      return i.H.useEffect(t, e);
    }),
    (n.useEffectEvent = function (t) {
      return i.H.useEffectEvent(t);
    }),
    (n.useId = function () {
      return i.H.useId();
    }),
    (n.useImperativeHandle = function (t, e, r) {
      return i.H.useImperativeHandle(t, e, r);
    }),
    (n.useInsertionEffect = function (t, e) {
      return i.H.useInsertionEffect(t, e);
    }),
    (n.useLayoutEffect = function (t, e) {
      return i.H.useLayoutEffect(t, e);
    }),
    (n.useMemo = function (t, e) {
      return i.H.useMemo(t, e);
    }),
    (n.useOptimistic = function (t, e) {
      return i.H.useOptimistic(t, e);
    }),
    (n.useReducer = function (t, e, r) {
      return i.H.useReducer(t, e, r);
    }),
    (n.useRef = function (t) {
      return i.H.useRef(t);
    }),
    (n.useState = function (t) {
      return i.H.useState(t);
    }),
    (n.useSyncExternalStore = function (t, e, r) {
      return i.H.useSyncExternalStore(t, e, r);
    }),
    (n.useTransition = function () {
      return i.H.useTransition();
    }),
    (n.version = "19.2.8"),
    n
  );
}
var G;
function rt() {
  return (G || ((G = 1), (I.exports = ot())), I.exports);
}
var E = rt();
var Mt = nt(E);
var Z = (...c) =>
  c
    .filter((f, y2, _2) => !!f && f.trim() !== "" && _2.indexOf(f) === y2)
    .join(" ")
    .trim();
var ut = (c) => c.replace(/([a-z0-9])([A-Z])/g, "$1-$2").toLowerCase();
var st = (c) =>
  c.replace(/^([A-Z])|[\s-_]+(\w)/g, (f, y2, _2) =>
    _2 ? _2.toUpperCase() : y2.toLowerCase(),
  );
var V = (c) => {
  const f = st(c);
  return f.charAt(0).toUpperCase() + f.slice(1);
};
var Y = {
  xmlns: "http://www.w3.org/2000/svg",
  width: 24,
  height: 24,
  viewBox: "0 0 24 24",
  fill: "none",
  stroke: "currentColor",
  strokeWidth: 2,
  strokeLinecap: "round",
  strokeLinejoin: "round",
};
var ct = (c) => {
  for (const f in c)
    if (f.startsWith("aria-") || f === "role" || f === "title") return true;
  return false;
};
var it = E.createContext({});
var at = () => E.useContext(it);
var ft = E.forwardRef(
  (
    {
      color: c,
      size: f,
      strokeWidth: y2,
      absoluteStrokeWidth: _2,
      className: C = "",
      children: h,
      iconNode: $,
      ...w
    },
    S2,
  ) => {
    const {
        size: k = 24,
        strokeWidth: R = 2,
        absoluteStrokeWidth: N = false,
        color: g = "currentColor",
        className: H = "",
      } = at() ?? {},
      T2 = (_2 ?? N) ? (Number(y2 ?? R) * 24) / Number(f ?? k) : (y2 ?? R);
    return E.createElement(
      "svg",
      {
        ref: S2,
        ...Y,
        width: f ?? k ?? Y.width,
        height: f ?? k ?? Y.height,
        stroke: c ?? g,
        strokeWidth: T2,
        className: Z("lucide", H, C),
        ...(!h && !ct(w) && { "aria-hidden": "true" }),
        ...w,
      },
      [
        ...$.map(([A, x]) => E.createElement(A, x)),
        ...(Array.isArray(h) ? h : [h]),
      ],
    );
  },
);
var p = (c, f) => {
  const y2 = E.forwardRef(({ className: _2, ...C }, h) =>
    E.createElement(ft, {
      ref: h,
      iconNode: f,
      className: Z(`lucide-${ut(V(c))}`, `lucide-${c}`, _2),
      ...C,
    }),
  );
  return ((y2.displayName = V(c)), y2);
};
var pt = [
  ["path", { d: "M5 12h14", key: "1ays0h" }],
  ["path", { d: "m12 5 7 7-7 7", key: "xquz4c" }],
];
var $t = p("arrow-right", pt);
var lt = [["path", { d: "M20 6 9 17l-5-5", key: "1gmf2c" }]];
var St = p("check", lt);
var yt = [["path", { d: "m6 9 6 6 6-6", key: "qrunsl" }]];
var Nt = p("chevron-down", yt);
var _t = [
  ["circle", { cx: "12", cy: "12", r: "10", key: "1mglay" }],
  ["path", { d: "M12 6v6l4 2", key: "mmk7yg" }],
];
var Ht = p("clock", _t);
var dt = [
  [
    "rect",
    {
      width: "14",
      height: "14",
      x: "8",
      y: "8",
      rx: "2",
      ry: "2",
      key: "17jyea",
    },
  ],
  [
    "path",
    {
      d: "M4 16c-1.1 0-2-.9-2-2V4c0-1.1.9-2 2-2h10c1.1 0 2 .9 2 2",
      key: "zix9uf",
    },
  ],
];
var jt = p("copy", dt);
var ht = [
  ["path", { d: "M12 15V3", key: "m9g1x1" }],
  ["path", { d: "M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4", key: "ih7n3h" }],
  ["path", { d: "m7 10 5 5 5-5", key: "brsn70" }],
];
var Ot = p("download", ht);
var Et = [
  ["path", { d: "M15 3h6v6", key: "1q9fwt" }],
  ["path", { d: "M10 14 21 3", key: "gplh6r" }],
  [
    "path",
    {
      d: "M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6",
      key: "a6xqqp",
    },
  ],
];
var Pt = p("external-link", Et);
var vt = [
  [
    "path",
    {
      d: "M10.733 5.076a10.744 10.744 0 0 1 11.205 6.575 1 1 0 0 1 0 .696 10.747 10.747 0 0 1-1.444 2.49",
      key: "ct8e1f",
    },
  ],
  ["path", { d: "M14.084 14.158a3 3 0 0 1-4.242-4.242", key: "151rxh" }],
  [
    "path",
    {
      d: "M17.479 17.499a10.75 10.75 0 0 1-15.417-5.151 1 1 0 0 1 0-.696 10.75 10.75 0 0 1 4.446-5.143",
      key: "13bj9a",
    },
  ],
  ["path", { d: "m2 2 20 20", key: "1ooewy" }],
];
var Lt = p("eye-off", vt);
var mt = [
  [
    "path",
    {
      d: "M2.062 12.348a1 1 0 0 1 0-.696 10.75 10.75 0 0 1 19.876 0 1 1 0 0 1 0 .696 10.75 10.75 0 0 1-19.876 0",
      key: "1nclc0",
    },
  ],
  ["circle", { cx: "12", cy: "12", r: "3", key: "1v7zrd" }],
];
var bt = p("eye", mt);
var Ct = [
  [
    "path",
    {
      d: "m6 14 1.5-2.9A2 2 0 0 1 9.24 10H20a2 2 0 0 1 1.94 2.5l-1.54 6a2 2 0 0 1-1.95 1.5H4a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h3.9a2 2 0 0 1 1.69.9l.81 1.2a2 2 0 0 0 1.67.9H18a2 2 0 0 1 2 2v2",
      key: "usdka0",
    },
  ],
];
var qt = p("folder-open", Ct);
var kt = [
  [
    "rect",
    {
      width: "18",
      height: "11",
      x: "3",
      y: "11",
      rx: "2",
      ry: "2",
      key: "1w4ew1",
    },
  ],
  ["path", { d: "M7 11V7a5 5 0 0 1 10 0v4", key: "fwvmzm" }],
];
var It = p("lock", kt);
var Rt = [
  ["path", { d: "m16 17 5-5-5-5", key: "1bji2h" }],
  ["path", { d: "M21 12H9", key: "dn1m92" }],
  ["path", { d: "M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4", key: "1uf3rs" }],
];
var Yt = p("log-out", Rt);
var wt = [
  [
    "path",
    {
      d: "M5 5a2 2 0 0 1 3.008-1.728l11.997 6.998a2 2 0 0 1 .003 3.458l-12 7A2 2 0 0 1 5 19z",
      key: "10ikf1",
    },
  ],
];
var Ut = p("play", wt);
var gt = [
  [
    "path",
    { d: "M3 12a9 9 0 0 1 9-9 9.75 9.75 0 0 1 6.74 2.74L21 8", key: "v9h5vc" },
  ],
  ["path", { d: "M21 3v5h-5", key: "1q7to0" }],
  [
    "path",
    { d: "M21 12a9 9 0 0 1-9 9 9.75 9.75 0 0 1-6.74-2.74L3 16", key: "3uifl3" },
  ],
  ["path", { d: "M8 16H3v5", key: "1cv678" }],
];
var Dt = p("refresh-cw", gt);
var Tt = [
  [
    "path",
    { d: "M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8", key: "1357e3" },
  ],
  ["path", { d: "M3 3v5h5", key: "1xhq8a" }],
];
var zt = p("rotate-ccw", Tt);
var At = [
  [
    "rect",
    { width: "18", height: "18", x: "3", y: "3", rx: "2", key: "afitv7" },
  ],
];
var Wt = p("square", At);
var xt = [
  ["path", { d: "M18 6 6 18", key: "1bl5f8" }],
  ["path", { d: "m6 6 12 12", key: "d8bk6v" }],
];
var Bt = p("x", xt);

// analysis/web/assets/vendor-D4Q2m5PX.js
var y = { exports: {} };
var n2 = {};
var o;
function S() {
  if (o) return n2;
  o = 1;
  var u = rt();
  function d(e) {
    var r = "https://react.dev/errors/" + e;
    if (1 < arguments.length) {
      r += "?args[]=" + encodeURIComponent(arguments[1]);
      for (var t = 2; t < arguments.length; t++)
        r += "&args[]=" + encodeURIComponent(arguments[t]);
    }
    return (
      "Minified React error #" +
      e +
      "; visit " +
      r +
      " for the full message or use the non-minified dev environment for full errors and additional helpful warnings."
    );
  }
  function c() {}
  var i = {
      d: {
        f: c,
        r: function () {
          throw Error(d(522));
        },
        D: c,
        C: c,
        L: c,
        m: c,
        X: c,
        S: c,
        M: c,
      },
      p: 0,
      findDOMNode: null,
    },
    m = /* @__PURE__ */ Symbol.for("react.portal");
  function v(e, r, t) {
    var a =
      3 < arguments.length && arguments[3] !== void 0 ? arguments[3] : null;
    return {
      $$typeof: m,
      key: a == null ? null : "" + a,
      children: e,
      containerInfo: r,
      implementation: t,
    };
  }
  var f = u.__CLIENT_INTERNALS_DO_NOT_USE_OR_WARN_USERS_THEY_CANNOT_UPGRADE;
  function g(e, r) {
    if (e === "font") return "";
    if (typeof r == "string") return r === "use-credentials" ? r : "";
  }
  return (
    (n2.__DOM_INTERNALS_DO_NOT_USE_OR_WARN_USERS_THEY_CANNOT_UPGRADE = i),
    (n2.createPortal = function (e, r) {
      var t =
        2 < arguments.length && arguments[2] !== void 0 ? arguments[2] : null;
      if (!r || (r.nodeType !== 1 && r.nodeType !== 9 && r.nodeType !== 11))
        throw Error(d(299));
      return v(e, r, null, t);
    }),
    (n2.flushSync = function (e) {
      var r = f.T,
        t = i.p;
      try {
        if (((f.T = null), (i.p = 2), e)) return e();
      } finally {
        ((f.T = r), (i.p = t), i.d.f());
      }
    }),
    (n2.preconnect = function (e, r) {
      typeof e == "string" &&
        (r
          ? ((r = r.crossOrigin),
            (r =
              typeof r == "string"
                ? r === "use-credentials"
                  ? r
                  : ""
                : void 0))
          : (r = null),
        i.d.C(e, r));
    }),
    (n2.prefetchDNS = function (e) {
      typeof e == "string" && i.d.D(e);
    }),
    (n2.preinit = function (e, r) {
      if (typeof e == "string" && r && typeof r.as == "string") {
        var t = r.as,
          a = g(t, r.crossOrigin),
          s2 = typeof r.integrity == "string" ? r.integrity : void 0,
          l = typeof r.fetchPriority == "string" ? r.fetchPriority : void 0;
        t === "style"
          ? i.d.S(e, typeof r.precedence == "string" ? r.precedence : void 0, {
              crossOrigin: a,
              integrity: s2,
              fetchPriority: l,
            })
          : t === "script" &&
            i.d.X(e, {
              crossOrigin: a,
              integrity: s2,
              fetchPriority: l,
              nonce: typeof r.nonce == "string" ? r.nonce : void 0,
            });
      }
    }),
    (n2.preinitModule = function (e, r) {
      if (typeof e == "string")
        if (typeof r == "object" && r !== null) {
          if (r.as == null || r.as === "script") {
            var t = g(r.as, r.crossOrigin);
            i.d.M(e, {
              crossOrigin: t,
              integrity: typeof r.integrity == "string" ? r.integrity : void 0,
              nonce: typeof r.nonce == "string" ? r.nonce : void 0,
            });
          }
        } else r == null && i.d.M(e);
    }),
    (n2.preload = function (e, r) {
      if (
        typeof e == "string" &&
        typeof r == "object" &&
        r !== null &&
        typeof r.as == "string"
      ) {
        var t = r.as,
          a = g(t, r.crossOrigin);
        i.d.L(e, t, {
          crossOrigin: a,
          integrity: typeof r.integrity == "string" ? r.integrity : void 0,
          nonce: typeof r.nonce == "string" ? r.nonce : void 0,
          type: typeof r.type == "string" ? r.type : void 0,
          fetchPriority:
            typeof r.fetchPriority == "string" ? r.fetchPriority : void 0,
          referrerPolicy:
            typeof r.referrerPolicy == "string" ? r.referrerPolicy : void 0,
          imageSrcSet:
            typeof r.imageSrcSet == "string" ? r.imageSrcSet : void 0,
          imageSizes: typeof r.imageSizes == "string" ? r.imageSizes : void 0,
          media: typeof r.media == "string" ? r.media : void 0,
        });
      }
    }),
    (n2.preloadModule = function (e, r) {
      if (typeof e == "string")
        if (r) {
          var t = g(r.as, r.crossOrigin);
          i.d.m(e, {
            as: typeof r.as == "string" && r.as !== "script" ? r.as : void 0,
            crossOrigin: t,
            integrity: typeof r.integrity == "string" ? r.integrity : void 0,
          });
        } else i.d.m(e);
    }),
    (n2.requestFormReset = function (e) {
      i.d.r(e);
    }),
    (n2.unstable_batchedUpdates = function (e, r) {
      return e(r);
    }),
    (n2.useFormState = function (e, r, t) {
      return f.H.useFormState(e, r, t);
    }),
    (n2.useFormStatus = function () {
      return f.H.useHostTransitionStatus();
    }),
    (n2.version = "19.2.8"),
    n2
  );
}
var _;
function T() {
  if (_) return y.exports;
  _ = 1;
  function u() {
    if (!(
      typeof __REACT_DEVTOOLS_GLOBAL_HOOK__ > "u" ||
      typeof __REACT_DEVTOOLS_GLOBAL_HOOK__.checkDCE != "function"
    ))
      try {
        __REACT_DEVTOOLS_GLOBAL_HOOK__.checkDCE(u);
      } catch {}
  }
  return (u(), (y.exports = S()), y.exports);
}

// analysis/web/assets/extract.mjs
(function () {
  const o2 = document.createElement("link").relList;
  if (o2 && o2.supports && o2.supports("modulepreload")) return;
  for (const h of document.querySelectorAll('link[rel="modulepreload"]')) r(h);
  new MutationObserver((h) => {
    for (const b of h)
      if (b.type === "childList")
        for (const A of b.addedNodes)
          A.tagName === "LINK" && A.rel === "modulepreload" && r(A);
  }).observe(document, { childList: true, subtree: true });
  function d(h) {
    const b = {};
    return (
      h.integrity && (b.integrity = h.integrity),
      h.referrerPolicy && (b.referrerPolicy = h.referrerPolicy),
      h.crossOrigin === "use-credentials"
        ? (b.credentials = "include")
        : h.crossOrigin === "anonymous"
          ? (b.credentials = "omit")
          : (b.credentials = "same-origin"),
      b
    );
  }
  function r(h) {
    if (h.ep) return;
    h.ep = true;
    const b = d(h);
    fetch(h.href, b);
  }
})();
var Kf = { exports: {} };
var Qi = {};
var Sh;
function iy() {
  if (Sh) return Qi;
  Sh = 1;
  var i = /* @__PURE__ */ Symbol.for("react.transitional.element"),
    o2 = /* @__PURE__ */ Symbol.for("react.fragment");
  function d(r, h, b) {
    var A = null;
    if (
      (b !== void 0 && (A = "" + b),
      h.key !== void 0 && (A = "" + h.key),
      "key" in h)
    ) {
      b = {};
      for (var O in h) O !== "key" && (b[O] = h[O]);
    } else b = h;
    return (
      (h = b.ref),
      { $$typeof: i, type: r, key: A, ref: h !== void 0 ? h : null, props: b }
    );
  }
  return ((Qi.Fragment = o2), (Qi.jsx = d), (Qi.jsxs = d), Qi);
}
var xh;
function cy() {
  return (xh || ((xh = 1), (Kf.exports = iy())), Kf.exports);
}
var s = cy();
var Jf = { exports: {} };
var ki = {};
var $f = { exports: {} };
var Ff = {};
var _h;
function sy() {
  return (
    _h ||
      ((_h = 1),
      (function (i) {
        function o2(T2, Q) {
          var le = T2.length;
          T2.push(Q);
          e: for (; 0 < le;) {
            var Ne = (le - 1) >>> 1,
              ye = T2[Ne];
            if (0 < h(ye, Q)) ((T2[Ne] = Q), (T2[le] = ye), (le = Ne));
            else break e;
          }
        }
        function d(T2) {
          return T2.length === 0 ? null : T2[0];
        }
        function r(T2) {
          if (T2.length === 0) return null;
          var Q = T2[0],
            le = T2.pop();
          if (le !== Q) {
            T2[0] = le;
            e: for (var Ne = 0, ye = T2.length, it2 = ye >>> 1; Ne < it2;) {
              var Be = 2 * (Ne + 1) - 1,
                te = T2[Be],
                ge = Be + 1,
                _t2 = T2[ge];
              if (0 > h(te, le))
                ge < ye && 0 > h(_t2, te)
                  ? ((T2[Ne] = _t2), (T2[ge] = le), (Ne = ge))
                  : ((T2[Ne] = te), (T2[Be] = le), (Ne = Be));
              else if (ge < ye && 0 > h(_t2, le))
                ((T2[Ne] = _t2), (T2[ge] = le), (Ne = ge));
              else break e;
            }
          }
          return Q;
        }
        function h(T2, Q) {
          var le = T2.sortIndex - Q.sortIndex;
          return le !== 0 ? le : T2.id - Q.id;
        }
        if (
          ((i.unstable_now = void 0),
          typeof performance == "object" &&
            typeof performance.now == "function")
        ) {
          var b = performance;
          i.unstable_now = function () {
            return b.now();
          };
        } else {
          var A = Date,
            O = A.now();
          i.unstable_now = function () {
            return A.now() - O;
          };
        }
        var B = [],
          U = [],
          Y2 = 1,
          z = null,
          X = 3,
          se = false,
          k = false,
          W = false,
          D = false,
          Ae = typeof setTimeout == "function" ? setTimeout : null,
          ue = typeof clearTimeout == "function" ? clearTimeout : null,
          $ = typeof setImmediate < "u" ? setImmediate : null;
        function I2(T2) {
          for (var Q = d(U); Q !== null;) {
            if (Q.callback === null) r(U);
            else if (Q.startTime <= T2)
              (r(U), (Q.sortIndex = Q.expirationTime), o2(B, Q));
            else break;
            Q = d(U);
          }
        }
        function ie(T2) {
          if (((W = false), I2(T2), !k))
            if (d(B) !== null) ((k = true), P || ((P = true), We()));
            else {
              var Q = d(U);
              Q !== null && Z2(ie, Q.startTime - T2);
            }
        }
        var P = false,
          fe = -1,
          he = 5,
          Fe = -1;
        function vt2() {
          return D ? true : !(i.unstable_now() - Fe < he);
        }
        function qt2() {
          if (((D = false), P)) {
            var T2 = i.unstable_now();
            Fe = T2;
            var Q = true;
            try {
              e: {
                ((k = false),
                  W && ((W = false), ue(fe), (fe = -1)),
                  (se = true));
                var le = X;
                try {
                  t: {
                    for (
                      I2(T2), z = d(B);
                      z !== null && !(z.expirationTime > T2 && vt2());
                    ) {
                      var Ne = z.callback;
                      if (typeof Ne == "function") {
                        ((z.callback = null), (X = z.priorityLevel));
                        var ye = Ne(z.expirationTime <= T2);
                        if (
                          ((T2 = i.unstable_now()), typeof ye == "function")
                        ) {
                          ((z.callback = ye), I2(T2), (Q = true));
                          break t;
                        }
                        (z === d(B) && r(B), I2(T2));
                      } else r(B);
                      z = d(B);
                    }
                    if (z !== null) Q = true;
                    else {
                      var it2 = d(U);
                      (it2 !== null && Z2(ie, it2.startTime - T2), (Q = false));
                    }
                  }
                  break e;
                } finally {
                  ((z = null), (X = le), (se = false));
                }
                Q = void 0;
              }
            } finally {
              Q ? We() : (P = false);
            }
          }
        }
        var We;
        if (typeof $ == "function")
          We = function () {
            $(qt2);
          };
        else if (typeof MessageChannel < "u") {
          var Kt = new MessageChannel(),
            Jl = Kt.port2;
          ((Kt.port1.onmessage = qt2),
            (We = function () {
              Jl.postMessage(null);
            }));
        } else
          We = function () {
            Ae(qt2, 0);
          };
        function Z2(T2, Q) {
          fe = Ae(function () {
            T2(i.unstable_now());
          }, Q);
        }
        ((i.unstable_IdlePriority = 5),
          (i.unstable_ImmediatePriority = 1),
          (i.unstable_LowPriority = 4),
          (i.unstable_NormalPriority = 3),
          (i.unstable_Profiling = null),
          (i.unstable_UserBlockingPriority = 2),
          (i.unstable_cancelCallback = function (T2) {
            T2.callback = null;
          }),
          (i.unstable_forceFrameRate = function (T2) {
            0 > T2 || 125 < T2 || (he = 0 < T2 ? Math.floor(1e3 / T2) : 5);
          }),
          (i.unstable_getCurrentPriorityLevel = function () {
            return X;
          }),
          (i.unstable_next = function (T2) {
            switch (X) {
              case 1:
              case 2:
              case 3:
                var Q = 3;
                break;
              default:
                Q = X;
            }
            var le = X;
            X = Q;
            try {
              return T2();
            } finally {
              X = le;
            }
          }),
          (i.unstable_requestPaint = function () {
            D = true;
          }),
          (i.unstable_runWithPriority = function (T2, Q) {
            switch (T2) {
              case 1:
              case 2:
              case 3:
              case 4:
              case 5:
                break;
              default:
                T2 = 3;
            }
            var le = X;
            X = T2;
            try {
              return Q();
            } finally {
              X = le;
            }
          }),
          (i.unstable_scheduleCallback = function (T2, Q, le) {
            var Ne = i.unstable_now();
            switch (
              (typeof le == "object" && le !== null
                ? ((le = le.delay),
                  (le = typeof le == "number" && 0 < le ? Ne + le : Ne))
                : (le = Ne),
              T2)
            ) {
              case 1:
                var ye = -1;
                break;
              case 2:
                ye = 250;
                break;
              case 5:
                ye = 1073741823;
                break;
              case 4:
                ye = 1e4;
                break;
              default:
                ye = 5e3;
            }
            return (
              (ye = le + ye),
              (T2 = {
                id: Y2++,
                callback: Q,
                priorityLevel: T2,
                startTime: le,
                expirationTime: ye,
                sortIndex: -1,
              }),
              le > Ne
                ? ((T2.sortIndex = le),
                  o2(U, T2),
                  d(B) === null &&
                    T2 === d(U) &&
                    (W ? (ue(fe), (fe = -1)) : (W = true), Z2(ie, le - Ne)))
                : ((T2.sortIndex = ye),
                  o2(B, T2),
                  k || se || ((k = true), P || ((P = true), We()))),
              T2
            );
          }),
          (i.unstable_shouldYield = vt2),
          (i.unstable_wrapCallback = function (T2) {
            var Q = X;
            return function () {
              var le = X;
              X = Q;
              try {
                return T2.apply(this, arguments);
              } finally {
                X = le;
              }
            };
          }));
      })(Ff)),
    Ff
  );
}
var wh;
function oy() {
  return (wh || ((wh = 1), ($f.exports = sy())), $f.exports);
}
var Eh;
function fy() {
  if (Eh) return ki;
  Eh = 1;
  var i = oy(),
    o2 = rt(),
    d = T();
  function r(e) {
    var t = "https://react.dev/errors/" + e;
    if (1 < arguments.length) {
      t += "?args[]=" + encodeURIComponent(arguments[1]);
      for (var l = 2; l < arguments.length; l++)
        t += "&args[]=" + encodeURIComponent(arguments[l]);
    }
    return (
      "Minified React error #" +
      e +
      "; visit " +
      t +
      " for the full message or use the non-minified dev environment for full errors and additional helpful warnings."
    );
  }
  function h(e) {
    return !(!e || (e.nodeType !== 1 && e.nodeType !== 9 && e.nodeType !== 11));
  }
  function b(e) {
    var t = e,
      l = e;
    if (e.alternate) for (; t.return;) t = t.return;
    else {
      e = t;
      do ((t = e), (t.flags & 4098) !== 0 && (l = t.return), (e = t.return));
      while (e);
    }
    return t.tag === 3 ? l : null;
  }
  function A(e) {
    if (e.tag === 13) {
      var t = e.memoizedState;
      if (
        (t === null && ((e = e.alternate), e !== null && (t = e.memoizedState)),
        t !== null)
      )
        return t.dehydrated;
    }
    return null;
  }
  function O(e) {
    if (e.tag === 31) {
      var t = e.memoizedState;
      if (
        (t === null && ((e = e.alternate), e !== null && (t = e.memoizedState)),
        t !== null)
      )
        return t.dehydrated;
    }
    return null;
  }
  function B(e) {
    if (b(e) !== e) throw Error(r(188));
  }
  function U(e) {
    var t = e.alternate;
    if (!t) {
      if (((t = b(e)), t === null)) throw Error(r(188));
      return t !== e ? null : e;
    }
    for (var l = e, a = t; ;) {
      var n3 = l.return;
      if (n3 === null) break;
      var u = n3.alternate;
      if (u === null) {
        if (((a = n3.return), a !== null)) {
          l = a;
          continue;
        }
        break;
      }
      if (n3.child === u.child) {
        for (u = n3.child; u;) {
          if (u === l) return (B(n3), e);
          if (u === a) return (B(n3), t);
          u = u.sibling;
        }
        throw Error(r(188));
      }
      if (l.return !== a.return) ((l = n3), (a = u));
      else {
        for (var c = false, f = n3.child; f;) {
          if (f === l) {
            ((c = true), (l = n3), (a = u));
            break;
          }
          if (f === a) {
            ((c = true), (a = n3), (l = u));
            break;
          }
          f = f.sibling;
        }
        if (!c) {
          for (f = u.child; f;) {
            if (f === l) {
              ((c = true), (l = u), (a = n3));
              break;
            }
            if (f === a) {
              ((c = true), (a = u), (l = n3));
              break;
            }
            f = f.sibling;
          }
          if (!c) throw Error(r(189));
        }
      }
      if (l.alternate !== a) throw Error(r(190));
    }
    if (l.tag !== 3) throw Error(r(188));
    return l.stateNode.current === l ? e : t;
  }
  function Y2(e) {
    var t = e.tag;
    if (t === 5 || t === 26 || t === 27 || t === 6) return e;
    for (e = e.child; e !== null;) {
      if (((t = Y2(e)), t !== null)) return t;
      e = e.sibling;
    }
    return null;
  }
  var z = Object.assign,
    X = /* @__PURE__ */ Symbol.for("react.element"),
    se = /* @__PURE__ */ Symbol.for("react.transitional.element"),
    k = /* @__PURE__ */ Symbol.for("react.portal"),
    W = /* @__PURE__ */ Symbol.for("react.fragment"),
    D = /* @__PURE__ */ Symbol.for("react.strict_mode"),
    Ae = /* @__PURE__ */ Symbol.for("react.profiler"),
    ue = /* @__PURE__ */ Symbol.for("react.consumer"),
    $ = /* @__PURE__ */ Symbol.for("react.context"),
    I2 = /* @__PURE__ */ Symbol.for("react.forward_ref"),
    ie = /* @__PURE__ */ Symbol.for("react.suspense"),
    P = /* @__PURE__ */ Symbol.for("react.suspense_list"),
    fe = /* @__PURE__ */ Symbol.for("react.memo"),
    he = /* @__PURE__ */ Symbol.for("react.lazy"),
    Fe = /* @__PURE__ */ Symbol.for("react.activity"),
    vt2 = /* @__PURE__ */ Symbol.for("react.memo_cache_sentinel"),
    qt2 = Symbol.iterator;
  function We(e) {
    return e === null || typeof e != "object"
      ? null
      : ((e = (qt2 && e[qt2]) || e["@@iterator"]),
        typeof e == "function" ? e : null);
  }
  var Kt = /* @__PURE__ */ Symbol.for("react.client.reference");
  function Jl(e) {
    if (e == null) return null;
    if (typeof e == "function")
      return e.$$typeof === Kt ? null : e.displayName || e.name || null;
    if (typeof e == "string") return e;
    switch (e) {
      case W:
        return "Fragment";
      case Ae:
        return "Profiler";
      case D:
        return "StrictMode";
      case ie:
        return "Suspense";
      case P:
        return "SuspenseList";
      case Fe:
        return "Activity";
    }
    if (typeof e == "object")
      switch (e.$$typeof) {
        case k:
          return "Portal";
        case $:
          return e.displayName || "Context";
        case ue:
          return (e._context.displayName || "Context") + ".Consumer";
        case I2:
          var t = e.render;
          return (
            (e = e.displayName),
            e ||
              ((e = t.displayName || t.name || ""),
              (e = e !== "" ? "ForwardRef(" + e + ")" : "ForwardRef")),
            e
          );
        case fe:
          return (
            (t = e.displayName || null),
            t !== null ? t : Jl(e.type) || "Memo"
          );
        case he:
          ((t = e._payload), (e = e._init));
          try {
            return Jl(e(t));
          } catch {}
      }
    return null;
  }
  var Z2 = Array.isArray,
    T2 = o2.__CLIENT_INTERNALS_DO_NOT_USE_OR_WARN_USERS_THEY_CANNOT_UPGRADE,
    Q = d.__DOM_INTERNALS_DO_NOT_USE_OR_WARN_USERS_THEY_CANNOT_UPGRADE,
    le = { pending: false, data: null, method: null, action: null },
    Ne = [],
    ye = -1;
  function it2(e) {
    return { current: e };
  }
  function Be(e) {
    0 > ye || ((e.current = Ne[ye]), (Ne[ye] = null), ye--);
  }
  function te(e, t) {
    (ye++, (Ne[ye] = e.current), (e.current = t));
  }
  var ge = it2(null),
    _t2 = it2(null),
    je = it2(null),
    jt2 = it2(null);
  function bt2(e, t) {
    switch ((te(je, t), te(_t2, e), te(ge, null), t.nodeType)) {
      case 9:
      case 11:
        e = (e = t.documentElement) && (e = e.namespaceURI) ? Xm(e) : 0;
        break;
      default:
        if (((e = t.tagName), (t = t.namespaceURI)))
          ((t = Xm(t)), (e = Qm(t, e)));
        else
          switch (e) {
            case "svg":
              e = 1;
              break;
            case "math":
              e = 2;
              break;
            default:
              e = 0;
          }
    }
    (Be(ge), te(ge, e));
  }
  function Gt() {
    (Be(ge), Be(_t2), Be(je));
  }
  function Va(e) {
    e.memoizedState !== null && te(jt2, e);
    var t = ge.current,
      l = Qm(t, e.type);
    t !== l && (te(_t2, e), te(ge, l));
  }
  function fa(e) {
    (_t2.current === e && (Be(ge), Be(_t2)),
      jt2.current === e && (Be(jt2), (Gi._currentValue = le)));
  }
  var ra, Nn;
  function Yt2(e) {
    if (ra === void 0)
      try {
        throw Error();
      } catch (l) {
        var t = l.stack.trim().match(/\n( *(at )?)/);
        ((ra = (t && t[1]) || ""),
          (Nn =
            -1 <
            l.stack.indexOf(`
    at`)
              ? " (<anonymous>)"
              : -1 < l.stack.indexOf("@")
                ? "@unknown:0:0"
                : ""));
      }
    return (
      `
` +
      ra +
      e +
      Nn
    );
  }
  var Mn = false;
  function Vt(e, t) {
    if (!e || Mn) return "";
    Mn = true;
    var l = Error.prepareStackTrace;
    Error.prepareStackTrace = void 0;
    try {
      var a = {
        DetermineComponentFrameRoot: function () {
          try {
            if (t) {
              var C = function () {
                throw Error();
              };
              if (
                (Object.defineProperty(C.prototype, "props", {
                  set: function () {
                    throw Error();
                  },
                }),
                typeof Reflect == "object" && Reflect.construct)
              ) {
                try {
                  Reflect.construct(C, []);
                } catch (M) {
                  var N = M;
                }
                Reflect.construct(e, [], C);
              } else {
                try {
                  C.call();
                } catch (M) {
                  N = M;
                }
                e.call(C.prototype);
              }
            } else {
              try {
                throw Error();
              } catch (M) {
                N = M;
              }
              (C = e()) &&
                typeof C.catch == "function" &&
                C.catch(function () {});
            }
          } catch (M) {
            if (M && N && typeof M.stack == "string") return [M.stack, N.stack];
          }
          return [null, null];
        },
      };
      a.DetermineComponentFrameRoot.displayName = "DetermineComponentFrameRoot";
      var n3 = Object.getOwnPropertyDescriptor(
        a.DetermineComponentFrameRoot,
        "name",
      );
      n3 &&
        n3.configurable &&
        Object.defineProperty(a.DetermineComponentFrameRoot, "name", {
          value: "DetermineComponentFrameRoot",
        });
      var u = a.DetermineComponentFrameRoot(),
        c = u[0],
        f = u[1];
      if (c && f) {
        var y2 = c.split(`
`),
          w = f.split(`
`);
        for (
          n3 = a = 0;
          a < y2.length && !y2[a].includes("DetermineComponentFrameRoot");
        )
          a++;
        for (; n3 < w.length && !w[n3].includes("DetermineComponentFrameRoot");)
          n3++;
        if (a === y2.length || n3 === w.length)
          for (
            a = y2.length - 1, n3 = w.length - 1;
            1 <= a && 0 <= n3 && y2[a] !== w[n3];
          )
            n3--;
        for (; 1 <= a && 0 <= n3; a--, n3--)
          if (y2[a] !== w[n3]) {
            if (a !== 1 || n3 !== 1)
              do
                if ((a--, n3--, 0 > n3 || y2[a] !== w[n3])) {
                  var j =
                    `
` + y2[a].replace(" at new ", " at ");
                  return (
                    e.displayName &&
                      j.includes("<anonymous>") &&
                      (j = j.replace("<anonymous>", e.displayName)),
                    j
                  );
                }
              while (1 <= a && 0 <= n3);
            break;
          }
      }
    } finally {
      ((Mn = false), (Error.prepareStackTrace = l));
    }
    return (l = e ? e.displayName || e.name : "") ? Yt2(l) : "";
  }
  function Ll(e, t) {
    switch (e.tag) {
      case 26:
      case 27:
      case 5:
        return Yt2(e.type);
      case 16:
        return Yt2("Lazy");
      case 13:
        return e.child !== t && t !== null
          ? Yt2("Suspense Fallback")
          : Yt2("Suspense");
      case 19:
        return Yt2("SuspenseList");
      case 0:
      case 15:
        return Vt(e.type, false);
      case 11:
        return Vt(e.type.render, false);
      case 1:
        return Vt(e.type, true);
      case 31:
        return Yt2("Activity");
      default:
        return "";
    }
  }
  function nl(e) {
    try {
      var t = "",
        l = null;
      do ((t += Ll(e, l)), (l = e), (e = e.return));
      while (e);
      return t;
    } catch (a) {
      return (
        `
Error generating stack: ` +
        a.message +
        `
` +
        a.stack
      );
    }
  }
  var wt2 = Object.prototype.hasOwnProperty,
    Bl = i.unstable_scheduleCallback,
    $l = i.unstable_cancelCallback,
    da = i.unstable_shouldYield,
    bl = i.unstable_requestPaint,
    pt2 = i.unstable_now,
    Xa = i.unstable_getCurrentPriorityLevel,
    q = i.unstable_ImmediatePriority,
    re = i.unstable_UserBlockingPriority,
    Se = i.unstable_NormalPriority,
    V2 = i.unstable_LowPriority,
    ve = i.unstable_IdlePriority,
    Ve = i.log,
    G2 = i.unstable_setDisableYieldValue,
    Ce = null,
    xe = null;
  function Xe(e) {
    if (
      (typeof Ve == "function" && G2(e),
      xe && typeof xe.setStrictMode == "function")
    )
      try {
        xe.setStrictMode(Ce, e);
      } catch {}
  }
  var Ke = Math.clz32 ? Math.clz32 : jn,
    Tn = Math.log,
    Hl = Math.LN2;
  function jn(e) {
    return ((e >>>= 0), e === 0 ? 32 : (31 - ((Tn(e) / Hl) | 0)) | 0);
  }
  var Fl = 256,
    ma = 262144,
    pl = 4194304;
  function Pe(e) {
    var t = e & 42;
    if (t !== 0) return t;
    switch (e & -e) {
      case 1:
        return 1;
      case 2:
        return 2;
      case 4:
        return 4;
      case 8:
        return 8;
      case 16:
        return 16;
      case 32:
        return 32;
      case 64:
        return 64;
      case 128:
        return 128;
      case 256:
      case 512:
      case 1024:
      case 2048:
      case 4096:
      case 8192:
      case 16384:
      case 32768:
      case 65536:
      case 131072:
        return e & 261888;
      case 262144:
      case 524288:
      case 1048576:
      case 2097152:
        return e & 3932160;
      case 4194304:
      case 8388608:
      case 16777216:
      case 33554432:
        return e & 62914560;
      case 67108864:
        return 67108864;
      case 134217728:
        return 134217728;
      case 268435456:
        return 268435456;
      case 536870912:
        return 536870912;
      case 1073741824:
        return 0;
      default:
        return e;
    }
  }
  function ul(e, t, l) {
    var a = e.pendingLanes;
    if (a === 0) return 0;
    var n3 = 0,
      u = e.suspendedLanes,
      c = e.pingedLanes;
    e = e.warmLanes;
    var f = a & 134217727;
    return (
      f !== 0
        ? ((a = f & ~u),
          a !== 0
            ? (n3 = Pe(a))
            : ((c &= f),
              c !== 0
                ? (n3 = Pe(c))
                : l || ((l = f & ~e), l !== 0 && (n3 = Pe(l)))))
        : ((f = a & ~u),
          f !== 0
            ? (n3 = Pe(f))
            : c !== 0
              ? (n3 = Pe(c))
              : l || ((l = a & ~e), l !== 0 && (n3 = Pe(l)))),
      n3 === 0
        ? 0
        : t !== 0 &&
            t !== n3 &&
            (t & u) === 0 &&
            ((u = n3 & -n3),
            (l = t & -t),
            u >= l || (u === 32 && (l & 4194048) !== 0))
          ? t
          : n3
    );
  }
  function ha(e, t) {
    return (e.pendingLanes & ~(e.suspendedLanes & ~e.pingedLanes) & t) === 0;
  }
  function Zu(e, t) {
    switch (e) {
      case 1:
      case 2:
      case 4:
      case 8:
      case 64:
        return t + 250;
      case 16:
      case 32:
      case 128:
      case 256:
      case 512:
      case 1024:
      case 2048:
      case 4096:
      case 8192:
      case 16384:
      case 32768:
      case 65536:
      case 131072:
      case 262144:
      case 524288:
      case 1048576:
      case 2097152:
        return t + 5e3;
      case 4194304:
      case 8388608:
      case 16777216:
      case 33554432:
        return -1;
      case 67108864:
      case 134217728:
      case 268435456:
      case 536870912:
      case 1073741824:
        return -1;
      default:
        return -1;
    }
  }
  function ec() {
    var e = pl;
    return ((pl <<= 1), (pl & 62914560) === 0 && (pl = 4194304), e);
  }
  function nu(e) {
    for (var t = [], l = 0; 31 > l; l++) t.push(e);
    return t;
  }
  function Me(e, t) {
    ((e.pendingLanes |= t),
      t !== 268435456 &&
        ((e.suspendedLanes = 0), (e.pingedLanes = 0), (e.warmLanes = 0)));
  }
  function Ys(e, t, l, a, n3, u) {
    var c = e.pendingLanes;
    ((e.pendingLanes = l),
      (e.suspendedLanes = 0),
      (e.pingedLanes = 0),
      (e.warmLanes = 0),
      (e.expiredLanes &= l),
      (e.entangledLanes &= l),
      (e.errorRecoveryDisabledLanes &= l),
      (e.shellSuspendCounter = 0));
    var f = e.entanglements,
      y2 = e.expirationTimes,
      w = e.hiddenUpdates;
    for (l = c & ~l; 0 < l;) {
      var j = 31 - Ke(l),
        C = 1 << j;
      ((f[j] = 0), (y2[j] = -1));
      var N = w[j];
      if (N !== null)
        for (w[j] = null, j = 0; j < N.length; j++) {
          var M = N[j];
          M !== null && (M.lane &= -536870913);
        }
      l &= ~C;
    }
    (a !== 0 && Sl(e, a, 0),
      u !== 0 &&
        n3 === 0 &&
        e.tag !== 0 &&
        (e.suspendedLanes |= u & ~(c & ~t)));
  }
  function Sl(e, t, l) {
    ((e.pendingLanes |= t), (e.suspendedLanes &= ~t));
    var a = 31 - Ke(t);
    ((e.entangledLanes |= t),
      (e.entanglements[a] = e.entanglements[a] | 1073741824 | (l & 261930)));
  }
  function at2(e, t) {
    var l = (e.entangledLanes |= t);
    for (e = e.entanglements; l;) {
      var a = 31 - Ke(l),
        n3 = 1 << a;
      ((n3 & t) | (e[a] & t) && (e[a] |= t), (l &= ~n3));
    }
  }
  function Qa(e, t) {
    var l = t & -t;
    return (
      (l = (l & 42) !== 0 ? 1 : ka(l)),
      (l & (e.suspendedLanes | t)) !== 0 ? 0 : l
    );
  }
  function ka(e) {
    switch (e) {
      case 2:
        e = 1;
        break;
      case 8:
        e = 4;
        break;
      case 32:
        e = 16;
        break;
      case 256:
      case 512:
      case 1024:
      case 2048:
      case 4096:
      case 8192:
      case 16384:
      case 32768:
      case 65536:
      case 131072:
      case 262144:
      case 524288:
      case 1048576:
      case 2097152:
      case 4194304:
      case 8388608:
      case 16777216:
      case 33554432:
        e = 128;
        break;
      case 268435456:
        e = 134217728;
        break;
      default:
        e = 0;
    }
    return e;
  }
  function Za(e) {
    return (
      (e &= -e),
      2 < e ? (8 < e ? ((e & 134217727) !== 0 ? 32 : 268435456) : 8) : 2
    );
  }
  function ya() {
    var e = Q.p;
    return e !== 0 ? e : ((e = window.event), e === void 0 ? 32 : mh(e.type));
  }
  function zn(e, t) {
    var l = Q.p;
    try {
      return ((Q.p = e), t());
    } finally {
      Q.p = l;
    }
  }
  var il = Math.random().toString(36).slice(2),
    ct2 = "__reactFiber$" + il,
    et = "__reactProps$" + il,
    Ka = "__reactContainer$" + il,
    Xt = "__reactEvents$" + il,
    Ku = "__reactListeners$" + il,
    uu = "__reactHandles$" + il,
    Ju = "__reactResources$" + il,
    Wl = "__reactMarker$" + il;
  function iu(e) {
    (delete e[ct2], delete e[et], delete e[Xt], delete e[Ku], delete e[uu]);
  }
  function Ja(e) {
    var t = e[ct2];
    if (t) return t;
    for (var l = e.parentNode; l;) {
      if ((t = l[Ka] || l[ct2])) {
        if (
          ((l = t.alternate),
          t.child !== null || (l !== null && l.child !== null))
        )
          for (e = Wm(e); e !== null;) {
            if ((l = e[ct2])) return l;
            e = Wm(e);
          }
        return t;
      }
      ((e = l), (l = e.parentNode));
    }
    return null;
  }
  function Il(e) {
    if ((e = e[ct2] || e[Ka])) {
      var t = e.tag;
      if (
        t === 5 ||
        t === 6 ||
        t === 13 ||
        t === 31 ||
        t === 26 ||
        t === 27 ||
        t === 3
      )
        return e;
    }
    return null;
  }
  function Rn(e) {
    var t = e.tag;
    if (t === 5 || t === 26 || t === 27 || t === 6) return e.stateNode;
    throw Error(r(33));
  }
  function $a(e) {
    var t = e[Ju];
    return (
      t ||
        (t = e[Ju] =
          {
            hoistableStyles: /* @__PURE__ */ new Map(),
            hoistableScripts: /* @__PURE__ */ new Map(),
          }),
      t
    );
  }
  function st2(e) {
    e[Wl] = true;
  }
  var ga = /* @__PURE__ */ new Set(),
    On = {};
  function xl(e, t) {
    (Pl(e, t), Pl(e + "Capture", t));
  }
  function Pl(e, t) {
    for (On[e] = t, e = 0; e < t.length; e++) ga.add(t[e]);
  }
  var cu = RegExp(
      "^[:A-Z_a-z\\u00C0-\\u00D6\\u00D8-\\u00F6\\u00F8-\\u02FF\\u0370-\\u037D\\u037F-\\u1FFF\\u200C-\\u200D\\u2070-\\u218F\\u2C00-\\u2FEF\\u3001-\\uD7FF\\uF900-\\uFDCF\\uFDF0-\\uFFFD][:A-Z_a-z\\u00C0-\\u00D6\\u00D8-\\u00F6\\u00F8-\\u02FF\\u0370-\\u037D\\u037F-\\u1FFF\\u200C-\\u200D\\u2070-\\u218F\\u2C00-\\u2FEF\\u3001-\\uD7FF\\uF900-\\uFDCF\\uFDF0-\\uFFFD\\-.0-9\\u00B7\\u0300-\\u036F\\u203F-\\u2040]*$",
    ),
    su = {},
    Dn = {};
  function tc(e) {
    return wt2.call(Dn, e)
      ? true
      : wt2.call(su, e)
        ? false
        : cu.test(e)
          ? (Dn[e] = true)
          : ((su[e] = true), false);
  }
  function Ie(e, t, l) {
    if (tc(t))
      if (l === null) e.removeAttribute(t);
      else {
        switch (typeof l) {
          case "undefined":
          case "function":
          case "symbol":
            e.removeAttribute(t);
            return;
          case "boolean":
            var a = t.toLowerCase().slice(0, 5);
            if (a !== "data-" && a !== "aria-") {
              e.removeAttribute(t);
              return;
            }
        }
        e.setAttribute(t, "" + l);
      }
  }
  function ea(e, t, l) {
    if (l === null) e.removeAttribute(t);
    else {
      switch (typeof l) {
        case "undefined":
        case "function":
        case "symbol":
        case "boolean":
          e.removeAttribute(t);
          return;
      }
      e.setAttribute(t, "" + l);
    }
  }
  function Je(e, t, l, a) {
    if (a === null) e.removeAttribute(l);
    else {
      switch (typeof a) {
        case "undefined":
        case "function":
        case "symbol":
        case "boolean":
          e.removeAttribute(l);
          return;
      }
      e.setAttributeNS(t, l, "" + a);
    }
  }
  function Bt2(e) {
    switch (typeof e) {
      case "bigint":
      case "boolean":
      case "number":
      case "string":
      case "undefined":
        return e;
      case "object":
        return e;
      default:
        return "";
    }
  }
  function va(e) {
    var t = e.type;
    return (
      (e = e.nodeName) &&
      e.toLowerCase() === "input" &&
      (t === "checkbox" || t === "radio")
    );
  }
  function $u(e, t, l) {
    var a = Object.getOwnPropertyDescriptor(e.constructor.prototype, t);
    if (
      !e.hasOwnProperty(t) &&
      typeof a < "u" &&
      typeof a.get == "function" &&
      typeof a.set == "function"
    ) {
      var n3 = a.get,
        u = a.set;
      return (
        Object.defineProperty(e, t, {
          configurable: true,
          get: function () {
            return n3.call(this);
          },
          set: function (c) {
            ((l = "" + c), u.call(this, c));
          },
        }),
        Object.defineProperty(e, t, { enumerable: a.enumerable }),
        {
          getValue: function () {
            return l;
          },
          setValue: function (c) {
            l = "" + c;
          },
          stopTracking: function () {
            ((e._valueTracker = null), delete e[t]);
          },
        }
      );
    }
  }
  function ou(e) {
    if (!e._valueTracker) {
      var t = va(e) ? "checked" : "value";
      e._valueTracker = $u(e, t, "" + e[t]);
    }
  }
  function Vs(e) {
    if (!e) return false;
    var t = e._valueTracker;
    if (!t) return true;
    var l = t.getValue(),
      a = "";
    return (
      e && (a = va(e) ? (e.checked ? "true" : "false") : e.value),
      (e = a),
      e !== l ? (t.setValue(e), true) : false
    );
  }
  function ba(e) {
    if (
      ((e = e || (typeof document < "u" ? document : void 0)), typeof e > "u")
    )
      return null;
    try {
      return e.activeElement || e.body;
    } catch {
      return e.body;
    }
  }
  var Xs = /[\n"\\]/g;
  function ae(e) {
    return e.replace(Xs, function (t) {
      return "\\" + t.charCodeAt(0).toString(16) + " ";
    });
  }
  function Fu(e, t, l, a, n3, u, c, f) {
    ((e.name = ""),
      c != null &&
      typeof c != "function" &&
      typeof c != "symbol" &&
      typeof c != "boolean"
        ? (e.type = c)
        : e.removeAttribute("type"),
      t != null
        ? c === "number"
          ? ((t === 0 && e.value === "") || e.value != t) &&
            (e.value = "" + Bt2(t))
          : e.value !== "" + Bt2(t) && (e.value = "" + Bt2(t))
        : (c !== "submit" && c !== "reset") || e.removeAttribute("value"),
      t != null
        ? Et2(e, c, Bt2(t))
        : l != null
          ? Et2(e, c, Bt2(l))
          : a != null && e.removeAttribute("value"),
      n3 == null && u != null && (e.defaultChecked = !!u),
      n3 != null &&
        (e.checked = n3 && typeof n3 != "function" && typeof n3 != "symbol"),
      f != null &&
      typeof f != "function" &&
      typeof f != "symbol" &&
      typeof f != "boolean"
        ? (e.name = "" + Bt2(f))
        : e.removeAttribute("name"));
  }
  function ze(e, t, l, a, n3, u, c, f) {
    if (
      (u != null &&
        typeof u != "function" &&
        typeof u != "symbol" &&
        typeof u != "boolean" &&
        (e.type = u),
      t != null || l != null)
    ) {
      if (!((u !== "submit" && u !== "reset") || t != null)) {
        ou(e);
        return;
      }
      ((l = l != null ? "" + Bt2(l) : ""),
        (t = t != null ? "" + Bt2(t) : l),
        f || t === e.value || (e.value = t),
        (e.defaultValue = t));
    }
    ((a = a ?? n3),
      (a = typeof a != "function" && typeof a != "symbol" && !!a),
      (e.checked = f ? e.checked : !!a),
      (e.defaultChecked = !!a),
      c != null &&
        typeof c != "function" &&
        typeof c != "symbol" &&
        typeof c != "boolean" &&
        (e.name = c),
      ou(e));
  }
  function Et2(e, t, l) {
    (t === "number" && ba(e.ownerDocument) === e) ||
      e.defaultValue === "" + l ||
      (e.defaultValue = "" + l);
  }
  function At2(e, t, l, a) {
    if (((e = e.options), t)) {
      t = {};
      for (var n3 = 0; n3 < l.length; n3++) t["$" + l[n3]] = true;
      for (l = 0; l < e.length; l++)
        ((n3 = t.hasOwnProperty("$" + e[l].value)),
          e[l].selected !== n3 && (e[l].selected = n3),
          n3 && a && (e[l].defaultSelected = true));
    } else {
      for (l = "" + Bt2(l), t = null, n3 = 0; n3 < e.length; n3++) {
        if (e[n3].value === l) {
          ((e[n3].selected = true), a && (e[n3].defaultSelected = true));
          return;
        }
        t !== null || e[n3].disabled || (t = e[n3]);
      }
      t !== null && (t.selected = true);
    }
  }
  function Fa(e, t, l) {
    if (
      t != null &&
      ((t = "" + Bt2(t)), t !== e.value && (e.value = t), l == null)
    ) {
      e.defaultValue !== t && (e.defaultValue = t);
      return;
    }
    e.defaultValue = l != null ? "" + Bt2(l) : "";
  }
  function Wu(e, t, l, a) {
    if (t == null) {
      if (a != null) {
        if (l != null) throw Error(r(92));
        if (Z2(a)) {
          if (1 < a.length) throw Error(r(93));
          a = a[0];
        }
        l = a;
      }
      (l == null && (l = ""), (t = l));
    }
    ((l = Bt2(t)),
      (e.defaultValue = l),
      (a = e.textContent),
      a === l && a !== "" && a !== null && (e.value = a),
      ou(e));
  }
  function _l(e, t) {
    if (t) {
      var l = e.firstChild;
      if (l && l === e.lastChild && l.nodeType === 3) {
        l.nodeValue = t;
        return;
      }
    }
    e.textContent = t;
  }
  var St2 = new Set(
    "animationIterationCount aspectRatio borderImageOutset borderImageSlice borderImageWidth boxFlex boxFlexGroup boxOrdinalGroup columnCount columns flex flexGrow flexPositive flexShrink flexNegative flexOrder gridArea gridRow gridRowEnd gridRowSpan gridRowStart gridColumn gridColumnEnd gridColumnSpan gridColumnStart fontWeight lineClamp lineHeight opacity order orphans scale tabSize widows zIndex zoom fillOpacity floodOpacity stopOpacity strokeDasharray strokeDashoffset strokeMiterlimit strokeOpacity strokeWidth MozAnimationIterationCount MozBoxFlex MozBoxFlexGroup MozLineClamp msAnimationIterationCount msFlex msZoom msFlexGrow msFlexNegative msFlexOrder msFlexPositive msFlexShrink msGridColumn msGridColumnSpan msGridRow msGridRowSpan WebkitAnimationIterationCount WebkitBoxFlex WebKitBoxFlexGroup WebkitBoxOrdinalGroup WebkitColumnCount WebkitColumns WebkitFlex WebkitFlexGrow WebkitFlexPositive WebkitFlexShrink WebkitLineClamp".split(
      " ",
    ),
  );
  function cl(e, t, l) {
    var a = t.indexOf("--") === 0;
    l == null || typeof l == "boolean" || l === ""
      ? a
        ? e.setProperty(t, "")
        : t === "float"
          ? (e.cssFloat = "")
          : (e[t] = "")
      : a
        ? e.setProperty(t, l)
        : typeof l != "number" || l === 0 || St2.has(t)
          ? t === "float"
            ? (e.cssFloat = l)
            : (e[t] = ("" + l).trim())
          : (e[t] = l + "px");
  }
  function ot2(e, t, l) {
    if (t != null && typeof t != "object") throw Error(r(62));
    if (((e = e.style), l != null)) {
      for (var a in l)
        !l.hasOwnProperty(a) ||
          (t != null && t.hasOwnProperty(a)) ||
          (a.indexOf("--") === 0
            ? e.setProperty(a, "")
            : a === "float"
              ? (e.cssFloat = "")
              : (e[a] = ""));
      for (var n3 in t)
        ((a = t[n3]), t.hasOwnProperty(n3) && l[n3] !== a && cl(e, n3, a));
    } else for (var u in t) t.hasOwnProperty(u) && cl(e, u, t[u]);
  }
  function Cn(e) {
    if (e.indexOf("-") === -1) return false;
    switch (e) {
      case "annotation-xml":
      case "color-profile":
      case "font-face":
      case "font-face-src":
      case "font-face-uri":
      case "font-face-format":
      case "font-face-name":
      case "missing-glyph":
        return false;
      default:
        return true;
    }
  }
  var ql = /* @__PURE__ */ new Map([
      ["acceptCharset", "accept-charset"],
      ["htmlFor", "for"],
      ["httpEquiv", "http-equiv"],
      ["crossOrigin", "crossorigin"],
      ["accentHeight", "accent-height"],
      ["alignmentBaseline", "alignment-baseline"],
      ["arabicForm", "arabic-form"],
      ["baselineShift", "baseline-shift"],
      ["capHeight", "cap-height"],
      ["clipPath", "clip-path"],
      ["clipRule", "clip-rule"],
      ["colorInterpolation", "color-interpolation"],
      ["colorInterpolationFilters", "color-interpolation-filters"],
      ["colorProfile", "color-profile"],
      ["colorRendering", "color-rendering"],
      ["dominantBaseline", "dominant-baseline"],
      ["enableBackground", "enable-background"],
      ["fillOpacity", "fill-opacity"],
      ["fillRule", "fill-rule"],
      ["floodColor", "flood-color"],
      ["floodOpacity", "flood-opacity"],
      ["fontFamily", "font-family"],
      ["fontSize", "font-size"],
      ["fontSizeAdjust", "font-size-adjust"],
      ["fontStretch", "font-stretch"],
      ["fontStyle", "font-style"],
      ["fontVariant", "font-variant"],
      ["fontWeight", "font-weight"],
      ["glyphName", "glyph-name"],
      ["glyphOrientationHorizontal", "glyph-orientation-horizontal"],
      ["glyphOrientationVertical", "glyph-orientation-vertical"],
      ["horizAdvX", "horiz-adv-x"],
      ["horizOriginX", "horiz-origin-x"],
      ["imageRendering", "image-rendering"],
      ["letterSpacing", "letter-spacing"],
      ["lightingColor", "lighting-color"],
      ["markerEnd", "marker-end"],
      ["markerMid", "marker-mid"],
      ["markerStart", "marker-start"],
      ["overlinePosition", "overline-position"],
      ["overlineThickness", "overline-thickness"],
      ["paintOrder", "paint-order"],
      ["panose-1", "panose-1"],
      ["pointerEvents", "pointer-events"],
      ["renderingIntent", "rendering-intent"],
      ["shapeRendering", "shape-rendering"],
      ["stopColor", "stop-color"],
      ["stopOpacity", "stop-opacity"],
      ["strikethroughPosition", "strikethrough-position"],
      ["strikethroughThickness", "strikethrough-thickness"],
      ["strokeDasharray", "stroke-dasharray"],
      ["strokeDashoffset", "stroke-dashoffset"],
      ["strokeLinecap", "stroke-linecap"],
      ["strokeLinejoin", "stroke-linejoin"],
      ["strokeMiterlimit", "stroke-miterlimit"],
      ["strokeOpacity", "stroke-opacity"],
      ["strokeWidth", "stroke-width"],
      ["textAnchor", "text-anchor"],
      ["textDecoration", "text-decoration"],
      ["textRendering", "text-rendering"],
      ["transformOrigin", "transform-origin"],
      ["underlinePosition", "underline-position"],
      ["underlineThickness", "underline-thickness"],
      ["unicodeBidi", "unicode-bidi"],
      ["unicodeRange", "unicode-range"],
      ["unitsPerEm", "units-per-em"],
      ["vAlphabetic", "v-alphabetic"],
      ["vHanging", "v-hanging"],
      ["vIdeographic", "v-ideographic"],
      ["vMathematical", "v-mathematical"],
      ["vectorEffect", "vector-effect"],
      ["vertAdvY", "vert-adv-y"],
      ["vertOriginX", "vert-origin-x"],
      ["vertOriginY", "vert-origin-y"],
      ["wordSpacing", "word-spacing"],
      ["writingMode", "writing-mode"],
      ["xmlnsXlink", "xmlns:xlink"],
      ["xHeight", "x-height"],
    ]),
    wl =
      /^[\u0000-\u001F ]*j[\r\n\t]*a[\r\n\t]*v[\r\n\t]*a[\r\n\t]*s[\r\n\t]*c[\r\n\t]*r[\r\n\t]*i[\r\n\t]*p[\r\n\t]*t[\r\n\t]*:/i;
  function Jt(e) {
    return wl.test("" + e)
      ? "javascript:throw new Error('React has blocked a javascript: URL as a security precaution.')"
      : e;
  }
  function Nt2() {}
  var $t2 = null;
  function Gl(e) {
    return (
      (e = e.target || e.srcElement || window),
      e.correspondingUseElement && (e = e.correspondingUseElement),
      e.nodeType === 3 ? e.parentNode : e
    );
  }
  var sl = null,
    ta = null;
  function lc(e) {
    var t = Il(e);
    if (t && (e = t.stateNode)) {
      var l = e[et] || null;
      e: switch (((e = t.stateNode), t.type)) {
        case "input":
          if (
            (Fu(
              e,
              l.value,
              l.defaultValue,
              l.defaultValue,
              l.checked,
              l.defaultChecked,
              l.type,
              l.name,
            ),
            (t = l.name),
            l.type === "radio" && t != null)
          ) {
            for (l = e; l.parentNode;) l = l.parentNode;
            for (
              l = l.querySelectorAll(
                'input[name="' + ae("" + t) + '"][type="radio"]',
              ),
                t = 0;
              t < l.length;
              t++
            ) {
              var a = l[t];
              if (a !== e && a.form === e.form) {
                var n3 = a[et] || null;
                if (!n3) throw Error(r(90));
                Fu(
                  a,
                  n3.value,
                  n3.defaultValue,
                  n3.defaultValue,
                  n3.checked,
                  n3.defaultChecked,
                  n3.type,
                  n3.name,
                );
              }
            }
            for (t = 0; t < l.length; t++)
              ((a = l[t]), a.form === e.form && Vs(a));
          }
          break e;
        case "textarea":
          Fa(e, l.value, l.defaultValue);
          break e;
        case "select":
          ((t = l.value), t != null && At2(e, !!l.multiple, t, false));
      }
    }
  }
  var fu = false;
  function ac(e, t, l) {
    if (fu) return e(t, l);
    fu = true;
    try {
      var a = e(t);
      return a;
    } finally {
      if (
        ((fu = false),
        (sl !== null || ta !== null) &&
          (ls(), sl && ((t = sl), (e = ta), (ta = sl = null), lc(t), e)))
      )
        for (t = 0; t < e.length; t++) lc(e[t]);
    }
  }
  function pa(e, t) {
    var l = e.stateNode;
    if (l === null) return null;
    var a = l[et] || null;
    if (a === null) return null;
    l = a[t];
    e: switch (t) {
      case "onClick":
      case "onClickCapture":
      case "onDoubleClick":
      case "onDoubleClickCapture":
      case "onMouseDown":
      case "onMouseDownCapture":
      case "onMouseMove":
      case "onMouseMoveCapture":
      case "onMouseUp":
      case "onMouseUpCapture":
      case "onMouseEnter":
        ((a = !a.disabled) ||
          ((e = e.type),
          (a = !(
            e === "button" ||
            e === "input" ||
            e === "select" ||
            e === "textarea"
          ))),
          (e = !a));
        break e;
      default:
        e = false;
    }
    if (e) return null;
    if (l && typeof l != "function") throw Error(r(231, t, typeof l));
    return l;
  }
  var ft2 = !(
      typeof window > "u" ||
      typeof window.document > "u" ||
      typeof window.document.createElement > "u"
    ),
    ru = false;
  if (ft2)
    try {
      var Qt = {};
      (Object.defineProperty(Qt, "passive", {
        get: function () {
          ru = true;
        },
      }),
        window.addEventListener("test", Qt, Qt),
        window.removeEventListener("test", Qt, Qt));
    } catch {
      ru = false;
    }
  var Yl = null,
    Iu = null,
    Sa = null;
  function Un() {
    if (Sa) return Sa;
    var e,
      t = Iu,
      l = t.length,
      a,
      n3 = "value" in Yl ? Yl.value : Yl.textContent,
      u = n3.length;
    for (e = 0; e < l && t[e] === n3[e]; e++);
    var c = l - e;
    for (a = 1; a <= c && t[l - a] === n3[u - a]; a++);
    return (Sa = n3.slice(e, 1 < a ? 1 - a : void 0));
  }
  function Vl(e) {
    var t = e.keyCode;
    return (
      "charCode" in e
        ? ((e = e.charCode), e === 0 && t === 13 && (e = 13))
        : (e = t),
      e === 10 && (e = 13),
      32 <= e || e === 13 ? e : 0
    );
  }
  function Ht2() {
    return true;
  }
  function du() {
    return false;
  }
  function rt2(e) {
    function t(l, a, n3, u, c) {
      ((this._reactName = l),
        (this._targetInst = n3),
        (this.type = a),
        (this.nativeEvent = u),
        (this.target = c),
        (this.currentTarget = null));
      for (var f in e)
        e.hasOwnProperty(f) && ((l = e[f]), (this[f] = l ? l(u) : u[f]));
      return (
        (this.isDefaultPrevented = (
          u.defaultPrevented != null
            ? u.defaultPrevented
            : u.returnValue === false
        )
          ? Ht2
          : du),
        (this.isPropagationStopped = du),
        this
      );
    }
    return (
      z(t.prototype, {
        preventDefault: function () {
          this.defaultPrevented = true;
          var l = this.nativeEvent;
          l &&
            (l.preventDefault
              ? l.preventDefault()
              : typeof l.returnValue != "unknown" && (l.returnValue = false),
            (this.isDefaultPrevented = Ht2));
        },
        stopPropagation: function () {
          var l = this.nativeEvent;
          l &&
            (l.stopPropagation
              ? l.stopPropagation()
              : typeof l.cancelBubble != "unknown" && (l.cancelBubble = true),
            (this.isPropagationStopped = Ht2));
        },
        persist: function () {},
        isPersistent: Ht2,
      }),
      t
    );
  }
  var la = {
      eventPhase: 0,
      bubbles: 0,
      cancelable: 0,
      timeStamp: function (e) {
        return e.timeStamp || Date.now();
      },
      defaultPrevented: 0,
      isTrusted: 0,
    },
    xa = rt2(la),
    ol = z({}, la, { view: 0, detail: 0 }),
    fl = rt2(ol),
    Pu,
    zt2,
    El,
    Ft = z({}, ol, {
      screenX: 0,
      screenY: 0,
      clientX: 0,
      clientY: 0,
      pageX: 0,
      pageY: 0,
      ctrlKey: 0,
      shiftKey: 0,
      altKey: 0,
      metaKey: 0,
      getModifierState: Ln,
      button: 0,
      buttons: 0,
      relatedTarget: function (e) {
        return e.relatedTarget === void 0
          ? e.fromElement === e.srcElement
            ? e.toElement
            : e.fromElement
          : e.relatedTarget;
      },
      movementX: function (e) {
        return "movementX" in e
          ? e.movementX
          : (e !== El &&
              (El && e.type === "mousemove"
                ? ((Pu = e.screenX - El.screenX),
                  (zt2 = e.screenY - El.screenY))
                : (zt2 = Pu = 0),
              (El = e)),
            Pu);
      },
      movementY: function (e) {
        return "movementY" in e ? e.movementY : zt2;
      },
    }),
    nc = rt2(Ft),
    Mt2 = z({}, Ft, { dataTransfer: 0 }),
    uc = rt2(Mt2),
    Qs = z({}, ol, { relatedTarget: 0 }),
    mu = rt2(Qs),
    ks = z({}, la, { animationName: 0, elapsedTime: 0, pseudoElement: 0 }),
    ic = rt2(ks),
    ei = z({}, la, {
      clipboardData: function (e) {
        return "clipboardData" in e ? e.clipboardData : window.clipboardData;
      },
    }),
    cc = rt2(ei),
    _a = z({}, la, { data: 0 }),
    Wa = rt2(_a),
    sc = {
      Esc: "Escape",
      Spacebar: " ",
      Left: "ArrowLeft",
      Up: "ArrowUp",
      Right: "ArrowRight",
      Down: "ArrowDown",
      Del: "Delete",
      Win: "OS",
      Menu: "ContextMenu",
      Apps: "ContextMenu",
      Scroll: "ScrollLock",
      MozPrintableKey: "Unidentified",
    },
    ti = {
      8: "Backspace",
      9: "Tab",
      12: "Clear",
      13: "Enter",
      16: "Shift",
      17: "Control",
      18: "Alt",
      19: "Pause",
      20: "CapsLock",
      27: "Escape",
      32: " ",
      33: "PageUp",
      34: "PageDown",
      35: "End",
      36: "Home",
      37: "ArrowLeft",
      38: "ArrowUp",
      39: "ArrowRight",
      40: "ArrowDown",
      45: "Insert",
      46: "Delete",
      112: "F1",
      113: "F2",
      114: "F3",
      115: "F4",
      116: "F5",
      117: "F6",
      118: "F7",
      119: "F8",
      120: "F9",
      121: "F10",
      122: "F11",
      123: "F12",
      144: "NumLock",
      145: "ScrollLock",
      224: "Meta",
    },
    oc = {
      Alt: "altKey",
      Control: "ctrlKey",
      Meta: "metaKey",
      Shift: "shiftKey",
    };
  function fc(e) {
    var t = this.nativeEvent;
    return t.getModifierState
      ? t.getModifierState(e)
      : (e = oc[e])
        ? !!t[e]
        : false;
  }
  function Ln() {
    return fc;
  }
  var li = z({}, ol, {
      key: function (e) {
        if (e.key) {
          var t = sc[e.key] || e.key;
          if (t !== "Unidentified") return t;
        }
        return e.type === "keypress"
          ? ((e = Vl(e)), e === 13 ? "Enter" : String.fromCharCode(e))
          : e.type === "keydown" || e.type === "keyup"
            ? ti[e.keyCode] || "Unidentified"
            : "";
      },
      code: 0,
      location: 0,
      ctrlKey: 0,
      shiftKey: 0,
      altKey: 0,
      metaKey: 0,
      repeat: 0,
      locale: 0,
      getModifierState: Ln,
      charCode: function (e) {
        return e.type === "keypress" ? Vl(e) : 0;
      },
      keyCode: function (e) {
        return e.type === "keydown" || e.type === "keyup" ? e.keyCode : 0;
      },
      which: function (e) {
        return e.type === "keypress"
          ? Vl(e)
          : e.type === "keydown" || e.type === "keyup"
            ? e.keyCode
            : 0;
      },
    }),
    Zs = rt2(li),
    Ks = z({}, Ft, {
      pointerId: 0,
      width: 0,
      height: 0,
      pressure: 0,
      tangentialPressure: 0,
      tiltX: 0,
      tiltY: 0,
      twist: 0,
      pointerType: 0,
      isPrimary: 0,
    }),
    rc = rt2(Ks),
    Js = z({}, ol, {
      touches: 0,
      targetTouches: 0,
      changedTouches: 0,
      altKey: 0,
      metaKey: 0,
      ctrlKey: 0,
      shiftKey: 0,
      getModifierState: Ln,
    }),
    dc = rt2(Js),
    $s = z({}, la, { propertyName: 0, elapsedTime: 0, pseudoElement: 0 }),
    mc = rt2($s),
    hc = z({}, Ft, {
      deltaX: function (e) {
        return "deltaX" in e
          ? e.deltaX
          : "wheelDeltaX" in e
            ? -e.wheelDeltaX
            : 0;
      },
      deltaY: function (e) {
        return "deltaY" in e
          ? e.deltaY
          : "wheelDeltaY" in e
            ? -e.wheelDeltaY
            : "wheelDelta" in e
              ? -e.wheelDelta
              : 0;
      },
      deltaZ: 0,
      deltaMode: 0,
    }),
    yc = rt2(hc),
    Bn = z({}, la, { newState: 0, oldState: 0 }),
    ai = rt2(Bn),
    gc = [9, 13, 27, 32],
    Hn = ft2 && "CompositionEvent" in window,
    qn = null;
  ft2 && "documentMode" in document && (qn = document.documentMode);
  var hu = ft2 && "TextEvent" in window && !qn,
    Gn = ft2 && (!Hn || (qn && 8 < qn && 11 >= qn)),
    vc = " ",
    ni = false;
  function bc(e, t) {
    switch (e) {
      case "keyup":
        return gc.indexOf(t.keyCode) !== -1;
      case "keydown":
        return t.keyCode !== 229;
      case "keypress":
      case "mousedown":
      case "focusout":
        return true;
      default:
        return false;
    }
  }
  function ui(e) {
    return (
      (e = e.detail),
      typeof e == "object" && "data" in e ? e.data : null
    );
  }
  var Ia = false;
  function Fs(e, t) {
    switch (e) {
      case "compositionend":
        return ui(t);
      case "keypress":
        return t.which !== 32 ? null : ((ni = true), vc);
      case "textInput":
        return ((e = t.data), e === vc && ni ? null : e);
      default:
        return null;
    }
  }
  function Ws(e, t) {
    if (Ia)
      return e === "compositionend" || (!Hn && bc(e, t))
        ? ((e = Un()), (Sa = Iu = Yl = null), (Ia = false), e)
        : null;
    switch (e) {
      case "paste":
        return null;
      case "keypress":
        if (!(t.ctrlKey || t.altKey || t.metaKey) || (t.ctrlKey && t.altKey)) {
          if (t.char && 1 < t.char.length) return t.char;
          if (t.which) return String.fromCharCode(t.which);
        }
        return null;
      case "compositionend":
        return Gn && t.locale !== "ko" ? null : t.data;
      default:
        return null;
    }
  }
  var Is = {
    color: true,
    date: true,
    datetime: true,
    "datetime-local": true,
    email: true,
    month: true,
    number: true,
    password: true,
    range: true,
    search: true,
    tel: true,
    text: true,
    time: true,
    url: true,
    week: true,
  };
  function yu(e) {
    var t = e && e.nodeName && e.nodeName.toLowerCase();
    return t === "input" ? !!Is[e.type] : t === "textarea";
  }
  function pc(e, t, l, a) {
    (sl ? (ta ? ta.push(a) : (ta = [a])) : (sl = a),
      (t = os(t, "onChange")),
      0 < t.length &&
        ((l = new xa("onChange", "change", null, l, a)),
        e.push({ event: l, listeners: t })));
  }
  var Yn = null,
    Vn = null;
  function Pa(e) {
    Bm(e, 0);
  }
  function en(e) {
    var t = Rn(e);
    if (Vs(t)) return e;
  }
  function gu(e, t) {
    if (e === "change") return t;
  }
  var wa = false;
  if (ft2) {
    var Ea;
    if (ft2) {
      var Xl = "oninput" in document;
      if (!Xl) {
        var ii = document.createElement("div");
        (ii.setAttribute("oninput", "return;"),
          (Xl = typeof ii.oninput == "function"));
      }
      Ea = Xl;
    } else Ea = false;
    wa = Ea && (!document.documentMode || 9 < document.documentMode);
  }
  function ci() {
    Yn && (Yn.detachEvent("onpropertychange", si), (Vn = Yn = null));
  }
  function si(e) {
    if (e.propertyName === "value" && en(Vn)) {
      var t = [];
      (pc(t, Vn, e, Gl(e)), ac(Pa, t));
    }
  }
  function Sc(e, t, l) {
    e === "focusin"
      ? (ci(), (Yn = t), (Vn = l), Yn.attachEvent("onpropertychange", si))
      : e === "focusout" && ci();
  }
  function Ps(e) {
    if (e === "selectionchange" || e === "keyup" || e === "keydown")
      return en(Vn);
  }
  function eo(e, t) {
    if (e === "click") return en(t);
  }
  function to(e, t) {
    if (e === "input" || e === "change") return en(t);
  }
  function lo(e, t) {
    return (e === t && (e !== 0 || 1 / e === 1 / t)) || (e !== e && t !== t);
  }
  var kt2 = typeof Object.is == "function" ? Object.is : lo;
  function Ql(e, t) {
    if (kt2(e, t)) return true;
    if (
      typeof e != "object" ||
      e === null ||
      typeof t != "object" ||
      t === null
    )
      return false;
    var l = Object.keys(e),
      a = Object.keys(t);
    if (l.length !== a.length) return false;
    for (a = 0; a < l.length; a++) {
      var n3 = l[a];
      if (!wt2.call(t, n3) || !kt2(e[n3], t[n3])) return false;
    }
    return true;
  }
  function Xn(e) {
    for (; e && e.firstChild;) e = e.firstChild;
    return e;
  }
  function oi(e, t) {
    var l = Xn(e);
    e = 0;
    for (var a; l;) {
      if (l.nodeType === 3) {
        if (((a = e + l.textContent.length), e <= t && a >= t))
          return { node: l, offset: t - e };
        e = a;
      }
      e: {
        for (; l;) {
          if (l.nextSibling) {
            l = l.nextSibling;
            break e;
          }
          l = l.parentNode;
        }
        l = void 0;
      }
      l = Xn(l);
    }
  }
  function xc(e, t) {
    return e && t
      ? e === t
        ? true
        : e && e.nodeType === 3
          ? false
          : t && t.nodeType === 3
            ? xc(e, t.parentNode)
            : "contains" in e
              ? e.contains(t)
              : e.compareDocumentPosition
                ? !!(e.compareDocumentPosition(t) & 16)
                : false
      : false;
  }
  function fi(e) {
    e =
      e != null &&
      e.ownerDocument != null &&
      e.ownerDocument.defaultView != null
        ? e.ownerDocument.defaultView
        : window;
    for (var t = ba(e.document); t instanceof e.HTMLIFrameElement;) {
      try {
        var l = typeof t.contentWindow.location.href == "string";
      } catch {
        l = false;
      }
      if (l) e = t.contentWindow;
      else break;
      t = ba(e.document);
    }
    return t;
  }
  function tn(e) {
    var t = e && e.nodeName && e.nodeName.toLowerCase();
    return (
      t &&
      ((t === "input" &&
        (e.type === "text" ||
          e.type === "search" ||
          e.type === "tel" ||
          e.type === "url" ||
          e.type === "password")) ||
        t === "textarea" ||
        e.contentEditable === "true")
    );
  }
  var m = ft2 && "documentMode" in document && 11 >= document.documentMode,
    v = null,
    x = null,
    L = null,
    E2 = false;
  function H(e, t, l) {
    var a =
      l.window === l ? l.document : l.nodeType === 9 ? l : l.ownerDocument;
    E2 ||
      v == null ||
      v !== ba(a) ||
      ((a = v),
      "selectionStart" in a && tn(a)
        ? (a = { start: a.selectionStart, end: a.selectionEnd })
        : ((a = (
            (a.ownerDocument && a.ownerDocument.defaultView) ||
            window
          ).getSelection()),
          (a = {
            anchorNode: a.anchorNode,
            anchorOffset: a.anchorOffset,
            focusNode: a.focusNode,
            focusOffset: a.focusOffset,
          })),
      (L && Ql(L, a)) ||
        ((L = a),
        (a = os(x, "onSelect")),
        0 < a.length &&
          ((t = new xa("onSelect", "select", null, t, l)),
          e.push({ event: t, listeners: a }),
          (t.target = v))));
  }
  function K2(e, t) {
    var l = {};
    return (
      (l[e.toLowerCase()] = t.toLowerCase()),
      (l["Webkit" + e] = "webkit" + t),
      (l["Moz" + e] = "moz" + t),
      l
    );
  }
  var ce = {
      animationend: K2("Animation", "AnimationEnd"),
      animationiteration: K2("Animation", "AnimationIteration"),
      animationstart: K2("Animation", "AnimationStart"),
      transitionrun: K2("Transition", "TransitionRun"),
      transitionstart: K2("Transition", "TransitionStart"),
      transitioncancel: K2("Transition", "TransitionCancel"),
      transitionend: K2("Transition", "TransitionEnd"),
    },
    Qe = {},
    aa = {};
  ft2 &&
    ((aa = document.createElement("div").style),
    "AnimationEvent" in window ||
      (delete ce.animationend.animation,
      delete ce.animationiteration.animation,
      delete ce.animationstart.animation),
    "TransitionEvent" in window || delete ce.transitionend.transition);
  function rl(e) {
    if (Qe[e]) return Qe[e];
    if (!ce[e]) return e;
    var t = ce[e],
      l;
    for (l in t) if (t.hasOwnProperty(l) && l in aa) return (Qe[e] = t[l]);
    return e;
  }
  var Te = rl("animationend"),
    dt2 = rl("animationiteration"),
    Rt2 = rl("animationstart"),
    Ot2 = rl("transitionrun"),
    Wt2 = rl("transitionstart"),
    ln = rl("transitioncancel"),
    Al = rl("transitionend"),
    ri = /* @__PURE__ */ new Map(),
    vu =
      "abort auxClick beforeToggle cancel canPlay canPlayThrough click close contextMenu copy cut drag dragEnd dragEnter dragExit dragLeave dragOver dragStart drop durationChange emptied encrypted ended error gotPointerCapture input invalid keyDown keyPress keyUp load loadedData loadedMetadata loadStart lostPointerCapture mouseDown mouseMove mouseOut mouseOver mouseUp paste pause play playing pointerCancel pointerDown pointerMove pointerOut pointerOver pointerUp progress rateChange reset resize seeked seeking stalled submit suspend timeUpdate touchCancel touchEnd touchStart volumeChange scroll toggle touchMove waiting wheel".split(
        " ",
      );
  vu.push("scrollEnd");
  function kl(e, t) {
    (ri.set(e, t), xl(t, [e]));
  }
  var _c =
      typeof reportError == "function"
        ? reportError
        : function (e) {
            if (
              typeof window == "object" &&
              typeof window.ErrorEvent == "function"
            ) {
              var t = new window.ErrorEvent("error", {
                bubbles: true,
                cancelable: true,
                message:
                  typeof e == "object" &&
                  e !== null &&
                  typeof e.message == "string"
                    ? String(e.message)
                    : String(e),
                error: e,
              });
              if (!window.dispatchEvent(t)) return;
            } else if (
              typeof process == "object" &&
              typeof process.emit == "function"
            ) {
              process.emit("uncaughtException", e);
              return;
            }
          },
    Nl = [],
    bu = 0,
    ao = 0;
  function wc() {
    for (var e = bu, t = (ao = bu = 0); t < e;) {
      var l = Nl[t];
      Nl[t++] = null;
      var a = Nl[t];
      Nl[t++] = null;
      var n3 = Nl[t];
      Nl[t++] = null;
      var u = Nl[t];
      if (((Nl[t++] = null), a !== null && n3 !== null)) {
        var c = a.pending;
        (c === null ? (n3.next = n3) : ((n3.next = c.next), (c.next = n3)),
          (a.pending = n3));
      }
      u !== 0 && br(l, n3, u);
    }
  }
  function Ec(e, t, l, a) {
    ((Nl[bu++] = e),
      (Nl[bu++] = t),
      (Nl[bu++] = l),
      (Nl[bu++] = a),
      (ao |= a),
      (e.lanes |= a),
      (e = e.alternate),
      e !== null && (e.lanes |= a));
  }
  function no(e, t, l, a) {
    return (Ec(e, t, l, a), Ac(e));
  }
  function Qn(e, t) {
    return (Ec(e, null, null, t), Ac(e));
  }
  function br(e, t, l) {
    e.lanes |= l;
    var a = e.alternate;
    a !== null && (a.lanes |= l);
    for (var n3 = false, u = e.return; u !== null;)
      ((u.childLanes |= l),
        (a = u.alternate),
        a !== null && (a.childLanes |= l),
        u.tag === 22 &&
          ((e = u.stateNode), e === null || e._visibility & 1 || (n3 = true)),
        (e = u),
        (u = u.return));
    return e.tag === 3
      ? ((u = e.stateNode),
        n3 &&
          t !== null &&
          ((n3 = 31 - Ke(l)),
          (e = u.hiddenUpdates),
          (a = e[n3]),
          a === null ? (e[n3] = [t]) : a.push(t),
          (t.lane = l | 536870912)),
        u)
      : null;
  }
  function Ac(e) {
    if (50 < Di) throw ((Di = 0), (yf = null), Error(r(185)));
    for (var t = e.return; t !== null;) ((e = t), (t = e.return));
    return e.tag === 3 ? e.stateNode : null;
  }
  var pu = {};
  function T0(e, t, l, a) {
    ((this.tag = e),
      (this.key = l),
      (this.sibling =
        this.child =
        this.return =
        this.stateNode =
        this.type =
        this.elementType =
          null),
      (this.index = 0),
      (this.refCleanup = this.ref = null),
      (this.pendingProps = t),
      (this.dependencies =
        this.memoizedState =
        this.updateQueue =
        this.memoizedProps =
          null),
      (this.mode = a),
      (this.subtreeFlags = this.flags = 0),
      (this.deletions = null),
      (this.childLanes = this.lanes = 0),
      (this.alternate = null));
  }
  function dl(e, t, l, a) {
    return new T0(e, t, l, a);
  }
  function uo(e) {
    return ((e = e.prototype), !(!e || !e.isReactComponent));
  }
  function Aa(e, t) {
    var l = e.alternate;
    return (
      l === null
        ? ((l = dl(e.tag, t, e.key, e.mode)),
          (l.elementType = e.elementType),
          (l.type = e.type),
          (l.stateNode = e.stateNode),
          (l.alternate = e),
          (e.alternate = l))
        : ((l.pendingProps = t),
          (l.type = e.type),
          (l.flags = 0),
          (l.subtreeFlags = 0),
          (l.deletions = null)),
      (l.flags = e.flags & 65011712),
      (l.childLanes = e.childLanes),
      (l.lanes = e.lanes),
      (l.child = e.child),
      (l.memoizedProps = e.memoizedProps),
      (l.memoizedState = e.memoizedState),
      (l.updateQueue = e.updateQueue),
      (t = e.dependencies),
      (l.dependencies =
        t === null ? null : { lanes: t.lanes, firstContext: t.firstContext }),
      (l.sibling = e.sibling),
      (l.index = e.index),
      (l.ref = e.ref),
      (l.refCleanup = e.refCleanup),
      l
    );
  }
  function pr(e, t) {
    e.flags &= 65011714;
    var l = e.alternate;
    return (
      l === null
        ? ((e.childLanes = 0),
          (e.lanes = t),
          (e.child = null),
          (e.subtreeFlags = 0),
          (e.memoizedProps = null),
          (e.memoizedState = null),
          (e.updateQueue = null),
          (e.dependencies = null),
          (e.stateNode = null))
        : ((e.childLanes = l.childLanes),
          (e.lanes = l.lanes),
          (e.child = l.child),
          (e.subtreeFlags = 0),
          (e.deletions = null),
          (e.memoizedProps = l.memoizedProps),
          (e.memoizedState = l.memoizedState),
          (e.updateQueue = l.updateQueue),
          (e.type = l.type),
          (t = l.dependencies),
          (e.dependencies =
            t === null
              ? null
              : { lanes: t.lanes, firstContext: t.firstContext })),
      e
    );
  }
  function Nc(e, t, l, a, n3, u) {
    var c = 0;
    if (((a = e), typeof e == "function")) uo(e) && (c = 1);
    else if (typeof e == "string")
      c = D1(e, l, ge.current)
        ? 26
        : e === "html" || e === "head" || e === "body"
          ? 27
          : 5;
    else
      e: switch (e) {
        case Fe:
          return (
            (e = dl(31, l, t, n3)),
            (e.elementType = Fe),
            (e.lanes = u),
            e
          );
        case W:
          return kn(l.children, n3, u, t);
        case D:
          ((c = 8), (n3 |= 24));
          break;
        case Ae:
          return (
            (e = dl(12, l, t, n3 | 2)),
            (e.elementType = Ae),
            (e.lanes = u),
            e
          );
        case ie:
          return (
            (e = dl(13, l, t, n3)),
            (e.elementType = ie),
            (e.lanes = u),
            e
          );
        case P:
          return (
            (e = dl(19, l, t, n3)),
            (e.elementType = P),
            (e.lanes = u),
            e
          );
        default:
          if (typeof e == "object" && e !== null)
            switch (e.$$typeof) {
              case $:
                c = 10;
                break e;
              case ue:
                c = 9;
                break e;
              case I2:
                c = 11;
                break e;
              case fe:
                c = 14;
                break e;
              case he:
                ((c = 16), (a = null));
                break e;
            }
          ((c = 29),
            (l = Error(r(130, e === null ? "null" : typeof e, ""))),
            (a = null));
      }
    return (
      (t = dl(c, l, t, n3)),
      (t.elementType = e),
      (t.type = a),
      (t.lanes = u),
      t
    );
  }
  function kn(e, t, l, a) {
    return ((e = dl(7, e, a, t)), (e.lanes = l), e);
  }
  function io(e, t, l) {
    return ((e = dl(6, e, null, t)), (e.lanes = l), e);
  }
  function Sr(e) {
    var t = dl(18, null, null, 0);
    return ((t.stateNode = e), t);
  }
  function co(e, t, l) {
    return (
      (t = dl(4, e.children !== null ? e.children : [], e.key, t)),
      (t.lanes = l),
      (t.stateNode = {
        containerInfo: e.containerInfo,
        pendingChildren: null,
        implementation: e.implementation,
      }),
      t
    );
  }
  var xr = /* @__PURE__ */ new WeakMap();
  function Ml(e, t) {
    if (typeof e == "object" && e !== null) {
      var l = xr.get(e);
      return l !== void 0
        ? l
        : ((t = { value: e, source: t, stack: nl(t) }), xr.set(e, t), t);
    }
    return { value: e, source: t, stack: nl(t) };
  }
  var Su = [],
    xu = 0,
    Mc = null,
    di = 0,
    Tl = [],
    jl = 0,
    an = null,
    na = 1,
    ua = "";
  function Na(e, t) {
    ((Su[xu++] = di), (Su[xu++] = Mc), (Mc = e), (di = t));
  }
  function _r(e, t, l) {
    ((Tl[jl++] = na), (Tl[jl++] = ua), (Tl[jl++] = an), (an = e));
    var a = na;
    e = ua;
    var n3 = 32 - Ke(a) - 1;
    ((a &= ~(1 << n3)), (l += 1));
    var u = 32 - Ke(t) + n3;
    if (30 < u) {
      var c = n3 - (n3 % 5);
      ((u = (a & ((1 << c) - 1)).toString(32)),
        (a >>= c),
        (n3 -= c),
        (na = (1 << (32 - Ke(t) + n3)) | (l << n3) | a),
        (ua = u + e));
    } else ((na = (1 << u) | (l << n3) | a), (ua = e));
  }
  function so(e) {
    e.return !== null && (Na(e, 1), _r(e, 1, 0));
  }
  function oo(e) {
    for (; e === Mc;)
      ((Mc = Su[--xu]), (Su[xu] = null), (di = Su[--xu]), (Su[xu] = null));
    for (; e === an;)
      ((an = Tl[--jl]),
        (Tl[jl] = null),
        (ua = Tl[--jl]),
        (Tl[jl] = null),
        (na = Tl[--jl]),
        (Tl[jl] = null));
  }
  function wr(e, t) {
    ((Tl[jl++] = na),
      (Tl[jl++] = ua),
      (Tl[jl++] = an),
      (na = t.id),
      (ua = t.overflow),
      (an = e));
  }
  var Dt2 = null,
    ke = null,
    Ee = false,
    nn = null,
    zl = false,
    fo = Error(r(519));
  function un(e) {
    var t = Error(
      r(
        418,
        1 < arguments.length && arguments[1] !== void 0 && arguments[1]
          ? "text"
          : "HTML",
        "",
      ),
    );
    throw (mi(Ml(t, e)), fo);
  }
  function Er(e) {
    var t = e.stateNode,
      l = e.type,
      a = e.memoizedProps;
    switch (((t[ct2] = e), (t[et] = a), l)) {
      case "dialog":
        (pe("cancel", t), pe("close", t));
        break;
      case "iframe":
      case "object":
      case "embed":
        pe("load", t);
        break;
      case "video":
      case "audio":
        for (l = 0; l < Ui.length; l++) pe(Ui[l], t);
        break;
      case "source":
        pe("error", t);
        break;
      case "img":
      case "image":
      case "link":
        (pe("error", t), pe("load", t));
        break;
      case "details":
        pe("toggle", t);
        break;
      case "input":
        (pe("invalid", t),
          ze(
            t,
            a.value,
            a.defaultValue,
            a.checked,
            a.defaultChecked,
            a.type,
            a.name,
            true,
          ));
        break;
      case "select":
        pe("invalid", t);
        break;
      case "textarea":
        (pe("invalid", t), Wu(t, a.value, a.defaultValue, a.children));
    }
    ((l = a.children),
      (typeof l != "string" && typeof l != "number" && typeof l != "bigint") ||
      t.textContent === "" + l ||
      a.suppressHydrationWarning === true ||
      Ym(t.textContent, l)
        ? (a.popover != null && (pe("beforetoggle", t), pe("toggle", t)),
          a.onScroll != null && pe("scroll", t),
          a.onScrollEnd != null && pe("scrollend", t),
          a.onClick != null && (t.onclick = Nt2),
          (t = true))
        : (t = false),
      t || un(e, true));
  }
  function Ar(e) {
    for (Dt2 = e.return; Dt2;)
      switch (Dt2.tag) {
        case 5:
        case 31:
        case 13:
          zl = false;
          return;
        case 27:
        case 3:
          zl = true;
          return;
        default:
          Dt2 = Dt2.return;
      }
  }
  function _u(e) {
    if (e !== Dt2) return false;
    if (!Ee) return (Ar(e), (Ee = true), false);
    var t = e.tag,
      l;
    if (
      ((l = t !== 3 && t !== 27) &&
        ((l = t === 5) &&
          ((l = e.type),
          (l =
            !(l !== "form" && l !== "button") || zf(e.type, e.memoizedProps))),
        (l = !l)),
      l && ke && un(e),
      Ar(e),
      t === 13)
    ) {
      if (((e = e.memoizedState), (e = e !== null ? e.dehydrated : null), !e))
        throw Error(r(317));
      ke = Fm(e);
    } else if (t === 31) {
      if (((e = e.memoizedState), (e = e !== null ? e.dehydrated : null), !e))
        throw Error(r(317));
      ke = Fm(e);
    } else
      t === 27
        ? ((t = ke), Sn(e.type) ? ((e = Uf), (Uf = null), (ke = e)) : (ke = t))
        : (ke = Dt2 ? Ol(e.stateNode.nextSibling) : null);
    return true;
  }
  function Zn() {
    ((ke = Dt2 = null), (Ee = false));
  }
  function ro() {
    var e = nn;
    return (
      e !== null &&
        (tl === null ? (tl = e) : tl.push.apply(tl, e), (nn = null)),
      e
    );
  }
  function mi(e) {
    nn === null ? (nn = [e]) : nn.push(e);
  }
  var mo = it2(null),
    Kn = null,
    Ma = null;
  function cn(e, t, l) {
    (te(mo, t._currentValue), (t._currentValue = l));
  }
  function Ta(e) {
    ((e._currentValue = mo.current), Be(mo));
  }
  function ho(e, t, l) {
    for (; e !== null;) {
      var a = e.alternate;
      if (
        ((e.childLanes & t) !== t
          ? ((e.childLanes |= t), a !== null && (a.childLanes |= t))
          : a !== null && (a.childLanes & t) !== t && (a.childLanes |= t),
        e === l)
      )
        break;
      e = e.return;
    }
  }
  function yo(e, t, l, a) {
    var n3 = e.child;
    for (n3 !== null && (n3.return = e); n3 !== null;) {
      var u = n3.dependencies;
      if (u !== null) {
        var c = n3.child;
        u = u.firstContext;
        e: for (; u !== null;) {
          var f = u;
          u = n3;
          for (var y2 = 0; y2 < t.length; y2++)
            if (f.context === t[y2]) {
              ((u.lanes |= l),
                (f = u.alternate),
                f !== null && (f.lanes |= l),
                ho(u.return, l, e),
                a || (c = null));
              break e;
            }
          u = f.next;
        }
      } else if (n3.tag === 18) {
        if (((c = n3.return), c === null)) throw Error(r(341));
        ((c.lanes |= l),
          (u = c.alternate),
          u !== null && (u.lanes |= l),
          ho(c, l, e),
          (c = null));
      } else c = n3.child;
      if (c !== null) c.return = n3;
      else
        for (c = n3; c !== null;) {
          if (c === e) {
            c = null;
            break;
          }
          if (((n3 = c.sibling), n3 !== null)) {
            ((n3.return = c.return), (c = n3));
            break;
          }
          c = c.return;
        }
      n3 = c;
    }
  }
  function wu(e, t, l, a) {
    e = null;
    for (var n3 = t, u = false; n3 !== null;) {
      if (!u) {
        if ((n3.flags & 524288) !== 0) u = true;
        else if ((n3.flags & 262144) !== 0) break;
      }
      if (n3.tag === 10) {
        var c = n3.alternate;
        if (c === null) throw Error(r(387));
        if (((c = c.memoizedProps), c !== null)) {
          var f = n3.type;
          kt2(n3.pendingProps.value, c.value) ||
            (e !== null ? e.push(f) : (e = [f]));
        }
      } else if (n3 === jt2.current) {
        if (((c = n3.alternate), c === null)) throw Error(r(387));
        c.memoizedState.memoizedState !== n3.memoizedState.memoizedState &&
          (e !== null ? e.push(Gi) : (e = [Gi]));
      }
      n3 = n3.return;
    }
    (e !== null && yo(t, e, l, a), (t.flags |= 262144));
  }
  function Tc(e) {
    for (e = e.firstContext; e !== null;) {
      if (!kt2(e.context._currentValue, e.memoizedValue)) return true;
      e = e.next;
    }
    return false;
  }
  function Jn(e) {
    ((Kn = e),
      (Ma = null),
      (e = e.dependencies),
      e !== null && (e.firstContext = null));
  }
  function Ct2(e) {
    return Nr(Kn, e);
  }
  function jc(e, t) {
    return (Kn === null && Jn(e), Nr(e, t));
  }
  function Nr(e, t) {
    var l = t._currentValue;
    if (((t = { context: t, memoizedValue: l, next: null }), Ma === null)) {
      if (e === null) throw Error(r(308));
      ((Ma = t),
        (e.dependencies = { lanes: 0, firstContext: t }),
        (e.flags |= 524288));
    } else Ma = Ma.next = t;
    return l;
  }
  var j0 =
      typeof AbortController < "u"
        ? AbortController
        : function () {
            var e = [],
              t = (this.signal = {
                aborted: false,
                addEventListener: function (l, a) {
                  e.push(a);
                },
              });
            this.abort = function () {
              ((t.aborted = true),
                e.forEach(function (l) {
                  return l();
                }));
            };
          },
    z0 = i.unstable_scheduleCallback,
    R0 = i.unstable_NormalPriority,
    mt2 = {
      $$typeof: $,
      Consumer: null,
      Provider: null,
      _currentValue: null,
      _currentValue2: null,
      _threadCount: 0,
    };
  function go() {
    return {
      controller: new j0(),
      data: /* @__PURE__ */ new Map(),
      refCount: 0,
    };
  }
  function hi(e) {
    (e.refCount--,
      e.refCount === 0 &&
        z0(R0, function () {
          e.controller.abort();
        }));
  }
  var yi = null,
    vo = 0,
    Eu = 0,
    Au = null;
  function O0(e, t) {
    if (yi === null) {
      var l = (yi = []);
      ((vo = 0),
        (Eu = xf()),
        (Au = {
          status: "pending",
          value: void 0,
          then: function (a) {
            l.push(a);
          },
        }));
    }
    return (vo++, t.then(Mr, Mr), t);
  }
  function Mr() {
    if (--vo === 0 && yi !== null) {
      Au !== null && (Au.status = "fulfilled");
      var e = yi;
      ((yi = null), (Eu = 0), (Au = null));
      for (var t = 0; t < e.length; t++) (0, e[t])();
    }
  }
  function D0(e, t) {
    var l = [],
      a = {
        status: "pending",
        value: null,
        reason: null,
        then: function (n3) {
          l.push(n3);
        },
      };
    return (
      e.then(
        function () {
          ((a.status = "fulfilled"), (a.value = t));
          for (var n3 = 0; n3 < l.length; n3++) (0, l[n3])(t);
        },
        function (n3) {
          for (
            a.status = "rejected", a.reason = n3, n3 = 0;
            n3 < l.length;
            n3++
          )
            (0, l[n3])(void 0);
        },
      ),
      a
    );
  }
  var Tr = T2.S;
  T2.S = function (e, t) {
    ((rm = pt2()),
      typeof t == "object" &&
        t !== null &&
        typeof t.then == "function" &&
        O0(e, t),
      Tr !== null && Tr(e, t));
  };
  var $n = it2(null);
  function bo() {
    var e = $n.current;
    return e !== null ? e : Ye.pooledCache;
  }
  function zc(e, t) {
    t === null ? te($n, $n.current) : te($n, t.pool);
  }
  function jr() {
    var e = bo();
    return e === null ? null : { parent: mt2._currentValue, pool: e };
  }
  var Nu = Error(r(460)),
    po = Error(r(474)),
    Rc = Error(r(542)),
    Oc = { then: function () {} };
  function zr(e) {
    return ((e = e.status), e === "fulfilled" || e === "rejected");
  }
  function Rr(e, t, l) {
    switch (
      ((l = e[l]),
      l === void 0 ? e.push(t) : l !== t && (t.then(Nt2, Nt2), (t = l)),
      t.status)
    ) {
      case "fulfilled":
        return t.value;
      case "rejected":
        throw ((e = t.reason), Dr(e), e);
      default:
        if (typeof t.status == "string") t.then(Nt2, Nt2);
        else {
          if (((e = Ye), e !== null && 100 < e.shellSuspendCounter))
            throw Error(r(482));
          ((e = t),
            (e.status = "pending"),
            e.then(
              function (a) {
                if (t.status === "pending") {
                  var n3 = t;
                  ((n3.status = "fulfilled"), (n3.value = a));
                }
              },
              function (a) {
                if (t.status === "pending") {
                  var n3 = t;
                  ((n3.status = "rejected"), (n3.reason = a));
                }
              },
            ));
        }
        switch (t.status) {
          case "fulfilled":
            return t.value;
          case "rejected":
            throw ((e = t.reason), Dr(e), e);
        }
        throw ((Wn = t), Nu);
    }
  }
  function Fn(e) {
    try {
      var t = e._init;
      return t(e._payload);
    } catch (l) {
      throw l !== null && typeof l == "object" && typeof l.then == "function"
        ? ((Wn = l), Nu)
        : l;
    }
  }
  var Wn = null;
  function Or() {
    if (Wn === null) throw Error(r(459));
    var e = Wn;
    return ((Wn = null), e);
  }
  function Dr(e) {
    if (e === Nu || e === Rc) throw Error(r(483));
  }
  var Mu = null,
    gi = 0;
  function Dc(e) {
    var t = gi;
    return ((gi += 1), Mu === null && (Mu = []), Rr(Mu, e, t));
  }
  function vi(e, t) {
    ((t = t.props.ref), (e.ref = t !== void 0 ? t : null));
  }
  function Cc(e, t) {
    throw t.$$typeof === X
      ? Error(r(525))
      : ((e = Object.prototype.toString.call(t)),
        Error(
          r(
            31,
            e === "[object Object]"
              ? "object with keys {" + Object.keys(t).join(", ") + "}"
              : e,
          ),
        ));
  }
  function Cr(e) {
    function t(p2, g) {
      if (e) {
        var _2 = p2.deletions;
        _2 === null ? ((p2.deletions = [g]), (p2.flags |= 16)) : _2.push(g);
      }
    }
    function l(p2, g) {
      if (!e) return null;
      for (; g !== null;) (t(p2, g), (g = g.sibling));
      return null;
    }
    function a(p2) {
      for (var g = /* @__PURE__ */ new Map(); p2 !== null;)
        (p2.key !== null ? g.set(p2.key, p2) : g.set(p2.index, p2),
          (p2 = p2.sibling));
      return g;
    }
    function n3(p2, g) {
      return ((p2 = Aa(p2, g)), (p2.index = 0), (p2.sibling = null), p2);
    }
    function u(p2, g, _2) {
      return (
        (p2.index = _2),
        e
          ? ((_2 = p2.alternate),
            _2 !== null
              ? ((_2 = _2.index), _2 < g ? ((p2.flags |= 67108866), g) : _2)
              : ((p2.flags |= 67108866), g))
          : ((p2.flags |= 1048576), g)
      );
    }
    function c(p2) {
      return (e && p2.alternate === null && (p2.flags |= 67108866), p2);
    }
    function f(p2, g, _2, R) {
      return g === null || g.tag !== 6
        ? ((g = io(_2, p2.mode, R)), (g.return = p2), g)
        : ((g = n3(g, _2)), (g.return = p2), g);
    }
    function y2(p2, g, _2, R) {
      var ee = _2.type;
      return ee === W
        ? j(p2, g, _2.props.children, R, _2.key)
        : g !== null &&
            (g.elementType === ee ||
              (typeof ee == "object" &&
                ee !== null &&
                ee.$$typeof === he &&
                Fn(ee) === g.type))
          ? ((g = n3(g, _2.props)), vi(g, _2), (g.return = p2), g)
          : ((g = Nc(_2.type, _2.key, _2.props, null, p2.mode, R)),
            vi(g, _2),
            (g.return = p2),
            g);
    }
    function w(p2, g, _2, R) {
      return g === null ||
        g.tag !== 4 ||
        g.stateNode.containerInfo !== _2.containerInfo ||
        g.stateNode.implementation !== _2.implementation
        ? ((g = co(_2, p2.mode, R)), (g.return = p2), g)
        : ((g = n3(g, _2.children || [])), (g.return = p2), g);
    }
    function j(p2, g, _2, R, ee) {
      return g === null || g.tag !== 7
        ? ((g = kn(_2, p2.mode, R, ee)), (g.return = p2), g)
        : ((g = n3(g, _2)), (g.return = p2), g);
    }
    function C(p2, g, _2) {
      if (
        (typeof g == "string" && g !== "") ||
        typeof g == "number" ||
        typeof g == "bigint"
      )
        return ((g = io("" + g, p2.mode, _2)), (g.return = p2), g);
      if (typeof g == "object" && g !== null) {
        switch (g.$$typeof) {
          case se:
            return (
              (_2 = Nc(g.type, g.key, g.props, null, p2.mode, _2)),
              vi(_2, g),
              (_2.return = p2),
              _2
            );
          case k:
            return ((g = co(g, p2.mode, _2)), (g.return = p2), g);
          case he:
            return ((g = Fn(g)), C(p2, g, _2));
        }
        if (Z2(g) || We(g))
          return ((g = kn(g, p2.mode, _2, null)), (g.return = p2), g);
        if (typeof g.then == "function") return C(p2, Dc(g), _2);
        if (g.$$typeof === $) return C(p2, jc(p2, g), _2);
        Cc(p2, g);
      }
      return null;
    }
    function N(p2, g, _2, R) {
      var ee = g !== null ? g.key : null;
      if (
        (typeof _2 == "string" && _2 !== "") ||
        typeof _2 == "number" ||
        typeof _2 == "bigint"
      )
        return ee !== null ? null : f(p2, g, "" + _2, R);
      if (typeof _2 == "object" && _2 !== null) {
        switch (_2.$$typeof) {
          case se:
            return _2.key === ee ? y2(p2, g, _2, R) : null;
          case k:
            return _2.key === ee ? w(p2, g, _2, R) : null;
          case he:
            return ((_2 = Fn(_2)), N(p2, g, _2, R));
        }
        if (Z2(_2) || We(_2)) return ee !== null ? null : j(p2, g, _2, R, null);
        if (typeof _2.then == "function") return N(p2, g, Dc(_2), R);
        if (_2.$$typeof === $) return N(p2, g, jc(p2, _2), R);
        Cc(p2, _2);
      }
      return null;
    }
    function M(p2, g, _2, R, ee) {
      if (
        (typeof R == "string" && R !== "") ||
        typeof R == "number" ||
        typeof R == "bigint"
      )
        return ((p2 = p2.get(_2) || null), f(g, p2, "" + R, ee));
      if (typeof R == "object" && R !== null) {
        switch (R.$$typeof) {
          case se:
            return (
              (p2 = p2.get(R.key === null ? _2 : R.key) || null),
              y2(g, p2, R, ee)
            );
          case k:
            return (
              (p2 = p2.get(R.key === null ? _2 : R.key) || null),
              w(g, p2, R, ee)
            );
          case he:
            return ((R = Fn(R)), M(p2, g, _2, R, ee));
        }
        if (Z2(R) || We(R))
          return ((p2 = p2.get(_2) || null), j(g, p2, R, ee, null));
        if (typeof R.then == "function") return M(p2, g, _2, Dc(R), ee);
        if (R.$$typeof === $) return M(p2, g, _2, jc(g, R), ee);
        Cc(g, R);
      }
      return null;
    }
    function J(p2, g, _2, R) {
      for (
        var ee = null, Re = null, F = g, de = (g = 0), we = null;
        F !== null && de < _2.length;
        de++
      ) {
        F.index > de ? ((we = F), (F = null)) : (we = F.sibling);
        var Oe = N(p2, F, _2[de], R);
        if (Oe === null) {
          F === null && (F = we);
          break;
        }
        (e && F && Oe.alternate === null && t(p2, F),
          (g = u(Oe, g, de)),
          Re === null ? (ee = Oe) : (Re.sibling = Oe),
          (Re = Oe),
          (F = we));
      }
      if (de === _2.length) return (l(p2, F), Ee && Na(p2, de), ee);
      if (F === null) {
        for (; de < _2.length; de++)
          ((F = C(p2, _2[de], R)),
            F !== null &&
              ((g = u(F, g, de)),
              Re === null ? (ee = F) : (Re.sibling = F),
              (Re = F)));
        return (Ee && Na(p2, de), ee);
      }
      for (F = a(F); de < _2.length; de++)
        ((we = M(F, p2, de, _2[de], R)),
          we !== null &&
            (e &&
              we.alternate !== null &&
              F.delete(we.key === null ? de : we.key),
            (g = u(we, g, de)),
            Re === null ? (ee = we) : (Re.sibling = we),
            (Re = we)));
      return (
        e &&
          F.forEach(function (An) {
            return t(p2, An);
          }),
        Ee && Na(p2, de),
        ee
      );
    }
    function ne(p2, g, _2, R) {
      if (_2 == null) throw Error(r(151));
      for (
        var ee = null,
          Re = null,
          F = g,
          de = (g = 0),
          we = null,
          Oe = _2.next();
        F !== null && !Oe.done;
        de++, Oe = _2.next()
      ) {
        F.index > de ? ((we = F), (F = null)) : (we = F.sibling);
        var An = N(p2, F, Oe.value, R);
        if (An === null) {
          F === null && (F = we);
          break;
        }
        (e && F && An.alternate === null && t(p2, F),
          (g = u(An, g, de)),
          Re === null ? (ee = An) : (Re.sibling = An),
          (Re = An),
          (F = we));
      }
      if (Oe.done) return (l(p2, F), Ee && Na(p2, de), ee);
      if (F === null) {
        for (; !Oe.done; de++, Oe = _2.next())
          ((Oe = C(p2, Oe.value, R)),
            Oe !== null &&
              ((g = u(Oe, g, de)),
              Re === null ? (ee = Oe) : (Re.sibling = Oe),
              (Re = Oe)));
        return (Ee && Na(p2, de), ee);
      }
      for (F = a(F); !Oe.done; de++, Oe = _2.next())
        ((Oe = M(F, p2, de, Oe.value, R)),
          Oe !== null &&
            (e &&
              Oe.alternate !== null &&
              F.delete(Oe.key === null ? de : Oe.key),
            (g = u(Oe, g, de)),
            Re === null ? (ee = Oe) : (Re.sibling = Oe),
            (Re = Oe)));
      return (
        e &&
          F.forEach(function (Q1) {
            return t(p2, Q1);
          }),
        Ee && Na(p2, de),
        ee
      );
    }
    function Ge(p2, g, _2, R) {
      if (
        (typeof _2 == "object" &&
          _2 !== null &&
          _2.type === W &&
          _2.key === null &&
          (_2 = _2.props.children),
        typeof _2 == "object" && _2 !== null)
      ) {
        switch (_2.$$typeof) {
          case se:
            e: {
              for (var ee = _2.key; g !== null;) {
                if (g.key === ee) {
                  if (((ee = _2.type), ee === W)) {
                    if (g.tag === 7) {
                      (l(p2, g.sibling),
                        (R = n3(g, _2.props.children)),
                        (R.return = p2),
                        (p2 = R));
                      break e;
                    }
                  } else if (
                    g.elementType === ee ||
                    (typeof ee == "object" &&
                      ee !== null &&
                      ee.$$typeof === he &&
                      Fn(ee) === g.type)
                  ) {
                    (l(p2, g.sibling),
                      (R = n3(g, _2.props)),
                      vi(R, _2),
                      (R.return = p2),
                      (p2 = R));
                    break e;
                  }
                  l(p2, g);
                  break;
                } else t(p2, g);
                g = g.sibling;
              }
              _2.type === W
                ? ((R = kn(_2.props.children, p2.mode, R, _2.key)),
                  (R.return = p2),
                  (p2 = R))
                : ((R = Nc(_2.type, _2.key, _2.props, null, p2.mode, R)),
                  vi(R, _2),
                  (R.return = p2),
                  (p2 = R));
            }
            return c(p2);
          case k:
            e: {
              for (ee = _2.key; g !== null;) {
                if (g.key === ee)
                  if (
                    g.tag === 4 &&
                    g.stateNode.containerInfo === _2.containerInfo &&
                    g.stateNode.implementation === _2.implementation
                  ) {
                    (l(p2, g.sibling),
                      (R = n3(g, _2.children || [])),
                      (R.return = p2),
                      (p2 = R));
                    break e;
                  } else {
                    l(p2, g);
                    break;
                  }
                else t(p2, g);
                g = g.sibling;
              }
              ((R = co(_2, p2.mode, R)), (R.return = p2), (p2 = R));
            }
            return c(p2);
          case he:
            return ((_2 = Fn(_2)), Ge(p2, g, _2, R));
        }
        if (Z2(_2)) return J(p2, g, _2, R);
        if (We(_2)) {
          if (((ee = We(_2)), typeof ee != "function")) throw Error(r(150));
          return ((_2 = ee.call(_2)), ne(p2, g, _2, R));
        }
        if (typeof _2.then == "function") return Ge(p2, g, Dc(_2), R);
        if (_2.$$typeof === $) return Ge(p2, g, jc(p2, _2), R);
        Cc(p2, _2);
      }
      return (typeof _2 == "string" && _2 !== "") ||
        typeof _2 == "number" ||
        typeof _2 == "bigint"
        ? ((_2 = "" + _2),
          g !== null && g.tag === 6
            ? (l(p2, g.sibling), (R = n3(g, _2)), (R.return = p2), (p2 = R))
            : (l(p2, g), (R = io(_2, p2.mode, R)), (R.return = p2), (p2 = R)),
          c(p2))
        : l(p2, g);
    }
    return function (p2, g, _2, R) {
      try {
        gi = 0;
        var ee = Ge(p2, g, _2, R);
        return ((Mu = null), ee);
      } catch (F) {
        if (F === Nu || F === Rc) throw F;
        var Re = dl(29, F, null, p2.mode);
        return ((Re.lanes = R), (Re.return = p2), Re);
      }
    };
  }
  var In = Cr(true),
    Ur = Cr(false),
    sn = false;
  function So(e) {
    e.updateQueue = {
      baseState: e.memoizedState,
      firstBaseUpdate: null,
      lastBaseUpdate: null,
      shared: { pending: null, lanes: 0, hiddenCallbacks: null },
      callbacks: null,
    };
  }
  function xo(e, t) {
    ((e = e.updateQueue),
      t.updateQueue === e &&
        (t.updateQueue = {
          baseState: e.baseState,
          firstBaseUpdate: e.firstBaseUpdate,
          lastBaseUpdate: e.lastBaseUpdate,
          shared: e.shared,
          callbacks: null,
        }));
  }
  function on(e) {
    return { lane: e, tag: 0, payload: null, callback: null, next: null };
  }
  function fn(e, t, l) {
    var a = e.updateQueue;
    if (a === null) return null;
    if (((a = a.shared), (De & 2) !== 0)) {
      var n3 = a.pending;
      return (
        n3 === null ? (t.next = t) : ((t.next = n3.next), (n3.next = t)),
        (a.pending = t),
        (t = Ac(e)),
        br(e, null, l),
        t
      );
    }
    return (Ec(e, a, t, l), Ac(e));
  }
  function bi(e, t, l) {
    if (
      ((t = t.updateQueue), t !== null && ((t = t.shared), (l & 4194048) !== 0))
    ) {
      var a = t.lanes;
      ((a &= e.pendingLanes), (l |= a), (t.lanes = l), at2(e, l));
    }
  }
  function _o(e, t) {
    var l = e.updateQueue,
      a = e.alternate;
    if (a !== null && ((a = a.updateQueue), l === a)) {
      var n3 = null,
        u = null;
      if (((l = l.firstBaseUpdate), l !== null)) {
        do {
          var c = {
            lane: l.lane,
            tag: l.tag,
            payload: l.payload,
            callback: null,
            next: null,
          };
          (u === null ? (n3 = u = c) : (u = u.next = c), (l = l.next));
        } while (l !== null);
        u === null ? (n3 = u = t) : (u = u.next = t);
      } else n3 = u = t;
      ((l = {
        baseState: a.baseState,
        firstBaseUpdate: n3,
        lastBaseUpdate: u,
        shared: a.shared,
        callbacks: a.callbacks,
      }),
        (e.updateQueue = l));
      return;
    }
    ((e = l.lastBaseUpdate),
      e === null ? (l.firstBaseUpdate = t) : (e.next = t),
      (l.lastBaseUpdate = t));
  }
  var wo = false;
  function pi() {
    if (wo) {
      var e = Au;
      if (e !== null) throw e;
    }
  }
  function Si(e, t, l, a) {
    wo = false;
    var n3 = e.updateQueue;
    sn = false;
    var u = n3.firstBaseUpdate,
      c = n3.lastBaseUpdate,
      f = n3.shared.pending;
    if (f !== null) {
      n3.shared.pending = null;
      var y2 = f,
        w = y2.next;
      ((y2.next = null), c === null ? (u = w) : (c.next = w), (c = y2));
      var j = e.alternate;
      j !== null &&
        ((j = j.updateQueue),
        (f = j.lastBaseUpdate),
        f !== c &&
          (f === null ? (j.firstBaseUpdate = w) : (f.next = w),
          (j.lastBaseUpdate = y2)));
    }
    if (u !== null) {
      var C = n3.baseState;
      ((c = 0), (j = w = y2 = null), (f = u));
      do {
        var N = f.lane & -536870913,
          M = N !== f.lane;
        if (M ? (_e & N) === N : (a & N) === N) {
          (N !== 0 && N === Eu && (wo = true),
            j !== null &&
              (j = j.next =
                {
                  lane: 0,
                  tag: f.tag,
                  payload: f.payload,
                  callback: null,
                  next: null,
                }));
          e: {
            var J = e,
              ne = f;
            N = t;
            var Ge = l;
            switch (ne.tag) {
              case 1:
                if (((J = ne.payload), typeof J == "function")) {
                  C = J.call(Ge, C, N);
                  break e;
                }
                C = J;
                break e;
              case 3:
                J.flags = (J.flags & -65537) | 128;
              case 0:
                if (
                  ((J = ne.payload),
                  (N = typeof J == "function" ? J.call(Ge, C, N) : J),
                  N == null)
                )
                  break e;
                C = z({}, C, N);
                break e;
              case 2:
                sn = true;
            }
          }
          ((N = f.callback),
            N !== null &&
              ((e.flags |= 64),
              M && (e.flags |= 8192),
              (M = n3.callbacks),
              M === null ? (n3.callbacks = [N]) : M.push(N)));
        } else
          ((M = {
            lane: N,
            tag: f.tag,
            payload: f.payload,
            callback: f.callback,
            next: null,
          }),
            j === null ? ((w = j = M), (y2 = C)) : (j = j.next = M),
            (c |= N));
        if (((f = f.next), f === null)) {
          if (((f = n3.shared.pending), f === null)) break;
          ((M = f),
            (f = M.next),
            (M.next = null),
            (n3.lastBaseUpdate = M),
            (n3.shared.pending = null));
        }
      } while (true);
      (j === null && (y2 = C),
        (n3.baseState = y2),
        (n3.firstBaseUpdate = w),
        (n3.lastBaseUpdate = j),
        u === null && (n3.shared.lanes = 0),
        (yn |= c),
        (e.lanes = c),
        (e.memoizedState = C));
    }
  }
  function Lr(e, t) {
    if (typeof e != "function") throw Error(r(191, e));
    e.call(t);
  }
  function Br(e, t) {
    var l = e.callbacks;
    if (l !== null)
      for (e.callbacks = null, e = 0; e < l.length; e++) Lr(l[e], t);
  }
  var Tu = it2(null),
    Uc = it2(0);
  function Hr(e, t) {
    ((e = Ba), te(Uc, e), te(Tu, t), (Ba = e | t.baseLanes));
  }
  function Eo() {
    (te(Uc, Ba), te(Tu, Tu.current));
  }
  function Ao() {
    ((Ba = Uc.current), Be(Tu), Be(Uc));
  }
  var ml = it2(null),
    Rl = null;
  function rn(e) {
    var t = e.alternate;
    (te(nt2, nt2.current & 1),
      te(ml, e),
      Rl === null &&
        (t === null || Tu.current !== null || t.memoizedState !== null) &&
        (Rl = e));
  }
  function No(e) {
    (te(nt2, nt2.current), te(ml, e), Rl === null && (Rl = e));
  }
  function qr(e) {
    e.tag === 22
      ? (te(nt2, nt2.current), te(ml, e), Rl === null && (Rl = e))
      : dn();
  }
  function dn() {
    (te(nt2, nt2.current), te(ml, ml.current));
  }
  function hl(e) {
    (Be(ml), Rl === e && (Rl = null), Be(nt2));
  }
  var nt2 = it2(0);
  function Lc(e) {
    for (var t = e; t !== null;) {
      if (t.tag === 13) {
        var l = t.memoizedState;
        if (l !== null && ((l = l.dehydrated), l === null || Df(l) || Cf(l)))
          return t;
      } else if (
        t.tag === 19 &&
        (t.memoizedProps.revealOrder === "forwards" ||
          t.memoizedProps.revealOrder === "backwards" ||
          t.memoizedProps.revealOrder === "unstable_legacy-backwards" ||
          t.memoizedProps.revealOrder === "together")
      ) {
        if ((t.flags & 128) !== 0) return t;
      } else if (t.child !== null) {
        ((t.child.return = t), (t = t.child));
        continue;
      }
      if (t === e) break;
      for (; t.sibling === null;) {
        if (t.return === null || t.return === e) return null;
        t = t.return;
      }
      ((t.sibling.return = t.return), (t = t.sibling));
    }
    return null;
  }
  var ja = 0,
    oe = null,
    He = null,
    ht2 = null,
    Bc = false,
    ju = false,
    Pn = false,
    Hc = 0,
    xi = 0,
    zu = null,
    C0 = 0;
  function tt() {
    throw Error(r(321));
  }
  function Mo(e, t) {
    if (t === null) return false;
    for (var l = 0; l < t.length && l < e.length; l++)
      if (!kt2(e[l], t[l])) return false;
    return true;
  }
  function To(e, t, l, a, n3, u) {
    return (
      (ja = u),
      (oe = t),
      (t.memoizedState = null),
      (t.updateQueue = null),
      (t.lanes = 0),
      (T2.H = e === null || e.memoizedState === null ? _d : Xo),
      (Pn = false),
      (u = l(a, n3)),
      (Pn = false),
      ju && (u = Yr(t, l, a, n3)),
      Gr(e),
      u
    );
  }
  function Gr(e) {
    T2.H = Ei;
    var t = He !== null && He.next !== null;
    if (
      ((ja = 0), (ht2 = He = oe = null), (Bc = false), (xi = 0), (zu = null), t)
    )
      throw Error(r(300));
    e === null ||
      yt2 ||
      ((e = e.dependencies), e !== null && Tc(e) && (yt2 = true));
  }
  function Yr(e, t, l, a) {
    oe = e;
    var n3 = 0;
    do {
      if ((ju && (zu = null), (xi = 0), (ju = false), 25 <= n3))
        throw Error(r(301));
      if (((n3 += 1), (ht2 = He = null), e.updateQueue != null)) {
        var u = e.updateQueue;
        ((u.lastEffect = null),
          (u.events = null),
          (u.stores = null),
          u.memoCache != null && (u.memoCache.index = 0));
      }
      ((T2.H = wd), (u = t(l, a)));
    } while (ju);
    return u;
  }
  function U0() {
    var e = T2.H,
      t = e.useState()[0];
    return (
      (t = typeof t.then == "function" ? _i(t) : t),
      (e = e.useState()[0]),
      (He !== null ? He.memoizedState : null) !== e && (oe.flags |= 1024),
      t
    );
  }
  function jo() {
    var e = Hc !== 0;
    return ((Hc = 0), e);
  }
  function zo(e, t, l) {
    ((t.updateQueue = e.updateQueue), (t.flags &= -2053), (e.lanes &= ~l));
  }
  function Ro(e) {
    if (Bc) {
      for (e = e.memoizedState; e !== null;) {
        var t = e.queue;
        (t !== null && (t.pending = null), (e = e.next));
      }
      Bc = false;
    }
    ((ja = 0),
      (ht2 = He = oe = null),
      (ju = false),
      (xi = Hc = 0),
      (zu = null));
  }
  function Zt() {
    var e = {
      memoizedState: null,
      baseState: null,
      baseQueue: null,
      queue: null,
      next: null,
    };
    return (
      ht2 === null ? (oe.memoizedState = ht2 = e) : (ht2 = ht2.next = e),
      ht2
    );
  }
  function ut2() {
    if (He === null) {
      var e = oe.alternate;
      e = e !== null ? e.memoizedState : null;
    } else e = He.next;
    var t = ht2 === null ? oe.memoizedState : ht2.next;
    if (t !== null) ((ht2 = t), (He = e));
    else {
      if (e === null)
        throw oe.alternate === null ? Error(r(467)) : Error(r(310));
      ((He = e),
        (e = {
          memoizedState: He.memoizedState,
          baseState: He.baseState,
          baseQueue: He.baseQueue,
          queue: He.queue,
          next: null,
        }),
        ht2 === null ? (oe.memoizedState = ht2 = e) : (ht2 = ht2.next = e));
    }
    return ht2;
  }
  function qc() {
    return { lastEffect: null, events: null, stores: null, memoCache: null };
  }
  function _i(e) {
    var t = xi;
    return (
      (xi += 1),
      zu === null && (zu = []),
      (e = Rr(zu, e, t)),
      (t = oe),
      (ht2 === null ? t.memoizedState : ht2.next) === null &&
        ((t = t.alternate),
        (T2.H = t === null || t.memoizedState === null ? _d : Xo)),
      e
    );
  }
  function Gc(e) {
    if (e !== null && typeof e == "object") {
      if (typeof e.then == "function") return _i(e);
      if (e.$$typeof === $) return Ct2(e);
    }
    throw Error(r(438, String(e)));
  }
  function Oo(e) {
    var t = null,
      l = oe.updateQueue;
    if ((l !== null && (t = l.memoCache), t == null)) {
      var a = oe.alternate;
      a !== null &&
        ((a = a.updateQueue),
        a !== null &&
          ((a = a.memoCache),
          a != null &&
            (t = {
              data: a.data.map(function (n3) {
                return n3.slice();
              }),
              index: 0,
            })));
    }
    if (
      (t == null && (t = { data: [], index: 0 }),
      l === null && ((l = qc()), (oe.updateQueue = l)),
      (l.memoCache = t),
      (l = t.data[t.index]),
      l === void 0)
    )
      for (l = t.data[t.index] = Array(e), a = 0; a < e; a++) l[a] = vt2;
    return (t.index++, l);
  }
  function za(e, t) {
    return typeof t == "function" ? t(e) : t;
  }
  function Yc(e) {
    var t = ut2();
    return Do(t, He, e);
  }
  function Do(e, t, l) {
    var a = e.queue;
    if (a === null) throw Error(r(311));
    a.lastRenderedReducer = l;
    var n3 = e.baseQueue,
      u = a.pending;
    if (u !== null) {
      if (n3 !== null) {
        var c = n3.next;
        ((n3.next = u.next), (u.next = c));
      }
      ((t.baseQueue = n3 = u), (a.pending = null));
    }
    if (((u = e.baseState), n3 === null)) e.memoizedState = u;
    else {
      t = n3.next;
      var f = (c = null),
        y2 = null,
        w = t,
        j = false;
      do {
        var C = w.lane & -536870913;
        if (C !== w.lane ? (_e & C) === C : (ja & C) === C) {
          var N = w.revertLane;
          if (N === 0)
            (y2 !== null &&
              (y2 = y2.next =
                {
                  lane: 0,
                  revertLane: 0,
                  gesture: null,
                  action: w.action,
                  hasEagerState: w.hasEagerState,
                  eagerState: w.eagerState,
                  next: null,
                }),
              C === Eu && (j = true));
          else if ((ja & N) === N) {
            ((w = w.next), N === Eu && (j = true));
            continue;
          } else
            ((C = {
              lane: 0,
              revertLane: w.revertLane,
              gesture: null,
              action: w.action,
              hasEagerState: w.hasEagerState,
              eagerState: w.eagerState,
              next: null,
            }),
              y2 === null ? ((f = y2 = C), (c = u)) : (y2 = y2.next = C),
              (oe.lanes |= N),
              (yn |= N));
          ((C = w.action),
            Pn && l(u, C),
            (u = w.hasEagerState ? w.eagerState : l(u, C)));
        } else
          ((N = {
            lane: C,
            revertLane: w.revertLane,
            gesture: w.gesture,
            action: w.action,
            hasEagerState: w.hasEagerState,
            eagerState: w.eagerState,
            next: null,
          }),
            y2 === null ? ((f = y2 = N), (c = u)) : (y2 = y2.next = N),
            (oe.lanes |= C),
            (yn |= C));
        w = w.next;
      } while (w !== null && w !== t);
      if (
        (y2 === null ? (c = u) : (y2.next = f),
        !kt2(u, e.memoizedState) && ((yt2 = true), j && ((l = Au), l !== null)))
      )
        throw l;
      ((e.memoizedState = u),
        (e.baseState = c),
        (e.baseQueue = y2),
        (a.lastRenderedState = u));
    }
    return (n3 === null && (a.lanes = 0), [e.memoizedState, a.dispatch]);
  }
  function Co(e) {
    var t = ut2(),
      l = t.queue;
    if (l === null) throw Error(r(311));
    l.lastRenderedReducer = e;
    var a = l.dispatch,
      n3 = l.pending,
      u = t.memoizedState;
    if (n3 !== null) {
      l.pending = null;
      var c = (n3 = n3.next);
      do ((u = e(u, c.action)), (c = c.next));
      while (c !== n3);
      (kt2(u, t.memoizedState) || (yt2 = true),
        (t.memoizedState = u),
        t.baseQueue === null && (t.baseState = u),
        (l.lastRenderedState = u));
    }
    return [u, a];
  }
  function Vr(e, t, l) {
    var a = oe,
      n3 = ut2(),
      u = Ee;
    if (u) {
      if (l === void 0) throw Error(r(407));
      l = l();
    } else l = t();
    var c = !kt2((He || n3).memoizedState, l);
    if (
      (c && ((n3.memoizedState = l), (yt2 = true)),
      (n3 = n3.queue),
      Bo(kr.bind(null, a, n3, e), [e]),
      n3.getSnapshot !== t || c || (ht2 !== null && ht2.memoizedState.tag & 1))
    ) {
      if (
        ((a.flags |= 2048),
        Ru(9, { destroy: void 0 }, Qr.bind(null, a, n3, l, t), null),
        Ye === null)
      )
        throw Error(r(349));
      u || (ja & 127) !== 0 || Xr(a, t, l);
    }
    return l;
  }
  function Xr(e, t, l) {
    ((e.flags |= 16384),
      (e = { getSnapshot: t, value: l }),
      (t = oe.updateQueue),
      t === null
        ? ((t = qc()), (oe.updateQueue = t), (t.stores = [e]))
        : ((l = t.stores), l === null ? (t.stores = [e]) : l.push(e)));
  }
  function Qr(e, t, l, a) {
    ((t.value = l), (t.getSnapshot = a), Zr(t) && Kr(e));
  }
  function kr(e, t, l) {
    return l(function () {
      Zr(t) && Kr(e);
    });
  }
  function Zr(e) {
    var t = e.getSnapshot;
    e = e.value;
    try {
      var l = t();
      return !kt2(e, l);
    } catch {
      return true;
    }
  }
  function Kr(e) {
    var t = Qn(e, 2);
    t !== null && ll(t, e, 2);
  }
  function Uo(e) {
    var t = Zt();
    if (typeof e == "function") {
      var l = e;
      if (((e = l()), Pn)) {
        Xe(true);
        try {
          l();
        } finally {
          Xe(false);
        }
      }
    }
    return (
      (t.memoizedState = t.baseState = e),
      (t.queue = {
        pending: null,
        lanes: 0,
        dispatch: null,
        lastRenderedReducer: za,
        lastRenderedState: e,
      }),
      t
    );
  }
  function Jr(e, t, l, a) {
    return ((e.baseState = l), Do(e, He, typeof a == "function" ? a : za));
  }
  function L0(e, t, l, a, n3) {
    if (Qc(e)) throw Error(r(485));
    if (((e = t.action), e !== null)) {
      var u = {
        payload: n3,
        action: e,
        next: null,
        isTransition: true,
        status: "pending",
        value: null,
        reason: null,
        listeners: [],
        then: function (c) {
          u.listeners.push(c);
        },
      };
      (T2.T !== null ? l(true) : (u.isTransition = false),
        a(u),
        (l = t.pending),
        l === null
          ? ((u.next = t.pending = u), $r(t, u))
          : ((u.next = l.next), (t.pending = l.next = u)));
    }
  }
  function $r(e, t) {
    var l = t.action,
      a = t.payload,
      n3 = e.state;
    if (t.isTransition) {
      var u = T2.T,
        c = {};
      T2.T = c;
      try {
        var f = l(n3, a),
          y2 = T2.S;
        (y2 !== null && y2(c, f), Fr(e, t, f));
      } catch (w) {
        Lo(e, t, w);
      } finally {
        (u !== null && c.types !== null && (u.types = c.types), (T2.T = u));
      }
    } else
      try {
        ((u = l(n3, a)), Fr(e, t, u));
      } catch (w) {
        Lo(e, t, w);
      }
  }
  function Fr(e, t, l) {
    l !== null && typeof l == "object" && typeof l.then == "function"
      ? l.then(
          function (a) {
            Wr(e, t, a);
          },
          function (a) {
            return Lo(e, t, a);
          },
        )
      : Wr(e, t, l);
  }
  function Wr(e, t, l) {
    ((t.status = "fulfilled"),
      (t.value = l),
      Ir(t),
      (e.state = l),
      (t = e.pending),
      t !== null &&
        ((l = t.next),
        l === t ? (e.pending = null) : ((l = l.next), (t.next = l), $r(e, l))));
  }
  function Lo(e, t, l) {
    var a = e.pending;
    if (((e.pending = null), a !== null)) {
      a = a.next;
      do ((t.status = "rejected"), (t.reason = l), Ir(t), (t = t.next));
      while (t !== a);
    }
    e.action = null;
  }
  function Ir(e) {
    e = e.listeners;
    for (var t = 0; t < e.length; t++) (0, e[t])();
  }
  function Pr(e, t) {
    return t;
  }
  function ed(e, t) {
    if (Ee) {
      var l = Ye.formState;
      if (l !== null) {
        e: {
          var a = oe;
          if (Ee) {
            if (ke) {
              t: {
                for (var n3 = ke, u = zl; n3.nodeType !== 8;) {
                  if (!u) {
                    n3 = null;
                    break t;
                  }
                  if (((n3 = Ol(n3.nextSibling)), n3 === null)) {
                    n3 = null;
                    break t;
                  }
                }
                ((u = n3.data), (n3 = u === "F!" || u === "F" ? n3 : null));
              }
              if (n3) {
                ((ke = Ol(n3.nextSibling)), (a = n3.data === "F!"));
                break e;
              }
            }
            un(a);
          }
          a = false;
        }
        a && (t = l[0]);
      }
    }
    return (
      (l = Zt()),
      (l.memoizedState = l.baseState = t),
      (a = {
        pending: null,
        lanes: 0,
        dispatch: null,
        lastRenderedReducer: Pr,
        lastRenderedState: t,
      }),
      (l.queue = a),
      (l = pd.bind(null, oe, a)),
      (a.dispatch = l),
      (a = Uo(false)),
      (u = Vo.bind(null, oe, false, a.queue)),
      (a = Zt()),
      (n3 = { state: t, dispatch: null, action: e, pending: null }),
      (a.queue = n3),
      (l = L0.bind(null, oe, n3, u, l)),
      (n3.dispatch = l),
      (a.memoizedState = e),
      [t, l, false]
    );
  }
  function td(e) {
    var t = ut2();
    return ld(t, He, e);
  }
  function ld(e, t, l) {
    if (
      ((t = Do(e, t, Pr)[0]),
      (e = Yc(za)[0]),
      typeof t == "object" && t !== null && typeof t.then == "function")
    )
      try {
        var a = _i(t);
      } catch (c) {
        throw c === Nu ? Rc : c;
      }
    else a = t;
    t = ut2();
    var n3 = t.queue,
      u = n3.dispatch;
    return (
      l !== t.memoizedState &&
        ((oe.flags |= 2048),
        Ru(9, { destroy: void 0 }, B0.bind(null, n3, l), null)),
      [a, u, e]
    );
  }
  function B0(e, t) {
    e.action = t;
  }
  function ad(e) {
    var t = ut2(),
      l = He;
    if (l !== null) return ld(t, l, e);
    (ut2(), (t = t.memoizedState), (l = ut2()));
    var a = l.queue.dispatch;
    return ((l.memoizedState = e), [t, a, false]);
  }
  function Ru(e, t, l, a) {
    return (
      (e = { tag: e, create: l, deps: a, inst: t, next: null }),
      (t = oe.updateQueue),
      t === null && ((t = qc()), (oe.updateQueue = t)),
      (l = t.lastEffect),
      l === null
        ? (t.lastEffect = e.next = e)
        : ((a = l.next), (l.next = e), (e.next = a), (t.lastEffect = e)),
      e
    );
  }
  function nd() {
    return ut2().memoizedState;
  }
  function Vc(e, t, l, a) {
    var n3 = Zt();
    ((oe.flags |= e),
      (n3.memoizedState = Ru(
        1 | t,
        { destroy: void 0 },
        l,
        a === void 0 ? null : a,
      )));
  }
  function Xc(e, t, l, a) {
    var n3 = ut2();
    a = a === void 0 ? null : a;
    var u = n3.memoizedState.inst;
    He !== null && a !== null && Mo(a, He.memoizedState.deps)
      ? (n3.memoizedState = Ru(t, u, l, a))
      : ((oe.flags |= e), (n3.memoizedState = Ru(1 | t, u, l, a)));
  }
  function ud(e, t) {
    Vc(8390656, 8, e, t);
  }
  function Bo(e, t) {
    Xc(2048, 8, e, t);
  }
  function H0(e) {
    oe.flags |= 4;
    var t = oe.updateQueue;
    if (t === null) ((t = qc()), (oe.updateQueue = t), (t.events = [e]));
    else {
      var l = t.events;
      l === null ? (t.events = [e]) : l.push(e);
    }
  }
  function id(e) {
    var t = ut2().memoizedState;
    return (
      H0({ ref: t, nextImpl: e }),
      function () {
        if ((De & 2) !== 0) throw Error(r(440));
        return t.impl.apply(void 0, arguments);
      }
    );
  }
  function cd(e, t) {
    return Xc(4, 2, e, t);
  }
  function sd(e, t) {
    return Xc(4, 4, e, t);
  }
  function od(e, t) {
    if (typeof t == "function") {
      e = e();
      var l = t(e);
      return function () {
        typeof l == "function" ? l() : t(null);
      };
    }
    if (t != null)
      return (
        (e = e()),
        (t.current = e),
        function () {
          t.current = null;
        }
      );
  }
  function fd(e, t, l) {
    ((l = l != null ? l.concat([e]) : null), Xc(4, 4, od.bind(null, t, e), l));
  }
  function Ho() {}
  function rd(e, t) {
    var l = ut2();
    t = t === void 0 ? null : t;
    var a = l.memoizedState;
    return t !== null && Mo(t, a[1]) ? a[0] : ((l.memoizedState = [e, t]), e);
  }
  function dd(e, t) {
    var l = ut2();
    t = t === void 0 ? null : t;
    var a = l.memoizedState;
    if (t !== null && Mo(t, a[1])) return a[0];
    if (((a = e()), Pn)) {
      Xe(true);
      try {
        e();
      } finally {
        Xe(false);
      }
    }
    return ((l.memoizedState = [a, t]), a);
  }
  function qo(e, t, l) {
    return l === void 0 || ((ja & 1073741824) !== 0 && (_e & 261930) === 0)
      ? (e.memoizedState = t)
      : ((e.memoizedState = l), (e = mm()), (oe.lanes |= e), (yn |= e), l);
  }
  function md(e, t, l, a) {
    return kt2(l, t)
      ? l
      : Tu.current !== null
        ? ((e = qo(e, l, a)), kt2(e, t) || (yt2 = true), e)
        : (ja & 42) === 0 || ((ja & 1073741824) !== 0 && (_e & 261930) === 0)
          ? ((yt2 = true), (e.memoizedState = l))
          : ((e = mm()), (oe.lanes |= e), (yn |= e), t);
  }
  function hd(e, t, l, a, n3) {
    var u = Q.p;
    Q.p = u !== 0 && 8 > u ? u : 8;
    var c = T2.T,
      f = {};
    ((T2.T = f), Vo(e, false, t, l));
    try {
      var y2 = n3(),
        w = T2.S;
      if (
        (w !== null && w(f, y2),
        y2 !== null && typeof y2 == "object" && typeof y2.then == "function")
      ) {
        var j = D0(y2, a);
        wi(e, t, j, vl(e));
      } else wi(e, t, a, vl(e));
    } catch (C) {
      wi(e, t, { then: function () {}, status: "rejected", reason: C }, vl());
    } finally {
      ((Q.p = u),
        c !== null && f.types !== null && (c.types = f.types),
        (T2.T = c));
    }
  }
  function q0() {}
  function Go(e, t, l, a) {
    if (e.tag !== 5) throw Error(r(476));
    var n3 = yd(e).queue;
    hd(
      e,
      n3,
      t,
      le,
      l === null
        ? q0
        : function () {
            return (gd(e), l(a));
          },
    );
  }
  function yd(e) {
    var t = e.memoizedState;
    if (t !== null) return t;
    t = {
      memoizedState: le,
      baseState: le,
      baseQueue: null,
      queue: {
        pending: null,
        lanes: 0,
        dispatch: null,
        lastRenderedReducer: za,
        lastRenderedState: le,
      },
      next: null,
    };
    var l = {};
    return (
      (t.next = {
        memoizedState: l,
        baseState: l,
        baseQueue: null,
        queue: {
          pending: null,
          lanes: 0,
          dispatch: null,
          lastRenderedReducer: za,
          lastRenderedState: l,
        },
        next: null,
      }),
      (e.memoizedState = t),
      (e = e.alternate),
      e !== null && (e.memoizedState = t),
      t
    );
  }
  function gd(e) {
    var t = yd(e);
    (t.next === null && (t = e.alternate.memoizedState),
      wi(e, t.next.queue, {}, vl()));
  }
  function Yo() {
    return Ct2(Gi);
  }
  function vd() {
    return ut2().memoizedState;
  }
  function bd() {
    return ut2().memoizedState;
  }
  function G0(e) {
    for (var t = e.return; t !== null;) {
      switch (t.tag) {
        case 24:
        case 3:
          var l = vl();
          e = on(l);
          var a = fn(t, e, l);
          (a !== null && (ll(a, t, l), bi(a, t, l)),
            (t = { cache: go() }),
            (e.payload = t));
          return;
      }
      t = t.return;
    }
  }
  function Y0(e, t, l) {
    var a = vl();
    ((l = {
      lane: a,
      revertLane: 0,
      gesture: null,
      action: l,
      hasEagerState: false,
      eagerState: null,
      next: null,
    }),
      Qc(e)
        ? Sd(t, l)
        : ((l = no(e, t, l, a)), l !== null && (ll(l, e, a), xd(l, t, a))));
  }
  function pd(e, t, l) {
    var a = vl();
    wi(e, t, l, a);
  }
  function wi(e, t, l, a) {
    var n3 = {
      lane: a,
      revertLane: 0,
      gesture: null,
      action: l,
      hasEagerState: false,
      eagerState: null,
      next: null,
    };
    if (Qc(e)) Sd(t, n3);
    else {
      var u = e.alternate;
      if (
        e.lanes === 0 &&
        (u === null || u.lanes === 0) &&
        ((u = t.lastRenderedReducer), u !== null)
      )
        try {
          var c = t.lastRenderedState,
            f = u(c, l);
          if (((n3.hasEagerState = true), (n3.eagerState = f), kt2(f, c)))
            return (Ec(e, t, n3, 0), Ye === null && wc(), false);
        } catch {}
      if (((l = no(e, t, n3, a)), l !== null))
        return (ll(l, e, a), xd(l, t, a), true);
    }
    return false;
  }
  function Vo(e, t, l, a) {
    if (
      ((a = {
        lane: 2,
        revertLane: xf(),
        gesture: null,
        action: a,
        hasEagerState: false,
        eagerState: null,
        next: null,
      }),
      Qc(e))
    ) {
      if (t) throw Error(r(479));
    } else ((t = no(e, l, a, 2)), t !== null && ll(t, e, 2));
  }
  function Qc(e) {
    var t = e.alternate;
    return e === oe || (t !== null && t === oe);
  }
  function Sd(e, t) {
    ju = Bc = true;
    var l = e.pending;
    (l === null ? (t.next = t) : ((t.next = l.next), (l.next = t)),
      (e.pending = t));
  }
  function xd(e, t, l) {
    if ((l & 4194048) !== 0) {
      var a = t.lanes;
      ((a &= e.pendingLanes), (l |= a), (t.lanes = l), at2(e, l));
    }
  }
  var Ei = {
    readContext: Ct2,
    use: Gc,
    useCallback: tt,
    useContext: tt,
    useEffect: tt,
    useImperativeHandle: tt,
    useLayoutEffect: tt,
    useInsertionEffect: tt,
    useMemo: tt,
    useReducer: tt,
    useRef: tt,
    useState: tt,
    useDebugValue: tt,
    useDeferredValue: tt,
    useTransition: tt,
    useSyncExternalStore: tt,
    useId: tt,
    useHostTransitionStatus: tt,
    useFormState: tt,
    useActionState: tt,
    useOptimistic: tt,
    useMemoCache: tt,
    useCacheRefresh: tt,
  };
  Ei.useEffectEvent = tt;
  var _d = {
      readContext: Ct2,
      use: Gc,
      useCallback: function (e, t) {
        return ((Zt().memoizedState = [e, t === void 0 ? null : t]), e);
      },
      useContext: Ct2,
      useEffect: ud,
      useImperativeHandle: function (e, t, l) {
        ((l = l != null ? l.concat([e]) : null),
          Vc(4194308, 4, od.bind(null, t, e), l));
      },
      useLayoutEffect: function (e, t) {
        return Vc(4194308, 4, e, t);
      },
      useInsertionEffect: function (e, t) {
        Vc(4, 2, e, t);
      },
      useMemo: function (e, t) {
        var l = Zt();
        t = t === void 0 ? null : t;
        var a = e();
        if (Pn) {
          Xe(true);
          try {
            e();
          } finally {
            Xe(false);
          }
        }
        return ((l.memoizedState = [a, t]), a);
      },
      useReducer: function (e, t, l) {
        var a = Zt();
        if (l !== void 0) {
          var n3 = l(t);
          if (Pn) {
            Xe(true);
            try {
              l(t);
            } finally {
              Xe(false);
            }
          }
        } else n3 = t;
        return (
          (a.memoizedState = a.baseState = n3),
          (e = {
            pending: null,
            lanes: 0,
            dispatch: null,
            lastRenderedReducer: e,
            lastRenderedState: n3,
          }),
          (a.queue = e),
          (e = e.dispatch = Y0.bind(null, oe, e)),
          [a.memoizedState, e]
        );
      },
      useRef: function (e) {
        var t = Zt();
        return ((e = { current: e }), (t.memoizedState = e));
      },
      useState: function (e) {
        e = Uo(e);
        var t = e.queue,
          l = pd.bind(null, oe, t);
        return ((t.dispatch = l), [e.memoizedState, l]);
      },
      useDebugValue: Ho,
      useDeferredValue: function (e, t) {
        var l = Zt();
        return qo(l, e, t);
      },
      useTransition: function () {
        var e = Uo(false);
        return (
          (e = hd.bind(null, oe, e.queue, true, false)),
          (Zt().memoizedState = e),
          [false, e]
        );
      },
      useSyncExternalStore: function (e, t, l) {
        var a = oe,
          n3 = Zt();
        if (Ee) {
          if (l === void 0) throw Error(r(407));
          l = l();
        } else {
          if (((l = t()), Ye === null)) throw Error(r(349));
          (_e & 127) !== 0 || Xr(a, t, l);
        }
        n3.memoizedState = l;
        var u = { value: l, getSnapshot: t };
        return (
          (n3.queue = u),
          ud(kr.bind(null, a, u, e), [e]),
          (a.flags |= 2048),
          Ru(9, { destroy: void 0 }, Qr.bind(null, a, u, l, t), null),
          l
        );
      },
      useId: function () {
        var e = Zt(),
          t = Ye.identifierPrefix;
        if (Ee) {
          var l = ua,
            a = na;
          ((l = (a & ~(1 << (32 - Ke(a) - 1))).toString(32) + l),
            (t = "_" + t + "R_" + l),
            (l = Hc++),
            0 < l && (t += "H" + l.toString(32)),
            (t += "_"));
        } else ((l = C0++), (t = "_" + t + "r_" + l.toString(32) + "_"));
        return (e.memoizedState = t);
      },
      useHostTransitionStatus: Yo,
      useFormState: ed,
      useActionState: ed,
      useOptimistic: function (e) {
        var t = Zt();
        t.memoizedState = t.baseState = e;
        var l = {
          pending: null,
          lanes: 0,
          dispatch: null,
          lastRenderedReducer: null,
          lastRenderedState: null,
        };
        return (
          (t.queue = l),
          (t = Vo.bind(null, oe, true, l)),
          (l.dispatch = t),
          [e, t]
        );
      },
      useMemoCache: Oo,
      useCacheRefresh: function () {
        return (Zt().memoizedState = G0.bind(null, oe));
      },
      useEffectEvent: function (e) {
        var t = Zt(),
          l = { impl: e };
        return (
          (t.memoizedState = l),
          function () {
            if ((De & 2) !== 0) throw Error(r(440));
            return l.impl.apply(void 0, arguments);
          }
        );
      },
    },
    Xo = {
      readContext: Ct2,
      use: Gc,
      useCallback: rd,
      useContext: Ct2,
      useEffect: Bo,
      useImperativeHandle: fd,
      useInsertionEffect: cd,
      useLayoutEffect: sd,
      useMemo: dd,
      useReducer: Yc,
      useRef: nd,
      useState: function () {
        return Yc(za);
      },
      useDebugValue: Ho,
      useDeferredValue: function (e, t) {
        var l = ut2();
        return md(l, He.memoizedState, e, t);
      },
      useTransition: function () {
        var e = Yc(za)[0],
          t = ut2().memoizedState;
        return [typeof e == "boolean" ? e : _i(e), t];
      },
      useSyncExternalStore: Vr,
      useId: vd,
      useHostTransitionStatus: Yo,
      useFormState: td,
      useActionState: td,
      useOptimistic: function (e, t) {
        var l = ut2();
        return Jr(l, He, e, t);
      },
      useMemoCache: Oo,
      useCacheRefresh: bd,
    };
  Xo.useEffectEvent = id;
  var wd = {
    readContext: Ct2,
    use: Gc,
    useCallback: rd,
    useContext: Ct2,
    useEffect: Bo,
    useImperativeHandle: fd,
    useInsertionEffect: cd,
    useLayoutEffect: sd,
    useMemo: dd,
    useReducer: Co,
    useRef: nd,
    useState: function () {
      return Co(za);
    },
    useDebugValue: Ho,
    useDeferredValue: function (e, t) {
      var l = ut2();
      return He === null ? qo(l, e, t) : md(l, He.memoizedState, e, t);
    },
    useTransition: function () {
      var e = Co(za)[0],
        t = ut2().memoizedState;
      return [typeof e == "boolean" ? e : _i(e), t];
    },
    useSyncExternalStore: Vr,
    useId: vd,
    useHostTransitionStatus: Yo,
    useFormState: ad,
    useActionState: ad,
    useOptimistic: function (e, t) {
      var l = ut2();
      return He !== null
        ? Jr(l, He, e, t)
        : ((l.baseState = e), [e, l.queue.dispatch]);
    },
    useMemoCache: Oo,
    useCacheRefresh: bd,
  };
  wd.useEffectEvent = id;
  function Qo(e, t, l, a) {
    ((t = e.memoizedState),
      (l = l(a, t)),
      (l = l == null ? t : z({}, t, l)),
      (e.memoizedState = l),
      e.lanes === 0 && (e.updateQueue.baseState = l));
  }
  var ko = {
    enqueueSetState: function (e, t, l) {
      e = e._reactInternals;
      var a = vl(),
        n3 = on(a);
      ((n3.payload = t),
        l != null && (n3.callback = l),
        (t = fn(e, n3, a)),
        t !== null && (ll(t, e, a), bi(t, e, a)));
    },
    enqueueReplaceState: function (e, t, l) {
      e = e._reactInternals;
      var a = vl(),
        n3 = on(a);
      ((n3.tag = 1),
        (n3.payload = t),
        l != null && (n3.callback = l),
        (t = fn(e, n3, a)),
        t !== null && (ll(t, e, a), bi(t, e, a)));
    },
    enqueueForceUpdate: function (e, t) {
      e = e._reactInternals;
      var l = vl(),
        a = on(l);
      ((a.tag = 2),
        t != null && (a.callback = t),
        (t = fn(e, a, l)),
        t !== null && (ll(t, e, l), bi(t, e, l)));
    },
  };
  function Ed(e, t, l, a, n3, u, c) {
    return (
      (e = e.stateNode),
      typeof e.shouldComponentUpdate == "function"
        ? e.shouldComponentUpdate(a, u, c)
        : t.prototype && t.prototype.isPureReactComponent
          ? !Ql(l, a) || !Ql(n3, u)
          : true
    );
  }
  function Ad(e, t, l, a) {
    ((e = t.state),
      typeof t.componentWillReceiveProps == "function" &&
        t.componentWillReceiveProps(l, a),
      typeof t.UNSAFE_componentWillReceiveProps == "function" &&
        t.UNSAFE_componentWillReceiveProps(l, a),
      t.state !== e && ko.enqueueReplaceState(t, t.state, null));
  }
  function eu(e, t) {
    var l = t;
    if ("ref" in t) {
      l = {};
      for (var a in t) a !== "ref" && (l[a] = t[a]);
    }
    if ((e = e.defaultProps)) {
      l === t && (l = z({}, l));
      for (var n3 in e) l[n3] === void 0 && (l[n3] = e[n3]);
    }
    return l;
  }
  function Nd(e) {
    _c(e);
  }
  function Md(e) {}
  function Td(e) {
    _c(e);
  }
  function kc(e, t) {
    try {
      var l = e.onUncaughtError;
      l(t.value, { componentStack: t.stack });
    } catch (a) {
      setTimeout(function () {
        throw a;
      });
    }
  }
  function jd(e, t, l) {
    try {
      var a = e.onCaughtError;
      a(l.value, {
        componentStack: l.stack,
        errorBoundary: t.tag === 1 ? t.stateNode : null,
      });
    } catch (n3) {
      setTimeout(function () {
        throw n3;
      });
    }
  }
  function Zo(e, t, l) {
    return (
      (l = on(l)),
      (l.tag = 3),
      (l.payload = { element: null }),
      (l.callback = function () {
        kc(e, t);
      }),
      l
    );
  }
  function zd(e) {
    return ((e = on(e)), (e.tag = 3), e);
  }
  function Rd(e, t, l, a) {
    var n3 = l.type.getDerivedStateFromError;
    if (typeof n3 == "function") {
      var u = a.value;
      ((e.payload = function () {
        return n3(u);
      }),
        (e.callback = function () {
          jd(t, l, a);
        }));
    }
    var c = l.stateNode;
    c !== null &&
      typeof c.componentDidCatch == "function" &&
      (e.callback = function () {
        (jd(t, l, a),
          typeof n3 != "function" &&
            (gn === null
              ? (gn = /* @__PURE__ */ new Set([this]))
              : gn.add(this)));
        var f = a.stack;
        this.componentDidCatch(a.value, {
          componentStack: f !== null ? f : "",
        });
      });
  }
  function V0(e, t, l, a, n3) {
    if (
      ((l.flags |= 32768),
      a !== null && typeof a == "object" && typeof a.then == "function")
    ) {
      if (
        ((t = l.alternate),
        t !== null && wu(t, l, n3, true),
        (l = ml.current),
        l !== null)
      ) {
        switch (l.tag) {
          case 31:
          case 13:
            return (
              Rl === null
                ? as()
                : l.alternate === null && lt2 === 0 && (lt2 = 3),
              (l.flags &= -257),
              (l.flags |= 65536),
              (l.lanes = n3),
              a === Oc
                ? (l.flags |= 16384)
                : ((t = l.updateQueue),
                  t === null
                    ? (l.updateQueue = /* @__PURE__ */ new Set([a]))
                    : t.add(a),
                  bf(e, a, n3)),
              false
            );
          case 22:
            return (
              (l.flags |= 65536),
              a === Oc
                ? (l.flags |= 16384)
                : ((t = l.updateQueue),
                  t === null
                    ? ((t = {
                        transitions: null,
                        markerInstances: null,
                        retryQueue: /* @__PURE__ */ new Set([a]),
                      }),
                      (l.updateQueue = t))
                    : ((l = t.retryQueue),
                      l === null
                        ? (t.retryQueue = /* @__PURE__ */ new Set([a]))
                        : l.add(a)),
                  bf(e, a, n3)),
              false
            );
        }
        throw Error(r(435, l.tag));
      }
      return (bf(e, a, n3), as(), false);
    }
    if (Ee)
      return (
        (t = ml.current),
        t !== null
          ? ((t.flags & 65536) === 0 && (t.flags |= 256),
            (t.flags |= 65536),
            (t.lanes = n3),
            a !== fo && ((e = Error(r(422), { cause: a })), mi(Ml(e, l))))
          : (a !== fo && ((t = Error(r(423), { cause: a })), mi(Ml(t, l))),
            (e = e.current.alternate),
            (e.flags |= 65536),
            (n3 &= -n3),
            (e.lanes |= n3),
            (a = Ml(a, l)),
            (n3 = Zo(e.stateNode, a, n3)),
            _o(e, n3),
            lt2 !== 4 && (lt2 = 2)),
        false
      );
    var u = Error(r(520), { cause: a });
    if (
      ((u = Ml(u, l)),
      Oi === null ? (Oi = [u]) : Oi.push(u),
      lt2 !== 4 && (lt2 = 2),
      t === null)
    )
      return true;
    ((a = Ml(a, l)), (l = t));
    do {
      switch (l.tag) {
        case 3:
          return (
            (l.flags |= 65536),
            (e = n3 & -n3),
            (l.lanes |= e),
            (e = Zo(l.stateNode, a, e)),
            _o(l, e),
            false
          );
        case 1:
          if (
            ((t = l.type),
            (u = l.stateNode),
            (l.flags & 128) === 0 &&
              (typeof t.getDerivedStateFromError == "function" ||
                (u !== null &&
                  typeof u.componentDidCatch == "function" &&
                  (gn === null || !gn.has(u)))))
          )
            return (
              (l.flags |= 65536),
              (n3 &= -n3),
              (l.lanes |= n3),
              (n3 = zd(n3)),
              Rd(n3, e, l, a),
              _o(l, n3),
              false
            );
      }
      l = l.return;
    } while (l !== null);
    return false;
  }
  var Ko = Error(r(461)),
    yt2 = false;
  function Ut2(e, t, l, a) {
    t.child = e === null ? Ur(t, null, l, a) : In(t, e.child, l, a);
  }
  function Od(e, t, l, a, n3) {
    l = l.render;
    var u = t.ref;
    if ("ref" in a) {
      var c = {};
      for (var f in a) f !== "ref" && (c[f] = a[f]);
    } else c = a;
    return (
      Jn(t),
      (a = To(e, t, l, c, u, n3)),
      (f = jo()),
      e !== null && !yt2
        ? (zo(e, t, n3), Ra(e, t, n3))
        : (Ee && f && so(t), (t.flags |= 1), Ut2(e, t, a, n3), t.child)
    );
  }
  function Dd(e, t, l, a, n3) {
    if (e === null) {
      var u = l.type;
      return typeof u == "function" &&
        !uo(u) &&
        u.defaultProps === void 0 &&
        l.compare === null
        ? ((t.tag = 15), (t.type = u), Cd(e, t, u, a, n3))
        : ((e = Nc(l.type, null, a, t, t.mode, n3)),
          (e.ref = t.ref),
          (e.return = t),
          (t.child = e));
    }
    if (((u = e.child), !tf(e, n3))) {
      var c = u.memoizedProps;
      if (
        ((l = l.compare), (l = l !== null ? l : Ql), l(c, a) && e.ref === t.ref)
      )
        return Ra(e, t, n3);
    }
    return (
      (t.flags |= 1),
      (e = Aa(u, a)),
      (e.ref = t.ref),
      (e.return = t),
      (t.child = e)
    );
  }
  function Cd(e, t, l, a, n3) {
    if (e !== null) {
      var u = e.memoizedProps;
      if (Ql(u, a) && e.ref === t.ref)
        if (((yt2 = false), (t.pendingProps = a = u), tf(e, n3)))
          (e.flags & 131072) !== 0 && (yt2 = true);
        else return ((t.lanes = e.lanes), Ra(e, t, n3));
    }
    return Jo(e, t, l, a, n3);
  }
  function Ud(e, t, l, a) {
    var n3 = a.children,
      u = e !== null ? e.memoizedState : null;
    if (
      (e === null &&
        t.stateNode === null &&
        (t.stateNode = {
          _visibility: 1,
          _pendingMarkers: null,
          _retryCache: null,
          _transitions: null,
        }),
      a.mode === "hidden")
    ) {
      if ((t.flags & 128) !== 0) {
        if (((u = u !== null ? u.baseLanes | l : l), e !== null)) {
          for (a = t.child = e.child, n3 = 0; a !== null;)
            ((n3 = n3 | a.lanes | a.childLanes), (a = a.sibling));
          a = n3 & ~u;
        } else ((a = 0), (t.child = null));
        return Ld(e, t, u, l, a);
      }
      if ((l & 536870912) !== 0)
        ((t.memoizedState = { baseLanes: 0, cachePool: null }),
          e !== null && zc(t, u !== null ? u.cachePool : null),
          u !== null ? Hr(t, u) : Eo(),
          qr(t));
      else
        return (
          (a = t.lanes = 536870912),
          Ld(e, t, u !== null ? u.baseLanes | l : l, l, a)
        );
    } else
      u !== null
        ? (zc(t, u.cachePool), Hr(t, u), dn(), (t.memoizedState = null))
        : (e !== null && zc(t, null), Eo(), dn());
    return (Ut2(e, t, n3, l), t.child);
  }
  function Ai(e, t) {
    return (
      (e !== null && e.tag === 22) ||
        t.stateNode !== null ||
        (t.stateNode = {
          _visibility: 1,
          _pendingMarkers: null,
          _retryCache: null,
          _transitions: null,
        }),
      t.sibling
    );
  }
  function Ld(e, t, l, a, n3) {
    var u = bo();
    return (
      (u = u === null ? null : { parent: mt2._currentValue, pool: u }),
      (t.memoizedState = { baseLanes: l, cachePool: u }),
      e !== null && zc(t, null),
      Eo(),
      qr(t),
      e !== null && wu(e, t, a, true),
      (t.childLanes = n3),
      null
    );
  }
  function Zc(e, t) {
    return (
      (t = Jc({ mode: t.mode, children: t.children }, e.mode)),
      (t.ref = e.ref),
      (e.child = t),
      (t.return = e),
      t
    );
  }
  function Bd(e, t, l) {
    return (
      In(t, e.child, null, l),
      (e = Zc(t, t.pendingProps)),
      (e.flags |= 2),
      hl(t),
      (t.memoizedState = null),
      e
    );
  }
  function X0(e, t, l) {
    var a = t.pendingProps,
      n3 = (t.flags & 128) !== 0;
    if (((t.flags &= -129), e === null)) {
      if (Ee) {
        if (a.mode === "hidden")
          return ((e = Zc(t, a)), (t.lanes = 536870912), Ai(null, e));
        if (
          (No(t),
          (e = ke)
            ? ((e = $m(e, zl)),
              (e = e !== null && e.data === "&" ? e : null),
              e !== null &&
                ((t.memoizedState = {
                  dehydrated: e,
                  treeContext: an !== null ? { id: na, overflow: ua } : null,
                  retryLane: 536870912,
                  hydrationErrors: null,
                }),
                (l = Sr(e)),
                (l.return = t),
                (t.child = l),
                (Dt2 = t),
                (ke = null)))
            : (e = null),
          e === null)
        )
          throw un(t);
        return ((t.lanes = 536870912), null);
      }
      return Zc(t, a);
    }
    var u = e.memoizedState;
    if (u !== null) {
      var c = u.dehydrated;
      if ((No(t), n3))
        if (t.flags & 256) ((t.flags &= -257), (t = Bd(e, t, l)));
        else if (t.memoizedState !== null)
          ((t.child = e.child), (t.flags |= 128), (t = null));
        else throw Error(r(558));
      else if (
        (yt2 || wu(e, t, l, false), (n3 = (l & e.childLanes) !== 0), yt2 || n3)
      ) {
        if (
          ((a = Ye),
          a !== null && ((c = Qa(a, l)), c !== 0 && c !== u.retryLane))
        )
          throw ((u.retryLane = c), Qn(e, c), ll(a, e, c), Ko);
        (as(), (t = Bd(e, t, l)));
      } else
        ((e = u.treeContext),
          (ke = Ol(c.nextSibling)),
          (Dt2 = t),
          (Ee = true),
          (nn = null),
          (zl = false),
          e !== null && wr(t, e),
          (t = Zc(t, a)),
          (t.flags |= 4096));
      return t;
    }
    return (
      (e = Aa(e.child, { mode: a.mode, children: a.children })),
      (e.ref = t.ref),
      (t.child = e),
      (e.return = t),
      e
    );
  }
  function Kc(e, t) {
    var l = t.ref;
    if (l === null) e !== null && e.ref !== null && (t.flags |= 4194816);
    else {
      if (typeof l != "function" && typeof l != "object") throw Error(r(284));
      (e === null || e.ref !== l) && (t.flags |= 4194816);
    }
  }
  function Jo(e, t, l, a, n3) {
    return (
      Jn(t),
      (l = To(e, t, l, a, void 0, n3)),
      (a = jo()),
      e !== null && !yt2
        ? (zo(e, t, n3), Ra(e, t, n3))
        : (Ee && a && so(t), (t.flags |= 1), Ut2(e, t, l, n3), t.child)
    );
  }
  function Hd(e, t, l, a, n3, u) {
    return (
      Jn(t),
      (t.updateQueue = null),
      (l = Yr(t, a, l, n3)),
      Gr(e),
      (a = jo()),
      e !== null && !yt2
        ? (zo(e, t, u), Ra(e, t, u))
        : (Ee && a && so(t), (t.flags |= 1), Ut2(e, t, l, u), t.child)
    );
  }
  function qd(e, t, l, a, n3) {
    if ((Jn(t), t.stateNode === null)) {
      var u = pu,
        c = l.contextType;
      (typeof c == "object" && c !== null && (u = Ct2(c)),
        (u = new l(a, u)),
        (t.memoizedState =
          u.state !== null && u.state !== void 0 ? u.state : null),
        (u.updater = ko),
        (t.stateNode = u),
        (u._reactInternals = t),
        (u = t.stateNode),
        (u.props = a),
        (u.state = t.memoizedState),
        (u.refs = {}),
        So(t),
        (c = l.contextType),
        (u.context = typeof c == "object" && c !== null ? Ct2(c) : pu),
        (u.state = t.memoizedState),
        (c = l.getDerivedStateFromProps),
        typeof c == "function" && (Qo(t, l, c, a), (u.state = t.memoizedState)),
        typeof l.getDerivedStateFromProps == "function" ||
          typeof u.getSnapshotBeforeUpdate == "function" ||
          (typeof u.UNSAFE_componentWillMount != "function" &&
            typeof u.componentWillMount != "function") ||
          ((c = u.state),
          typeof u.componentWillMount == "function" && u.componentWillMount(),
          typeof u.UNSAFE_componentWillMount == "function" &&
            u.UNSAFE_componentWillMount(),
          c !== u.state && ko.enqueueReplaceState(u, u.state, null),
          Si(t, a, u, n3),
          pi(),
          (u.state = t.memoizedState)),
        typeof u.componentDidMount == "function" && (t.flags |= 4194308),
        (a = true));
    } else if (e === null) {
      u = t.stateNode;
      var f = t.memoizedProps,
        y2 = eu(l, f);
      u.props = y2;
      var w = u.context,
        j = l.contextType;
      ((c = pu), typeof j == "object" && j !== null && (c = Ct2(j)));
      var C = l.getDerivedStateFromProps;
      ((j =
        typeof C == "function" ||
        typeof u.getSnapshotBeforeUpdate == "function"),
        (f = t.pendingProps !== f),
        j ||
          (typeof u.UNSAFE_componentWillReceiveProps != "function" &&
            typeof u.componentWillReceiveProps != "function") ||
          ((f || w !== c) && Ad(t, u, a, c)),
        (sn = false));
      var N = t.memoizedState;
      ((u.state = N),
        Si(t, a, u, n3),
        pi(),
        (w = t.memoizedState),
        f || N !== w || sn
          ? (typeof C == "function" && (Qo(t, l, C, a), (w = t.memoizedState)),
            (y2 = sn || Ed(t, l, y2, a, N, w, c))
              ? (j ||
                  (typeof u.UNSAFE_componentWillMount != "function" &&
                    typeof u.componentWillMount != "function") ||
                  (typeof u.componentWillMount == "function" &&
                    u.componentWillMount(),
                  typeof u.UNSAFE_componentWillMount == "function" &&
                    u.UNSAFE_componentWillMount()),
                typeof u.componentDidMount == "function" &&
                  (t.flags |= 4194308))
              : (typeof u.componentDidMount == "function" &&
                  (t.flags |= 4194308),
                (t.memoizedProps = a),
                (t.memoizedState = w)),
            (u.props = a),
            (u.state = w),
            (u.context = c),
            (a = y2))
          : (typeof u.componentDidMount == "function" && (t.flags |= 4194308),
            (a = false)));
    } else {
      ((u = t.stateNode),
        xo(e, t),
        (c = t.memoizedProps),
        (j = eu(l, c)),
        (u.props = j),
        (C = t.pendingProps),
        (N = u.context),
        (w = l.contextType),
        (y2 = pu),
        typeof w == "object" && w !== null && (y2 = Ct2(w)),
        (f = l.getDerivedStateFromProps),
        (w =
          typeof f == "function" ||
          typeof u.getSnapshotBeforeUpdate == "function") ||
          (typeof u.UNSAFE_componentWillReceiveProps != "function" &&
            typeof u.componentWillReceiveProps != "function") ||
          ((c !== C || N !== y2) && Ad(t, u, a, y2)),
        (sn = false),
        (N = t.memoizedState),
        (u.state = N),
        Si(t, a, u, n3),
        pi());
      var M = t.memoizedState;
      c !== C ||
      N !== M ||
      sn ||
      (e !== null && e.dependencies !== null && Tc(e.dependencies))
        ? (typeof f == "function" && (Qo(t, l, f, a), (M = t.memoizedState)),
          (j =
            sn ||
            Ed(t, l, j, a, N, M, y2) ||
            (e !== null && e.dependencies !== null && Tc(e.dependencies)))
            ? (w ||
                (typeof u.UNSAFE_componentWillUpdate != "function" &&
                  typeof u.componentWillUpdate != "function") ||
                (typeof u.componentWillUpdate == "function" &&
                  u.componentWillUpdate(a, M, y2),
                typeof u.UNSAFE_componentWillUpdate == "function" &&
                  u.UNSAFE_componentWillUpdate(a, M, y2)),
              typeof u.componentDidUpdate == "function" && (t.flags |= 4),
              typeof u.getSnapshotBeforeUpdate == "function" &&
                (t.flags |= 1024))
            : (typeof u.componentDidUpdate != "function" ||
                (c === e.memoizedProps && N === e.memoizedState) ||
                (t.flags |= 4),
              typeof u.getSnapshotBeforeUpdate != "function" ||
                (c === e.memoizedProps && N === e.memoizedState) ||
                (t.flags |= 1024),
              (t.memoizedProps = a),
              (t.memoizedState = M)),
          (u.props = a),
          (u.state = M),
          (u.context = y2),
          (a = j))
        : (typeof u.componentDidUpdate != "function" ||
            (c === e.memoizedProps && N === e.memoizedState) ||
            (t.flags |= 4),
          typeof u.getSnapshotBeforeUpdate != "function" ||
            (c === e.memoizedProps && N === e.memoizedState) ||
            (t.flags |= 1024),
          (a = false));
    }
    return (
      (u = a),
      Kc(e, t),
      (a = (t.flags & 128) !== 0),
      u || a
        ? ((u = t.stateNode),
          (l =
            a && typeof l.getDerivedStateFromError != "function"
              ? null
              : u.render()),
          (t.flags |= 1),
          e !== null && a
            ? ((t.child = In(t, e.child, null, n3)),
              (t.child = In(t, null, l, n3)))
            : Ut2(e, t, l, n3),
          (t.memoizedState = u.state),
          (e = t.child))
        : (e = Ra(e, t, n3)),
      e
    );
  }
  function Gd(e, t, l, a) {
    return (Zn(), (t.flags |= 256), Ut2(e, t, l, a), t.child);
  }
  var $o = {
    dehydrated: null,
    treeContext: null,
    retryLane: 0,
    hydrationErrors: null,
  };
  function Fo(e) {
    return { baseLanes: e, cachePool: jr() };
  }
  function Wo(e, t, l) {
    return ((e = e !== null ? e.childLanes & ~l : 0), t && (e |= gl), e);
  }
  function Yd(e, t, l) {
    var a = t.pendingProps,
      n3 = false,
      u = (t.flags & 128) !== 0,
      c;
    if (
      ((c = u) ||
        (c =
          e !== null && e.memoizedState === null
            ? false
            : (nt2.current & 2) !== 0),
      c && ((n3 = true), (t.flags &= -129)),
      (c = (t.flags & 32) !== 0),
      (t.flags &= -33),
      e === null)
    ) {
      if (Ee) {
        if (
          (n3 ? rn(t) : dn(),
          (e = ke)
            ? ((e = $m(e, zl)),
              (e = e !== null && e.data !== "&" ? e : null),
              e !== null &&
                ((t.memoizedState = {
                  dehydrated: e,
                  treeContext: an !== null ? { id: na, overflow: ua } : null,
                  retryLane: 536870912,
                  hydrationErrors: null,
                }),
                (l = Sr(e)),
                (l.return = t),
                (t.child = l),
                (Dt2 = t),
                (ke = null)))
            : (e = null),
          e === null)
        )
          throw un(t);
        return (Cf(e) ? (t.lanes = 32) : (t.lanes = 536870912), null);
      }
      var f = a.children;
      return (
        (a = a.fallback),
        n3
          ? (dn(),
            (n3 = t.mode),
            (f = Jc({ mode: "hidden", children: f }, n3)),
            (a = kn(a, n3, l, null)),
            (f.return = t),
            (a.return = t),
            (f.sibling = a),
            (t.child = f),
            (a = t.child),
            (a.memoizedState = Fo(l)),
            (a.childLanes = Wo(e, c, l)),
            (t.memoizedState = $o),
            Ai(null, a))
          : (rn(t), Io(t, f))
      );
    }
    var y2 = e.memoizedState;
    if (y2 !== null && ((f = y2.dehydrated), f !== null)) {
      if (u)
        t.flags & 256
          ? (rn(t), (t.flags &= -257), (t = Po(e, t, l)))
          : t.memoizedState !== null
            ? (dn(), (t.child = e.child), (t.flags |= 128), (t = null))
            : (dn(),
              (f = a.fallback),
              (n3 = t.mode),
              (a = Jc({ mode: "visible", children: a.children }, n3)),
              (f = kn(f, n3, l, null)),
              (f.flags |= 2),
              (a.return = t),
              (f.return = t),
              (a.sibling = f),
              (t.child = a),
              In(t, e.child, null, l),
              (a = t.child),
              (a.memoizedState = Fo(l)),
              (a.childLanes = Wo(e, c, l)),
              (t.memoizedState = $o),
              (t = Ai(null, a)));
      else if ((rn(t), Cf(f))) {
        if (((c = f.nextSibling && f.nextSibling.dataset), c)) var w = c.dgst;
        ((c = w),
          (a = Error(r(419))),
          (a.stack = ""),
          (a.digest = c),
          mi({ value: a, source: null, stack: null }),
          (t = Po(e, t, l)));
      } else if (
        (yt2 || wu(e, t, l, false), (c = (l & e.childLanes) !== 0), yt2 || c)
      ) {
        if (
          ((c = Ye),
          c !== null && ((a = Qa(c, l)), a !== 0 && a !== y2.retryLane))
        )
          throw ((y2.retryLane = a), Qn(e, a), ll(c, e, a), Ko);
        (Df(f) || as(), (t = Po(e, t, l)));
      } else
        Df(f)
          ? ((t.flags |= 192), (t.child = e.child), (t = null))
          : ((e = y2.treeContext),
            (ke = Ol(f.nextSibling)),
            (Dt2 = t),
            (Ee = true),
            (nn = null),
            (zl = false),
            e !== null && wr(t, e),
            (t = Io(t, a.children)),
            (t.flags |= 4096));
      return t;
    }
    return n3
      ? (dn(),
        (f = a.fallback),
        (n3 = t.mode),
        (y2 = e.child),
        (w = y2.sibling),
        (a = Aa(y2, { mode: "hidden", children: a.children })),
        (a.subtreeFlags = y2.subtreeFlags & 65011712),
        w !== null
          ? (f = Aa(w, f))
          : ((f = kn(f, n3, l, null)), (f.flags |= 2)),
        (f.return = t),
        (a.return = t),
        (a.sibling = f),
        (t.child = a),
        Ai(null, a),
        (a = t.child),
        (f = e.child.memoizedState),
        f === null
          ? (f = Fo(l))
          : ((n3 = f.cachePool),
            n3 !== null
              ? ((y2 = mt2._currentValue),
                (n3 = n3.parent !== y2 ? { parent: y2, pool: y2 } : n3))
              : (n3 = jr()),
            (f = { baseLanes: f.baseLanes | l, cachePool: n3 })),
        (a.memoizedState = f),
        (a.childLanes = Wo(e, c, l)),
        (t.memoizedState = $o),
        Ai(e.child, a))
      : (rn(t),
        (l = e.child),
        (e = l.sibling),
        (l = Aa(l, { mode: "visible", children: a.children })),
        (l.return = t),
        (l.sibling = null),
        e !== null &&
          ((c = t.deletions),
          c === null ? ((t.deletions = [e]), (t.flags |= 16)) : c.push(e)),
        (t.child = l),
        (t.memoizedState = null),
        l);
  }
  function Io(e, t) {
    return (
      (t = Jc({ mode: "visible", children: t }, e.mode)),
      (t.return = e),
      (e.child = t)
    );
  }
  function Jc(e, t) {
    return ((e = dl(22, e, null, t)), (e.lanes = 0), e);
  }
  function Po(e, t, l) {
    return (
      In(t, e.child, null, l),
      (e = Io(t, t.pendingProps.children)),
      (e.flags |= 2),
      (t.memoizedState = null),
      e
    );
  }
  function Vd(e, t, l) {
    e.lanes |= t;
    var a = e.alternate;
    (a !== null && (a.lanes |= t), ho(e.return, t, l));
  }
  function ef(e, t, l, a, n3, u) {
    var c = e.memoizedState;
    c === null
      ? (e.memoizedState = {
          isBackwards: t,
          rendering: null,
          renderingStartTime: 0,
          last: a,
          tail: l,
          tailMode: n3,
          treeForkCount: u,
        })
      : ((c.isBackwards = t),
        (c.rendering = null),
        (c.renderingStartTime = 0),
        (c.last = a),
        (c.tail = l),
        (c.tailMode = n3),
        (c.treeForkCount = u));
  }
  function Xd(e, t, l) {
    var a = t.pendingProps,
      n3 = a.revealOrder,
      u = a.tail;
    a = a.children;
    var c = nt2.current,
      f = (c & 2) !== 0;
    if (
      (f ? ((c = (c & 1) | 2), (t.flags |= 128)) : (c &= 1),
      te(nt2, c),
      Ut2(e, t, a, l),
      (a = Ee ? di : 0),
      !f && e !== null && (e.flags & 128) !== 0)
    )
      e: for (e = t.child; e !== null;) {
        if (e.tag === 13) e.memoizedState !== null && Vd(e, l, t);
        else if (e.tag === 19) Vd(e, l, t);
        else if (e.child !== null) {
          ((e.child.return = e), (e = e.child));
          continue;
        }
        if (e === t) break e;
        for (; e.sibling === null;) {
          if (e.return === null || e.return === t) break e;
          e = e.return;
        }
        ((e.sibling.return = e.return), (e = e.sibling));
      }
    switch (n3) {
      case "forwards":
        for (l = t.child, n3 = null; l !== null;)
          ((e = l.alternate),
            e !== null && Lc(e) === null && (n3 = l),
            (l = l.sibling));
        ((l = n3),
          l === null
            ? ((n3 = t.child), (t.child = null))
            : ((n3 = l.sibling), (l.sibling = null)),
          ef(t, false, n3, l, u, a));
        break;
      case "backwards":
      case "unstable_legacy-backwards":
        for (l = null, n3 = t.child, t.child = null; n3 !== null;) {
          if (((e = n3.alternate), e !== null && Lc(e) === null)) {
            t.child = n3;
            break;
          }
          ((e = n3.sibling), (n3.sibling = l), (l = n3), (n3 = e));
        }
        ef(t, true, l, null, u, a);
        break;
      case "together":
        ef(t, false, null, null, void 0, a);
        break;
      default:
        t.memoizedState = null;
    }
    return t.child;
  }
  function Ra(e, t, l) {
    if (
      (e !== null && (t.dependencies = e.dependencies),
      (yn |= t.lanes),
      (l & t.childLanes) === 0)
    )
      if (e !== null) {
        if ((wu(e, t, l, false), (l & t.childLanes) === 0)) return null;
      } else return null;
    if (e !== null && t.child !== e.child) throw Error(r(153));
    if (t.child !== null) {
      for (
        e = t.child, l = Aa(e, e.pendingProps), t.child = l, l.return = t;
        e.sibling !== null;
      )
        ((e = e.sibling),
          (l = l.sibling = Aa(e, e.pendingProps)),
          (l.return = t));
      l.sibling = null;
    }
    return t.child;
  }
  function tf(e, t) {
    return (e.lanes & t) !== 0
      ? true
      : ((e = e.dependencies), !!(e !== null && Tc(e)));
  }
  function Q0(e, t, l) {
    switch (t.tag) {
      case 3:
        (bt2(t, t.stateNode.containerInfo),
          cn(t, mt2, e.memoizedState.cache),
          Zn());
        break;
      case 27:
      case 5:
        Va(t);
        break;
      case 4:
        bt2(t, t.stateNode.containerInfo);
        break;
      case 10:
        cn(t, t.type, t.memoizedProps.value);
        break;
      case 31:
        if (t.memoizedState !== null) return ((t.flags |= 128), No(t), null);
        break;
      case 13:
        var a = t.memoizedState;
        if (a !== null)
          return a.dehydrated !== null
            ? (rn(t), (t.flags |= 128), null)
            : (l & t.child.childLanes) !== 0
              ? Yd(e, t, l)
              : (rn(t), (e = Ra(e, t, l)), e !== null ? e.sibling : null);
        rn(t);
        break;
      case 19:
        var n3 = (e.flags & 128) !== 0;
        if (
          ((a = (l & t.childLanes) !== 0),
          a || (wu(e, t, l, false), (a = (l & t.childLanes) !== 0)),
          n3)
        ) {
          if (a) return Xd(e, t, l);
          t.flags |= 128;
        }
        if (
          ((n3 = t.memoizedState),
          n3 !== null &&
            ((n3.rendering = null), (n3.tail = null), (n3.lastEffect = null)),
          te(nt2, nt2.current),
          a)
        )
          break;
        return null;
      case 22:
        return ((t.lanes = 0), Ud(e, t, l, t.pendingProps));
      case 24:
        cn(t, mt2, e.memoizedState.cache);
    }
    return Ra(e, t, l);
  }
  function Qd(e, t, l) {
    if (e !== null)
      if (e.memoizedProps !== t.pendingProps) yt2 = true;
      else {
        if (!tf(e, l) && (t.flags & 128) === 0)
          return ((yt2 = false), Q0(e, t, l));
        yt2 = (e.flags & 131072) !== 0;
      }
    else ((yt2 = false), Ee && (t.flags & 1048576) !== 0 && _r(t, di, t.index));
    switch (((t.lanes = 0), t.tag)) {
      case 16:
        e: {
          var a = t.pendingProps;
          if (((e = Fn(t.elementType)), (t.type = e), typeof e == "function"))
            uo(e)
              ? ((a = eu(e, a)), (t.tag = 1), (t = qd(null, t, e, a, l)))
              : ((t.tag = 0), (t = Jo(null, t, e, a, l)));
          else {
            if (e != null) {
              var n3 = e.$$typeof;
              if (n3 === I2) {
                ((t.tag = 11), (t = Od(null, t, e, a, l)));
                break e;
              } else if (n3 === fe) {
                ((t.tag = 14), (t = Dd(null, t, e, a, l)));
                break e;
              }
            }
            throw ((t = Jl(e) || e), Error(r(306, t, "")));
          }
        }
        return t;
      case 0:
        return Jo(e, t, t.type, t.pendingProps, l);
      case 1:
        return ((a = t.type), (n3 = eu(a, t.pendingProps)), qd(e, t, a, n3, l));
      case 3:
        e: {
          if ((bt2(t, t.stateNode.containerInfo), e === null))
            throw Error(r(387));
          a = t.pendingProps;
          var u = t.memoizedState;
          ((n3 = u.element), xo(e, t), Si(t, a, null, l));
          var c = t.memoizedState;
          if (
            ((a = c.cache),
            cn(t, mt2, a),
            a !== u.cache && yo(t, [mt2], l, true),
            pi(),
            (a = c.element),
            u.isDehydrated)
          )
            if (
              ((u = { element: a, isDehydrated: false, cache: c.cache }),
              (t.updateQueue.baseState = u),
              (t.memoizedState = u),
              t.flags & 256)
            ) {
              t = Gd(e, t, a, l);
              break e;
            } else if (a !== n3) {
              ((n3 = Ml(Error(r(424)), t)), mi(n3), (t = Gd(e, t, a, l)));
              break e;
            } else
              for (
                e = t.stateNode.containerInfo,
                  e.nodeType === 9
                    ? (e = e.body)
                    : (e = e.nodeName === "HTML" ? e.ownerDocument.body : e),
                  ke = Ol(e.firstChild),
                  Dt2 = t,
                  Ee = true,
                  nn = null,
                  zl = true,
                  l = Ur(t, null, a, l),
                  t.child = l;
                l;
              )
                ((l.flags = (l.flags & -3) | 4096), (l = l.sibling));
          else {
            if ((Zn(), a === n3)) {
              t = Ra(e, t, l);
              break e;
            }
            Ut2(e, t, a, l);
          }
          t = t.child;
        }
        return t;
      case 26:
        return (
          Kc(e, t),
          e === null
            ? (l = th(t.type, null, t.pendingProps, null))
              ? (t.memoizedState = l)
              : Ee ||
                ((l = t.type),
                (e = t.pendingProps),
                (a = fs(je.current).createElement(l)),
                (a[ct2] = t),
                (a[et] = e),
                Lt2(a, l, e),
                st2(a),
                (t.stateNode = a))
            : (t.memoizedState = th(
                t.type,
                e.memoizedProps,
                t.pendingProps,
                e.memoizedState,
              )),
          null
        );
      case 27:
        return (
          Va(t),
          e === null &&
            Ee &&
            ((a = t.stateNode = Im(t.type, t.pendingProps, je.current)),
            (Dt2 = t),
            (zl = true),
            (n3 = ke),
            Sn(t.type) ? ((Uf = n3), (ke = Ol(a.firstChild))) : (ke = n3)),
          Ut2(e, t, t.pendingProps.children, l),
          Kc(e, t),
          e === null && (t.flags |= 4194304),
          t.child
        );
      case 5:
        return (
          e === null &&
            Ee &&
            ((n3 = a = ke) &&
              ((a = S1(a, t.type, t.pendingProps, zl)),
              a !== null
                ? ((t.stateNode = a),
                  (Dt2 = t),
                  (ke = Ol(a.firstChild)),
                  (zl = false),
                  (n3 = true))
                : (n3 = false)),
            n3 || un(t)),
          Va(t),
          (n3 = t.type),
          (u = t.pendingProps),
          (c = e !== null ? e.memoizedProps : null),
          (a = u.children),
          zf(n3, u) ? (a = null) : c !== null && zf(n3, c) && (t.flags |= 32),
          t.memoizedState !== null &&
            ((n3 = To(e, t, U0, null, null, l)), (Gi._currentValue = n3)),
          Kc(e, t),
          Ut2(e, t, a, l),
          t.child
        );
      case 6:
        return (
          e === null &&
            Ee &&
            ((e = l = ke) &&
              ((l = x1(l, t.pendingProps, zl)),
              l !== null
                ? ((t.stateNode = l), (Dt2 = t), (ke = null), (e = true))
                : (e = false)),
            e || un(t)),
          null
        );
      case 13:
        return Yd(e, t, l);
      case 4:
        return (
          bt2(t, t.stateNode.containerInfo),
          (a = t.pendingProps),
          e === null ? (t.child = In(t, null, a, l)) : Ut2(e, t, a, l),
          t.child
        );
      case 11:
        return Od(e, t, t.type, t.pendingProps, l);
      case 7:
        return (Ut2(e, t, t.pendingProps, l), t.child);
      case 8:
        return (Ut2(e, t, t.pendingProps.children, l), t.child);
      case 12:
        return (Ut2(e, t, t.pendingProps.children, l), t.child);
      case 10:
        return (
          (a = t.pendingProps),
          cn(t, t.type, a.value),
          Ut2(e, t, a.children, l),
          t.child
        );
      case 9:
        return (
          (n3 = t.type._context),
          (a = t.pendingProps.children),
          Jn(t),
          (n3 = Ct2(n3)),
          (a = a(n3)),
          (t.flags |= 1),
          Ut2(e, t, a, l),
          t.child
        );
      case 14:
        return Dd(e, t, t.type, t.pendingProps, l);
      case 15:
        return Cd(e, t, t.type, t.pendingProps, l);
      case 19:
        return Xd(e, t, l);
      case 31:
        return X0(e, t, l);
      case 22:
        return Ud(e, t, l, t.pendingProps);
      case 24:
        return (
          Jn(t),
          (a = Ct2(mt2)),
          e === null
            ? ((n3 = bo()),
              n3 === null &&
                ((n3 = Ye),
                (u = go()),
                (n3.pooledCache = u),
                u.refCount++,
                u !== null && (n3.pooledCacheLanes |= l),
                (n3 = u)),
              (t.memoizedState = { parent: a, cache: n3 }),
              So(t),
              cn(t, mt2, n3))
            : ((e.lanes & l) !== 0 && (xo(e, t), Si(t, null, null, l), pi()),
              (n3 = e.memoizedState),
              (u = t.memoizedState),
              n3.parent !== a
                ? ((n3 = { parent: a, cache: a }),
                  (t.memoizedState = n3),
                  t.lanes === 0 &&
                    (t.memoizedState = t.updateQueue.baseState = n3),
                  cn(t, mt2, a))
                : ((a = u.cache),
                  cn(t, mt2, a),
                  a !== n3.cache && yo(t, [mt2], l, true))),
          Ut2(e, t, t.pendingProps.children, l),
          t.child
        );
      case 29:
        throw t.pendingProps;
    }
    throw Error(r(156, t.tag));
  }
  function Oa(e) {
    e.flags |= 4;
  }
  function lf(e, t, l, a, n3) {
    if (((t = (e.mode & 32) !== 0) && (t = false), t)) {
      if (((e.flags |= 16777216), (n3 & 335544128) === n3))
        if (e.stateNode.complete) e.flags |= 8192;
        else if (vm()) e.flags |= 8192;
        else throw ((Wn = Oc), po);
    } else e.flags &= -16777217;
  }
  function kd(e, t) {
    if (t.type !== "stylesheet" || (t.state.loading & 4) !== 0)
      e.flags &= -16777217;
    else if (((e.flags |= 16777216), !ih(t)))
      if (vm()) e.flags |= 8192;
      else throw ((Wn = Oc), po);
  }
  function $c(e, t) {
    (t !== null && (e.flags |= 4),
      e.flags & 16384 &&
        ((t = e.tag !== 22 ? ec() : 536870912), (e.lanes |= t), (Uu |= t)));
  }
  function Ni(e, t) {
    if (!Ee)
      switch (e.tailMode) {
        case "hidden":
          t = e.tail;
          for (var l = null; t !== null;)
            (t.alternate !== null && (l = t), (t = t.sibling));
          l === null ? (e.tail = null) : (l.sibling = null);
          break;
        case "collapsed":
          l = e.tail;
          for (var a = null; l !== null;)
            (l.alternate !== null && (a = l), (l = l.sibling));
          a === null
            ? t || e.tail === null
              ? (e.tail = null)
              : (e.tail.sibling = null)
            : (a.sibling = null);
      }
  }
  function Ze(e) {
    var t = e.alternate !== null && e.alternate.child === e.child,
      l = 0,
      a = 0;
    if (t)
      for (var n3 = e.child; n3 !== null;)
        ((l |= n3.lanes | n3.childLanes),
          (a |= n3.subtreeFlags & 65011712),
          (a |= n3.flags & 65011712),
          (n3.return = e),
          (n3 = n3.sibling));
    else
      for (n3 = e.child; n3 !== null;)
        ((l |= n3.lanes | n3.childLanes),
          (a |= n3.subtreeFlags),
          (a |= n3.flags),
          (n3.return = e),
          (n3 = n3.sibling));
    return ((e.subtreeFlags |= a), (e.childLanes = l), t);
  }
  function k0(e, t, l) {
    var a = t.pendingProps;
    switch ((oo(t), t.tag)) {
      case 16:
      case 15:
      case 0:
      case 11:
      case 7:
      case 8:
      case 12:
      case 9:
      case 14:
        return (Ze(t), null);
      case 1:
        return (Ze(t), null);
      case 3:
        return (
          (l = t.stateNode),
          (a = null),
          e !== null && (a = e.memoizedState.cache),
          t.memoizedState.cache !== a && (t.flags |= 2048),
          Ta(mt2),
          Gt(),
          l.pendingContext &&
            ((l.context = l.pendingContext), (l.pendingContext = null)),
          (e === null || e.child === null) &&
            (_u(t)
              ? Oa(t)
              : e === null ||
                (e.memoizedState.isDehydrated && (t.flags & 256) === 0) ||
                ((t.flags |= 1024), ro())),
          Ze(t),
          null
        );
      case 26:
        var n3 = t.type,
          u = t.memoizedState;
        return (
          e === null
            ? (Oa(t),
              u !== null ? (Ze(t), kd(t, u)) : (Ze(t), lf(t, n3, null, a, l)))
            : u
              ? u !== e.memoizedState
                ? (Oa(t), Ze(t), kd(t, u))
                : (Ze(t), (t.flags &= -16777217))
              : ((e = e.memoizedProps),
                e !== a && Oa(t),
                Ze(t),
                lf(t, n3, e, a, l)),
          null
        );
      case 27:
        if (
          (fa(t),
          (l = je.current),
          (n3 = t.type),
          e !== null && t.stateNode != null)
        )
          e.memoizedProps !== a && Oa(t);
        else {
          if (!a) {
            if (t.stateNode === null) throw Error(r(166));
            return (Ze(t), null);
          }
          ((e = ge.current),
            _u(t) ? Er(t) : ((e = Im(n3, a, l)), (t.stateNode = e), Oa(t)));
        }
        return (Ze(t), null);
      case 5:
        if ((fa(t), (n3 = t.type), e !== null && t.stateNode != null))
          e.memoizedProps !== a && Oa(t);
        else {
          if (!a) {
            if (t.stateNode === null) throw Error(r(166));
            return (Ze(t), null);
          }
          if (((u = ge.current), _u(t))) Er(t);
          else {
            var c = fs(je.current);
            switch (u) {
              case 1:
                u = c.createElementNS("http://www.w3.org/2000/svg", n3);
                break;
              case 2:
                u = c.createElementNS("http://www.w3.org/1998/Math/MathML", n3);
                break;
              default:
                switch (n3) {
                  case "svg":
                    u = c.createElementNS("http://www.w3.org/2000/svg", n3);
                    break;
                  case "math":
                    u = c.createElementNS(
                      "http://www.w3.org/1998/Math/MathML",
                      n3,
                    );
                    break;
                  case "script":
                    ((u = c.createElement("div")),
                      (u.innerHTML = "<script><\/script>"),
                      (u = u.removeChild(u.firstChild)));
                    break;
                  case "select":
                    ((u =
                      typeof a.is == "string"
                        ? c.createElement("select", { is: a.is })
                        : c.createElement("select")),
                      a.multiple
                        ? (u.multiple = true)
                        : a.size && (u.size = a.size));
                    break;
                  default:
                    u =
                      typeof a.is == "string"
                        ? c.createElement(n3, { is: a.is })
                        : c.createElement(n3);
                }
            }
            ((u[ct2] = t), (u[et] = a));
            e: for (c = t.child; c !== null;) {
              if (c.tag === 5 || c.tag === 6) u.appendChild(c.stateNode);
              else if (c.tag !== 4 && c.tag !== 27 && c.child !== null) {
                ((c.child.return = c), (c = c.child));
                continue;
              }
              if (c === t) break e;
              for (; c.sibling === null;) {
                if (c.return === null || c.return === t) break e;
                c = c.return;
              }
              ((c.sibling.return = c.return), (c = c.sibling));
            }
            t.stateNode = u;
            e: switch ((Lt2(u, n3, a), n3)) {
              case "button":
              case "input":
              case "select":
              case "textarea":
                a = !!a.autoFocus;
                break e;
              case "img":
                a = true;
                break e;
              default:
                a = false;
            }
            a && Oa(t);
          }
        }
        return (
          Ze(t),
          lf(t, t.type, e === null ? null : e.memoizedProps, t.pendingProps, l),
          null
        );
      case 6:
        if (e && t.stateNode != null) e.memoizedProps !== a && Oa(t);
        else {
          if (typeof a != "string" && t.stateNode === null) throw Error(r(166));
          if (((e = je.current), _u(t))) {
            if (
              ((e = t.stateNode),
              (l = t.memoizedProps),
              (a = null),
              (n3 = Dt2),
              n3 !== null)
            )
              switch (n3.tag) {
                case 27:
                case 5:
                  a = n3.memoizedProps;
              }
            ((e[ct2] = t),
              (e = !!(
                e.nodeValue === l ||
                (a !== null && a.suppressHydrationWarning === true) ||
                Ym(e.nodeValue, l)
              )),
              e || un(t, true));
          } else
            ((e = fs(e).createTextNode(a)), (e[ct2] = t), (t.stateNode = e));
        }
        return (Ze(t), null);
      case 31:
        if (((l = t.memoizedState), e === null || e.memoizedState !== null)) {
          if (((a = _u(t)), l !== null)) {
            if (e === null) {
              if (!a) throw Error(r(318));
              if (
                ((e = t.memoizedState),
                (e = e !== null ? e.dehydrated : null),
                !e)
              )
                throw Error(r(557));
              e[ct2] = t;
            } else
              (Zn(),
                (t.flags & 128) === 0 && (t.memoizedState = null),
                (t.flags |= 4));
            (Ze(t), (e = false));
          } else
            ((l = ro()),
              e !== null &&
                e.memoizedState !== null &&
                (e.memoizedState.hydrationErrors = l),
              (e = true));
          if (!e) return t.flags & 256 ? (hl(t), t) : (hl(t), null);
          if ((t.flags & 128) !== 0) throw Error(r(558));
        }
        return (Ze(t), null);
      case 13:
        if (
          ((a = t.memoizedState),
          e === null ||
            (e.memoizedState !== null && e.memoizedState.dehydrated !== null))
        ) {
          if (((n3 = _u(t)), a !== null && a.dehydrated !== null)) {
            if (e === null) {
              if (!n3) throw Error(r(318));
              if (
                ((n3 = t.memoizedState),
                (n3 = n3 !== null ? n3.dehydrated : null),
                !n3)
              )
                throw Error(r(317));
              n3[ct2] = t;
            } else
              (Zn(),
                (t.flags & 128) === 0 && (t.memoizedState = null),
                (t.flags |= 4));
            (Ze(t), (n3 = false));
          } else
            ((n3 = ro()),
              e !== null &&
                e.memoizedState !== null &&
                (e.memoizedState.hydrationErrors = n3),
              (n3 = true));
          if (!n3) return t.flags & 256 ? (hl(t), t) : (hl(t), null);
        }
        return (
          hl(t),
          (t.flags & 128) !== 0
            ? ((t.lanes = l), t)
            : ((l = a !== null),
              (e = e !== null && e.memoizedState !== null),
              l &&
                ((a = t.child),
                (n3 = null),
                a.alternate !== null &&
                  a.alternate.memoizedState !== null &&
                  a.alternate.memoizedState.cachePool !== null &&
                  (n3 = a.alternate.memoizedState.cachePool.pool),
                (u = null),
                a.memoizedState !== null &&
                  a.memoizedState.cachePool !== null &&
                  (u = a.memoizedState.cachePool.pool),
                u !== n3 && (a.flags |= 2048)),
              l !== e && l && (t.child.flags |= 8192),
              $c(t, t.updateQueue),
              Ze(t),
              null)
        );
      case 4:
        return (Gt(), e === null && Af(t.stateNode.containerInfo), Ze(t), null);
      case 10:
        return (Ta(t.type), Ze(t), null);
      case 19:
        if ((Be(nt2), (a = t.memoizedState), a === null)) return (Ze(t), null);
        if (((n3 = (t.flags & 128) !== 0), (u = a.rendering), u === null))
          if (n3) Ni(a, false);
          else {
            if (lt2 !== 0 || (e !== null && (e.flags & 128) !== 0))
              for (e = t.child; e !== null;) {
                if (((u = Lc(e)), u !== null)) {
                  for (
                    t.flags |= 128,
                      Ni(a, false),
                      e = u.updateQueue,
                      t.updateQueue = e,
                      $c(t, e),
                      t.subtreeFlags = 0,
                      e = l,
                      l = t.child;
                    l !== null;
                  )
                    (pr(l, e), (l = l.sibling));
                  return (
                    te(nt2, (nt2.current & 1) | 2),
                    Ee && Na(t, a.treeForkCount),
                    t.child
                  );
                }
                e = e.sibling;
              }
            a.tail !== null &&
              pt2() > es &&
              ((t.flags |= 128),
              (n3 = true),
              Ni(a, false),
              (t.lanes = 4194304));
          }
        else {
          if (!n3)
            if (((e = Lc(u)), e !== null)) {
              if (
                ((t.flags |= 128),
                (n3 = true),
                (e = e.updateQueue),
                (t.updateQueue = e),
                $c(t, e),
                Ni(a, true),
                a.tail === null &&
                  a.tailMode === "hidden" &&
                  !u.alternate &&
                  !Ee)
              )
                return (Ze(t), null);
            } else
              2 * pt2() - a.renderingStartTime > es &&
                l !== 536870912 &&
                ((t.flags |= 128),
                (n3 = true),
                Ni(a, false),
                (t.lanes = 4194304));
          a.isBackwards
            ? ((u.sibling = t.child), (t.child = u))
            : ((e = a.last),
              e !== null ? (e.sibling = u) : (t.child = u),
              (a.last = u));
        }
        return a.tail !== null
          ? ((e = a.tail),
            (a.rendering = e),
            (a.tail = e.sibling),
            (a.renderingStartTime = pt2()),
            (e.sibling = null),
            (l = nt2.current),
            te(nt2, n3 ? (l & 1) | 2 : l & 1),
            Ee && Na(t, a.treeForkCount),
            e)
          : (Ze(t), null);
      case 22:
      case 23:
        return (
          hl(t),
          Ao(),
          (a = t.memoizedState !== null),
          e !== null
            ? (e.memoizedState !== null) !== a && (t.flags |= 8192)
            : a && (t.flags |= 8192),
          a
            ? (l & 536870912) !== 0 &&
              (t.flags & 128) === 0 &&
              (Ze(t), t.subtreeFlags & 6 && (t.flags |= 8192))
            : Ze(t),
          (l = t.updateQueue),
          l !== null && $c(t, l.retryQueue),
          (l = null),
          e !== null &&
            e.memoizedState !== null &&
            e.memoizedState.cachePool !== null &&
            (l = e.memoizedState.cachePool.pool),
          (a = null),
          t.memoizedState !== null &&
            t.memoizedState.cachePool !== null &&
            (a = t.memoizedState.cachePool.pool),
          a !== l && (t.flags |= 2048),
          e !== null && Be($n),
          null
        );
      case 24:
        return (
          (l = null),
          e !== null && (l = e.memoizedState.cache),
          t.memoizedState.cache !== l && (t.flags |= 2048),
          Ta(mt2),
          Ze(t),
          null
        );
      case 25:
        return null;
      case 30:
        return null;
    }
    throw Error(r(156, t.tag));
  }
  function Z0(e, t) {
    switch ((oo(t), t.tag)) {
      case 1:
        return (
          (e = t.flags),
          e & 65536 ? ((t.flags = (e & -65537) | 128), t) : null
        );
      case 3:
        return (
          Ta(mt2),
          Gt(),
          (e = t.flags),
          (e & 65536) !== 0 && (e & 128) === 0
            ? ((t.flags = (e & -65537) | 128), t)
            : null
        );
      case 26:
      case 27:
      case 5:
        return (fa(t), null);
      case 31:
        if (t.memoizedState !== null) {
          if ((hl(t), t.alternate === null)) throw Error(r(340));
          Zn();
        }
        return (
          (e = t.flags),
          e & 65536 ? ((t.flags = (e & -65537) | 128), t) : null
        );
      case 13:
        if (
          (hl(t), (e = t.memoizedState), e !== null && e.dehydrated !== null)
        ) {
          if (t.alternate === null) throw Error(r(340));
          Zn();
        }
        return (
          (e = t.flags),
          e & 65536 ? ((t.flags = (e & -65537) | 128), t) : null
        );
      case 19:
        return (Be(nt2), null);
      case 4:
        return (Gt(), null);
      case 10:
        return (Ta(t.type), null);
      case 22:
      case 23:
        return (
          hl(t),
          Ao(),
          e !== null && Be($n),
          (e = t.flags),
          e & 65536 ? ((t.flags = (e & -65537) | 128), t) : null
        );
      case 24:
        return (Ta(mt2), null);
      case 25:
        return null;
      default:
        return null;
    }
  }
  function Zd(e, t) {
    switch ((oo(t), t.tag)) {
      case 3:
        (Ta(mt2), Gt());
        break;
      case 26:
      case 27:
      case 5:
        fa(t);
        break;
      case 4:
        Gt();
        break;
      case 31:
        t.memoizedState !== null && hl(t);
        break;
      case 13:
        hl(t);
        break;
      case 19:
        Be(nt2);
        break;
      case 10:
        Ta(t.type);
        break;
      case 22:
      case 23:
        (hl(t), Ao(), e !== null && Be($n));
        break;
      case 24:
        Ta(mt2);
    }
  }
  function Mi(e, t) {
    try {
      var l = t.updateQueue,
        a = l !== null ? l.lastEffect : null;
      if (a !== null) {
        var n3 = a.next;
        l = n3;
        do {
          if ((l.tag & e) === e) {
            a = void 0;
            var u = l.create,
              c = l.inst;
            ((a = u()), (c.destroy = a));
          }
          l = l.next;
        } while (l !== n3);
      }
    } catch (f) {
      Le(t, t.return, f);
    }
  }
  function mn(e, t, l) {
    try {
      var a = t.updateQueue,
        n3 = a !== null ? a.lastEffect : null;
      if (n3 !== null) {
        var u = n3.next;
        a = u;
        do {
          if ((a.tag & e) === e) {
            var c = a.inst,
              f = c.destroy;
            if (f !== void 0) {
              ((c.destroy = void 0), (n3 = t));
              var y2 = l,
                w = f;
              try {
                w();
              } catch (j) {
                Le(n3, y2, j);
              }
            }
          }
          a = a.next;
        } while (a !== u);
      }
    } catch (j) {
      Le(t, t.return, j);
    }
  }
  function Kd(e) {
    var t = e.updateQueue;
    if (t !== null) {
      var l = e.stateNode;
      try {
        Br(t, l);
      } catch (a) {
        Le(e, e.return, a);
      }
    }
  }
  function Jd(e, t, l) {
    ((l.props = eu(e.type, e.memoizedProps)), (l.state = e.memoizedState));
    try {
      l.componentWillUnmount();
    } catch (a) {
      Le(e, t, a);
    }
  }
  function Ti(e, t) {
    try {
      var l = e.ref;
      if (l !== null) {
        switch (e.tag) {
          case 26:
          case 27:
          case 5:
            var a = e.stateNode;
            break;
          case 30:
            a = e.stateNode;
            break;
          default:
            a = e.stateNode;
        }
        typeof l == "function" ? (e.refCleanup = l(a)) : (l.current = a);
      }
    } catch (n3) {
      Le(e, t, n3);
    }
  }
  function ia(e, t) {
    var l = e.ref,
      a = e.refCleanup;
    if (l !== null)
      if (typeof a == "function")
        try {
          a();
        } catch (n3) {
          Le(e, t, n3);
        } finally {
          ((e.refCleanup = null),
            (e = e.alternate),
            e != null && (e.refCleanup = null));
        }
      else if (typeof l == "function")
        try {
          l(null);
        } catch (n3) {
          Le(e, t, n3);
        }
      else l.current = null;
  }
  function $d(e) {
    var t = e.type,
      l = e.memoizedProps,
      a = e.stateNode;
    try {
      e: switch (t) {
        case "button":
        case "input":
        case "select":
        case "textarea":
          l.autoFocus && a.focus();
          break e;
        case "img":
          l.src ? (a.src = l.src) : l.srcSet && (a.srcset = l.srcSet);
      }
    } catch (n3) {
      Le(e, e.return, n3);
    }
  }
  function af(e, t, l) {
    try {
      var a = e.stateNode;
      (h1(a, e.type, l, t), (a[et] = t));
    } catch (n3) {
      Le(e, e.return, n3);
    }
  }
  function Fd(e) {
    return (
      e.tag === 5 ||
      e.tag === 3 ||
      e.tag === 26 ||
      (e.tag === 27 && Sn(e.type)) ||
      e.tag === 4
    );
  }
  function nf(e) {
    e: for (;;) {
      for (; e.sibling === null;) {
        if (e.return === null || Fd(e.return)) return null;
        e = e.return;
      }
      for (
        e.sibling.return = e.return, e = e.sibling;
        e.tag !== 5 && e.tag !== 6 && e.tag !== 18;
      ) {
        if (
          (e.tag === 27 && Sn(e.type)) ||
          e.flags & 2 ||
          e.child === null ||
          e.tag === 4
        )
          continue e;
        ((e.child.return = e), (e = e.child));
      }
      if (!(e.flags & 2)) return e.stateNode;
    }
  }
  function uf(e, t, l) {
    var a = e.tag;
    if (a === 5 || a === 6)
      ((e = e.stateNode),
        t
          ? (l.nodeType === 9
              ? l.body
              : l.nodeName === "HTML"
                ? l.ownerDocument.body
                : l
            ).insertBefore(e, t)
          : ((t =
              l.nodeType === 9
                ? l.body
                : l.nodeName === "HTML"
                  ? l.ownerDocument.body
                  : l),
            t.appendChild(e),
            (l = l._reactRootContainer),
            l != null || t.onclick !== null || (t.onclick = Nt2)));
    else if (
      a !== 4 &&
      (a === 27 && Sn(e.type) && ((l = e.stateNode), (t = null)),
      (e = e.child),
      e !== null)
    )
      for (uf(e, t, l), e = e.sibling; e !== null;)
        (uf(e, t, l), (e = e.sibling));
  }
  function Fc(e, t, l) {
    var a = e.tag;
    if (a === 5 || a === 6)
      ((e = e.stateNode), t ? l.insertBefore(e, t) : l.appendChild(e));
    else if (
      a !== 4 &&
      (a === 27 && Sn(e.type) && (l = e.stateNode), (e = e.child), e !== null)
    )
      for (Fc(e, t, l), e = e.sibling; e !== null;)
        (Fc(e, t, l), (e = e.sibling));
  }
  function Wd(e) {
    var t = e.stateNode,
      l = e.memoizedProps;
    try {
      for (var a = e.type, n3 = t.attributes; n3.length;)
        t.removeAttributeNode(n3[0]);
      (Lt2(t, a, l), (t[ct2] = e), (t[et] = l));
    } catch (u) {
      Le(e, e.return, u);
    }
  }
  var Da = false,
    gt2 = false,
    cf = false,
    Id = typeof WeakSet == "function" ? WeakSet : Set,
    Tt2 = null;
  function K0(e, t) {
    if (((e = e.containerInfo), (Tf = vs), (e = fi(e)), tn(e))) {
      if ("selectionStart" in e)
        var l = { start: e.selectionStart, end: e.selectionEnd };
      else
        e: {
          l = ((l = e.ownerDocument) && l.defaultView) || window;
          var a = l.getSelection && l.getSelection();
          if (a && a.rangeCount !== 0) {
            l = a.anchorNode;
            var n3 = a.anchorOffset,
              u = a.focusNode;
            a = a.focusOffset;
            try {
              (l.nodeType, u.nodeType);
            } catch {
              l = null;
              break e;
            }
            var c = 0,
              f = -1,
              y2 = -1,
              w = 0,
              j = 0,
              C = e,
              N = null;
            t: for (;;) {
              for (
                var M;
                C !== l || (n3 !== 0 && C.nodeType !== 3) || (f = c + n3),
                  C !== u || (a !== 0 && C.nodeType !== 3) || (y2 = c + a),
                  C.nodeType === 3 && (c += C.nodeValue.length),
                  (M = C.firstChild) !== null;
              )
                ((N = C), (C = M));
              for (;;) {
                if (C === e) break t;
                if (
                  (N === l && ++w === n3 && (f = c),
                  N === u && ++j === a && (y2 = c),
                  (M = C.nextSibling) !== null)
                )
                  break;
                ((C = N), (N = C.parentNode));
              }
              C = M;
            }
            l = f === -1 || y2 === -1 ? null : { start: f, end: y2 };
          } else l = null;
        }
      l = l || { start: 0, end: 0 };
    } else l = null;
    for (
      jf = { focusedElem: e, selectionRange: l }, vs = false, Tt2 = t;
      Tt2 !== null;
    )
      if (
        ((t = Tt2), (e = t.child), (t.subtreeFlags & 1028) !== 0 && e !== null)
      )
        ((e.return = t), (Tt2 = e));
      else
        for (; Tt2 !== null;) {
          switch (((t = Tt2), (u = t.alternate), (e = t.flags), t.tag)) {
            case 0:
              if (
                (e & 4) !== 0 &&
                ((e = t.updateQueue),
                (e = e !== null ? e.events : null),
                e !== null)
              )
                for (l = 0; l < e.length; l++)
                  ((n3 = e[l]), (n3.ref.impl = n3.nextImpl));
              break;
            case 11:
            case 15:
              break;
            case 1:
              if ((e & 1024) !== 0 && u !== null) {
                ((e = void 0),
                  (l = t),
                  (n3 = u.memoizedProps),
                  (u = u.memoizedState),
                  (a = l.stateNode));
                try {
                  var J = eu(l.type, n3);
                  ((e = a.getSnapshotBeforeUpdate(J, u)),
                    (a.__reactInternalSnapshotBeforeUpdate = e));
                } catch (ne) {
                  Le(l, l.return, ne);
                }
              }
              break;
            case 3:
              if ((e & 1024) !== 0) {
                if (
                  ((e = t.stateNode.containerInfo), (l = e.nodeType), l === 9)
                )
                  Of(e);
                else if (l === 1)
                  switch (e.nodeName) {
                    case "HEAD":
                    case "HTML":
                    case "BODY":
                      Of(e);
                      break;
                    default:
                      e.textContent = "";
                  }
              }
              break;
            case 5:
            case 26:
            case 27:
            case 6:
            case 4:
            case 17:
              break;
            default:
              if ((e & 1024) !== 0) throw Error(r(163));
          }
          if (((e = t.sibling), e !== null)) {
            ((e.return = t.return), (Tt2 = e));
            break;
          }
          Tt2 = t.return;
        }
  }
  function Pd(e, t, l) {
    var a = l.flags;
    switch (l.tag) {
      case 0:
      case 11:
      case 15:
        (Ua(e, l), a & 4 && Mi(5, l));
        break;
      case 1:
        if ((Ua(e, l), a & 4))
          if (((e = l.stateNode), t === null))
            try {
              e.componentDidMount();
            } catch (c) {
              Le(l, l.return, c);
            }
          else {
            var n3 = eu(l.type, t.memoizedProps);
            t = t.memoizedState;
            try {
              e.componentDidUpdate(
                n3,
                t,
                e.__reactInternalSnapshotBeforeUpdate,
              );
            } catch (c) {
              Le(l, l.return, c);
            }
          }
        (a & 64 && Kd(l), a & 512 && Ti(l, l.return));
        break;
      case 3:
        if ((Ua(e, l), a & 64 && ((e = l.updateQueue), e !== null))) {
          if (((t = null), l.child !== null))
            switch (l.child.tag) {
              case 27:
              case 5:
                t = l.child.stateNode;
                break;
              case 1:
                t = l.child.stateNode;
            }
          try {
            Br(e, t);
          } catch (c) {
            Le(l, l.return, c);
          }
        }
        break;
      case 27:
        t === null && a & 4 && Wd(l);
      case 26:
      case 5:
        (Ua(e, l), t === null && a & 4 && $d(l), a & 512 && Ti(l, l.return));
        break;
      case 12:
        Ua(e, l);
        break;
      case 31:
        (Ua(e, l), a & 4 && lm(e, l));
        break;
      case 13:
        (Ua(e, l),
          a & 4 && am(e, l),
          a & 64 &&
            ((e = l.memoizedState),
            e !== null &&
              ((e = e.dehydrated),
              e !== null && ((l = l1.bind(null, l)), _1(e, l)))));
        break;
      case 22:
        if (((a = l.memoizedState !== null || Da), !a)) {
          ((t = (t !== null && t.memoizedState !== null) || gt2), (n3 = Da));
          var u = gt2;
          ((Da = a),
            (gt2 = t) && !u
              ? La(e, l, (l.subtreeFlags & 8772) !== 0)
              : Ua(e, l),
            (Da = n3),
            (gt2 = u));
        }
        break;
      case 30:
        break;
      default:
        Ua(e, l);
    }
  }
  function em(e) {
    var t = e.alternate;
    (t !== null && ((e.alternate = null), em(t)),
      (e.child = null),
      (e.deletions = null),
      (e.sibling = null),
      e.tag === 5 && ((t = e.stateNode), t !== null && iu(t)),
      (e.stateNode = null),
      (e.return = null),
      (e.dependencies = null),
      (e.memoizedProps = null),
      (e.memoizedState = null),
      (e.pendingProps = null),
      (e.stateNode = null),
      (e.updateQueue = null));
  }
  var $e = null,
    It2 = false;
  function Ca(e, t, l) {
    for (l = l.child; l !== null;) (tm(e, t, l), (l = l.sibling));
  }
  function tm(e, t, l) {
    if (xe && typeof xe.onCommitFiberUnmount == "function")
      try {
        xe.onCommitFiberUnmount(Ce, l);
      } catch {}
    switch (l.tag) {
      case 26:
        (gt2 || ia(l, t),
          Ca(e, t, l),
          l.memoizedState
            ? l.memoizedState.count--
            : l.stateNode && ((l = l.stateNode), l.parentNode.removeChild(l)));
        break;
      case 27:
        gt2 || ia(l, t);
        var a = $e,
          n3 = It2;
        (Sn(l.type) && (($e = l.stateNode), (It2 = false)),
          Ca(e, t, l),
          Bi(l.stateNode),
          ($e = a),
          (It2 = n3));
        break;
      case 5:
        gt2 || ia(l, t);
      case 6:
        if (
          ((a = $e),
          (n3 = It2),
          ($e = null),
          Ca(e, t, l),
          ($e = a),
          (It2 = n3),
          $e !== null)
        )
          if (It2)
            try {
              ($e.nodeType === 9
                ? $e.body
                : $e.nodeName === "HTML"
                  ? $e.ownerDocument.body
                  : $e
              ).removeChild(l.stateNode);
            } catch (u) {
              Le(l, t, u);
            }
          else
            try {
              $e.removeChild(l.stateNode);
            } catch (u) {
              Le(l, t, u);
            }
        break;
      case 18:
        $e !== null &&
          (It2
            ? ((e = $e),
              Km(
                e.nodeType === 9
                  ? e.body
                  : e.nodeName === "HTML"
                    ? e.ownerDocument.body
                    : e,
                l.stateNode,
              ),
              Xu(e))
            : Km($e, l.stateNode));
        break;
      case 4:
        ((a = $e),
          (n3 = It2),
          ($e = l.stateNode.containerInfo),
          (It2 = true),
          Ca(e, t, l),
          ($e = a),
          (It2 = n3));
        break;
      case 0:
      case 11:
      case 14:
      case 15:
        (mn(2, l, t), gt2 || mn(4, l, t), Ca(e, t, l));
        break;
      case 1:
        (gt2 ||
          (ia(l, t),
          (a = l.stateNode),
          typeof a.componentWillUnmount == "function" && Jd(l, t, a)),
          Ca(e, t, l));
        break;
      case 21:
        Ca(e, t, l);
        break;
      case 22:
        ((gt2 = (a = gt2) || l.memoizedState !== null), Ca(e, t, l), (gt2 = a));
        break;
      default:
        Ca(e, t, l);
    }
  }
  function lm(e, t) {
    if (
      t.memoizedState === null &&
      ((e = t.alternate), e !== null && ((e = e.memoizedState), e !== null))
    ) {
      e = e.dehydrated;
      try {
        Xu(e);
      } catch (l) {
        Le(t, t.return, l);
      }
    }
  }
  function am(e, t) {
    if (
      t.memoizedState === null &&
      ((e = t.alternate),
      e !== null &&
        ((e = e.memoizedState), e !== null && ((e = e.dehydrated), e !== null)))
    )
      try {
        Xu(e);
      } catch (l) {
        Le(t, t.return, l);
      }
  }
  function J0(e) {
    switch (e.tag) {
      case 31:
      case 13:
      case 19:
        var t = e.stateNode;
        return (t === null && (t = e.stateNode = new Id()), t);
      case 22:
        return (
          (e = e.stateNode),
          (t = e._retryCache),
          t === null && (t = e._retryCache = new Id()),
          t
        );
      default:
        throw Error(r(435, e.tag));
    }
  }
  function Wc(e, t) {
    var l = J0(e);
    t.forEach(function (a) {
      if (!l.has(a)) {
        l.add(a);
        var n3 = a1.bind(null, e, a);
        a.then(n3, n3);
      }
    });
  }
  function Pt2(e, t) {
    var l = t.deletions;
    if (l !== null)
      for (var a = 0; a < l.length; a++) {
        var n3 = l[a],
          u = e,
          c = t,
          f = c;
        e: for (; f !== null;) {
          switch (f.tag) {
            case 27:
              if (Sn(f.type)) {
                (($e = f.stateNode), (It2 = false));
                break e;
              }
              break;
            case 5:
              (($e = f.stateNode), (It2 = false));
              break e;
            case 3:
            case 4:
              (($e = f.stateNode.containerInfo), (It2 = true));
              break e;
          }
          f = f.return;
        }
        if ($e === null) throw Error(r(160));
        (tm(u, c, n3),
          ($e = null),
          (It2 = false),
          (u = n3.alternate),
          u !== null && (u.return = null),
          (n3.return = null));
      }
    if (t.subtreeFlags & 13886)
      for (t = t.child; t !== null;) (nm(t, e), (t = t.sibling));
  }
  var Zl = null;
  function nm(e, t) {
    var l = e.alternate,
      a = e.flags;
    switch (e.tag) {
      case 0:
      case 11:
      case 14:
      case 15:
        (Pt2(t, e),
          el(e),
          a & 4 && (mn(3, e, e.return), Mi(3, e), mn(5, e, e.return)));
        break;
      case 1:
        (Pt2(t, e),
          el(e),
          a & 512 && (gt2 || l === null || ia(l, l.return)),
          a & 64 &&
            Da &&
            ((e = e.updateQueue),
            e !== null &&
              ((a = e.callbacks),
              a !== null &&
                ((l = e.shared.hiddenCallbacks),
                (e.shared.hiddenCallbacks = l === null ? a : l.concat(a))))));
        break;
      case 26:
        var n3 = Zl;
        if (
          (Pt2(t, e),
          el(e),
          a & 512 && (gt2 || l === null || ia(l, l.return)),
          a & 4)
        ) {
          var u = l !== null ? l.memoizedState : null;
          if (((a = e.memoizedState), l === null))
            if (a === null)
              if (e.stateNode === null) {
                e: {
                  ((a = e.type),
                    (l = e.memoizedProps),
                    (n3 = n3.ownerDocument || n3));
                  t: switch (a) {
                    case "title":
                      ((u = n3.getElementsByTagName("title")[0]),
                        (!u ||
                          u[Wl] ||
                          u[ct2] ||
                          u.namespaceURI === "http://www.w3.org/2000/svg" ||
                          u.hasAttribute("itemprop")) &&
                          ((u = n3.createElement(a)),
                          n3.head.insertBefore(
                            u,
                            n3.querySelector("head > title"),
                          )),
                        Lt2(u, a, l),
                        (u[ct2] = e),
                        st2(u),
                        (a = u));
                      break e;
                    case "link":
                      var c = nh("link", "href", n3).get(a + (l.href || ""));
                      if (c) {
                        for (var f = 0; f < c.length; f++)
                          if (
                            ((u = c[f]),
                            u.getAttribute("href") ===
                              (l.href == null || l.href === ""
                                ? null
                                : l.href) &&
                              u.getAttribute("rel") ===
                                (l.rel == null ? null : l.rel) &&
                              u.getAttribute("title") ===
                                (l.title == null ? null : l.title) &&
                              u.getAttribute("crossorigin") ===
                                (l.crossOrigin == null ? null : l.crossOrigin))
                          ) {
                            c.splice(f, 1);
                            break t;
                          }
                      }
                      ((u = n3.createElement(a)),
                        Lt2(u, a, l),
                        n3.head.appendChild(u));
                      break;
                    case "meta":
                      if (
                        (c = nh("meta", "content", n3).get(
                          a + (l.content || ""),
                        ))
                      ) {
                        for (f = 0; f < c.length; f++)
                          if (
                            ((u = c[f]),
                            u.getAttribute("content") ===
                              (l.content == null ? null : "" + l.content) &&
                              u.getAttribute("name") ===
                                (l.name == null ? null : l.name) &&
                              u.getAttribute("property") ===
                                (l.property == null ? null : l.property) &&
                              u.getAttribute("http-equiv") ===
                                (l.httpEquiv == null ? null : l.httpEquiv) &&
                              u.getAttribute("charset") ===
                                (l.charSet == null ? null : l.charSet))
                          ) {
                            c.splice(f, 1);
                            break t;
                          }
                      }
                      ((u = n3.createElement(a)),
                        Lt2(u, a, l),
                        n3.head.appendChild(u));
                      break;
                    default:
                      throw Error(r(468, a));
                  }
                  ((u[ct2] = e), st2(u), (a = u));
                }
                e.stateNode = a;
              } else uh(n3, e.type, e.stateNode);
            else e.stateNode = ah(n3, a, e.memoizedProps);
          else
            u !== a
              ? (u === null
                  ? l.stateNode !== null &&
                    ((l = l.stateNode), l.parentNode.removeChild(l))
                  : u.count--,
                a === null
                  ? uh(n3, e.type, e.stateNode)
                  : ah(n3, a, e.memoizedProps))
              : a === null &&
                e.stateNode !== null &&
                af(e, e.memoizedProps, l.memoizedProps);
        }
        break;
      case 27:
        (Pt2(t, e),
          el(e),
          a & 512 && (gt2 || l === null || ia(l, l.return)),
          l !== null && a & 4 && af(e, e.memoizedProps, l.memoizedProps));
        break;
      case 5:
        if (
          (Pt2(t, e),
          el(e),
          a & 512 && (gt2 || l === null || ia(l, l.return)),
          e.flags & 32)
        ) {
          n3 = e.stateNode;
          try {
            _l(n3, "");
          } catch (J) {
            Le(e, e.return, J);
          }
        }
        (a & 4 &&
          e.stateNode != null &&
          ((n3 = e.memoizedProps),
          af(e, n3, l !== null ? l.memoizedProps : n3)),
          a & 1024 && (cf = true));
        break;
      case 6:
        if ((Pt2(t, e), el(e), a & 4)) {
          if (e.stateNode === null) throw Error(r(162));
          ((a = e.memoizedProps), (l = e.stateNode));
          try {
            l.nodeValue = a;
          } catch (J) {
            Le(e, e.return, J);
          }
        }
        break;
      case 3:
        if (
          ((ms = null),
          (n3 = Zl),
          (Zl = rs(t.containerInfo)),
          Pt2(t, e),
          (Zl = n3),
          el(e),
          a & 4 && l !== null && l.memoizedState.isDehydrated)
        )
          try {
            Xu(t.containerInfo);
          } catch (J) {
            Le(e, e.return, J);
          }
        cf && ((cf = false), um(e));
        break;
      case 4:
        ((a = Zl),
          (Zl = rs(e.stateNode.containerInfo)),
          Pt2(t, e),
          el(e),
          (Zl = a));
        break;
      case 12:
        (Pt2(t, e), el(e));
        break;
      case 31:
        (Pt2(t, e),
          el(e),
          a & 4 &&
            ((a = e.updateQueue),
            a !== null && ((e.updateQueue = null), Wc(e, a))));
        break;
      case 13:
        (Pt2(t, e),
          el(e),
          e.child.flags & 8192 &&
            (e.memoizedState !== null) !=
              (l !== null && l.memoizedState !== null) &&
            (Pc = pt2()),
          a & 4 &&
            ((a = e.updateQueue),
            a !== null && ((e.updateQueue = null), Wc(e, a))));
        break;
      case 22:
        n3 = e.memoizedState !== null;
        var y2 = l !== null && l.memoizedState !== null,
          w = Da,
          j = gt2;
        if (
          ((Da = w || n3),
          (gt2 = j || y2),
          Pt2(t, e),
          (gt2 = j),
          (Da = w),
          el(e),
          a & 8192)
        )
          e: for (
            t = e.stateNode,
              t._visibility = n3 ? t._visibility & -2 : t._visibility | 1,
              n3 && (l === null || y2 || Da || gt2 || tu(e)),
              l = null,
              t = e;
            ;
          ) {
            if (t.tag === 5 || t.tag === 26) {
              if (l === null) {
                y2 = l = t;
                try {
                  if (((u = y2.stateNode), n3))
                    ((c = u.style),
                      typeof c.setProperty == "function"
                        ? c.setProperty("display", "none", "important")
                        : (c.display = "none"));
                  else {
                    f = y2.stateNode;
                    var C = y2.memoizedProps.style,
                      N =
                        C != null && C.hasOwnProperty("display")
                          ? C.display
                          : null;
                    f.style.display =
                      N == null || typeof N == "boolean" ? "" : ("" + N).trim();
                  }
                } catch (J) {
                  Le(y2, y2.return, J);
                }
              }
            } else if (t.tag === 6) {
              if (l === null) {
                y2 = t;
                try {
                  y2.stateNode.nodeValue = n3 ? "" : y2.memoizedProps;
                } catch (J) {
                  Le(y2, y2.return, J);
                }
              }
            } else if (t.tag === 18) {
              if (l === null) {
                y2 = t;
                try {
                  var M = y2.stateNode;
                  n3 ? Jm(M, true) : Jm(y2.stateNode, false);
                } catch (J) {
                  Le(y2, y2.return, J);
                }
              }
            } else if (
              ((t.tag !== 22 && t.tag !== 23) ||
                t.memoizedState === null ||
                t === e) &&
              t.child !== null
            ) {
              ((t.child.return = t), (t = t.child));
              continue;
            }
            if (t === e) break e;
            for (; t.sibling === null;) {
              if (t.return === null || t.return === e) break e;
              (l === t && (l = null), (t = t.return));
            }
            (l === t && (l = null),
              (t.sibling.return = t.return),
              (t = t.sibling));
          }
        a & 4 &&
          ((a = e.updateQueue),
          a !== null &&
            ((l = a.retryQueue),
            l !== null && ((a.retryQueue = null), Wc(e, l))));
        break;
      case 19:
        (Pt2(t, e),
          el(e),
          a & 4 &&
            ((a = e.updateQueue),
            a !== null && ((e.updateQueue = null), Wc(e, a))));
        break;
      case 30:
        break;
      case 21:
        break;
      default:
        (Pt2(t, e), el(e));
    }
  }
  function el(e) {
    var t = e.flags;
    if (t & 2) {
      try {
        for (var l, a = e.return; a !== null;) {
          if (Fd(a)) {
            l = a;
            break;
          }
          a = a.return;
        }
        if (l == null) throw Error(r(160));
        switch (l.tag) {
          case 27:
            var n3 = l.stateNode,
              u = nf(e);
            Fc(e, u, n3);
            break;
          case 5:
            var c = l.stateNode;
            l.flags & 32 && (_l(c, ""), (l.flags &= -33));
            var f = nf(e);
            Fc(e, f, c);
            break;
          case 3:
          case 4:
            var y2 = l.stateNode.containerInfo,
              w = nf(e);
            uf(e, w, y2);
            break;
          default:
            throw Error(r(161));
        }
      } catch (j) {
        Le(e, e.return, j);
      }
      e.flags &= -3;
    }
    t & 4096 && (e.flags &= -4097);
  }
  function um(e) {
    if (e.subtreeFlags & 1024)
      for (e = e.child; e !== null;) {
        var t = e;
        (um(t),
          t.tag === 5 && t.flags & 1024 && t.stateNode.reset(),
          (e = e.sibling));
      }
  }
  function Ua(e, t) {
    if (t.subtreeFlags & 8772)
      for (t = t.child; t !== null;) (Pd(e, t.alternate, t), (t = t.sibling));
  }
  function tu(e) {
    for (e = e.child; e !== null;) {
      var t = e;
      switch (t.tag) {
        case 0:
        case 11:
        case 14:
        case 15:
          (mn(4, t, t.return), tu(t));
          break;
        case 1:
          ia(t, t.return);
          var l = t.stateNode;
          (typeof l.componentWillUnmount == "function" && Jd(t, t.return, l),
            tu(t));
          break;
        case 27:
          Bi(t.stateNode);
        case 26:
        case 5:
          (ia(t, t.return), tu(t));
          break;
        case 22:
          t.memoizedState === null && tu(t);
          break;
        case 30:
          tu(t);
          break;
        default:
          tu(t);
      }
      e = e.sibling;
    }
  }
  function La(e, t, l) {
    for (l = l && (t.subtreeFlags & 8772) !== 0, t = t.child; t !== null;) {
      var a = t.alternate,
        n3 = e,
        u = t,
        c = u.flags;
      switch (u.tag) {
        case 0:
        case 11:
        case 15:
          (La(n3, u, l), Mi(4, u));
          break;
        case 1:
          if (
            (La(n3, u, l),
            (a = u),
            (n3 = a.stateNode),
            typeof n3.componentDidMount == "function")
          )
            try {
              n3.componentDidMount();
            } catch (w) {
              Le(a, a.return, w);
            }
          if (((a = u), (n3 = a.updateQueue), n3 !== null)) {
            var f = a.stateNode;
            try {
              var y2 = n3.shared.hiddenCallbacks;
              if (y2 !== null)
                for (
                  n3.shared.hiddenCallbacks = null, n3 = 0;
                  n3 < y2.length;
                  n3++
                )
                  Lr(y2[n3], f);
            } catch (w) {
              Le(a, a.return, w);
            }
          }
          (l && c & 64 && Kd(u), Ti(u, u.return));
          break;
        case 27:
          Wd(u);
        case 26:
        case 5:
          (La(n3, u, l), l && a === null && c & 4 && $d(u), Ti(u, u.return));
          break;
        case 12:
          La(n3, u, l);
          break;
        case 31:
          (La(n3, u, l), l && c & 4 && lm(n3, u));
          break;
        case 13:
          (La(n3, u, l), l && c & 4 && am(n3, u));
          break;
        case 22:
          (u.memoizedState === null && La(n3, u, l), Ti(u, u.return));
          break;
        case 30:
          break;
        default:
          La(n3, u, l);
      }
      t = t.sibling;
    }
  }
  function sf(e, t) {
    var l = null;
    (e !== null &&
      e.memoizedState !== null &&
      e.memoizedState.cachePool !== null &&
      (l = e.memoizedState.cachePool.pool),
      (e = null),
      t.memoizedState !== null &&
        t.memoizedState.cachePool !== null &&
        (e = t.memoizedState.cachePool.pool),
      e !== l && (e != null && e.refCount++, l != null && hi(l)));
  }
  function of(e, t) {
    ((e = null),
      t.alternate !== null && (e = t.alternate.memoizedState.cache),
      (t = t.memoizedState.cache),
      t !== e && (t.refCount++, e != null && hi(e)));
  }
  function Kl(e, t, l, a) {
    if (t.subtreeFlags & 10256)
      for (t = t.child; t !== null;) (im(e, t, l, a), (t = t.sibling));
  }
  function im(e, t, l, a) {
    var n3 = t.flags;
    switch (t.tag) {
      case 0:
      case 11:
      case 15:
        (Kl(e, t, l, a), n3 & 2048 && Mi(9, t));
        break;
      case 1:
        Kl(e, t, l, a);
        break;
      case 3:
        (Kl(e, t, l, a),
          n3 & 2048 &&
            ((e = null),
            t.alternate !== null && (e = t.alternate.memoizedState.cache),
            (t = t.memoizedState.cache),
            t !== e && (t.refCount++, e != null && hi(e))));
        break;
      case 12:
        if (n3 & 2048) {
          (Kl(e, t, l, a), (e = t.stateNode));
          try {
            var u = t.memoizedProps,
              c = u.id,
              f = u.onPostCommit;
            typeof f == "function" &&
              f(
                c,
                t.alternate === null ? "mount" : "update",
                e.passiveEffectDuration,
                -0,
              );
          } catch (y2) {
            Le(t, t.return, y2);
          }
        } else Kl(e, t, l, a);
        break;
      case 31:
        Kl(e, t, l, a);
        break;
      case 13:
        Kl(e, t, l, a);
        break;
      case 23:
        break;
      case 22:
        ((u = t.stateNode),
          (c = t.alternate),
          t.memoizedState !== null
            ? u._visibility & 2
              ? Kl(e, t, l, a)
              : ji(e, t)
            : u._visibility & 2
              ? Kl(e, t, l, a)
              : ((u._visibility |= 2),
                Ou(e, t, l, a, (t.subtreeFlags & 10256) !== 0 || false)),
          n3 & 2048 && sf(c, t));
        break;
      case 24:
        (Kl(e, t, l, a), n3 & 2048 && of(t.alternate, t));
        break;
      default:
        Kl(e, t, l, a);
    }
  }
  function Ou(e, t, l, a, n3) {
    for (
      n3 = n3 && ((t.subtreeFlags & 10256) !== 0 || false), t = t.child;
      t !== null;
    ) {
      var u = e,
        c = t,
        f = l,
        y2 = a,
        w = c.flags;
      switch (c.tag) {
        case 0:
        case 11:
        case 15:
          (Ou(u, c, f, y2, n3), Mi(8, c));
          break;
        case 23:
          break;
        case 22:
          var j = c.stateNode;
          (c.memoizedState !== null
            ? j._visibility & 2
              ? Ou(u, c, f, y2, n3)
              : ji(u, c)
            : ((j._visibility |= 2), Ou(u, c, f, y2, n3)),
            n3 && w & 2048 && sf(c.alternate, c));
          break;
        case 24:
          (Ou(u, c, f, y2, n3), n3 && w & 2048 && of(c.alternate, c));
          break;
        default:
          Ou(u, c, f, y2, n3);
      }
      t = t.sibling;
    }
  }
  function ji(e, t) {
    if (t.subtreeFlags & 10256)
      for (t = t.child; t !== null;) {
        var l = e,
          a = t,
          n3 = a.flags;
        switch (a.tag) {
          case 22:
            (ji(l, a), n3 & 2048 && sf(a.alternate, a));
            break;
          case 24:
            (ji(l, a), n3 & 2048 && of(a.alternate, a));
            break;
          default:
            ji(l, a);
        }
        t = t.sibling;
      }
  }
  var zi = 8192;
  function Du(e, t, l) {
    if (e.subtreeFlags & zi)
      for (e = e.child; e !== null;) (cm(e, t, l), (e = e.sibling));
  }
  function cm(e, t, l) {
    switch (e.tag) {
      case 26:
        (Du(e, t, l),
          e.flags & zi &&
            e.memoizedState !== null &&
            C1(l, Zl, e.memoizedState, e.memoizedProps));
        break;
      case 5:
        Du(e, t, l);
        break;
      case 3:
      case 4:
        var a = Zl;
        ((Zl = rs(e.stateNode.containerInfo)), Du(e, t, l), (Zl = a));
        break;
      case 22:
        e.memoizedState === null &&
          ((a = e.alternate),
          a !== null && a.memoizedState !== null
            ? ((a = zi), (zi = 16777216), Du(e, t, l), (zi = a))
            : Du(e, t, l));
        break;
      default:
        Du(e, t, l);
    }
  }
  function sm(e) {
    var t = e.alternate;
    if (t !== null && ((e = t.child), e !== null)) {
      t.child = null;
      do ((t = e.sibling), (e.sibling = null), (e = t));
      while (e !== null);
    }
  }
  function Ri(e) {
    var t = e.deletions;
    if ((e.flags & 16) !== 0) {
      if (t !== null)
        for (var l = 0; l < t.length; l++) {
          var a = t[l];
          ((Tt2 = a), fm(a, e));
        }
      sm(e);
    }
    if (e.subtreeFlags & 10256)
      for (e = e.child; e !== null;) (om(e), (e = e.sibling));
  }
  function om(e) {
    switch (e.tag) {
      case 0:
      case 11:
      case 15:
        (Ri(e), e.flags & 2048 && mn(9, e, e.return));
        break;
      case 3:
        Ri(e);
        break;
      case 12:
        Ri(e);
        break;
      case 22:
        var t = e.stateNode;
        e.memoizedState !== null &&
        t._visibility & 2 &&
        (e.return === null || e.return.tag !== 13)
          ? ((t._visibility &= -3), Ic(e))
          : Ri(e);
        break;
      default:
        Ri(e);
    }
  }
  function Ic(e) {
    var t = e.deletions;
    if ((e.flags & 16) !== 0) {
      if (t !== null)
        for (var l = 0; l < t.length; l++) {
          var a = t[l];
          ((Tt2 = a), fm(a, e));
        }
      sm(e);
    }
    for (e = e.child; e !== null;) {
      switch (((t = e), t.tag)) {
        case 0:
        case 11:
        case 15:
          (mn(8, t, t.return), Ic(t));
          break;
        case 22:
          ((l = t.stateNode),
            l._visibility & 2 && ((l._visibility &= -3), Ic(t)));
          break;
        default:
          Ic(t);
      }
      e = e.sibling;
    }
  }
  function fm(e, t) {
    for (; Tt2 !== null;) {
      var l = Tt2;
      switch (l.tag) {
        case 0:
        case 11:
        case 15:
          mn(8, l, t);
          break;
        case 23:
        case 22:
          if (l.memoizedState !== null && l.memoizedState.cachePool !== null) {
            var a = l.memoizedState.cachePool.pool;
            a != null && a.refCount++;
          }
          break;
        case 24:
          hi(l.memoizedState.cache);
      }
      if (((a = l.child), a !== null)) ((a.return = l), (Tt2 = a));
      else
        e: for (l = e; Tt2 !== null;) {
          a = Tt2;
          var n3 = a.sibling,
            u = a.return;
          if ((em(a), a === l)) {
            Tt2 = null;
            break e;
          }
          if (n3 !== null) {
            ((n3.return = u), (Tt2 = n3));
            break e;
          }
          Tt2 = u;
        }
    }
  }
  var $0 = {
      getCacheForType: function (e) {
        var t = Ct2(mt2),
          l = t.data.get(e);
        return (l === void 0 && ((l = e()), t.data.set(e, l)), l);
      },
      cacheSignal: function () {
        return Ct2(mt2).controller.signal;
      },
    },
    F0 = typeof WeakMap == "function" ? WeakMap : Map,
    De = 0,
    Ye = null,
    be = null,
    _e = 0,
    Ue = 0,
    yl = null,
    hn = false,
    Cu = false,
    ff = false,
    Ba = 0,
    lt2 = 0,
    yn = 0,
    lu = 0,
    rf = 0,
    gl = 0,
    Uu = 0,
    Oi = null,
    tl = null,
    df = false,
    Pc = 0,
    rm = 0,
    es = 1 / 0,
    ts = null,
    gn = null,
    xt2 = 0,
    vn = null,
    Lu = null,
    Ha = 0,
    mf = 0,
    hf = null,
    dm = null,
    Di = 0,
    yf = null;
  function vl() {
    return (De & 2) !== 0 && _e !== 0 ? _e & -_e : T2.T !== null ? xf() : ya();
  }
  function mm() {
    if (gl === 0)
      if ((_e & 536870912) === 0 || Ee) {
        var e = ma;
        ((ma <<= 1), (ma & 3932160) === 0 && (ma = 262144), (gl = e));
      } else gl = 536870912;
    return ((e = ml.current), e !== null && (e.flags |= 32), gl);
  }
  function ll(e, t, l) {
    (((e === Ye && (Ue === 2 || Ue === 9)) || e.cancelPendingCommit !== null) &&
      (Bu(e, 0), bn(e, _e, gl, false)),
      Me(e, l),
      ((De & 2) === 0 || e !== Ye) &&
        (e === Ye &&
          ((De & 2) === 0 && (lu |= l), lt2 === 4 && bn(e, _e, gl, false)),
        ca(e)));
  }
  function hm(e, t, l) {
    if ((De & 6) !== 0) throw Error(r(327));
    var a = (!l && (t & 127) === 0 && (t & e.expiredLanes) === 0) || ha(e, t),
      n3 = a ? P0(e, t) : vf(e, t, true),
      u = a;
    do {
      if (n3 === 0) {
        Cu && !a && bn(e, t, 0, false);
        break;
      } else {
        if (((l = e.current.alternate), u && !W0(l))) {
          ((n3 = vf(e, t, false)), (u = false));
          continue;
        }
        if (n3 === 2) {
          if (((u = t), e.errorRecoveryDisabledLanes & u)) var c = 0;
          else
            ((c = e.pendingLanes & -536870913),
              (c = c !== 0 ? c : c & 536870912 ? 536870912 : 0));
          if (c !== 0) {
            t = c;
            e: {
              var f = e;
              n3 = Oi;
              var y2 = f.current.memoizedState.isDehydrated;
              if (
                (y2 && (Bu(f, c).flags |= 256), (c = vf(f, c, false)), c !== 2)
              ) {
                if (ff && !y2) {
                  ((f.errorRecoveryDisabledLanes |= u), (lu |= u), (n3 = 4));
                  break e;
                }
                ((u = tl),
                  (tl = n3),
                  u !== null &&
                    (tl === null ? (tl = u) : tl.push.apply(tl, u)));
              }
              n3 = c;
            }
            if (((u = false), n3 !== 2)) continue;
          }
        }
        if (n3 === 1) {
          (Bu(e, 0), bn(e, t, 0, true));
          break;
        }
        e: {
          switch (((a = e), (u = n3), u)) {
            case 0:
            case 1:
              throw Error(r(345));
            case 4:
              if ((t & 4194048) !== t) break;
            case 6:
              bn(a, t, gl, !hn);
              break e;
            case 2:
              tl = null;
              break;
            case 3:
            case 5:
              break;
            default:
              throw Error(r(329));
          }
          if ((t & 62914560) === t && ((n3 = Pc + 300 - pt2()), 10 < n3)) {
            if ((bn(a, t, gl, !hn), ul(a, 0, true) !== 0)) break e;
            ((Ha = t),
              (a.timeoutHandle = km(
                ym.bind(
                  null,
                  a,
                  l,
                  tl,
                  ts,
                  df,
                  t,
                  gl,
                  lu,
                  Uu,
                  hn,
                  u,
                  "Throttled",
                  -0,
                  0,
                ),
                n3,
              )));
            break e;
          }
          ym(a, l, tl, ts, df, t, gl, lu, Uu, hn, u, null, -0, 0);
        }
      }
      break;
    } while (true);
    ca(e);
  }
  function ym(e, t, l, a, n3, u, c, f, y2, w, j, C, N, M) {
    if (
      ((e.timeoutHandle = -1),
      (C = t.subtreeFlags),
      C & 8192 || (C & 16785408) === 16785408)
    ) {
      ((C = {
        stylesheets: null,
        count: 0,
        imgCount: 0,
        imgBytes: 0,
        suspenseyImages: [],
        waitingForImages: true,
        waitingForViewTransition: false,
        unsuspend: Nt2,
      }),
        cm(t, u, C));
      var J =
        (u & 62914560) === u
          ? Pc - pt2()
          : (u & 4194048) === u
            ? rm - pt2()
            : 0;
      if (((J = U1(C, J)), J !== null)) {
        ((Ha = u),
          (e.cancelPendingCommit = J(
            wm.bind(null, e, t, u, l, a, n3, c, f, y2, j, C, null, N, M),
          )),
          bn(e, u, c, !w));
        return;
      }
    }
    wm(e, t, u, l, a, n3, c, f, y2);
  }
  function W0(e) {
    for (var t = e; ;) {
      var l = t.tag;
      if (
        (l === 0 || l === 11 || l === 15) &&
        t.flags & 16384 &&
        ((l = t.updateQueue), l !== null && ((l = l.stores), l !== null))
      )
        for (var a = 0; a < l.length; a++) {
          var n3 = l[a],
            u = n3.getSnapshot;
          n3 = n3.value;
          try {
            if (!kt2(u(), n3)) return false;
          } catch {
            return false;
          }
        }
      if (((l = t.child), t.subtreeFlags & 16384 && l !== null))
        ((l.return = t), (t = l));
      else {
        if (t === e) break;
        for (; t.sibling === null;) {
          if (t.return === null || t.return === e) return true;
          t = t.return;
        }
        ((t.sibling.return = t.return), (t = t.sibling));
      }
    }
    return true;
  }
  function bn(e, t, l, a) {
    ((t &= ~rf),
      (t &= ~lu),
      (e.suspendedLanes |= t),
      (e.pingedLanes &= ~t),
      a && (e.warmLanes |= t),
      (a = e.expirationTimes));
    for (var n3 = t; 0 < n3;) {
      var u = 31 - Ke(n3),
        c = 1 << u;
      ((a[u] = -1), (n3 &= ~c));
    }
    l !== 0 && Sl(e, l, t);
  }
  function ls() {
    return (De & 6) === 0 ? (Ci(0), false) : true;
  }
  function gf() {
    if (be !== null) {
      if (Ue === 0) var e = be.return;
      else ((e = be), (Ma = Kn = null), Ro(e), (Mu = null), (gi = 0), (e = be));
      for (; e !== null;) (Zd(e.alternate, e), (e = e.return));
      be = null;
    }
  }
  function Bu(e, t) {
    var l = e.timeoutHandle;
    (l !== -1 && ((e.timeoutHandle = -1), v1(l)),
      (l = e.cancelPendingCommit),
      l !== null && ((e.cancelPendingCommit = null), l()),
      (Ha = 0),
      gf(),
      (Ye = e),
      (be = l = Aa(e.current, null)),
      (_e = t),
      (Ue = 0),
      (yl = null),
      (hn = false),
      (Cu = ha(e, t)),
      (ff = false),
      (Uu = gl = rf = lu = yn = lt2 = 0),
      (tl = Oi = null),
      (df = false),
      (t & 8) !== 0 && (t |= t & 32));
    var a = e.entangledLanes;
    if (a !== 0)
      for (e = e.entanglements, a &= t; 0 < a;) {
        var n3 = 31 - Ke(a),
          u = 1 << n3;
        ((t |= e[n3]), (a &= ~u));
      }
    return ((Ba = t), wc(), l);
  }
  function gm(e, t) {
    ((oe = null),
      (T2.H = Ei),
      t === Nu || t === Rc
        ? ((t = Or()), (Ue = 3))
        : t === po
          ? ((t = Or()), (Ue = 4))
          : (Ue =
              t === Ko
                ? 8
                : t !== null &&
                    typeof t == "object" &&
                    typeof t.then == "function"
                  ? 6
                  : 1),
      (yl = t),
      be === null && ((lt2 = 1), kc(e, Ml(t, e.current))));
  }
  function vm() {
    var e = ml.current;
    return e === null
      ? true
      : (_e & 4194048) === _e
        ? Rl === null
        : (_e & 62914560) === _e || (_e & 536870912) !== 0
          ? e === Rl
          : false;
  }
  function bm() {
    var e = T2.H;
    return ((T2.H = Ei), e === null ? Ei : e);
  }
  function pm() {
    var e = T2.A;
    return ((T2.A = $0), e);
  }
  function as() {
    ((lt2 = 4),
      hn || ((_e & 4194048) !== _e && ml.current !== null) || (Cu = true),
      ((yn & 134217727) === 0 && (lu & 134217727) === 0) ||
        Ye === null ||
        bn(Ye, _e, gl, false));
  }
  function vf(e, t, l) {
    var a = De;
    De |= 2;
    var n3 = bm(),
      u = pm();
    ((Ye !== e || _e !== t) && ((ts = null), Bu(e, t)), (t = false));
    var c = lt2;
    e: do
      try {
        if (Ue !== 0 && be !== null) {
          var f = be,
            y2 = yl;
          switch (Ue) {
            case 8:
              (gf(), (c = 6));
              break e;
            case 3:
            case 2:
            case 9:
            case 6:
              ml.current === null && (t = true);
              var w = Ue;
              if (((Ue = 0), (yl = null), Hu(e, f, y2, w), l && Cu)) {
                c = 0;
                break e;
              }
              break;
            default:
              ((w = Ue), (Ue = 0), (yl = null), Hu(e, f, y2, w));
          }
        }
        (I0(), (c = lt2));
        break;
      } catch (j) {
        gm(e, j);
      }
    while (true);
    return (
      t && e.shellSuspendCounter++,
      (Ma = Kn = null),
      (De = a),
      (T2.H = n3),
      (T2.A = u),
      be === null && ((Ye = null), (_e = 0), wc()),
      c
    );
  }
  function I0() {
    for (; be !== null;) Sm(be);
  }
  function P0(e, t) {
    var l = De;
    De |= 2;
    var a = bm(),
      n3 = pm();
    Ye !== e || _e !== t
      ? ((ts = null), (es = pt2() + 500), Bu(e, t))
      : (Cu = ha(e, t));
    e: do
      try {
        if (Ue !== 0 && be !== null) {
          t = be;
          var u = yl;
          t: switch (Ue) {
            case 1:
              ((Ue = 0), (yl = null), Hu(e, t, u, 1));
              break;
            case 2:
            case 9:
              if (zr(u)) {
                ((Ue = 0), (yl = null), xm(t));
                break;
              }
              ((t = function () {
                ((Ue !== 2 && Ue !== 9) || Ye !== e || (Ue = 7), ca(e));
              }),
                u.then(t, t));
              break e;
            case 3:
              Ue = 7;
              break e;
            case 4:
              Ue = 5;
              break e;
            case 7:
              zr(u)
                ? ((Ue = 0), (yl = null), xm(t))
                : ((Ue = 0), (yl = null), Hu(e, t, u, 7));
              break;
            case 5:
              var c = null;
              switch (be.tag) {
                case 26:
                  c = be.memoizedState;
                case 5:
                case 27:
                  var f = be;
                  if (c ? ih(c) : f.stateNode.complete) {
                    ((Ue = 0), (yl = null));
                    var y2 = f.sibling;
                    if (y2 !== null) be = y2;
                    else {
                      var w = f.return;
                      w !== null ? ((be = w), ns(w)) : (be = null);
                    }
                    break t;
                  }
              }
              ((Ue = 0), (yl = null), Hu(e, t, u, 5));
              break;
            case 6:
              ((Ue = 0), (yl = null), Hu(e, t, u, 6));
              break;
            case 8:
              (gf(), (lt2 = 6));
              break e;
            default:
              throw Error(r(462));
          }
        }
        e1();
        break;
      } catch (j) {
        gm(e, j);
      }
    while (true);
    return (
      (Ma = Kn = null),
      (T2.H = a),
      (T2.A = n3),
      (De = l),
      be !== null ? 0 : ((Ye = null), (_e = 0), wc(), lt2)
    );
  }
  function e1() {
    for (; be !== null && !da();) Sm(be);
  }
  function Sm(e) {
    var t = Qd(e.alternate, e, Ba);
    ((e.memoizedProps = e.pendingProps), t === null ? ns(e) : (be = t));
  }
  function xm(e) {
    var t = e,
      l = t.alternate;
    switch (t.tag) {
      case 15:
      case 0:
        t = Hd(l, t, t.pendingProps, t.type, void 0, _e);
        break;
      case 11:
        t = Hd(l, t, t.pendingProps, t.type.render, t.ref, _e);
        break;
      case 5:
        Ro(t);
      default:
        (Zd(l, t), (t = be = pr(t, Ba)), (t = Qd(l, t, Ba)));
    }
    ((e.memoizedProps = e.pendingProps), t === null ? ns(e) : (be = t));
  }
  function Hu(e, t, l, a) {
    ((Ma = Kn = null), Ro(t), (Mu = null), (gi = 0));
    var n3 = t.return;
    try {
      if (V0(e, n3, t, l, _e)) {
        ((lt2 = 1), kc(e, Ml(l, e.current)), (be = null));
        return;
      }
    } catch (u) {
      if (n3 !== null) throw ((be = n3), u);
      ((lt2 = 1), kc(e, Ml(l, e.current)), (be = null));
      return;
    }
    t.flags & 32768
      ? (Ee || a === 1
          ? (e = true)
          : Cu || (_e & 536870912) !== 0
            ? (e = false)
            : ((hn = e = true),
              (a === 2 || a === 9 || a === 3 || a === 6) &&
                ((a = ml.current),
                a !== null && a.tag === 13 && (a.flags |= 16384))),
        _m(t, e))
      : ns(t);
  }
  function ns(e) {
    var t = e;
    do {
      if ((t.flags & 32768) !== 0) {
        _m(t, hn);
        return;
      }
      e = t.return;
      var l = k0(t.alternate, t, Ba);
      if (l !== null) {
        be = l;
        return;
      }
      if (((t = t.sibling), t !== null)) {
        be = t;
        return;
      }
      be = t = e;
    } while (t !== null);
    lt2 === 0 && (lt2 = 5);
  }
  function _m(e, t) {
    do {
      var l = Z0(e.alternate, e);
      if (l !== null) {
        ((l.flags &= 32767), (be = l));
        return;
      }
      if (
        ((l = e.return),
        l !== null &&
          ((l.flags |= 32768), (l.subtreeFlags = 0), (l.deletions = null)),
        !t && ((e = e.sibling), e !== null))
      ) {
        be = e;
        return;
      }
      be = e = l;
    } while (e !== null);
    ((lt2 = 6), (be = null));
  }
  function wm(e, t, l, a, n3, u, c, f, y2) {
    e.cancelPendingCommit = null;
    do us();
    while (xt2 !== 0);
    if ((De & 6) !== 0) throw Error(r(327));
    if (t !== null) {
      if (t === e.current) throw Error(r(177));
      if (
        ((u = t.lanes | t.childLanes),
        (u |= ao),
        Ys(e, l, u, c, f, y2),
        e === Ye && ((be = Ye = null), (_e = 0)),
        (Lu = t),
        (vn = e),
        (Ha = l),
        (mf = u),
        (hf = n3),
        (dm = a),
        (t.subtreeFlags & 10256) !== 0 || (t.flags & 10256) !== 0
          ? ((e.callbackNode = null),
            (e.callbackPriority = 0),
            n1(Se, function () {
              return (Tm(), null);
            }))
          : ((e.callbackNode = null), (e.callbackPriority = 0)),
        (a = (t.flags & 13878) !== 0),
        (t.subtreeFlags & 13878) !== 0 || a)
      ) {
        ((a = T2.T), (T2.T = null), (n3 = Q.p), (Q.p = 2), (c = De), (De |= 4));
        try {
          K0(e, t, l);
        } finally {
          ((De = c), (Q.p = n3), (T2.T = a));
        }
      }
      ((xt2 = 1), Em(), Am(), Nm());
    }
  }
  function Em() {
    if (xt2 === 1) {
      xt2 = 0;
      var e = vn,
        t = Lu,
        l = (t.flags & 13878) !== 0;
      if ((t.subtreeFlags & 13878) !== 0 || l) {
        ((l = T2.T), (T2.T = null));
        var a = Q.p;
        Q.p = 2;
        var n3 = De;
        De |= 4;
        try {
          nm(t, e);
          var u = jf,
            c = fi(e.containerInfo),
            f = u.focusedElem,
            y2 = u.selectionRange;
          if (
            c !== f &&
            f &&
            f.ownerDocument &&
            xc(f.ownerDocument.documentElement, f)
          ) {
            if (y2 !== null && tn(f)) {
              var w = y2.start,
                j = y2.end;
              if ((j === void 0 && (j = w), "selectionStart" in f))
                ((f.selectionStart = w),
                  (f.selectionEnd = Math.min(j, f.value.length)));
              else {
                var C = f.ownerDocument || document,
                  N = (C && C.defaultView) || window;
                if (N.getSelection) {
                  var M = N.getSelection(),
                    J = f.textContent.length,
                    ne = Math.min(y2.start, J),
                    Ge = y2.end === void 0 ? ne : Math.min(y2.end, J);
                  !M.extend && ne > Ge && ((c = Ge), (Ge = ne), (ne = c));
                  var p2 = oi(f, ne),
                    g = oi(f, Ge);
                  if (
                    p2 &&
                    g &&
                    (M.rangeCount !== 1 ||
                      M.anchorNode !== p2.node ||
                      M.anchorOffset !== p2.offset ||
                      M.focusNode !== g.node ||
                      M.focusOffset !== g.offset)
                  ) {
                    var _2 = C.createRange();
                    (_2.setStart(p2.node, p2.offset),
                      M.removeAllRanges(),
                      ne > Ge
                        ? (M.addRange(_2), M.extend(g.node, g.offset))
                        : (_2.setEnd(g.node, g.offset), M.addRange(_2)));
                  }
                }
              }
            }
            for (C = [], M = f; (M = M.parentNode);)
              M.nodeType === 1 &&
                C.push({ element: M, left: M.scrollLeft, top: M.scrollTop });
            for (
              typeof f.focus == "function" && f.focus(), f = 0;
              f < C.length;
              f++
            ) {
              var R = C[f];
              ((R.element.scrollLeft = R.left), (R.element.scrollTop = R.top));
            }
          }
          ((vs = !!Tf), (jf = Tf = null));
        } finally {
          ((De = n3), (Q.p = a), (T2.T = l));
        }
      }
      ((e.current = t), (xt2 = 2));
    }
  }
  function Am() {
    if (xt2 === 2) {
      xt2 = 0;
      var e = vn,
        t = Lu,
        l = (t.flags & 8772) !== 0;
      if ((t.subtreeFlags & 8772) !== 0 || l) {
        ((l = T2.T), (T2.T = null));
        var a = Q.p;
        Q.p = 2;
        var n3 = De;
        De |= 4;
        try {
          Pd(e, t.alternate, t);
        } finally {
          ((De = n3), (Q.p = a), (T2.T = l));
        }
      }
      xt2 = 3;
    }
  }
  function Nm() {
    if (xt2 === 4 || xt2 === 3) {
      ((xt2 = 0), bl());
      var e = vn,
        t = Lu,
        l = Ha,
        a = dm;
      (t.subtreeFlags & 10256) !== 0 || (t.flags & 10256) !== 0
        ? (xt2 = 5)
        : ((xt2 = 0), (Lu = vn = null), Mm(e, e.pendingLanes));
      var n3 = e.pendingLanes;
      if (
        (n3 === 0 && (gn = null),
        Za(l),
        (t = t.stateNode),
        xe && typeof xe.onCommitFiberRoot == "function")
      )
        try {
          xe.onCommitFiberRoot(Ce, t, void 0, (t.current.flags & 128) === 128);
        } catch {}
      if (a !== null) {
        ((t = T2.T), (n3 = Q.p), (Q.p = 2), (T2.T = null));
        try {
          for (var u = e.onRecoverableError, c = 0; c < a.length; c++) {
            var f = a[c];
            u(f.value, { componentStack: f.stack });
          }
        } finally {
          ((T2.T = t), (Q.p = n3));
        }
      }
      ((Ha & 3) !== 0 && us(),
        ca(e),
        (n3 = e.pendingLanes),
        (l & 261930) !== 0 && (n3 & 42) !== 0
          ? e === yf
            ? Di++
            : ((Di = 0), (yf = e))
          : (Di = 0),
        Ci(0));
    }
  }
  function Mm(e, t) {
    (e.pooledCacheLanes &= t) === 0 &&
      ((t = e.pooledCache), t != null && ((e.pooledCache = null), hi(t)));
  }
  function us() {
    return (Em(), Am(), Nm(), Tm());
  }
  function Tm() {
    if (xt2 !== 5) return false;
    var e = vn,
      t = mf;
    mf = 0;
    var l = Za(Ha),
      a = T2.T,
      n3 = Q.p;
    try {
      ((Q.p = 32 > l ? 32 : l), (T2.T = null), (l = hf), (hf = null));
      var u = vn,
        c = Ha;
      if (((xt2 = 0), (Lu = vn = null), (Ha = 0), (De & 6) !== 0))
        throw Error(r(331));
      var f = De;
      if (
        ((De |= 4),
        om(u.current),
        im(u, u.current, c, l),
        (De = f),
        Ci(0, false),
        xe && typeof xe.onPostCommitFiberRoot == "function")
      )
        try {
          xe.onPostCommitFiberRoot(Ce, u);
        } catch {}
      return true;
    } finally {
      ((Q.p = n3), (T2.T = a), Mm(e, t));
    }
  }
  function jm(e, t, l) {
    ((t = Ml(l, t)),
      (t = Zo(e.stateNode, t, 2)),
      (e = fn(e, t, 2)),
      e !== null && (Me(e, 2), ca(e)));
  }
  function Le(e, t, l) {
    if (e.tag === 3) jm(e, e, l);
    else
      for (; t !== null;) {
        if (t.tag === 3) {
          jm(t, e, l);
          break;
        } else if (t.tag === 1) {
          var a = t.stateNode;
          if (
            typeof t.type.getDerivedStateFromError == "function" ||
            (typeof a.componentDidCatch == "function" &&
              (gn === null || !gn.has(a)))
          ) {
            ((e = Ml(l, e)),
              (l = zd(2)),
              (a = fn(t, l, 2)),
              a !== null && (Rd(l, a, t, e), Me(a, 2), ca(a)));
            break;
          }
        }
        t = t.return;
      }
  }
  function bf(e, t, l) {
    var a = e.pingCache;
    if (a === null) {
      a = e.pingCache = new F0();
      var n3 = /* @__PURE__ */ new Set();
      a.set(t, n3);
    } else
      ((n3 = a.get(t)),
        n3 === void 0 && ((n3 = /* @__PURE__ */ new Set()), a.set(t, n3)));
    n3.has(l) ||
      ((ff = true), n3.add(l), (e = t1.bind(null, e, t, l)), t.then(e, e));
  }
  function t1(e, t, l) {
    var a = e.pingCache;
    (a !== null && a.delete(t),
      (e.pingedLanes |= e.suspendedLanes & l),
      (e.warmLanes &= ~l),
      Ye === e &&
        (_e & l) === l &&
        (lt2 === 4 || (lt2 === 3 && (_e & 62914560) === _e && 300 > pt2() - Pc)
          ? (De & 2) === 0 && Bu(e, 0)
          : (rf |= l),
        Uu === _e && (Uu = 0)),
      ca(e));
  }
  function zm(e, t) {
    (t === 0 && (t = ec()), (e = Qn(e, t)), e !== null && (Me(e, t), ca(e)));
  }
  function l1(e) {
    var t = e.memoizedState,
      l = 0;
    (t !== null && (l = t.retryLane), zm(e, l));
  }
  function a1(e, t) {
    var l = 0;
    switch (e.tag) {
      case 31:
      case 13:
        var a = e.stateNode,
          n3 = e.memoizedState;
        n3 !== null && (l = n3.retryLane);
        break;
      case 19:
        a = e.stateNode;
        break;
      case 22:
        a = e.stateNode._retryCache;
        break;
      default:
        throw Error(r(314));
    }
    (a !== null && a.delete(t), zm(e, l));
  }
  function n1(e, t) {
    return Bl(e, t);
  }
  var is = null,
    qu = null,
    pf = false,
    cs = false,
    Sf = false,
    pn = 0;
  function ca(e) {
    (e !== qu &&
      e.next === null &&
      (qu === null ? (is = qu = e) : (qu = qu.next = e)),
      (cs = true),
      pf || ((pf = true), i1()));
  }
  function Ci(e, t) {
    if (!Sf && cs) {
      Sf = true;
      do
        for (var l = false, a = is; a !== null;) {
          if (e !== 0) {
            var n3 = a.pendingLanes;
            if (n3 === 0) var u = 0;
            else {
              var c = a.suspendedLanes,
                f = a.pingedLanes;
              ((u = (1 << (31 - Ke(42 | e) + 1)) - 1),
                (u &= n3 & ~(c & ~f)),
                (u = u & 201326741 ? (u & 201326741) | 1 : u ? u | 2 : 0));
            }
            u !== 0 && ((l = true), Cm(a, u));
          } else
            ((u = _e),
              (u = ul(
                a,
                a === Ye ? u : 0,
                a.cancelPendingCommit !== null || a.timeoutHandle !== -1,
              )),
              (u & 3) === 0 || ha(a, u) || ((l = true), Cm(a, u)));
          a = a.next;
        }
      while (l);
      Sf = false;
    }
  }
  function u1() {
    Rm();
  }
  function Rm() {
    cs = pf = false;
    var e = 0;
    pn !== 0 && g1() && (e = pn);
    for (var t = pt2(), l = null, a = is; a !== null;) {
      var n3 = a.next,
        u = Om(a, t);
      (u === 0
        ? ((a.next = null),
          l === null ? (is = n3) : (l.next = n3),
          n3 === null && (qu = l))
        : ((l = a), (e !== 0 || (u & 3) !== 0) && (cs = true)),
        (a = n3));
    }
    ((xt2 !== 0 && xt2 !== 5) || Ci(e), pn !== 0 && (pn = 0));
  }
  function Om(e, t) {
    for (
      var l = e.suspendedLanes,
        a = e.pingedLanes,
        n3 = e.expirationTimes,
        u = e.pendingLanes & -62914561;
      0 < u;
    ) {
      var c = 31 - Ke(u),
        f = 1 << c,
        y2 = n3[c];
      (y2 === -1
        ? ((f & l) === 0 || (f & a) !== 0) && (n3[c] = Zu(f, t))
        : y2 <= t && (e.expiredLanes |= f),
        (u &= ~f));
    }
    if (
      ((t = Ye),
      (l = _e),
      (l = ul(
        e,
        e === t ? l : 0,
        e.cancelPendingCommit !== null || e.timeoutHandle !== -1,
      )),
      (a = e.callbackNode),
      l === 0 ||
        (e === t && (Ue === 2 || Ue === 9)) ||
        e.cancelPendingCommit !== null)
    )
      return (
        a !== null && a !== null && $l(a),
        (e.callbackNode = null),
        (e.callbackPriority = 0)
      );
    if ((l & 3) === 0 || ha(e, l)) {
      if (((t = l & -l), t === e.callbackPriority)) return t;
      switch ((a !== null && $l(a), Za(l))) {
        case 2:
        case 8:
          l = re;
          break;
        case 32:
          l = Se;
          break;
        case 268435456:
          l = ve;
          break;
        default:
          l = Se;
      }
      return (
        (a = Dm.bind(null, e)),
        (l = Bl(l, a)),
        (e.callbackPriority = t),
        (e.callbackNode = l),
        t
      );
    }
    return (
      a !== null && a !== null && $l(a),
      (e.callbackPriority = 2),
      (e.callbackNode = null),
      2
    );
  }
  function Dm(e, t) {
    if (xt2 !== 0 && xt2 !== 5)
      return ((e.callbackNode = null), (e.callbackPriority = 0), null);
    var l = e.callbackNode;
    if (us() && e.callbackNode !== l) return null;
    var a = _e;
    return (
      (a = ul(
        e,
        e === Ye ? a : 0,
        e.cancelPendingCommit !== null || e.timeoutHandle !== -1,
      )),
      a === 0
        ? null
        : (hm(e, a, t),
          Om(e, pt2()),
          e.callbackNode != null && e.callbackNode === l
            ? Dm.bind(null, e)
            : null)
    );
  }
  function Cm(e, t) {
    if (us()) return null;
    hm(e, t, true);
  }
  function i1() {
    b1(function () {
      (De & 6) !== 0 ? Bl(q, u1) : Rm();
    });
  }
  function xf() {
    if (pn === 0) {
      var e = Eu;
      (e === 0 && ((e = Fl), (Fl <<= 1), (Fl & 261888) === 0 && (Fl = 256)),
        (pn = e));
    }
    return pn;
  }
  function Um(e) {
    return e == null || typeof e == "symbol" || typeof e == "boolean"
      ? null
      : typeof e == "function"
        ? e
        : Jt("" + e);
  }
  function Lm(e, t) {
    var l = t.ownerDocument.createElement("input");
    return (
      (l.name = t.name),
      (l.value = t.value),
      e.id && l.setAttribute("form", e.id),
      t.parentNode.insertBefore(l, t),
      (e = new FormData(e)),
      l.parentNode.removeChild(l),
      e
    );
  }
  function c1(e, t, l, a, n3) {
    if (t === "submit" && l && l.stateNode === n3) {
      var u = Um((n3[et] || null).action),
        c = a.submitter;
      c &&
        ((t = (t = c[et] || null)
          ? Um(t.formAction)
          : c.getAttribute("formAction")),
        t !== null && ((u = t), (c = null)));
      var f = new xa("action", "action", null, a, n3);
      e.push({
        event: f,
        listeners: [
          {
            instance: null,
            listener: function () {
              if (a.defaultPrevented) {
                if (pn !== 0) {
                  var y2 = c ? Lm(n3, c) : new FormData(n3);
                  Go(
                    l,
                    { pending: true, data: y2, method: n3.method, action: u },
                    null,
                    y2,
                  );
                }
              } else
                typeof u == "function" &&
                  (f.preventDefault(),
                  (y2 = c ? Lm(n3, c) : new FormData(n3)),
                  Go(
                    l,
                    { pending: true, data: y2, method: n3.method, action: u },
                    u,
                    y2,
                  ));
            },
            currentTarget: n3,
          },
        ],
      });
    }
  }
  for (var _f = 0; _f < vu.length; _f++) {
    var wf = vu[_f],
      s1 = wf.toLowerCase(),
      o1 = wf[0].toUpperCase() + wf.slice(1);
    kl(s1, "on" + o1);
  }
  (kl(Te, "onAnimationEnd"),
    kl(dt2, "onAnimationIteration"),
    kl(Rt2, "onAnimationStart"),
    kl("dblclick", "onDoubleClick"),
    kl("focusin", "onFocus"),
    kl("focusout", "onBlur"),
    kl(Ot2, "onTransitionRun"),
    kl(Wt2, "onTransitionStart"),
    kl(ln, "onTransitionCancel"),
    kl(Al, "onTransitionEnd"),
    Pl("onMouseEnter", ["mouseout", "mouseover"]),
    Pl("onMouseLeave", ["mouseout", "mouseover"]),
    Pl("onPointerEnter", ["pointerout", "pointerover"]),
    Pl("onPointerLeave", ["pointerout", "pointerover"]),
    xl(
      "onChange",
      "change click focusin focusout input keydown keyup selectionchange".split(
        " ",
      ),
    ),
    xl(
      "onSelect",
      "focusout contextmenu dragend focusin keydown keyup mousedown mouseup selectionchange".split(
        " ",
      ),
    ),
    xl("onBeforeInput", ["compositionend", "keypress", "textInput", "paste"]),
    xl(
      "onCompositionEnd",
      "compositionend focusout keydown keypress keyup mousedown".split(" "),
    ),
    xl(
      "onCompositionStart",
      "compositionstart focusout keydown keypress keyup mousedown".split(" "),
    ),
    xl(
      "onCompositionUpdate",
      "compositionupdate focusout keydown keypress keyup mousedown".split(" "),
    ));
  var Ui =
      "abort canplay canplaythrough durationchange emptied encrypted ended error loadeddata loadedmetadata loadstart pause play playing progress ratechange resize seeked seeking stalled suspend timeupdate volumechange waiting".split(
        " ",
      ),
    f1 = new Set(
      "beforetoggle cancel close invalid load scroll scrollend toggle"
        .split(" ")
        .concat(Ui),
    );
  function Bm(e, t) {
    t = (t & 4) !== 0;
    for (var l = 0; l < e.length; l++) {
      var a = e[l],
        n3 = a.event;
      a = a.listeners;
      e: {
        var u = void 0;
        if (t)
          for (var c = a.length - 1; 0 <= c; c--) {
            var f = a[c],
              y2 = f.instance,
              w = f.currentTarget;
            if (((f = f.listener), y2 !== u && n3.isPropagationStopped()))
              break e;
            ((u = f), (n3.currentTarget = w));
            try {
              u(n3);
            } catch (j) {
              _c(j);
            }
            ((n3.currentTarget = null), (u = y2));
          }
        else
          for (c = 0; c < a.length; c++) {
            if (
              ((f = a[c]),
              (y2 = f.instance),
              (w = f.currentTarget),
              (f = f.listener),
              y2 !== u && n3.isPropagationStopped())
            )
              break e;
            ((u = f), (n3.currentTarget = w));
            try {
              u(n3);
            } catch (j) {
              _c(j);
            }
            ((n3.currentTarget = null), (u = y2));
          }
      }
    }
  }
  function pe(e, t) {
    var l = t[Xt];
    l === void 0 && (l = t[Xt] = /* @__PURE__ */ new Set());
    var a = e + "__bubble";
    l.has(a) || (Hm(t, e, 2, false), l.add(a));
  }
  function Ef(e, t, l) {
    var a = 0;
    (t && (a |= 4), Hm(l, e, a, t));
  }
  var ss = "_reactListening" + Math.random().toString(36).slice(2);
  function Af(e) {
    if (!e[ss]) {
      ((e[ss] = true),
        ga.forEach(function (l) {
          l !== "selectionchange" &&
            (f1.has(l) || Ef(l, false, e), Ef(l, true, e));
        }));
      var t = e.nodeType === 9 ? e : e.ownerDocument;
      t === null || t[ss] || ((t[ss] = true), Ef("selectionchange", false, t));
    }
  }
  function Hm(e, t, l, a) {
    switch (mh(t)) {
      case 2:
        var n3 = H1;
        break;
      case 8:
        n3 = q1;
        break;
      default:
        n3 = Gf;
    }
    ((l = n3.bind(null, t, l, e)),
      (n3 = void 0),
      !ru ||
        (t !== "touchstart" && t !== "touchmove" && t !== "wheel") ||
        (n3 = true),
      a
        ? n3 !== void 0
          ? e.addEventListener(t, l, { capture: true, passive: n3 })
          : e.addEventListener(t, l, true)
        : n3 !== void 0
          ? e.addEventListener(t, l, { passive: n3 })
          : e.addEventListener(t, l, false));
  }
  function Nf(e, t, l, a, n3) {
    var u = a;
    if ((t & 1) === 0 && (t & 2) === 0 && a !== null)
      e: for (;;) {
        if (a === null) return;
        var c = a.tag;
        if (c === 3 || c === 4) {
          var f = a.stateNode.containerInfo;
          if (f === n3) break;
          if (c === 4)
            for (c = a.return; c !== null;) {
              var y2 = c.tag;
              if ((y2 === 3 || y2 === 4) && c.stateNode.containerInfo === n3)
                return;
              c = c.return;
            }
          for (; f !== null;) {
            if (((c = Ja(f)), c === null)) return;
            if (
              ((y2 = c.tag), y2 === 5 || y2 === 6 || y2 === 26 || y2 === 27)
            ) {
              a = u = c;
              continue e;
            }
            f = f.parentNode;
          }
        }
        a = a.return;
      }
    ac(function () {
      var w = u,
        j = Gl(l),
        C = [];
      e: {
        var N = ri.get(e);
        if (N !== void 0) {
          var M = xa,
            J = e;
          switch (e) {
            case "keypress":
              if (Vl(l) === 0) break e;
            case "keydown":
            case "keyup":
              M = Zs;
              break;
            case "focusin":
              ((J = "focus"), (M = mu));
              break;
            case "focusout":
              ((J = "blur"), (M = mu));
              break;
            case "beforeblur":
            case "afterblur":
              M = mu;
              break;
            case "click":
              if (l.button === 2) break e;
            case "auxclick":
            case "dblclick":
            case "mousedown":
            case "mousemove":
            case "mouseup":
            case "mouseout":
            case "mouseover":
            case "contextmenu":
              M = nc;
              break;
            case "drag":
            case "dragend":
            case "dragenter":
            case "dragexit":
            case "dragleave":
            case "dragover":
            case "dragstart":
            case "drop":
              M = uc;
              break;
            case "touchcancel":
            case "touchend":
            case "touchmove":
            case "touchstart":
              M = dc;
              break;
            case Te:
            case dt2:
            case Rt2:
              M = ic;
              break;
            case Al:
              M = mc;
              break;
            case "scroll":
            case "scrollend":
              M = fl;
              break;
            case "wheel":
              M = yc;
              break;
            case "copy":
            case "cut":
            case "paste":
              M = cc;
              break;
            case "gotpointercapture":
            case "lostpointercapture":
            case "pointercancel":
            case "pointerdown":
            case "pointermove":
            case "pointerout":
            case "pointerover":
            case "pointerup":
              M = rc;
              break;
            case "toggle":
            case "beforetoggle":
              M = ai;
          }
          var ne = (t & 4) !== 0,
            Ge = !ne && (e === "scroll" || e === "scrollend"),
            p2 = ne ? (N !== null ? N + "Capture" : null) : N;
          ne = [];
          for (var g = w, _2; g !== null;) {
            var R = g;
            if (
              ((_2 = R.stateNode),
              (R = R.tag),
              (R !== 5 && R !== 26 && R !== 27) ||
                _2 === null ||
                p2 === null ||
                ((R = pa(g, p2)), R != null && ne.push(Li(g, R, _2))),
              Ge)
            )
              break;
            g = g.return;
          }
          0 < ne.length &&
            ((N = new M(N, J, null, l, j)),
            C.push({ event: N, listeners: ne }));
        }
      }
      if ((t & 7) === 0) {
        e: {
          if (
            ((N = e === "mouseover" || e === "pointerover"),
            (M = e === "mouseout" || e === "pointerout"),
            N &&
              l !== $t2 &&
              (J = l.relatedTarget || l.fromElement) &&
              (Ja(J) || J[Ka]))
          )
            break e;
          if (
            (M || N) &&
            ((N =
              j.window === j
                ? j
                : (N = j.ownerDocument)
                  ? N.defaultView || N.parentWindow
                  : window),
            M
              ? ((J = l.relatedTarget || l.toElement),
                (M = w),
                (J = J ? Ja(J) : null),
                J !== null &&
                  ((Ge = b(J)),
                  (ne = J.tag),
                  J !== Ge || (ne !== 5 && ne !== 27 && ne !== 6)) &&
                  (J = null))
              : ((M = null), (J = w)),
            M !== J)
          ) {
            if (
              ((ne = nc),
              (R = "onMouseLeave"),
              (p2 = "onMouseEnter"),
              (g = "mouse"),
              (e === "pointerout" || e === "pointerover") &&
                ((ne = rc),
                (R = "onPointerLeave"),
                (p2 = "onPointerEnter"),
                (g = "pointer")),
              (Ge = M == null ? N : Rn(M)),
              (_2 = J == null ? N : Rn(J)),
              (N = new ne(R, g + "leave", M, l, j)),
              (N.target = Ge),
              (N.relatedTarget = _2),
              (R = null),
              Ja(j) === w &&
                ((ne = new ne(p2, g + "enter", J, l, j)),
                (ne.target = _2),
                (ne.relatedTarget = Ge),
                (R = ne)),
              (Ge = R),
              M && J)
            )
              t: {
                for (ne = r1, p2 = M, g = J, _2 = 0, R = p2; R; R = ne(R)) _2++;
                R = 0;
                for (var ee = g; ee; ee = ne(ee)) R++;
                for (; 0 < _2 - R;) ((p2 = ne(p2)), _2--);
                for (; 0 < R - _2;) ((g = ne(g)), R--);
                for (; _2--;) {
                  if (p2 === g || (g !== null && p2 === g.alternate)) {
                    ne = p2;
                    break t;
                  }
                  ((p2 = ne(p2)), (g = ne(g)));
                }
                ne = null;
              }
            else ne = null;
            (M !== null && qm(C, N, M, ne, false),
              J !== null && Ge !== null && qm(C, Ge, J, ne, true));
          }
        }
        e: {
          if (
            ((N = w ? Rn(w) : window),
            (M = N.nodeName && N.nodeName.toLowerCase()),
            M === "select" || (M === "input" && N.type === "file"))
          )
            var Re = gu;
          else if (yu(N))
            if (wa) Re = to;
            else {
              Re = Ps;
              var F = Sc;
            }
          else
            ((M = N.nodeName),
              !M ||
              M.toLowerCase() !== "input" ||
              (N.type !== "checkbox" && N.type !== "radio")
                ? w && Cn(w.elementType) && (Re = gu)
                : (Re = eo));
          if (Re && (Re = Re(e, w))) {
            pc(C, Re, l, j);
            break e;
          }
          (F && F(e, N, w),
            e === "focusout" &&
              w &&
              N.type === "number" &&
              w.memoizedProps.value != null &&
              Et2(N, "number", N.value));
        }
        switch (((F = w ? Rn(w) : window), e)) {
          case "focusin":
            (yu(F) || F.contentEditable === "true") &&
              ((v = F), (x = w), (L = null));
            break;
          case "focusout":
            L = x = v = null;
            break;
          case "mousedown":
            E2 = true;
            break;
          case "contextmenu":
          case "mouseup":
          case "dragend":
            ((E2 = false), H(C, l, j));
            break;
          case "selectionchange":
            if (m) break;
          case "keydown":
          case "keyup":
            H(C, l, j);
        }
        var de;
        if (Hn)
          e: {
            switch (e) {
              case "compositionstart":
                var we = "onCompositionStart";
                break e;
              case "compositionend":
                we = "onCompositionEnd";
                break e;
              case "compositionupdate":
                we = "onCompositionUpdate";
                break e;
            }
            we = void 0;
          }
        else
          Ia
            ? bc(e, l) && (we = "onCompositionEnd")
            : e === "keydown" &&
              l.keyCode === 229 &&
              (we = "onCompositionStart");
        (we &&
          (Gn &&
            l.locale !== "ko" &&
            (Ia || we !== "onCompositionStart"
              ? we === "onCompositionEnd" && Ia && (de = Un())
              : ((Yl = j),
                (Iu = "value" in Yl ? Yl.value : Yl.textContent),
                (Ia = true))),
          (F = os(w, we)),
          0 < F.length &&
            ((we = new Wa(we, e, null, l, j)),
            C.push({ event: we, listeners: F }),
            de
              ? (we.data = de)
              : ((de = ui(l)), de !== null && (we.data = de)))),
          (de = hu ? Fs(e, l) : Ws(e, l)) &&
            ((we = os(w, "onBeforeInput")),
            0 < we.length &&
              ((F = new Wa("onBeforeInput", "beforeinput", null, l, j)),
              C.push({ event: F, listeners: we }),
              (F.data = de))),
          c1(C, e, w, l, j));
      }
      Bm(C, t);
    });
  }
  function Li(e, t, l) {
    return { instance: e, listener: t, currentTarget: l };
  }
  function os(e, t) {
    for (var l = t + "Capture", a = []; e !== null;) {
      var n3 = e,
        u = n3.stateNode;
      if (
        ((n3 = n3.tag),
        (n3 !== 5 && n3 !== 26 && n3 !== 27) ||
          u === null ||
          ((n3 = pa(e, l)),
          n3 != null && a.unshift(Li(e, n3, u)),
          (n3 = pa(e, t)),
          n3 != null && a.push(Li(e, n3, u))),
        e.tag === 3)
      )
        return a;
      e = e.return;
    }
    return [];
  }
  function r1(e) {
    if (e === null) return null;
    do e = e.return;
    while (e && e.tag !== 5 && e.tag !== 27);
    return e || null;
  }
  function qm(e, t, l, a, n3) {
    for (var u = t._reactName, c = []; l !== null && l !== a;) {
      var f = l,
        y2 = f.alternate,
        w = f.stateNode;
      if (((f = f.tag), y2 !== null && y2 === a)) break;
      ((f !== 5 && f !== 26 && f !== 27) ||
        w === null ||
        ((y2 = w),
        n3
          ? ((w = pa(l, u)), w != null && c.unshift(Li(l, w, y2)))
          : n3 || ((w = pa(l, u)), w != null && c.push(Li(l, w, y2)))),
        (l = l.return));
    }
    c.length !== 0 && e.push({ event: t, listeners: c });
  }
  var d1 = /\r\n?/g,
    m1 = /\u0000|\uFFFD/g;
  function Gm(e) {
    return (typeof e == "string" ? e : "" + e)
      .replace(
        d1,
        `
`,
      )
      .replace(m1, "");
  }
  function Ym(e, t) {
    return ((t = Gm(t)), Gm(e) === t);
  }
  function qe(e, t, l, a, n3, u) {
    switch (l) {
      case "children":
        typeof a == "string"
          ? t === "body" || (t === "textarea" && a === "") || _l(e, a)
          : (typeof a == "number" || typeof a == "bigint") &&
            t !== "body" &&
            _l(e, "" + a);
        break;
      case "className":
        ea(e, "class", a);
        break;
      case "tabIndex":
        ea(e, "tabindex", a);
        break;
      case "dir":
      case "role":
      case "viewBox":
      case "width":
      case "height":
        ea(e, l, a);
        break;
      case "style":
        ot2(e, a, u);
        break;
      case "data":
        if (t !== "object") {
          ea(e, "data", a);
          break;
        }
      case "src":
      case "href":
        if (a === "" && (t !== "a" || l !== "href")) {
          e.removeAttribute(l);
          break;
        }
        if (
          a == null ||
          typeof a == "function" ||
          typeof a == "symbol" ||
          typeof a == "boolean"
        ) {
          e.removeAttribute(l);
          break;
        }
        ((a = Jt("" + a)), e.setAttribute(l, a));
        break;
      case "action":
      case "formAction":
        if (typeof a == "function") {
          e.setAttribute(
            l,
            "javascript:throw new Error('A React form was unexpectedly submitted. If you called form.submit() manually, consider using form.requestSubmit() instead. If you\\'re trying to use event.stopPropagation() in a submit event handler, consider also calling event.preventDefault().')",
          );
          break;
        } else
          typeof u == "function" &&
            (l === "formAction"
              ? (t !== "input" && qe(e, t, "name", n3.name, n3, null),
                qe(e, t, "formEncType", n3.formEncType, n3, null),
                qe(e, t, "formMethod", n3.formMethod, n3, null),
                qe(e, t, "formTarget", n3.formTarget, n3, null))
              : (qe(e, t, "encType", n3.encType, n3, null),
                qe(e, t, "method", n3.method, n3, null),
                qe(e, t, "target", n3.target, n3, null)));
        if (a == null || typeof a == "symbol" || typeof a == "boolean") {
          e.removeAttribute(l);
          break;
        }
        ((a = Jt("" + a)), e.setAttribute(l, a));
        break;
      case "onClick":
        a != null && (e.onclick = Nt2);
        break;
      case "onScroll":
        a != null && pe("scroll", e);
        break;
      case "onScrollEnd":
        a != null && pe("scrollend", e);
        break;
      case "dangerouslySetInnerHTML":
        if (a != null) {
          if (typeof a != "object" || !("__html" in a)) throw Error(r(61));
          if (((l = a.__html), l != null)) {
            if (n3.children != null) throw Error(r(60));
            e.innerHTML = l;
          }
        }
        break;
      case "multiple":
        e.multiple = a && typeof a != "function" && typeof a != "symbol";
        break;
      case "muted":
        e.muted = a && typeof a != "function" && typeof a != "symbol";
        break;
      case "suppressContentEditableWarning":
      case "suppressHydrationWarning":
      case "defaultValue":
      case "defaultChecked":
      case "innerHTML":
      case "ref":
        break;
      case "autoFocus":
        break;
      case "xlinkHref":
        if (
          a == null ||
          typeof a == "function" ||
          typeof a == "boolean" ||
          typeof a == "symbol"
        ) {
          e.removeAttribute("xlink:href");
          break;
        }
        ((l = Jt("" + a)),
          e.setAttributeNS("http://www.w3.org/1999/xlink", "xlink:href", l));
        break;
      case "contentEditable":
      case "spellCheck":
      case "draggable":
      case "value":
      case "autoReverse":
      case "externalResourcesRequired":
      case "focusable":
      case "preserveAlpha":
        a != null && typeof a != "function" && typeof a != "symbol"
          ? e.setAttribute(l, "" + a)
          : e.removeAttribute(l);
        break;
      case "inert":
      case "allowFullScreen":
      case "async":
      case "autoPlay":
      case "controls":
      case "default":
      case "defer":
      case "disabled":
      case "disablePictureInPicture":
      case "disableRemotePlayback":
      case "formNoValidate":
      case "hidden":
      case "loop":
      case "noModule":
      case "noValidate":
      case "open":
      case "playsInline":
      case "readOnly":
      case "required":
      case "reversed":
      case "scoped":
      case "seamless":
      case "itemScope":
        a && typeof a != "function" && typeof a != "symbol"
          ? e.setAttribute(l, "")
          : e.removeAttribute(l);
        break;
      case "capture":
      case "download":
        a === true
          ? e.setAttribute(l, "")
          : a !== false &&
              a != null &&
              typeof a != "function" &&
              typeof a != "symbol"
            ? e.setAttribute(l, a)
            : e.removeAttribute(l);
        break;
      case "cols":
      case "rows":
      case "size":
      case "span":
        a != null &&
        typeof a != "function" &&
        typeof a != "symbol" &&
        !isNaN(a) &&
        1 <= a
          ? e.setAttribute(l, a)
          : e.removeAttribute(l);
        break;
      case "rowSpan":
      case "start":
        a == null || typeof a == "function" || typeof a == "symbol" || isNaN(a)
          ? e.removeAttribute(l)
          : e.setAttribute(l, a);
        break;
      case "popover":
        (pe("beforetoggle", e), pe("toggle", e), Ie(e, "popover", a));
        break;
      case "xlinkActuate":
        Je(e, "http://www.w3.org/1999/xlink", "xlink:actuate", a);
        break;
      case "xlinkArcrole":
        Je(e, "http://www.w3.org/1999/xlink", "xlink:arcrole", a);
        break;
      case "xlinkRole":
        Je(e, "http://www.w3.org/1999/xlink", "xlink:role", a);
        break;
      case "xlinkShow":
        Je(e, "http://www.w3.org/1999/xlink", "xlink:show", a);
        break;
      case "xlinkTitle":
        Je(e, "http://www.w3.org/1999/xlink", "xlink:title", a);
        break;
      case "xlinkType":
        Je(e, "http://www.w3.org/1999/xlink", "xlink:type", a);
        break;
      case "xmlBase":
        Je(e, "http://www.w3.org/XML/1998/namespace", "xml:base", a);
        break;
      case "xmlLang":
        Je(e, "http://www.w3.org/XML/1998/namespace", "xml:lang", a);
        break;
      case "xmlSpace":
        Je(e, "http://www.w3.org/XML/1998/namespace", "xml:space", a);
        break;
      case "is":
        Ie(e, "is", a);
        break;
      case "innerText":
      case "textContent":
        break;
      default:
        (!(2 < l.length) ||
          (l[0] !== "o" && l[0] !== "O") ||
          (l[1] !== "n" && l[1] !== "N")) &&
          ((l = ql.get(l) || l), Ie(e, l, a));
    }
  }
  function Mf(e, t, l, a, n3, u) {
    switch (l) {
      case "style":
        ot2(e, a, u);
        break;
      case "dangerouslySetInnerHTML":
        if (a != null) {
          if (typeof a != "object" || !("__html" in a)) throw Error(r(61));
          if (((l = a.__html), l != null)) {
            if (n3.children != null) throw Error(r(60));
            e.innerHTML = l;
          }
        }
        break;
      case "children":
        typeof a == "string"
          ? _l(e, a)
          : (typeof a == "number" || typeof a == "bigint") && _l(e, "" + a);
        break;
      case "onScroll":
        a != null && pe("scroll", e);
        break;
      case "onScrollEnd":
        a != null && pe("scrollend", e);
        break;
      case "onClick":
        a != null && (e.onclick = Nt2);
        break;
      case "suppressContentEditableWarning":
      case "suppressHydrationWarning":
      case "innerHTML":
      case "ref":
        break;
      case "innerText":
      case "textContent":
        break;
      default:
        if (!On.hasOwnProperty(l))
          e: {
            if (
              l[0] === "o" &&
              l[1] === "n" &&
              ((n3 = l.endsWith("Capture")),
              (t = l.slice(2, n3 ? l.length - 7 : void 0)),
              (u = e[et] || null),
              (u = u != null ? u[l] : null),
              typeof u == "function" && e.removeEventListener(t, u, n3),
              typeof a == "function")
            ) {
              (typeof u != "function" &&
                u !== null &&
                (l in e
                  ? (e[l] = null)
                  : e.hasAttribute(l) && e.removeAttribute(l)),
                e.addEventListener(t, a, n3));
              break e;
            }
            l in e
              ? (e[l] = a)
              : a === true
                ? e.setAttribute(l, "")
                : Ie(e, l, a);
          }
    }
  }
  function Lt2(e, t, l) {
    switch (t) {
      case "div":
      case "span":
      case "svg":
      case "path":
      case "a":
      case "g":
      case "p":
      case "li":
        break;
      case "img":
        (pe("error", e), pe("load", e));
        var a = false,
          n3 = false,
          u;
        for (u in l)
          if (l.hasOwnProperty(u)) {
            var c = l[u];
            if (c != null)
              switch (u) {
                case "src":
                  a = true;
                  break;
                case "srcSet":
                  n3 = true;
                  break;
                case "children":
                case "dangerouslySetInnerHTML":
                  throw Error(r(137, t));
                default:
                  qe(e, t, u, c, l, null);
              }
          }
        (n3 && qe(e, t, "srcSet", l.srcSet, l, null),
          a && qe(e, t, "src", l.src, l, null));
        return;
      case "input":
        pe("invalid", e);
        var f = (u = c = n3 = null),
          y2 = null,
          w = null;
        for (a in l)
          if (l.hasOwnProperty(a)) {
            var j = l[a];
            if (j != null)
              switch (a) {
                case "name":
                  n3 = j;
                  break;
                case "type":
                  c = j;
                  break;
                case "checked":
                  y2 = j;
                  break;
                case "defaultChecked":
                  w = j;
                  break;
                case "value":
                  u = j;
                  break;
                case "defaultValue":
                  f = j;
                  break;
                case "children":
                case "dangerouslySetInnerHTML":
                  if (j != null) throw Error(r(137, t));
                  break;
                default:
                  qe(e, t, a, j, l, null);
              }
          }
        ze(e, u, f, y2, w, c, n3, false);
        return;
      case "select":
        (pe("invalid", e), (a = c = u = null));
        for (n3 in l)
          if (l.hasOwnProperty(n3) && ((f = l[n3]), f != null))
            switch (n3) {
              case "value":
                u = f;
                break;
              case "defaultValue":
                c = f;
                break;
              case "multiple":
                a = f;
              default:
                qe(e, t, n3, f, l, null);
            }
        ((t = u),
          (l = c),
          (e.multiple = !!a),
          t != null
            ? At2(e, !!a, t, false)
            : l != null && At2(e, !!a, l, true));
        return;
      case "textarea":
        (pe("invalid", e), (u = n3 = a = null));
        for (c in l)
          if (l.hasOwnProperty(c) && ((f = l[c]), f != null))
            switch (c) {
              case "value":
                a = f;
                break;
              case "defaultValue":
                n3 = f;
                break;
              case "children":
                u = f;
                break;
              case "dangerouslySetInnerHTML":
                if (f != null) throw Error(r(91));
                break;
              default:
                qe(e, t, c, f, l, null);
            }
        Wu(e, a, n3, u);
        return;
      case "option":
        for (y2 in l)
          l.hasOwnProperty(y2) &&
            ((a = l[y2]), a != null) &&
            (y2 === "selected"
              ? (e.selected =
                  a && typeof a != "function" && typeof a != "symbol")
              : qe(e, t, y2, a, l, null));
        return;
      case "dialog":
        (pe("beforetoggle", e),
          pe("toggle", e),
          pe("cancel", e),
          pe("close", e));
        break;
      case "iframe":
      case "object":
        pe("load", e);
        break;
      case "video":
      case "audio":
        for (a = 0; a < Ui.length; a++) pe(Ui[a], e);
        break;
      case "image":
        (pe("error", e), pe("load", e));
        break;
      case "details":
        pe("toggle", e);
        break;
      case "embed":
      case "source":
      case "link":
        (pe("error", e), pe("load", e));
      case "area":
      case "base":
      case "br":
      case "col":
      case "hr":
      case "keygen":
      case "meta":
      case "param":
      case "track":
      case "wbr":
      case "menuitem":
        for (w in l)
          if (l.hasOwnProperty(w) && ((a = l[w]), a != null))
            switch (w) {
              case "children":
              case "dangerouslySetInnerHTML":
                throw Error(r(137, t));
              default:
                qe(e, t, w, a, l, null);
            }
        return;
      default:
        if (Cn(t)) {
          for (j in l)
            l.hasOwnProperty(j) &&
              ((a = l[j]), a !== void 0 && Mf(e, t, j, a, l, void 0));
          return;
        }
    }
    for (f in l)
      l.hasOwnProperty(f) && ((a = l[f]), a != null && qe(e, t, f, a, l, null));
  }
  function h1(e, t, l, a) {
    switch (t) {
      case "div":
      case "span":
      case "svg":
      case "path":
      case "a":
      case "g":
      case "p":
      case "li":
        break;
      case "input":
        var n3 = null,
          u = null,
          c = null,
          f = null,
          y2 = null,
          w = null,
          j = null;
        for (M in l) {
          var C = l[M];
          if (l.hasOwnProperty(M) && C != null)
            switch (M) {
              case "checked":
                break;
              case "value":
                break;
              case "defaultValue":
                y2 = C;
              default:
                a.hasOwnProperty(M) || qe(e, t, M, null, a, C);
            }
        }
        for (var N in a) {
          var M = a[N];
          if (((C = l[N]), a.hasOwnProperty(N) && (M != null || C != null)))
            switch (N) {
              case "type":
                u = M;
                break;
              case "name":
                n3 = M;
                break;
              case "checked":
                w = M;
                break;
              case "defaultChecked":
                j = M;
                break;
              case "value":
                c = M;
                break;
              case "defaultValue":
                f = M;
                break;
              case "children":
              case "dangerouslySetInnerHTML":
                if (M != null) throw Error(r(137, t));
                break;
              default:
                M !== C && qe(e, t, N, M, a, C);
            }
        }
        Fu(e, c, f, y2, w, j, u, n3);
        return;
      case "select":
        M = c = f = N = null;
        for (u in l)
          if (((y2 = l[u]), l.hasOwnProperty(u) && y2 != null))
            switch (u) {
              case "value":
                break;
              case "multiple":
                M = y2;
              default:
                a.hasOwnProperty(u) || qe(e, t, u, null, a, y2);
            }
        for (n3 in a)
          if (
            ((u = a[n3]),
            (y2 = l[n3]),
            a.hasOwnProperty(n3) && (u != null || y2 != null))
          )
            switch (n3) {
              case "value":
                N = u;
                break;
              case "defaultValue":
                f = u;
                break;
              case "multiple":
                c = u;
              default:
                u !== y2 && qe(e, t, n3, u, a, y2);
            }
        ((t = f),
          (l = c),
          (a = M),
          N != null
            ? At2(e, !!l, N, false)
            : !!a != !!l &&
              (t != null
                ? At2(e, !!l, t, true)
                : At2(e, !!l, l ? [] : "", false)));
        return;
      case "textarea":
        M = N = null;
        for (f in l)
          if (
            ((n3 = l[f]),
            l.hasOwnProperty(f) && n3 != null && !a.hasOwnProperty(f))
          )
            switch (f) {
              case "value":
                break;
              case "children":
                break;
              default:
                qe(e, t, f, null, a, n3);
            }
        for (c in a)
          if (
            ((n3 = a[c]),
            (u = l[c]),
            a.hasOwnProperty(c) && (n3 != null || u != null))
          )
            switch (c) {
              case "value":
                N = n3;
                break;
              case "defaultValue":
                M = n3;
                break;
              case "children":
                break;
              case "dangerouslySetInnerHTML":
                if (n3 != null) throw Error(r(91));
                break;
              default:
                n3 !== u && qe(e, t, c, n3, a, u);
            }
        Fa(e, N, M);
        return;
      case "option":
        for (var J in l)
          ((N = l[J]),
            l.hasOwnProperty(J) &&
              N != null &&
              !a.hasOwnProperty(J) &&
              (J === "selected"
                ? (e.selected = false)
                : qe(e, t, J, null, a, N)));
        for (y2 in a)
          ((N = a[y2]),
            (M = l[y2]),
            a.hasOwnProperty(y2) &&
              N !== M &&
              (N != null || M != null) &&
              (y2 === "selected"
                ? (e.selected =
                    N && typeof N != "function" && typeof N != "symbol")
                : qe(e, t, y2, N, a, M)));
        return;
      case "img":
      case "link":
      case "area":
      case "base":
      case "br":
      case "col":
      case "embed":
      case "hr":
      case "keygen":
      case "meta":
      case "param":
      case "source":
      case "track":
      case "wbr":
      case "menuitem":
        for (var ne in l)
          ((N = l[ne]),
            l.hasOwnProperty(ne) &&
              N != null &&
              !a.hasOwnProperty(ne) &&
              qe(e, t, ne, null, a, N));
        for (w in a)
          if (
            ((N = a[w]),
            (M = l[w]),
            a.hasOwnProperty(w) && N !== M && (N != null || M != null))
          )
            switch (w) {
              case "children":
              case "dangerouslySetInnerHTML":
                if (N != null) throw Error(r(137, t));
                break;
              default:
                qe(e, t, w, N, a, M);
            }
        return;
      default:
        if (Cn(t)) {
          for (var Ge in l)
            ((N = l[Ge]),
              l.hasOwnProperty(Ge) &&
                N !== void 0 &&
                !a.hasOwnProperty(Ge) &&
                Mf(e, t, Ge, void 0, a, N));
          for (j in a)
            ((N = a[j]),
              (M = l[j]),
              !a.hasOwnProperty(j) ||
                N === M ||
                (N === void 0 && M === void 0) ||
                Mf(e, t, j, N, a, M));
          return;
        }
    }
    for (var p2 in l)
      ((N = l[p2]),
        l.hasOwnProperty(p2) &&
          N != null &&
          !a.hasOwnProperty(p2) &&
          qe(e, t, p2, null, a, N));
    for (C in a)
      ((N = a[C]),
        (M = l[C]),
        !a.hasOwnProperty(C) ||
          N === M ||
          (N == null && M == null) ||
          qe(e, t, C, N, a, M));
  }
  function Vm(e) {
    switch (e) {
      case "css":
      case "script":
      case "font":
      case "img":
      case "image":
      case "input":
      case "link":
        return true;
      default:
        return false;
    }
  }
  function y1() {
    if (typeof performance.getEntriesByType == "function") {
      for (
        var e = 0, t = 0, l = performance.getEntriesByType("resource"), a = 0;
        a < l.length;
        a++
      ) {
        var n3 = l[a],
          u = n3.transferSize,
          c = n3.initiatorType,
          f = n3.duration;
        if (u && f && Vm(c)) {
          for (c = 0, f = n3.responseEnd, a += 1; a < l.length; a++) {
            var y2 = l[a],
              w = y2.startTime;
            if (w > f) break;
            var j = y2.transferSize,
              C = y2.initiatorType;
            j &&
              Vm(C) &&
              ((y2 = y2.responseEnd),
              (c += j * (y2 < f ? 1 : (f - w) / (y2 - w))));
          }
          if ((--a, (t += (8 * (u + c)) / (n3.duration / 1e3)), e++, 10 < e))
            break;
        }
      }
      if (0 < e) return t / e / 1e6;
    }
    return navigator.connection &&
      ((e = navigator.connection.downlink), typeof e == "number")
      ? e
      : 5;
  }
  var Tf = null,
    jf = null;
  function fs(e) {
    return e.nodeType === 9 ? e : e.ownerDocument;
  }
  function Xm(e) {
    switch (e) {
      case "http://www.w3.org/2000/svg":
        return 1;
      case "http://www.w3.org/1998/Math/MathML":
        return 2;
      default:
        return 0;
    }
  }
  function Qm(e, t) {
    if (e === 0)
      switch (t) {
        case "svg":
          return 1;
        case "math":
          return 2;
        default:
          return 0;
      }
    return e === 1 && t === "foreignObject" ? 0 : e;
  }
  function zf(e, t) {
    return (
      e === "textarea" ||
      e === "noscript" ||
      typeof t.children == "string" ||
      typeof t.children == "number" ||
      typeof t.children == "bigint" ||
      (typeof t.dangerouslySetInnerHTML == "object" &&
        t.dangerouslySetInnerHTML !== null &&
        t.dangerouslySetInnerHTML.__html != null)
    );
  }
  var Rf = null;
  function g1() {
    var e = window.event;
    return e && e.type === "popstate"
      ? e === Rf
        ? false
        : ((Rf = e), true)
      : ((Rf = null), false);
  }
  var km = typeof setTimeout == "function" ? setTimeout : void 0,
    v1 = typeof clearTimeout == "function" ? clearTimeout : void 0,
    Zm = typeof Promise == "function" ? Promise : void 0,
    b1 =
      typeof queueMicrotask == "function"
        ? queueMicrotask
        : typeof Zm < "u"
          ? function (e) {
              return Zm.resolve(null).then(e).catch(p1);
            }
          : km;
  function p1(e) {
    setTimeout(function () {
      throw e;
    });
  }
  function Sn(e) {
    return e === "head";
  }
  function Km(e, t) {
    var l = t,
      a = 0;
    do {
      var n3 = l.nextSibling;
      if ((e.removeChild(l), n3 && n3.nodeType === 8))
        if (((l = n3.data), l === "/$" || l === "/&")) {
          if (a === 0) {
            (e.removeChild(n3), Xu(t));
            return;
          }
          a--;
        } else if (
          l === "$" ||
          l === "$?" ||
          l === "$~" ||
          l === "$!" ||
          l === "&"
        )
          a++;
        else if (l === "html") Bi(e.ownerDocument.documentElement);
        else if (l === "head") {
          ((l = e.ownerDocument.head), Bi(l));
          for (var u = l.firstChild; u;) {
            var c = u.nextSibling,
              f = u.nodeName;
            (u[Wl] ||
              f === "SCRIPT" ||
              f === "STYLE" ||
              (f === "LINK" && u.rel.toLowerCase() === "stylesheet") ||
              l.removeChild(u),
              (u = c));
          }
        } else l === "body" && Bi(e.ownerDocument.body);
      l = n3;
    } while (l);
    Xu(t);
  }
  function Jm(e, t) {
    var l = e;
    e = 0;
    do {
      var a = l.nextSibling;
      if (
        (l.nodeType === 1
          ? t
            ? ((l._stashedDisplay = l.style.display),
              (l.style.display = "none"))
            : ((l.style.display = l._stashedDisplay || ""),
              l.getAttribute("style") === "" && l.removeAttribute("style"))
          : l.nodeType === 3 &&
            (t
              ? ((l._stashedText = l.nodeValue), (l.nodeValue = ""))
              : (l.nodeValue = l._stashedText || "")),
        a && a.nodeType === 8)
      )
        if (((l = a.data), l === "/$")) {
          if (e === 0) break;
          e--;
        } else (l !== "$" && l !== "$?" && l !== "$~" && l !== "$!") || e++;
      l = a;
    } while (l);
  }
  function Of(e) {
    var t = e.firstChild;
    for (t && t.nodeType === 10 && (t = t.nextSibling); t;) {
      var l = t;
      switch (((t = t.nextSibling), l.nodeName)) {
        case "HTML":
        case "HEAD":
        case "BODY":
          (Of(l), iu(l));
          continue;
        case "SCRIPT":
        case "STYLE":
          continue;
        case "LINK":
          if (l.rel.toLowerCase() === "stylesheet") continue;
      }
      e.removeChild(l);
    }
  }
  function S1(e, t, l, a) {
    for (; e.nodeType === 1;) {
      var n3 = l;
      if (e.nodeName.toLowerCase() !== t.toLowerCase()) {
        if (!a && (e.nodeName !== "INPUT" || e.type !== "hidden")) break;
      } else if (a) {
        if (!e[Wl])
          switch (t) {
            case "meta":
              if (!e.hasAttribute("itemprop")) break;
              return e;
            case "link":
              if (
                ((u = e.getAttribute("rel")),
                u === "stylesheet" && e.hasAttribute("data-precedence"))
              )
                break;
              if (
                u !== n3.rel ||
                e.getAttribute("href") !==
                  (n3.href == null || n3.href === "" ? null : n3.href) ||
                e.getAttribute("crossorigin") !==
                  (n3.crossOrigin == null ? null : n3.crossOrigin) ||
                e.getAttribute("title") !== (n3.title == null ? null : n3.title)
              )
                break;
              return e;
            case "style":
              if (e.hasAttribute("data-precedence")) break;
              return e;
            case "script":
              if (
                ((u = e.getAttribute("src")),
                (u !== (n3.src == null ? null : n3.src) ||
                  e.getAttribute("type") !==
                    (n3.type == null ? null : n3.type) ||
                  e.getAttribute("crossorigin") !==
                    (n3.crossOrigin == null ? null : n3.crossOrigin)) &&
                  u &&
                  e.hasAttribute("async") &&
                  !e.hasAttribute("itemprop"))
              )
                break;
              return e;
            default:
              return e;
          }
      } else if (t === "input" && e.type === "hidden") {
        var u = n3.name == null ? null : "" + n3.name;
        if (n3.type === "hidden" && e.getAttribute("name") === u) return e;
      } else return e;
      if (((e = Ol(e.nextSibling)), e === null)) break;
    }
    return null;
  }
  function x1(e, t, l) {
    if (t === "") return null;
    for (; e.nodeType !== 3;)
      if (
        ((e.nodeType !== 1 || e.nodeName !== "INPUT" || e.type !== "hidden") &&
          !l) ||
        ((e = Ol(e.nextSibling)), e === null)
      )
        return null;
    return e;
  }
  function $m(e, t) {
    for (; e.nodeType !== 8;)
      if (
        ((e.nodeType !== 1 || e.nodeName !== "INPUT" || e.type !== "hidden") &&
          !t) ||
        ((e = Ol(e.nextSibling)), e === null)
      )
        return null;
    return e;
  }
  function Df(e) {
    return e.data === "$?" || e.data === "$~";
  }
  function Cf(e) {
    return (
      e.data === "$!" ||
      (e.data === "$?" && e.ownerDocument.readyState !== "loading")
    );
  }
  function _1(e, t) {
    var l = e.ownerDocument;
    if (e.data === "$~") e._reactRetry = t;
    else if (e.data !== "$?" || l.readyState !== "loading") t();
    else {
      var a = function () {
        (t(), l.removeEventListener("DOMContentLoaded", a));
      };
      (l.addEventListener("DOMContentLoaded", a), (e._reactRetry = a));
    }
  }
  function Ol(e) {
    for (; e != null; e = e.nextSibling) {
      var t = e.nodeType;
      if (t === 1 || t === 3) break;
      if (t === 8) {
        if (
          ((t = e.data),
          t === "$" ||
            t === "$!" ||
            t === "$?" ||
            t === "$~" ||
            t === "&" ||
            t === "F!" ||
            t === "F")
        )
          break;
        if (t === "/$" || t === "/&") return null;
      }
    }
    return e;
  }
  var Uf = null;
  function Fm(e) {
    e = e.nextSibling;
    for (var t = 0; e;) {
      if (e.nodeType === 8) {
        var l = e.data;
        if (l === "/$" || l === "/&") {
          if (t === 0) return Ol(e.nextSibling);
          t--;
        } else
          (l !== "$" && l !== "$!" && l !== "$?" && l !== "$~" && l !== "&") ||
            t++;
      }
      e = e.nextSibling;
    }
    return null;
  }
  function Wm(e) {
    e = e.previousSibling;
    for (var t = 0; e;) {
      if (e.nodeType === 8) {
        var l = e.data;
        if (l === "$" || l === "$!" || l === "$?" || l === "$~" || l === "&") {
          if (t === 0) return e;
          t--;
        } else (l !== "/$" && l !== "/&") || t++;
      }
      e = e.previousSibling;
    }
    return null;
  }
  function Im(e, t, l) {
    switch (((t = fs(l)), e)) {
      case "html":
        if (((e = t.documentElement), !e)) throw Error(r(452));
        return e;
      case "head":
        if (((e = t.head), !e)) throw Error(r(453));
        return e;
      case "body":
        if (((e = t.body), !e)) throw Error(r(454));
        return e;
      default:
        throw Error(r(451));
    }
  }
  function Bi(e) {
    for (var t = e.attributes; t.length;) e.removeAttributeNode(t[0]);
    iu(e);
  }
  var Dl = /* @__PURE__ */ new Map(),
    Pm = /* @__PURE__ */ new Set();
  function rs(e) {
    return typeof e.getRootNode == "function"
      ? e.getRootNode()
      : e.nodeType === 9
        ? e
        : e.ownerDocument;
  }
  var qa = Q.d;
  Q.d = { f: w1, r: E1, D: A1, C: N1, L: M1, m: T1, X: z1, S: j1, M: R1 };
  function w1() {
    var e = qa.f(),
      t = ls();
    return e || t;
  }
  function E1(e) {
    var t = Il(e);
    t !== null && t.tag === 5 && t.type === "form" ? gd(t) : qa.r(e);
  }
  var Gu = typeof document > "u" ? null : document;
  function eh(e, t, l) {
    var a = Gu;
    if (a && typeof t == "string" && t) {
      var n3 = ae(t);
      ((n3 = 'link[rel="' + e + '"][href="' + n3 + '"]'),
        typeof l == "string" && (n3 += '[crossorigin="' + l + '"]'),
        Pm.has(n3) ||
          (Pm.add(n3),
          (e = { rel: e, crossOrigin: l, href: t }),
          a.querySelector(n3) === null &&
            ((t = a.createElement("link")),
            Lt2(t, "link", e),
            st2(t),
            a.head.appendChild(t))));
    }
  }
  function A1(e) {
    (qa.D(e), eh("dns-prefetch", e, null));
  }
  function N1(e, t) {
    (qa.C(e, t), eh("preconnect", e, t));
  }
  function M1(e, t, l) {
    qa.L(e, t, l);
    var a = Gu;
    if (a && e && t) {
      var n3 = 'link[rel="preload"][as="' + ae(t) + '"]';
      t === "image" && l && l.imageSrcSet
        ? ((n3 += '[imagesrcset="' + ae(l.imageSrcSet) + '"]'),
          typeof l.imageSizes == "string" &&
            (n3 += '[imagesizes="' + ae(l.imageSizes) + '"]'))
        : (n3 += '[href="' + ae(e) + '"]');
      var u = n3;
      switch (t) {
        case "style":
          u = Yu(e);
          break;
        case "script":
          u = Vu(e);
      }
      Dl.has(u) ||
        ((e = z(
          {
            rel: "preload",
            href: t === "image" && l && l.imageSrcSet ? void 0 : e,
            as: t,
          },
          l,
        )),
        Dl.set(u, e),
        a.querySelector(n3) !== null ||
          (t === "style" && a.querySelector(Hi(u))) ||
          (t === "script" && a.querySelector(qi(u))) ||
          ((t = a.createElement("link")),
          Lt2(t, "link", e),
          st2(t),
          a.head.appendChild(t)));
    }
  }
  function T1(e, t) {
    qa.m(e, t);
    var l = Gu;
    if (l && e) {
      var a = t && typeof t.as == "string" ? t.as : "script",
        n3 =
          'link[rel="modulepreload"][as="' + ae(a) + '"][href="' + ae(e) + '"]',
        u = n3;
      switch (a) {
        case "audioworklet":
        case "paintworklet":
        case "serviceworker":
        case "sharedworker":
        case "worker":
        case "script":
          u = Vu(e);
      }
      if (
        !Dl.has(u) &&
        ((e = z({ rel: "modulepreload", href: e }, t)),
        Dl.set(u, e),
        l.querySelector(n3) === null)
      ) {
        switch (a) {
          case "audioworklet":
          case "paintworklet":
          case "serviceworker":
          case "sharedworker":
          case "worker":
          case "script":
            if (l.querySelector(qi(u))) return;
        }
        ((a = l.createElement("link")),
          Lt2(a, "link", e),
          st2(a),
          l.head.appendChild(a));
      }
    }
  }
  function j1(e, t, l) {
    qa.S(e, t, l);
    var a = Gu;
    if (a && e) {
      var n3 = $a(a).hoistableStyles,
        u = Yu(e);
      t = t || "default";
      var c = n3.get(u);
      if (!c) {
        var f = { loading: 0, preload: null };
        if ((c = a.querySelector(Hi(u)))) f.loading = 5;
        else {
          ((e = z({ rel: "stylesheet", href: e, "data-precedence": t }, l)),
            (l = Dl.get(u)) && Lf(e, l));
          var y2 = (c = a.createElement("link"));
          (st2(y2),
            Lt2(y2, "link", e),
            (y2._p = new Promise(function (w, j) {
              ((y2.onload = w), (y2.onerror = j));
            })),
            y2.addEventListener("load", function () {
              f.loading |= 1;
            }),
            y2.addEventListener("error", function () {
              f.loading |= 2;
            }),
            (f.loading |= 4),
            ds(c, t, a));
        }
        ((c = { type: "stylesheet", instance: c, count: 1, state: f }),
          n3.set(u, c));
      }
    }
  }
  function z1(e, t) {
    qa.X(e, t);
    var l = Gu;
    if (l && e) {
      var a = $a(l).hoistableScripts,
        n3 = Vu(e),
        u = a.get(n3);
      u ||
        ((u = l.querySelector(qi(n3))),
        u ||
          ((e = z({ src: e, async: true }, t)),
          (t = Dl.get(n3)) && Bf(e, t),
          (u = l.createElement("script")),
          st2(u),
          Lt2(u, "link", e),
          l.head.appendChild(u)),
        (u = { type: "script", instance: u, count: 1, state: null }),
        a.set(n3, u));
    }
  }
  function R1(e, t) {
    qa.M(e, t);
    var l = Gu;
    if (l && e) {
      var a = $a(l).hoistableScripts,
        n3 = Vu(e),
        u = a.get(n3);
      u ||
        ((u = l.querySelector(qi(n3))),
        u ||
          ((e = z({ src: e, async: true, type: "module" }, t)),
          (t = Dl.get(n3)) && Bf(e, t),
          (u = l.createElement("script")),
          st2(u),
          Lt2(u, "link", e),
          l.head.appendChild(u)),
        (u = { type: "script", instance: u, count: 1, state: null }),
        a.set(n3, u));
    }
  }
  function th(e, t, l, a) {
    var n3 = (n3 = je.current) ? rs(n3) : null;
    if (!n3) throw Error(r(446));
    switch (e) {
      case "meta":
      case "title":
        return null;
      case "style":
        return typeof l.precedence == "string" && typeof l.href == "string"
          ? ((t = Yu(l.href)),
            (l = $a(n3).hoistableStyles),
            (a = l.get(t)),
            a ||
              ((a = { type: "style", instance: null, count: 0, state: null }),
              l.set(t, a)),
            a)
          : { type: "void", instance: null, count: 0, state: null };
      case "link":
        if (
          l.rel === "stylesheet" &&
          typeof l.href == "string" &&
          typeof l.precedence == "string"
        ) {
          e = Yu(l.href);
          var u = $a(n3).hoistableStyles,
            c = u.get(e);
          if (
            (c ||
              ((n3 = n3.ownerDocument || n3),
              (c = {
                type: "stylesheet",
                instance: null,
                count: 0,
                state: { loading: 0, preload: null },
              }),
              u.set(e, c),
              (u = n3.querySelector(Hi(e))) &&
                !u._p &&
                ((c.instance = u), (c.state.loading = 5)),
              Dl.has(e) ||
                ((l = {
                  rel: "preload",
                  as: "style",
                  href: l.href,
                  crossOrigin: l.crossOrigin,
                  integrity: l.integrity,
                  media: l.media,
                  hrefLang: l.hrefLang,
                  referrerPolicy: l.referrerPolicy,
                }),
                Dl.set(e, l),
                u || O1(n3, e, l, c.state))),
            t && a === null)
          )
            throw Error(r(528, ""));
          return c;
        }
        if (t && a !== null) throw Error(r(529, ""));
        return null;
      case "script":
        return (
          (t = l.async),
          (l = l.src),
          typeof l == "string" &&
          t &&
          typeof t != "function" &&
          typeof t != "symbol"
            ? ((t = Vu(l)),
              (l = $a(n3).hoistableScripts),
              (a = l.get(t)),
              a ||
                ((a = {
                  type: "script",
                  instance: null,
                  count: 0,
                  state: null,
                }),
                l.set(t, a)),
              a)
            : { type: "void", instance: null, count: 0, state: null }
        );
      default:
        throw Error(r(444, e));
    }
  }
  function Yu(e) {
    return 'href="' + ae(e) + '"';
  }
  function Hi(e) {
    return 'link[rel="stylesheet"][' + e + "]";
  }
  function lh(e) {
    return z({}, e, { "data-precedence": e.precedence, precedence: null });
  }
  function O1(e, t, l, a) {
    e.querySelector('link[rel="preload"][as="style"][' + t + "]")
      ? (a.loading = 1)
      : ((t = e.createElement("link")),
        (a.preload = t),
        t.addEventListener("load", function () {
          return (a.loading |= 1);
        }),
        t.addEventListener("error", function () {
          return (a.loading |= 2);
        }),
        Lt2(t, "link", l),
        st2(t),
        e.head.appendChild(t));
  }
  function Vu(e) {
    return '[src="' + ae(e) + '"]';
  }
  function qi(e) {
    return "script[async]" + e;
  }
  function ah(e, t, l) {
    if ((t.count++, t.instance === null))
      switch (t.type) {
        case "style":
          var a = e.querySelector('style[data-href~="' + ae(l.href) + '"]');
          if (a) return ((t.instance = a), st2(a), a);
          var n3 = z({}, l, {
            "data-href": l.href,
            "data-precedence": l.precedence,
            href: null,
            precedence: null,
          });
          return (
            (a = (e.ownerDocument || e).createElement("style")),
            st2(a),
            Lt2(a, "style", n3),
            ds(a, l.precedence, e),
            (t.instance = a)
          );
        case "stylesheet":
          n3 = Yu(l.href);
          var u = e.querySelector(Hi(n3));
          if (u) return ((t.state.loading |= 4), (t.instance = u), st2(u), u);
          ((a = lh(l)),
            (n3 = Dl.get(n3)) && Lf(a, n3),
            (u = (e.ownerDocument || e).createElement("link")),
            st2(u));
          var c = u;
          return (
            (c._p = new Promise(function (f, y2) {
              ((c.onload = f), (c.onerror = y2));
            })),
            Lt2(u, "link", a),
            (t.state.loading |= 4),
            ds(u, l.precedence, e),
            (t.instance = u)
          );
        case "script":
          return (
            (u = Vu(l.src)),
            (n3 = e.querySelector(qi(u)))
              ? ((t.instance = n3), st2(n3), n3)
              : ((a = l),
                (n3 = Dl.get(u)) && ((a = z({}, l)), Bf(a, n3)),
                (e = e.ownerDocument || e),
                (n3 = e.createElement("script")),
                st2(n3),
                Lt2(n3, "link", a),
                e.head.appendChild(n3),
                (t.instance = n3))
          );
        case "void":
          return null;
        default:
          throw Error(r(443, t.type));
      }
    else
      t.type === "stylesheet" &&
        (t.state.loading & 4) === 0 &&
        ((a = t.instance), (t.state.loading |= 4), ds(a, l.precedence, e));
    return t.instance;
  }
  function ds(e, t, l) {
    for (
      var a = l.querySelectorAll(
          'link[rel="stylesheet"][data-precedence],style[data-precedence]',
        ),
        n3 = a.length ? a[a.length - 1] : null,
        u = n3,
        c = 0;
      c < a.length;
      c++
    ) {
      var f = a[c];
      if (f.dataset.precedence === t) u = f;
      else if (u !== n3) break;
    }
    u
      ? u.parentNode.insertBefore(e, u.nextSibling)
      : ((t = l.nodeType === 9 ? l.head : l), t.insertBefore(e, t.firstChild));
  }
  function Lf(e, t) {
    (e.crossOrigin == null && (e.crossOrigin = t.crossOrigin),
      e.referrerPolicy == null && (e.referrerPolicy = t.referrerPolicy),
      e.title == null && (e.title = t.title));
  }
  function Bf(e, t) {
    (e.crossOrigin == null && (e.crossOrigin = t.crossOrigin),
      e.referrerPolicy == null && (e.referrerPolicy = t.referrerPolicy),
      e.integrity == null && (e.integrity = t.integrity));
  }
  var ms = null;
  function nh(e, t, l) {
    if (ms === null) {
      var a = /* @__PURE__ */ new Map(),
        n3 = (ms = /* @__PURE__ */ new Map());
      n3.set(l, a);
    } else
      ((n3 = ms),
        (a = n3.get(l)),
        a || ((a = /* @__PURE__ */ new Map()), n3.set(l, a)));
    if (a.has(e)) return a;
    for (
      a.set(e, null), l = l.getElementsByTagName(e), n3 = 0;
      n3 < l.length;
      n3++
    ) {
      var u = l[n3];
      if (
        !(
          u[Wl] ||
          u[ct2] ||
          (e === "link" && u.getAttribute("rel") === "stylesheet")
        ) &&
        u.namespaceURI !== "http://www.w3.org/2000/svg"
      ) {
        var c = u.getAttribute(t) || "";
        c = e + c;
        var f = a.get(c);
        f ? f.push(u) : a.set(c, [u]);
      }
    }
    return a;
  }
  function uh(e, t, l) {
    ((e = e.ownerDocument || e),
      e.head.insertBefore(
        l,
        t === "title" ? e.querySelector("head > title") : null,
      ));
  }
  function D1(e, t, l) {
    if (l === 1 || t.itemProp != null) return false;
    switch (e) {
      case "meta":
      case "title":
        return true;
      case "style":
        if (
          typeof t.precedence != "string" ||
          typeof t.href != "string" ||
          t.href === ""
        )
          break;
        return true;
      case "link":
        if (
          typeof t.rel != "string" ||
          typeof t.href != "string" ||
          t.href === "" ||
          t.onLoad ||
          t.onError
        )
          break;
        return t.rel === "stylesheet"
          ? ((e = t.disabled), typeof t.precedence == "string" && e == null)
          : true;
      case "script":
        if (
          t.async &&
          typeof t.async != "function" &&
          typeof t.async != "symbol" &&
          !t.onLoad &&
          !t.onError &&
          t.src &&
          typeof t.src == "string"
        )
          return true;
    }
    return false;
  }
  function ih(e) {
    return !(e.type === "stylesheet" && (e.state.loading & 3) === 0);
  }
  function C1(e, t, l, a) {
    if (
      l.type === "stylesheet" &&
      (typeof a.media != "string" || matchMedia(a.media).matches !== false) &&
      (l.state.loading & 4) === 0
    ) {
      if (l.instance === null) {
        var n3 = Yu(a.href),
          u = t.querySelector(Hi(n3));
        if (u) {
          ((t = u._p),
            t !== null &&
              typeof t == "object" &&
              typeof t.then == "function" &&
              (e.count++, (e = hs.bind(e)), t.then(e, e)),
            (l.state.loading |= 4),
            (l.instance = u),
            st2(u));
          return;
        }
        ((u = t.ownerDocument || t),
          (a = lh(a)),
          (n3 = Dl.get(n3)) && Lf(a, n3),
          (u = u.createElement("link")),
          st2(u));
        var c = u;
        ((c._p = new Promise(function (f, y2) {
          ((c.onload = f), (c.onerror = y2));
        })),
          Lt2(u, "link", a),
          (l.instance = u));
      }
      (e.stylesheets === null && (e.stylesheets = /* @__PURE__ */ new Map()),
        e.stylesheets.set(l, t),
        (t = l.state.preload) &&
          (l.state.loading & 3) === 0 &&
          (e.count++,
          (l = hs.bind(e)),
          t.addEventListener("load", l),
          t.addEventListener("error", l)));
    }
  }
  var Hf = 0;
  function U1(e, t) {
    return (
      e.stylesheets && e.count === 0 && gs(e, e.stylesheets),
      0 < e.count || 0 < e.imgCount
        ? function (l) {
            var a = setTimeout(function () {
              if ((e.stylesheets && gs(e, e.stylesheets), e.unsuspend)) {
                var u = e.unsuspend;
                ((e.unsuspend = null), u());
              }
            }, 6e4 + t);
            0 < e.imgBytes && Hf === 0 && (Hf = 62500 * y1());
            var n3 = setTimeout(
              function () {
                if (
                  ((e.waitingForImages = false),
                  e.count === 0 &&
                    (e.stylesheets && gs(e, e.stylesheets), e.unsuspend))
                ) {
                  var u = e.unsuspend;
                  ((e.unsuspend = null), u());
                }
              },
              (e.imgBytes > Hf ? 50 : 800) + t,
            );
            return (
              (e.unsuspend = l),
              function () {
                ((e.unsuspend = null), clearTimeout(a), clearTimeout(n3));
              }
            );
          }
        : null
    );
  }
  function hs() {
    if (
      (this.count--,
      this.count === 0 && (this.imgCount === 0 || !this.waitingForImages))
    ) {
      if (this.stylesheets) gs(this, this.stylesheets);
      else if (this.unsuspend) {
        var e = this.unsuspend;
        ((this.unsuspend = null), e());
      }
    }
  }
  var ys = null;
  function gs(e, t) {
    ((e.stylesheets = null),
      e.unsuspend !== null &&
        (e.count++,
        (ys = /* @__PURE__ */ new Map()),
        t.forEach(L1, e),
        (ys = null),
        hs.call(e)));
  }
  function L1(e, t) {
    if (!(t.state.loading & 4)) {
      var l = ys.get(e);
      if (l) var a = l.get(null);
      else {
        ((l = /* @__PURE__ */ new Map()), ys.set(e, l));
        for (
          var n3 = e.querySelectorAll(
              "link[data-precedence],style[data-precedence]",
            ),
            u = 0;
          u < n3.length;
          u++
        ) {
          var c = n3[u];
          (c.nodeName === "LINK" || c.getAttribute("media") !== "not all") &&
            (l.set(c.dataset.precedence, c), (a = c));
        }
        a && l.set(null, a);
      }
      ((n3 = t.instance),
        (c = n3.getAttribute("data-precedence")),
        (u = l.get(c) || a),
        u === a && l.set(null, n3),
        l.set(c, n3),
        this.count++,
        (a = hs.bind(this)),
        n3.addEventListener("load", a),
        n3.addEventListener("error", a),
        u
          ? u.parentNode.insertBefore(n3, u.nextSibling)
          : ((e = e.nodeType === 9 ? e.head : e),
            e.insertBefore(n3, e.firstChild)),
        (t.state.loading |= 4));
    }
  }
  var Gi = {
    $$typeof: $,
    Provider: null,
    Consumer: null,
    _currentValue: le,
    _currentValue2: le,
    _threadCount: 0,
  };
  function B1(e, t, l, a, n3, u, c, f, y2) {
    ((this.tag = 1),
      (this.containerInfo = e),
      (this.pingCache = this.current = this.pendingChildren = null),
      (this.timeoutHandle = -1),
      (this.callbackNode =
        this.next =
        this.pendingContext =
        this.context =
        this.cancelPendingCommit =
          null),
      (this.callbackPriority = 0),
      (this.expirationTimes = nu(-1)),
      (this.entangledLanes =
        this.shellSuspendCounter =
        this.errorRecoveryDisabledLanes =
        this.expiredLanes =
        this.warmLanes =
        this.pingedLanes =
        this.suspendedLanes =
        this.pendingLanes =
          0),
      (this.entanglements = nu(0)),
      (this.hiddenUpdates = nu(null)),
      (this.identifierPrefix = a),
      (this.onUncaughtError = n3),
      (this.onCaughtError = u),
      (this.onRecoverableError = c),
      (this.pooledCache = null),
      (this.pooledCacheLanes = 0),
      (this.formState = y2),
      (this.incompleteTransitions = /* @__PURE__ */ new Map()));
  }
  function ch(e, t, l, a, n3, u, c, f, y2, w, j, C) {
    return (
      (e = new B1(e, t, l, c, y2, w, j, C, f)),
      (t = 1),
      u === true && (t |= 24),
      (u = dl(3, null, null, t)),
      (e.current = u),
      (u.stateNode = e),
      (t = go()),
      t.refCount++,
      (e.pooledCache = t),
      t.refCount++,
      (u.memoizedState = { element: a, isDehydrated: l, cache: t }),
      So(u),
      e
    );
  }
  function sh(e) {
    return e ? ((e = pu), e) : pu;
  }
  function oh(e, t, l, a, n3, u) {
    ((n3 = sh(n3)),
      a.context === null ? (a.context = n3) : (a.pendingContext = n3),
      (a = on(t)),
      (a.payload = { element: l }),
      (u = u === void 0 ? null : u),
      u !== null && (a.callback = u),
      (l = fn(e, a, t)),
      l !== null && (ll(l, e, t), bi(l, e, t)));
  }
  function fh(e, t) {
    if (((e = e.memoizedState), e !== null && e.dehydrated !== null)) {
      var l = e.retryLane;
      e.retryLane = l !== 0 && l < t ? l : t;
    }
  }
  function qf(e, t) {
    (fh(e, t), (e = e.alternate) && fh(e, t));
  }
  function rh(e) {
    if (e.tag === 13 || e.tag === 31) {
      var t = Qn(e, 67108864);
      (t !== null && ll(t, e, 67108864), qf(e, 67108864));
    }
  }
  function dh(e) {
    if (e.tag === 13 || e.tag === 31) {
      var t = vl();
      t = ka(t);
      var l = Qn(e, t);
      (l !== null && ll(l, e, t), qf(e, t));
    }
  }
  var vs = true;
  function H1(e, t, l, a) {
    var n3 = T2.T;
    T2.T = null;
    var u = Q.p;
    try {
      ((Q.p = 2), Gf(e, t, l, a));
    } finally {
      ((Q.p = u), (T2.T = n3));
    }
  }
  function q1(e, t, l, a) {
    var n3 = T2.T;
    T2.T = null;
    var u = Q.p;
    try {
      ((Q.p = 8), Gf(e, t, l, a));
    } finally {
      ((Q.p = u), (T2.T = n3));
    }
  }
  function Gf(e, t, l, a) {
    if (vs) {
      var n3 = Yf(a);
      if (n3 === null) (Nf(e, t, a, bs, l), hh(e, a));
      else if (Y1(n3, e, t, l, a)) a.stopPropagation();
      else if ((hh(e, a), t & 4 && -1 < G1.indexOf(e))) {
        for (; n3 !== null;) {
          var u = Il(n3);
          if (u !== null)
            switch (u.tag) {
              case 3:
                if (((u = u.stateNode), u.current.memoizedState.isDehydrated)) {
                  var c = Pe(u.pendingLanes);
                  if (c !== 0) {
                    var f = u;
                    for (f.pendingLanes |= 2, f.entangledLanes |= 2; c;) {
                      var y2 = 1 << (31 - Ke(c));
                      ((f.entanglements[1] |= y2), (c &= ~y2));
                    }
                    (ca(u), (De & 6) === 0 && ((es = pt2() + 500), Ci(0)));
                  }
                }
                break;
              case 31:
              case 13:
                ((f = Qn(u, 2)), f !== null && ll(f, u, 2), ls(), qf(u, 2));
            }
          if (((u = Yf(a)), u === null && Nf(e, t, a, bs, l), u === n3)) break;
          n3 = u;
        }
        n3 !== null && a.stopPropagation();
      } else Nf(e, t, a, null, l);
    }
  }
  function Yf(e) {
    return ((e = Gl(e)), Vf(e));
  }
  var bs = null;
  function Vf(e) {
    if (((bs = null), (e = Ja(e)), e !== null)) {
      var t = b(e);
      if (t === null) e = null;
      else {
        var l = t.tag;
        if (l === 13) {
          if (((e = A(t)), e !== null)) return e;
          e = null;
        } else if (l === 31) {
          if (((e = O(t)), e !== null)) return e;
          e = null;
        } else if (l === 3) {
          if (t.stateNode.current.memoizedState.isDehydrated)
            return t.tag === 3 ? t.stateNode.containerInfo : null;
          e = null;
        } else t !== e && (e = null);
      }
    }
    return ((bs = e), null);
  }
  function mh(e) {
    switch (e) {
      case "beforetoggle":
      case "cancel":
      case "click":
      case "close":
      case "contextmenu":
      case "copy":
      case "cut":
      case "auxclick":
      case "dblclick":
      case "dragend":
      case "dragstart":
      case "drop":
      case "focusin":
      case "focusout":
      case "input":
      case "invalid":
      case "keydown":
      case "keypress":
      case "keyup":
      case "mousedown":
      case "mouseup":
      case "paste":
      case "pause":
      case "play":
      case "pointercancel":
      case "pointerdown":
      case "pointerup":
      case "ratechange":
      case "reset":
      case "resize":
      case "seeked":
      case "submit":
      case "toggle":
      case "touchcancel":
      case "touchend":
      case "touchstart":
      case "volumechange":
      case "change":
      case "selectionchange":
      case "textInput":
      case "compositionstart":
      case "compositionend":
      case "compositionupdate":
      case "beforeblur":
      case "afterblur":
      case "beforeinput":
      case "blur":
      case "fullscreenchange":
      case "focus":
      case "hashchange":
      case "popstate":
      case "select":
      case "selectstart":
        return 2;
      case "drag":
      case "dragenter":
      case "dragexit":
      case "dragleave":
      case "dragover":
      case "mousemove":
      case "mouseout":
      case "mouseover":
      case "pointermove":
      case "pointerout":
      case "pointerover":
      case "scroll":
      case "touchmove":
      case "wheel":
      case "mouseenter":
      case "mouseleave":
      case "pointerenter":
      case "pointerleave":
        return 8;
      case "message":
        switch (Xa()) {
          case q:
            return 2;
          case re:
            return 8;
          case Se:
          case V2:
            return 32;
          case ve:
            return 268435456;
          default:
            return 32;
        }
      default:
        return 32;
    }
  }
  var Xf = false,
    xn = null,
    _n = null,
    wn = null,
    Yi = /* @__PURE__ */ new Map(),
    Vi = /* @__PURE__ */ new Map(),
    En = [],
    G1 =
      "mousedown mouseup touchcancel touchend touchstart auxclick dblclick pointercancel pointerdown pointerup dragend dragstart drop compositionend compositionstart keydown keypress keyup input textInput copy cut paste click change contextmenu reset".split(
        " ",
      );
  function hh(e, t) {
    switch (e) {
      case "focusin":
      case "focusout":
        xn = null;
        break;
      case "dragenter":
      case "dragleave":
        _n = null;
        break;
      case "mouseover":
      case "mouseout":
        wn = null;
        break;
      case "pointerover":
      case "pointerout":
        Yi.delete(t.pointerId);
        break;
      case "gotpointercapture":
      case "lostpointercapture":
        Vi.delete(t.pointerId);
    }
  }
  function Xi(e, t, l, a, n3, u) {
    return e === null || e.nativeEvent !== u
      ? ((e = {
          blockedOn: t,
          domEventName: l,
          eventSystemFlags: a,
          nativeEvent: u,
          targetContainers: [n3],
        }),
        t !== null && ((t = Il(t)), t !== null && rh(t)),
        e)
      : ((e.eventSystemFlags |= a),
        (t = e.targetContainers),
        n3 !== null && t.indexOf(n3) === -1 && t.push(n3),
        e);
  }
  function Y1(e, t, l, a, n3) {
    switch (t) {
      case "focusin":
        return ((xn = Xi(xn, e, t, l, a, n3)), true);
      case "dragenter":
        return ((_n = Xi(_n, e, t, l, a, n3)), true);
      case "mouseover":
        return ((wn = Xi(wn, e, t, l, a, n3)), true);
      case "pointerover":
        var u = n3.pointerId;
        return (Yi.set(u, Xi(Yi.get(u) || null, e, t, l, a, n3)), true);
      case "gotpointercapture":
        return (
          (u = n3.pointerId),
          Vi.set(u, Xi(Vi.get(u) || null, e, t, l, a, n3)),
          true
        );
    }
    return false;
  }
  function yh(e) {
    var t = Ja(e.target);
    if (t !== null) {
      var l = b(t);
      if (l !== null) {
        if (((t = l.tag), t === 13)) {
          if (((t = A(l)), t !== null)) {
            ((e.blockedOn = t),
              zn(e.priority, function () {
                dh(l);
              }));
            return;
          }
        } else if (t === 31) {
          if (((t = O(l)), t !== null)) {
            ((e.blockedOn = t),
              zn(e.priority, function () {
                dh(l);
              }));
            return;
          }
        } else if (t === 3 && l.stateNode.current.memoizedState.isDehydrated) {
          e.blockedOn = l.tag === 3 ? l.stateNode.containerInfo : null;
          return;
        }
      }
    }
    e.blockedOn = null;
  }
  function ps(e) {
    if (e.blockedOn !== null) return false;
    for (var t = e.targetContainers; 0 < t.length;) {
      var l = Yf(e.nativeEvent);
      if (l === null) {
        l = e.nativeEvent;
        var a = new l.constructor(l.type, l);
        (($t2 = a), l.target.dispatchEvent(a), ($t2 = null));
      } else
        return ((t = Il(l)), t !== null && rh(t), (e.blockedOn = l), false);
      t.shift();
    }
    return true;
  }
  function gh(e, t, l) {
    ps(e) && l.delete(t);
  }
  function V1() {
    ((Xf = false),
      xn !== null && ps(xn) && (xn = null),
      _n !== null && ps(_n) && (_n = null),
      wn !== null && ps(wn) && (wn = null),
      Yi.forEach(gh),
      Vi.forEach(gh));
  }
  function Ss(e, t) {
    e.blockedOn === t &&
      ((e.blockedOn = null),
      Xf ||
        ((Xf = true),
        i.unstable_scheduleCallback(i.unstable_NormalPriority, V1)));
  }
  var xs = null;
  function vh(e) {
    xs !== e &&
      ((xs = e),
      i.unstable_scheduleCallback(i.unstable_NormalPriority, function () {
        xs === e && (xs = null);
        for (var t = 0; t < e.length; t += 3) {
          var l = e[t],
            a = e[t + 1],
            n3 = e[t + 2];
          if (typeof a != "function") {
            if (Vf(a || l) === null) continue;
            break;
          }
          var u = Il(l);
          u !== null &&
            (e.splice(t, 3),
            (t -= 3),
            Go(
              u,
              { pending: true, data: n3, method: l.method, action: a },
              a,
              n3,
            ));
        }
      }));
  }
  function Xu(e) {
    function t(y2) {
      return Ss(y2, e);
    }
    (xn !== null && Ss(xn, e),
      _n !== null && Ss(_n, e),
      wn !== null && Ss(wn, e),
      Yi.forEach(t),
      Vi.forEach(t));
    for (var l = 0; l < En.length; l++) {
      var a = En[l];
      a.blockedOn === e && (a.blockedOn = null);
    }
    for (; 0 < En.length && ((l = En[0]), l.blockedOn === null);)
      (yh(l), l.blockedOn === null && En.shift());
    if (((l = (e.ownerDocument || e).$$reactFormReplay), l != null))
      for (a = 0; a < l.length; a += 3) {
        var n3 = l[a],
          u = l[a + 1],
          c = n3[et] || null;
        if (typeof u == "function") c || vh(l);
        else if (c) {
          var f = null;
          if (u && u.hasAttribute("formAction")) {
            if (((n3 = u), (c = u[et] || null))) f = c.formAction;
            else if (Vf(n3) !== null) continue;
          } else f = c.action;
          (typeof f == "function" ? (l[a + 1] = f) : (l.splice(a, 3), (a -= 3)),
            vh(l));
        }
      }
  }
  function bh() {
    function e(u) {
      u.canIntercept &&
        u.info === "react-transition" &&
        u.intercept({
          handler: function () {
            return new Promise(function (c) {
              return (n3 = c);
            });
          },
          focusReset: "manual",
          scroll: "manual",
        });
    }
    function t() {
      (n3 !== null && (n3(), (n3 = null)), a || setTimeout(l, 20));
    }
    function l() {
      if (!a && !navigation.transition) {
        var u = navigation.currentEntry;
        u &&
          u.url != null &&
          navigation.navigate(u.url, {
            state: u.getState(),
            info: "react-transition",
            history: "replace",
          });
      }
    }
    if (typeof navigation == "object") {
      var a = false,
        n3 = null;
      return (
        navigation.addEventListener("navigate", e),
        navigation.addEventListener("navigatesuccess", t),
        navigation.addEventListener("navigateerror", t),
        setTimeout(l, 100),
        function () {
          ((a = true),
            navigation.removeEventListener("navigate", e),
            navigation.removeEventListener("navigatesuccess", t),
            navigation.removeEventListener("navigateerror", t),
            n3 !== null && (n3(), (n3 = null)));
        }
      );
    }
  }
  function Qf(e) {
    this._internalRoot = e;
  }
  ((_s.prototype.render = Qf.prototype.render =
    function (e) {
      var t = this._internalRoot;
      if (t === null) throw Error(r(409));
      var l = t.current,
        a = vl();
      oh(l, a, e, t, null, null);
    }),
    (_s.prototype.unmount = Qf.prototype.unmount =
      function () {
        var e = this._internalRoot;
        if (e !== null) {
          this._internalRoot = null;
          var t = e.containerInfo;
          (oh(e.current, 2, null, e, null, null), ls(), (t[Ka] = null));
        }
      }));
  function _s(e) {
    this._internalRoot = e;
  }
  _s.prototype.unstable_scheduleHydration = function (e) {
    if (e) {
      var t = ya();
      e = { blockedOn: null, target: e, priority: t };
      for (var l = 0; l < En.length && t !== 0 && t < En[l].priority; l++);
      (En.splice(l, 0, e), l === 0 && yh(e));
    }
  };
  var ph = o2.version;
  if (ph !== "19.2.8") throw Error(r(527, ph, "19.2.8"));
  Q.findDOMNode = function (e) {
    var t = e._reactInternals;
    if (t === void 0)
      throw typeof e.render == "function"
        ? Error(r(188))
        : ((e = Object.keys(e).join(",")), Error(r(268, e)));
    return (
      (e = U(t)),
      (e = e !== null ? Y2(e) : null),
      (e = e === null ? null : e.stateNode),
      e
    );
  };
  var X1 = {
    bundleType: 0,
    version: "19.2.8",
    rendererPackageName: "react-dom",
    currentDispatcherRef: T2,
    reconcilerVersion: "19.2.8",
  };
  if (typeof __REACT_DEVTOOLS_GLOBAL_HOOK__ < "u") {
    var ws = __REACT_DEVTOOLS_GLOBAL_HOOK__;
    if (!ws.isDisabled && ws.supportsFiber)
      try {
        ((Ce = ws.inject(X1)), (xe = ws));
      } catch {}
  }
  return (
    (ki.createRoot = function (e, t) {
      if (!h(e)) throw Error(r(299));
      var l = false,
        a = "",
        n3 = Nd,
        u = Md,
        c = Td;
      return (
        t != null &&
          (t.unstable_strictMode === true && (l = true),
          t.identifierPrefix !== void 0 && (a = t.identifierPrefix),
          t.onUncaughtError !== void 0 && (n3 = t.onUncaughtError),
          t.onCaughtError !== void 0 && (u = t.onCaughtError),
          t.onRecoverableError !== void 0 && (c = t.onRecoverableError)),
        (t = ch(e, 1, false, null, null, l, a, null, n3, u, c, bh)),
        (e[Ka] = t.current),
        Af(e),
        new Qf(t)
      );
    }),
    (ki.hydrateRoot = function (e, t, l) {
      if (!h(e)) throw Error(r(299));
      var a = false,
        n3 = "",
        u = Nd,
        c = Md,
        f = Td,
        y2 = null;
      return (
        l != null &&
          (l.unstable_strictMode === true && (a = true),
          l.identifierPrefix !== void 0 && (n3 = l.identifierPrefix),
          l.onUncaughtError !== void 0 && (u = l.onUncaughtError),
          l.onCaughtError !== void 0 && (c = l.onCaughtError),
          l.onRecoverableError !== void 0 && (f = l.onRecoverableError),
          l.formState !== void 0 && (y2 = l.formState)),
        (t = ch(e, 1, true, t, l ?? null, a, n3, y2, u, c, f, bh)),
        (t.context = sh(null)),
        (l = t.current),
        (a = vl()),
        (a = ka(a)),
        (n3 = on(a)),
        (n3.callback = null),
        fn(l, n3, a),
        (l = a),
        (t.current.lanes = l),
        Me(t, l),
        ca(t),
        (e[Ka] = t.current),
        Af(e),
        new _s(t)
      );
    }),
    (ki.version = "19.2.8"),
    ki
  );
}
var Ah;
function ry() {
  if (Ah) return Jf.exports;
  Ah = 1;
  function i() {
    if (!(
      typeof __REACT_DEVTOOLS_GLOBAL_HOOK__ > "u" ||
      typeof __REACT_DEVTOOLS_GLOBAL_HOOK__.checkDCE != "function"
    ))
      try {
        __REACT_DEVTOOLS_GLOBAL_HOOK__.checkDCE(i);
      } catch {}
  }
  return (i(), (Jf.exports = fy()), Jf.exports);
}
var dy = ry();
var my = nt(dy);
var Mh = "-free";
function Os(i) {
  return (
    typeof i == "string" && i.length > Mh.length && i.toLowerCase().endsWith(Mh)
  );
}
function Gs(i) {
  const o2 = i.profileState ?? i.status;
  return Os(i.id) && o2 === "ACTIVE";
}
var Ds = "Как играть бесплатно";
var by = "Бесплатный режим сейчас выключен.";
var py =
  "Для игры нужна приватка или GOLD приватка. Купить можно в магазине на сайте.";
var Cs = [
  { label: "@example", url: "https://server.invalid/community" },
  { label: "@examplefree", url: "https://server.invalid/communityfree" },
];
var Sy = "https://server.invalid/account/security";
var xy = [
  ["Выбери сборку в настройках загрузки."],
  ["Укажи адрес сервера и имя игрока в разделе «Лаунчер»."],
  ["Сохрани настройки и нажми «Играть»."],
];
var _y = "Порядок входа определяет ваш сервер.";
function wy(i, o2) {
  return i.needsPrivate === true
    ? py
    : Gs(i)
      ? o2 == null || o2 === "free"
        ? Ds
        : by
      : "";
}
var Ls = (i) =>
  i !== null && typeof i == "object" && !Array.isArray(i) ? i : {};
var ir = (i) => (typeof i == "string" ? Date.parse(i) : NaN);
function o0(i) {
  const { downloadAt: o2, openAt: d } = Ls(i),
    r = { downloadAt: ir(o2), openAt: ir(d) };
  return Number.isFinite(r.downloadAt) && Number.isFinite(r.openAt) ? r : null;
}
function Ry(i) {
  const o2 = Ls(i),
    { mode: d, freeOpening: r } = Ls(o2.gameServer);
  if (!(o2.success !== true || r === void 0))
    return o0(r) ?? (r === null && d !== "unknown" ? null : void 0);
}
function Dy(i, o2) {
  const d = i && !i.canPlay ? o2 + i.skew - i.openAt : -1;
  return d >= 0 && d < 2 * 6e4;
}
function f0(i, o2) {
  return !i || i.canPlay ? 0 : Math.max(0, i.openAt - o2 - i.skew);
}
function Rh(i) {
  const o2 = Math.ceil(i / 1e3),
    [d, r, h] = [Math.floor(o2 / 3600), Math.floor(o2 / 60) % 60, o2 % 60],
    b = (A) => String(A).padStart(2, "0");
  return d >= 24
    ? `${Math.floor(d / 24)} д ${d % 24} ч`
    : d > 0
      ? `${d}:${b(r)}:${b(h)}`
      : `${b(r)}:${b(h)}`;
}
var r0 = "Europe/Moscow";
var Pf = (i) =>
  new Date(i).toLocaleDateString("ru-RU", {
    day: "numeric",
    month: "long",
    timeZone: r0,
  });
function Cy(i, o2) {
  const d = `${new Date(i.openAt).toLocaleTimeString("ru-RU", { hour: "2-digit", minute: "2-digit", timeZone: r0 })} мск`;
  return Pf(i.openAt) === Pf(o2 + i.skew) ? d : `${Pf(i.openAt)}, ${d}`;
}
var js;
async function ku(i, o2 = {}, d) {
  return window.__TAURI_INTERNALS__.invoke(i, o2, d);
}
js = /* @__PURE__ */ new WeakMap();
var Oh = Object.freeze({
  save_launcher_settings: "settings",
  get_launcher_settings: "settings",
  save_user_session: "settings",
  get_saved_session: "settings",
  logout: "settings",
  fetch_launcher_profiles: "profile",
  scan_mods: "sync",
  launch_game: "launch",
  reset_game_graphics: "settings",
  login: "auth",
  check_2fa_challenge: "auth",
});
function As(i) {
  const o2 = typeof i == "string" ? i.slice(0, 4096) : "";
  return /disk full|no space|недостаточно места/i.test(o2)
    ? "storage_full"
    : /permission denied|access is denied|отказано в доступе/i.test(o2)
      ? "permission"
      : /timeout|timed out|таймаут/i.test(o2)
        ? "timeout"
        : /network|fetch|connect|сети|связаться|соединени/i.test(o2)
          ? "network"
          : /json|deserialize|parse|неверный формат/i.test(o2)
            ? "invalid_data"
            : /java|jvm/i.test(o2)
              ? "java"
              : i instanceof TypeError
                ? "type_error"
                : i instanceof ReferenceError
                  ? "reference_error"
                  : "exception";
}
var Hy = [
  [/Игра уже запущена/i, "game_running"],
  [/Сессия входа отсутствует/i, "no_session"],
  [/Ошибка запуска Java/i, "java_start"],
  [/Ошибка авторизации/i, "auth"],
  [/Отказано в доступе/i, "access_denied"],
  [/не хватает файлов игры/i, "missing_files"],
  [/целостности защитного модуля/i, "guard_integrity"],
  [/Не удалось установить защитный модуль/i, "guard_write"],
  [/Защитный модуль не найден/i, "guard_missing"],
  [
    /Profile access failed|Сервер Example сейчас не отвечает/i,
    "profile_http",
  ],
  [/скача|загрузк|сборк/i, "delivery"],
];
function qy(i, o2) {
  if (i !== "launch_game") return "";
  const d = typeof o2 == "string" ? o2.slice(0, 4096) : "",
    r = Hy.find(([h]) => h.test(d));
  return r ? `;reason=${r[1]}` : "";
}
function Dh(i, o2 = "") {
  const d = typeof i == "string" ? i.slice(0, 4096) : "";
  return (i instanceof DOMException && i.name === "AbortError") ||
    /\b(cancelled|canceled|aborted)\b|отмен[аёе]/i.test(d)
    ? true
    : ["auth", "profile", "launch"].includes(o2)
      ? /\b(401|403)\b|Приобретите проходку|неверн.{0,25}(логин|парол|учетн|учётн)|пользователь уже существует|отказано в доступе: нет ЗБТ|ошибка авторизации|profile access denied|profile is unavailable or under maintenance|challenge expired/i.test(
          d,
        )
      : false;
}
function Gy(i) {
  const o2 = i.invoke,
    d =
      typeof i.version == "string" && /^[\w.+-]{1,32}$/.test(i.version)
        ? i.version
        : "",
    r = i.now ?? Date.now,
    h = Math.max(0, Math.min(100, i.windowLimit ?? 20)),
    b = Math.max(1e3, i.dedupMs ?? 12e4),
    A = /* @__PURE__ */ new Map(),
    O = /* @__PURE__ */ new WeakSet();
  let B = 0,
    U,
    Y2 = false;
  function z($, I2, ie) {
    if (Y2 || B >= h) return;
    const P = `${$}|${I2}|${ie}`,
      fe = r();
    if (!(fe - (A.get(P) ?? -1 / 0) < b)) {
      (A.set(P, fe), B++);
      try {
        Promise.resolve(
          o2("report_launcher_incident", { code: $, stage: I2, detail: ie }),
        ).catch(() => {});
      } catch {}
    }
  }
  function X($, I2, ie = false) {
    const P = Object.prototype.hasOwnProperty.call(Oh, $) ? Oh[$] : void 0;
    !P ||
      Dh(I2, P) ||
      z(
        ie ? "IPC_RESULT_FAILED" : "IPC_FAILED",
        P,
        `command=${$};kind=${As(I2)}${qy($, I2)}`,
      );
  }
  const se = ($, I2) => {
    const ie = (async () => {
      let P;
      try {
        P = await o2($, I2);
      } catch (fe) {
        try {
          X($, fe);
        } catch {}
        throw fe;
      }
      try {
        $ === "launch_game" &&
          P &&
          typeof P == "object" &&
          "success" in P &&
          P.success === false &&
          X($, "message" in P ? P.message : void 0, true);
      } catch {}
      return P;
    })();
    return (O.add(ie), ie);
  };
  function k($, I2, ie) {
    if (!($ !== "REACT_ERROR" || I2 !== "react"))
      try {
        z($, I2, `kind=${As(ie)};version=${d}`);
      } catch {}
  }
  const W = ($) => {
      try {
        const I2 = $.error;
        I2 instanceof Error &&
          z("FRONTEND_ERROR", "frontend", `kind=${As(I2)};version=${d}`);
      } catch {}
    },
    D = ($) => {
      try {
        const I2 = $;
        if (I2.promise && O.has(I2.promise)) return;
        Dh(I2.reason) ||
          z(
            "FRONTEND_REJECTION",
            "frontend",
            `kind=${As(I2.reason)};version=${d}`,
          );
      } catch {}
    };
  function Ae($ = globalThis) {
    U ||
      Y2 ||
      ((U = $),
      $.addEventListener("error", W),
      $.addEventListener("unhandledrejection", D));
  }
  function ue() {
    ((Y2 = true),
      U?.removeEventListener("error", W),
      U?.removeEventListener("unhandledrejection", D),
      (U = void 0));
  }
  return { invoke: se, report: k, install: Ae, uninstall: ue };
}
var Yy = "2.5.18";
var yr = Gy({ invoke: ku, version: Yy });
var me = yr.invoke;
var Ch;
(function (i) {
  ((i.WINDOW_RESIZED = "tauri://resize"),
    (i.WINDOW_MOVED = "tauri://move"),
    (i.WINDOW_CLOSE_REQUESTED = "tauri://close-requested"),
    (i.WINDOW_DESTROYED = "tauri://destroyed"),
    (i.WINDOW_FOCUS = "tauri://focus"),
    (i.WINDOW_BLUR = "tauri://blur"),
    (i.WINDOW_SCALE_FACTOR_CHANGED = "tauri://scale-change"),
    (i.WINDOW_THEME_CHANGED = "tauri://theme-changed"),
    (i.WINDOW_CREATED = "tauri://window-created"),
    (i.WINDOW_SUSPENDED = "tauri://suspended"),
    (i.WINDOW_RESUMED = "tauri://resumed"),
    (i.WEBVIEW_CREATED = "tauri://webview-created"),
    (i.DRAG_ENTER = "tauri://drag-enter"),
    (i.DRAG_OVER = "tauri://drag-over"),
    (i.DRAG_DROP = "tauri://drag-drop"),
    (i.DRAG_LEAVE = "tauri://drag-leave"));
})(Ch || (Ch = {}));
function ky(i) {
  return (
    i === "connect" ||
    i === "manifest" ||
    i === "check" ||
    i === "download" ||
    i === "unpack"
  );
}
var lr = (i) =>
  i.toLocaleString("ru-RU", { maximumFractionDigits: i < 10 ? 1 : 0 });
function Fi(i) {
  if (!Number.isFinite(i) || i <= 0) return "0 МБ";
  const o2 = i / 1024;
  if (o2 < 1024) return `${lr(Math.max(1, o2))} КБ`;
  const d = o2 / 1024;
  return d < 1024 ? `${lr(d)} МБ` : `${lr(d / 1024)} ГБ`;
}
function m0(i) {
  return `${Fi(i)}/с`;
}
function Iy(i) {
  const o2 = [];
  return (
    i.stage === "download" && i.bytesTotal > 0
      ? (o2.push(`${Fi(i.bytesDone)} из ${Fi(i.bytesTotal)}`),
        i.speedBps > 0 && o2.push(m0(i.speedBps)),
        i.etaSeconds !== null &&
          i.etaSeconds > 0 &&
          o2.push(`осталось ≈ ${Py(i.etaSeconds)}`))
      : i.stage === "check" &&
        i.filesTotal > 0 &&
        o2.push(`файлов: ${i.filesTotal}`),
    o2
  );
}
function Py(i) {
  if (i < 60) return `${Math.max(1, Math.round(i))} с`;
  const o2 = Math.round(i / 60);
  if (o2 < 60) return `${o2} мин`;
  const d = Math.floor(o2 / 60),
    r = o2 % 60;
  return r ? `${d} ч ${r} мин` : `${d} ч`;
}
function Lh(i) {
  switch (i) {
    case "connect":
      return "connect";
    case "manifest":
      return "manifest";
    case "check":
      return "verify";
    case "download":
    case "cleanup":
      return "download";
    default:
      return "ready";
  }
}
var Wi = "https://server.invalid";
var lg = `${Wi}/#/account`;
var ag = `${Wi}/?store=private_access`;
var cr = (i) => typeof i == "object" && i !== null && !Array.isArray(i);
function ig(i, o2) {
  if (typeof i != "string") return "";
  const d = i.replace(/[\u0000-\u001f\u007f]/g, " ").trim();
  return d.includes("�") ? "" : d.slice(0, o2);
}
function cg(i, o2) {
  if (!cr(i) || i.success !== true || !cr(i.profile)) return null;
  const d = i.profile;
  return typeof d.nickname != "string" ||
    d.nickname.trim().toLowerCase() !== o2.trim().toLowerCase()
    ? null
    : {
        currentSkin: typeof d.current_skin == "string" ? d.current_skin : null,
      };
}
function sg(i, o2) {
  if (cr(i)) {
    const d = ig(i.message, 160);
    if (d) return d;
  }
  return o2;
}
function qh(i) {
  if (!i) return null;
  try {
    const o2 = new URL(i, Wi);
    return o2.protocol === "https:" ? o2.href : null;
  } catch {
    return null;
  }
}
var h0 = {
  free: "Бесплатный режим",
  paid: "Платный режим",
  maintenance: "Технические работы",
  off: "Сервер выключен",
};
var Gh = (i) => typeof i == "object" && i !== null && !Array.isArray(i);
function og(i) {
  if (!Gh(i) || i.success !== true || !Gh(i.gameServer)) return null;
  const o2 = i.gameServer.mode;
  return typeof o2 == "string" && Object.prototype.hasOwnProperty.call(h0, o2)
    ? o2
    : null;
}
var fg = ["https://server.invalid", "https://mirror.invalid"];
var Yh = 8e3;
var rg = "/api/site/config";
function dg(i, o2, d) {
  return i === 0
    ? {
        ok: false,
        status: i,
        message: "Нет связи с сайтом. Проверь интернет и повтори.",
      }
    : i === 401 || i === 403
      ? {
          ok: false,
          status: i,
          message:
            "Сайт не принял вход из лаунчера. Выйди из аккаунта и войди снова.",
        }
      : i === 429
        ? {
            ok: false,
            status: i,
            message: "Слишком много запросов. Подожди немного и повтори.",
          }
        : { ok: false, status: i, message: sg(o2, d) };
}
function mg(i = (d, r) => fetch(d, r), o2 = fg) {
  async function d(h, b) {
    const A = { Accept: "application/json", Authorization: `Bearer ${b}` };
    for (const O of o2)
      try {
        const B = await i(`${O}${h}`, {
            method: "GET",
            headers: A,
            signal: AbortSignal.timeout(Yh),
          }),
          U = await B.json().catch(() => null);
        return { status: B.status, data: U };
      } catch {}
    return { status: 0, data: null };
  }
  const r = (h) => encodeURIComponent(h.trim());
  return {
    async fetchOwnProfile(h, b) {
      const { status: A, data: O } = await d(`/api/profile/${r(h)}`, b),
        B = A === 200 ? cg(O, h) : null;
      return B
        ? { ok: true, value: B }
        : dg(A || 0, O, "Профиль с сайта недоступен.");
    },
    async fetchGameServerMode() {
      return (await this.fetchGameServer()).mode;
    },
    async fetchGameServer() {
      const h = { mode: null, opening: void 0 };
      for (const b of o2)
        try {
          const A = await i(`${b}${rg}`, {
            method: "GET",
            headers: { Accept: "application/json" },
            signal: AbortSignal.timeout(Yh),
          });
          if (!A.ok) return h;
          const O = await A.json().catch(() => null);
          return { mode: og(O), opening: Ry(O) };
        } catch {}
      return h;
    },
  };
}
var Vh = mg();
function p0(i) {
  const o2 = { amp: "&", lt: "<", gt: ">", quot: '"', apos: "'", nbsp: " " };
  return i
    .replace(/<(script|style)\b[^>]*>[\s\S]*?<\/\1\s*>/gi, "")
    .replace(
      /<br\s*\/?\s*>|<\/(?:p|div|li|h[1-6])\s*>/gi,
      `
`,
    )
    .replace(/<[^>]*>/g, "")
    .replace(/&(#x[0-9a-f]+|#\d+|amp|lt|gt|quot|apos|nbsp);/gi, (d, r) => {
      if (!r.startsWith("#")) return o2[r.toLowerCase()] ?? d;
      const h =
        r[1]?.toLowerCase() === "x"
          ? parseInt(r.slice(2), 16)
          : Number(r.slice(1));
      return Number.isInteger(h) &&
        h > 0 &&
        h <= 1114111 &&
        !(h >= 55296 && h <= 57343)
        ? String.fromCodePoint(h)
        : d;
    })
    .replace(
      /\r\n?/g,
      `
`,
    )
    .replace(
      /[\t ]+\n/g,
      `
`,
    )
    .replace(
      /\n{3,}/g,
      `

`,
    )
    .trim();
}
var Ug = [
  "января",
  "февраля",
  "марта",
  "апреля",
  "мая",
  "июня",
  "июля",
  "августа",
  "сентября",
  "октября",
  "ноября",
  "декабря",
];
function or(i, o2 = /* @__PURE__ */ new Date()) {
  const d = (i ?? "").trim();
  if (!d) return "";
  const r = d.match(/^(\d{4})-(\d{2})-(\d{2})(?:$|[T\s])/),
    h = d.match(/^(\d{2})\.(\d{2})\.(\d{4})$/),
    [b, A, O] = r
      ? [Number(r[1]), Number(r[2]), Number(r[3])]
      : h
        ? [Number(h[3]), Number(h[2]), Number(h[1])]
        : [0, 0, 0],
    B = new Date(b, A - 1, O);
  if (
    !b ||
    B.getFullYear() !== b ||
    B.getMonth() !== A - 1 ||
    B.getDate() !== O
  )
    return d;
  const U = (z) =>
      new Date(z.getFullYear(), z.getMonth(), z.getDate()).getTime(),
    Y2 = Math.round((U(o2) - U(B)) / 864e5);
  return Y2 === 0
    ? "Сегодня"
    : Y2 === 1
      ? "Вчера"
      : `${O} ${Ug[A - 1]}${b === o2.getFullYear() ? "" : ` ${b}`}`;
}
function Lg(i) {
  if (i === 1) return "минуту назад";
  const o2 = i % 10,
    d = i % 100;
  return d >= 11 && d <= 14
    ? `${i} минут назад`
    : o2 === 1
      ? `${i} минуту назад`
      : o2 >= 2 && o2 <= 4
        ? `${i} минуты назад`
        : `${i} минут назад`;
}
function Bg(i) {
  if (i === 1) return "1 час назад";
  const o2 = i % 10,
    d = i % 100;
  return d >= 11 && d <= 14
    ? `${i} часов назад`
    : o2 === 1
      ? `${i} час назад`
      : o2 >= 2 && o2 <= 4
        ? `${i} часа назад`
        : `${i} часов назад`;
}
function Hg(i) {
  const o2 = i % 10,
    d = i % 100;
  return d >= 11 && d <= 14
    ? "дней"
    : o2 === 1
      ? "день"
      : o2 >= 2 && o2 <= 4
        ? "дня"
        : "дней";
}
function Qh(i) {
  if (!i) return "";
  let o2;
  if (i instanceof Date) o2 = i;
  else if (typeof i == "number") o2 = new Date(i);
  else {
    const D = String(i).trim();
    if (!D) return "";
    if (/^\d{2}\.\d{2}\.\d{2,4}$/.test(D)) {
      const Ae = D.split("."),
        ue = Ae[2].length === 2 ? 2e3 + Number(Ae[2]) : Number(Ae[2]);
      o2 = new Date(ue, Number(Ae[1]) - 1, Number(Ae[0]));
    } else o2 = new Date(D);
  }
  if (isNaN(o2.getTime())) return String(i);
  const d = /* @__PURE__ */ new Date(),
    r = d.getTime() - o2.getTime(),
    h = Math.floor(r / 1e3),
    b = Math.floor(h / 60),
    A = Math.floor(b / 60);
  if (h < 60) return "только что";
  if (b < 60) return Lg(b);
  if (
    d.getFullYear() === o2.getFullYear() &&
    d.getMonth() === o2.getMonth() &&
    d.getDate() === o2.getDate()
  )
    return Bg(A);
  const B = new Date(d);
  if (
    (B.setDate(d.getDate() - 1),
    B.getFullYear() === o2.getFullYear() &&
      B.getMonth() === o2.getMonth() &&
      B.getDate() === o2.getDate())
  )
    return "вчера";
  const Y2 = new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime(),
    z = new Date(o2.getFullYear(), o2.getMonth(), o2.getDate()).getTime(),
    X = Math.floor((Y2 - z) / (1e3 * 60 * 60 * 24));
  if (X >= 2 && X <= 7) return `${X} ${Hg(X)} назад`;
  const se = String(o2.getDate()).padStart(2, "0"),
    k = String(o2.getMonth() + 1).padStart(2, "0"),
    W = String(o2.getFullYear()).slice(-2);
  return `${se}.${k}.${W}`;
}
var kh = 8;
function qg(i) {
  const o2 = E.useId(),
    [d, r] = E.useState(kh),
    [h, b] = E.useState(null),
    A = E.useMemo(() => new Set(i.readIds), [i.readIds]),
    O = i.tab === "news",
    B =
      i.news.find((z) => z.id === i.selectedId) ??
      (i.selectedId === null ? i.news[0] : void 0),
    U =
      i.notifications.find((z) => z.id === h) ??
      (h === null ? i.notifications[0] : void 0),
    Y2 = O ? !i.loading && !i.news.length : !i.notifications.length;
  return (
    E.useEffect(() => {
      O && B && !A.has(B.id) && i.onRead(B.id);
    }, [O, B?.id]),
    E.useEffect(() => {
      !O && U && !U.is_read && i.onReadNotification(U.id);
    }, [O, U?.id]),
    s.jsxs("main", {
      className: "p-page news-page",
      "aria-label": "Новости и уведомления",
      children: [
        s.jsxs("aside", {
          className: "p-side n-side s-enter",
          children: [
            s.jsxs("div", {
              className: "n-tabs",
              children: [
                s.jsxs("div", {
                  className: "s-seg",
                  role: "group",
                  "aria-label": "Что показать",
                  children: [
                    s.jsxs("button", {
                      type: "button",
                      "aria-pressed": O,
                      onClick: () => i.onTab("news"),
                      children: [
                        s.jsx("span", { children: "Новости" }),
                        i.unreadNews > 0 &&
                          s.jsx("b", {
                            "aria-label": `Непрочитанных: ${i.unreadNews}`,
                            children: i.unreadNews,
                          }),
                      ],
                    }),
                    s.jsxs("button", {
                      type: "button",
                      "aria-pressed": !O,
                      onClick: () => i.onTab("notifications"),
                      children: [
                        s.jsx("span", { children: "Уведомления" }),
                        i.unreadNotifications > 0 &&
                          s.jsx("b", {
                            "aria-label": `Непрочитанных: ${i.unreadNotifications}`,
                            children: i.unreadNotifications,
                          }),
                      ],
                    }),
                  ],
                }),
                s.jsx("div", {
                  className: "notif-hub-actions",
                  children: O
                    ? s.jsxs(s.Fragment, {
                        children: [
                          i.unreadNews > 0 &&
                            s.jsx("button", {
                              type: "button",
                              className: "s-plain",
                              onClick: i.onReadAll,
                              children: "Прочитать все",
                            }),
                          s.jsx("button", {
                            type: "button",
                            className: "s-x",
                            "aria-label": "Обновить новости",
                            title: "Обновить",
                            "aria-busy": i.loading,
                            disabled: i.loading,
                            onClick: i.onRefresh,
                            children: s.jsx(Dt, {
                              size: 18,
                              className: i.loading ? "s-spin" : "",
                            }),
                          }),
                        ],
                      })
                    : i.unreadNotifications > 0 &&
                      s.jsx("button", {
                        type: "button",
                        className: "s-plain",
                        onClick: i.onReadAllNotifications,
                        children: "Прочитать все",
                      }),
                }),
              ],
            }),
            O &&
              i.error &&
              s.jsxs("div", {
                className: "s-note",
                "data-tone": "bad",
                role: "alert",
                children: [
                  s.jsxs("span", {
                    children: [
                      i.error,
                      i.news.length > 0
                        ? " Показаны последние загруженные новости."
                        : "",
                    ],
                  }),
                  s.jsx("button", {
                    type: "button",
                    className: "f-btn ghost small",
                    disabled: i.loading,
                    onClick: i.onRefresh,
                    children: "Попробовать ещё раз",
                  }),
                ],
              }),
            s.jsxs("div", {
              className: "n-scroll",
              children: [
                O &&
                  i.loading &&
                  !i.news.length &&
                  s.jsx("ul", {
                    className: "n-list",
                    "aria-busy": "true",
                    "aria-label": "Загружаем новости",
                    children: [0, 1, 2, 3].map((z) =>
                      s.jsxs(
                        "li",
                        {
                          className: "n-skel",
                          children: [
                            s.jsx("span", {
                              className: "s-skel",
                              style: { width: 110, height: 14 },
                            }),
                            s.jsx("span", {
                              className: "s-skel",
                              style: { width: "85%", height: 20 },
                            }),
                          ],
                        },
                        z,
                      ),
                    ),
                  }),
                O &&
                  i.news.length > 0 &&
                  s.jsx("ul", {
                    className: "n-list",
                    "aria-label": "Новости проекта",
                    children: i.news.slice(0, d).map((z) => {
                      const X = !A.has(z.id);
                      return s.jsx(
                        "li",
                        {
                          children: s.jsxs("button", {
                            type: "button",
                            id: `${o2}-item-${z.id}`,
                            className: "n-item",
                            "aria-current": B?.id === z.id || void 0,
                            onClick: () => {
                              (i.onRead(z.id), i.onSelect(z.id));
                            },
                            "aria-label": X
                              ? `${z.title}, не прочитано`
                              : void 0,
                            children: [
                              s.jsxs("small", {
                                children: [
                                  X &&
                                    s.jsx("i", {
                                      className: "launcher-news-dot",
                                      "aria-hidden": "true",
                                    }),
                                  [z.category, or(z.date)]
                                    .filter(Boolean)
                                    .join(" · "),
                                ],
                              }),
                              s.jsx("strong", { children: z.title }),
                            ],
                          }),
                        },
                        z.id,
                      );
                    }),
                  }),
                O &&
                  i.news.length > d &&
                  s.jsx("button", {
                    type: "button",
                    className: "f-btn ghost small n-more",
                    onClick: () => r((z) => z + kh),
                    children: "Показать ещё",
                  }),
                !O &&
                  i.notifications.length > 0 &&
                  s.jsx("ul", {
                    className: "n-list",
                    "aria-label": "Уведомления аккаунта",
                    children: i.notifications.map((z) =>
                      s.jsx(
                        "li",
                        {
                          children: s.jsxs("button", {
                            type: "button",
                            className: "n-item",
                            "aria-current": U?.id === z.id || void 0,
                            onClick: () => b(z.id),
                            "aria-label": z.is_read
                              ? void 0
                              : `${z.title}, не прочитано`,
                            children: [
                              s.jsxs("small", {
                                children: [
                                  !z.is_read &&
                                    s.jsx("i", {
                                      className: "launcher-news-dot",
                                      "aria-hidden": "true",
                                    }),
                                  Qh(z.created_at),
                                ],
                              }),
                              s.jsx("strong", { children: z.title }),
                            ],
                          }),
                        },
                        z.id,
                      ),
                    ),
                  }),
              ],
            }),
          ],
        }),
        s.jsx("section", {
          className: "p-main n-reader s-enter-2",
          "aria-live": "polite",
          children: Y2
            ? s.jsxs("div", {
                className: "n-empty",
                children: [
                  s.jsx("div", {
                    className: "n-figure",
                    ref: i.figure,
                    "aria-hidden": "true",
                  }),
                  s.jsx("p", {
                    children: O
                      ? i.error
                        ? "Новости пока не загрузились."
                        : "Новостей пока нет."
                      : "Уведомлений пока нет. Здесь появятся платежи, вход с нового устройства и всё про аккаунт.",
                  }),
                ],
              })
            : O
              ? B
                ? s.jsxs(
                    "article",
                    {
                      className: "s-enter",
                      "aria-labelledby": `${o2}-article-title`,
                      children: [
                        s.jsx("small", {
                          children: [B.category, or(B.date)]
                            .filter(Boolean)
                            .join(" · "),
                        }),
                        s.jsx("h2", {
                          id: `${o2}-article-title`,
                          tabIndex: -1,
                          children: B.title,
                        }),
                        s.jsx("div", {
                          className: "n-text selectable",
                          children:
                            p0(B.content) ||
                            "В этой новости нет текста, кроме заголовка.",
                        }),
                      ],
                    },
                    B.id,
                  )
                : i.loading
                  ? s.jsxs("div", {
                      className: "n-skel",
                      children: [
                        s.jsx("span", {
                          className: "s-skel",
                          style: { width: 140, height: 16 },
                        }),
                        s.jsx("span", {
                          className: "s-skel",
                          style: { width: "70%", height: 40 },
                        }),
                        s.jsx("span", {
                          className: "s-skel",
                          style: { width: "92%", height: 16 },
                        }),
                        s.jsx("span", {
                          className: "s-skel",
                          style: { width: "80%", height: 16 },
                        }),
                      ],
                    })
                  : s.jsx("p", {
                      className: "s-empty",
                      role: "status",
                      children: "Этой новости больше нет. Выбери другую слева.",
                    })
              : U &&
                s.jsxs(
                  "article",
                  {
                    className: "s-enter",
                    "aria-labelledby": `${o2}-notif-title`,
                    children: [
                      s.jsx("small", { children: Qh(U.created_at) }),
                      s.jsx("h2", {
                        id: `${o2}-notif-title`,
                        tabIndex: -1,
                        children: U.title,
                      }),
                      s.jsx("div", {
                        className: "n-text selectable",
                        children: U.message,
                      }),
                      qh(U.link) &&
                        s.jsxs("a", {
                          className: "f-btn ghost small n-open",
                          href: qh(U.link) ?? void 0,
                          target: "_blank",
                          rel: "noreferrer",
                          children: ["Открыть", s.jsx(Pt, { size: 16 })],
                        }),
                    ],
                  },
                  U.id,
                ),
        }),
      ],
    })
  );
}
var Gg = `
- - b44401 b14202 b34202 b34402 b34300 b34302 b54301 b64301 b44100 b44200 b34201 b24101 - -
- ae4001 ea6a01 f06d01 f06d01 f67201 f97601 fb7802 fa7a01 f97601 f67201 f06d01 f06d01 ea6a01 ae4001 -
- ae4001 f06d01 f97601 f97601 fa7a01 fa7a01 fa7a01 fa7a01 fa7a01 fa7a01 f97601 f97601 f06d01 ae4001 -
- ae4001 fca008 f86301 f86301 fca009 fcad18 fcad18 fcad18 fcad18 fca009 f86301 f86301 fca008 ae4001 -
- ae4001 fca008 fc7a02 fc7a02 fdbb27 fdbb27 fed548 fed548 fdbb27 fdbb27 fc7a02 fc7a02 fca008 ae4001 -
- ae4001 fca008 fc7a02 fc7a02 fdbb27 fdbb27 fed548 fed548 fdbb27 fdbb27 fc7a02 fc7a02 fca008 ae4001 -
- ae4001 f17701 fca008 fdaf18 fdcd39 fde583 fed548 fed548 fde583 fdcd39 fdaf18 fca008 f37901 ae4001 -
- - ae4001 fa8f02 fa8f02 fdac17 fed548 fde583 fde583 fed548 fdac17 fa8f02 fa8f02 ae4001 - -
- - ae4001 fa8f02 fa8f02 fdcf3c fde583 fcd755 fcd755 fde583 fdcf3c fa8f02 fa8f02 ae4001 - -
- - ae4001 f97002 fa8f02 fdcf3c fde583 fcd755 fcd755 fde583 fdcf3c fa8f02 f97002 ae4001 - -
- - ae4001 f97002 f96e02 fdb21c fdc732 fde582 fde481 fdc52f fcb41f f96d01 fb6d01 ae4001 - -
- - ae4001 ec5d02 ec5d02 f98602 fdbb26 fdcf3a fccd37 fdac18 f98602 ec5d02 ec5d02 ae4001 - -
- - - ae4001 ec5d02 ec5d02 f98602 fc9f0f fc9f0f f98602 ec5d02 ec5d02 ae4001 - - -
- - - - ae4001 ec5d02 f98602 fda412 fda412 f98602 ec5d02 ae4001 - - - -
- - - - - ae4001 d74d01 d74d01 d74d01 d74d01 ae4001 - - - - -
- - - - - - 923401 913401 903300 923401 - - - - - -`
  .trim()
  .split(
    `
`,
  )
  .map((i) => i.split(" "));
var Yg = {
  telegram:
    "M11.944 0A12 12 0 0 0 0 12a12 12 0 0 0 12 12 12 12 0 0 0 12-12A12 12 0 0 0 12 0a12 12 0 0 0-.056 0zm4.962 7.224c.1-.002.321.023.465.14a.506.506 0 0 1 .171.325c.016.093.036.306.02.472-.18 1.898-.962 6.502-1.36 8.627-.168.9-.499 1.201-.82 1.23-.696.065-1.225-.46-1.9-.902-1.056-.693-1.653-1.124-2.678-1.8-1.185-.78-.417-1.21.258-1.91.177-.184 3.247-2.977 3.307-3.23.007-.032.014-.15-.056-.212s-.174-.041-.249-.024c-.106.024-1.793 1.14-5.061 3.345-.48.33-.913.49-1.302.48-.428-.008-1.252-.241-1.865-.44-.752-.245-1.349-.374-1.297-.789.027-.216.325-.437.893-.663 3.498-1.524 5.83-2.529 6.998-3.014 3.332-1.386 4.025-1.627 4.476-1.635z",
  discord:
    "M20.317 4.3698a19.7913 19.7913 0 00-4.8851-1.5152.0741.0741 0 00-.0785.0371c-.211.3753-.4447.8648-.6083 1.2495-1.8447-.2762-3.68-.2762-5.4868 0-.1636-.3933-.4058-.8742-.6177-1.2495a.077.077 0 00-.0785-.037 19.7363 19.7363 0 00-4.8852 1.515.0699.0699 0 00-.0321.0277C.5334 9.0458-.319 13.5799.0992 18.0578a.0824.0824 0 00.0312.0561c2.0528 1.5076 4.0413 2.4228 5.9929 3.0294a.0777.0777 0 00.0842-.0276c.4616-.6304.8731-1.2952 1.226-1.9942a.076.076 0 00-.0416-.1057c-.6528-.2476-1.2743-.5495-1.8722-.8923a.077.077 0 01-.0076-.1277c.1258-.0943.2517-.1923.3718-.2914a.0743.0743 0 01.0776-.0105c3.9278 1.7933 8.18 1.7933 12.0614 0a.0739.0739 0 01.0785.0095c.1202.099.246.1981.3728.2924a.077.077 0 01-.0066.1276 12.2986 12.2986 0 01-1.873.8914.0766.0766 0 00-.0407.1067c.3604.698.7719 1.3628 1.225 1.9932a.076.076 0 00.0842.0286c1.961-.6067 3.9495-1.5219 6.0023-3.0294a.077.077 0 00.0313-.0552c.5004-5.177-.8382-9.6739-3.5485-13.6604a.061.061 0 00-.0312-.0286zM8.02 15.3312c-1.1825 0-2.1569-1.0857-2.1569-2.419 0-1.3332.9555-2.4189 2.157-2.4189 1.2108 0 2.1757 1.0952 2.1568 2.419 0 1.3332-.9555 2.4189-2.1569 2.4189zm7.9748 0c-1.1825 0-2.1569-1.0857-2.1569-2.419 0-1.3332.9554-2.4189 2.1569-2.4189 1.2108 0 2.1757 1.0952 2.1568 2.419 0 1.3332-.946 2.4189-2.1568 2.4189Z",
  youtube:
    "M23.498 6.186a3.016 3.016 0 0 0-2.122-2.136C19.505 3.545 12 3.545 12 3.545s-7.505 0-9.377.505A3.017 3.017 0 0 0 .502 6.186C0 8.07 0 12 0 12s0 3.93.502 5.814a3.016 3.016 0 0 0 2.122 2.136c1.871.505 9.376.505 9.376.505s7.505 0 9.377-.505a3.015 3.015 0 0 0 2.122-2.136C24 15.93 24 12 24 12s0-3.93-.502-5.814zM9.545 15.568V8.432L15.818 12l-6.273 3.568z",
  tiktok:
    "M12.525.02c1.31-.02 2.61-.01 3.91-.02.08 1.53.63 3.09 1.75 4.17 1.12 1.11 2.7 1.62 4.24 1.79v4.03c-1.44-.05-2.89-.35-4.2-.97-.57-.26-1.1-.59-1.62-.93-.01 2.92.01 5.84-.02 8.75-.08 1.4-.54 2.79-1.35 3.94-1.31 1.92-3.58 3.17-5.91 3.21-1.43.08-2.86-.31-4.08-1.03-2.02-1.19-3.44-3.37-3.65-5.71-.02-.5-.03-1-.01-1.49.18-1.9 1.12-3.72 2.58-4.96 1.66-1.44 3.98-2.13 6.15-1.72.02 1.48-.04 2.96-.04 4.44-.99-.32-2.15-.23-3.02.37-.63.41-1.11 1.04-1.36 1.75-.21.51-.15 1.07-.14 1.61.24 1.64 1.82 3.02 3.5 2.87 1.12-.01 2.19-.66 2.77-1.61.19-.33.4-.67.41-1.06.1-1.79.06-3.57.07-5.36.01-4.03-.01-8.05.02-12.07z",
};
var S0 = ({ id: i, size: o2 = 20, className: d, style: r }) =>
  s.jsx("svg", {
    viewBox: "0 0 24 24",
    width: o2,
    height: o2,
    fill: "currentColor",
    "aria-hidden": "true",
    className: d,
    style: r,
    children: s.jsx("path", { d: Yg[i] }),
  });
var Vg = (i) => {
  const o2 = parseInt(i, 16);
  return [o2 >> 16, (o2 >> 8) & 255, o2 & 255];
};
var oa = Gg.flatMap((i, o2) =>
  i.flatMap((d, r) => (d === "-" ? [] : [{ x: r, y: o2, c: Vg(d) }])),
);
var Xg = `#version 300 es
layout(location=0) in vec3 d; layout(location=1) in vec2 k; uniform vec2 R, h; uniform float t, px, ice; uniform vec3 m; out vec4 c; out vec3 b;
void main(){
  vec2 p = d.xy; float glow = max(0., 1. - length(vec2((p.x - R.x * .5) / (R.x * .52), (R.y - p.y) / R.y * 1.12)));
  float wave = .55 + .45 * sin(p.x * .012 + sin(p.y * .02 + t * .6) * 1.6 + t * .9), spark = d.z > .985 ? .5 + .5 * sin(t * 2. + d.z * 900.) : 0., f = 0.;
  vec2 v = p - m.xy; float l = length(v);
  if (l < 150. && m.z > .01) { f = (1. - l / 150.) * (1. - l / 150.) * m.z; p += v / max(l, 1e-3) * f * 24.; }
  float s = 1.4 + glow * 1.1 + f * 2.4, a = min(.95, .05 + glow * glow * .7 * wave + spark * (.25 + glow * .5) + f * .7);
  vec3 col = min(vec3(255., 150. + (f + spark) * 60., 80. + (f + spark) * 90.) / 255., 1.);
  if (ice > .5) {   // зима: точки белые, сверху из них северное сияние
    float cy = R.y * (.25 + .085 * sin(p.x * .0034 + t * .16) + .04 * sin(p.x * .0095 - t * .23)), d = (p.y - cy) / (R.y * (p.y < cy ? .2 : .075));
    float ray = exp(-d * d) * max(0., .5 + .5 * sin(p.x * .019 + sin(p.x * .006 + t * .35) * 3.2 + t * .4));
    a = min(.95, .05 + glow * glow * .26 * wave + spark * (.3 + glow * .4) + f * .7 + ray * 1.1); s += ray * 2.2;
    vec3 up = ice > 1.5 ? vec3(.56, .4, 1.) : vec3(.36, .42, 1.), low = ice > 1.5 ? vec3(.3, 1., .7) : vec3(.5, .86, 1.);
    col = mix(vec3(.66, .82, 1.), mix(up, low, smoothstep(-1.5, .4, d)), clamp(ray * 1.8, 0., 1.));
  }
  c = vec4(col * a, a) * mix(mix(k.x, k.y, h.x), 1., h.y);   // под самой фигурой точек нет, вокруг неё они есть
  b = vec3(p.x * px, (R.y - p.y) * px, s * px * .5); gl_PointSize = ceil(s * px) + 2.; gl_Position = vec4(p / R * 2. - 1., 0., 1.); gl_Position.y *= -1.;
}`;
var Qg = `#version 300 es
layout(location=0) in vec3 d; layout(location=1) in vec3 k; uniform vec2 R; uniform float px; out vec4 c; out vec3 b;
void main(){ c = vec4(k, 1.); b = vec3(d.x * px, (R.y - d.y) * px, d.z * px * .5); gl_PointSize = ceil(d.z * px) + 2.; gl_Position = vec4(d.xy / R * 2. - 1., 0., 1.); gl_Position.y *= -1.; }`;
var kg = `#version 300 es
precision highp float; in vec4 c; in vec3 b; out vec4 o;
void main(){ vec2 e = clamp(b.z + .5 - abs(gl_FragCoord.xy - b.xy), 0., min(1., b.z * 2.)); o = c * e.x * e.y; }`;
function Zg({
  cells: i,
  anchor: o2,
  field: d = false,
  ice: r = 0,
  at: h,
  paused: b = false,
  play: A,
  className: O,
}) {
  const B = E.useRef(null),
    U = E.useRef(null),
    Y2 = E.useRef(null),
    z = E.useRef(null),
    X = E.useRef(A);
  ((X.current = A),
    E.useEffect(() => {
      const k = B.current,
        W = k.parentElement,
        D = window.exampleCanvasOnly ? null : k.getContext("webgl2", {
          alpha: true,
          antialias: false,
          depth: false,
          premultipliedAlpha: true,
        }),
        Ae = D ? null : k.getContext("2d"),
        ue =
          matchMedia("(prefers-reduced-motion: reduce)").matches ||
          document.documentElement.dataset.motion === "calm";
      let $ = false,
        I2 = 0,
        ie = 0,
        P = 1,
        fe = 16,
        he = 0,
        Fe = 0,
        vt2 = 0,
        qt2 = true,
        We = 0,
        Kt = 0,
        Jl = 0,
        Z2 = [],
        T2 = new Float32Array(0),
        Q = 0,
        le = 0,
        Ne = 0,
        ye = 0,
        it2 = "";
      const Be = performance.now(),
        te = { x: -999, y: -999, k: 0, on: false },
        ge = [],
        _t2 = (q) => {
          const re = D.createProgram();
          for (const [Ve, G2] of [
            [D.VERTEX_SHADER, q],
            [D.FRAGMENT_SHADER, kg],
          ]) {
            const Ce = D.createShader(Ve);
            (D.shaderSource(Ce, G2),
              D.compileShader(Ce),
              D.attachShader(re, Ce));
          }
          D.linkProgram(re);
          const Se = D.createVertexArray(),
            V2 = D.createBuffer(),
            ve = (Ve) => D.getUniformLocation(re, Ve);
          return {
            p: re,
            vao: Se,
            vbo: V2,
            R: ve("R"),
            px: ve("px"),
            t: ve("t"),
            m: ve("m"),
            ice: ve("ice"),
            h: ve("h"),
          };
        },
        je = D && d ? _t2(Xg) : null,
        jt2 = D ? _t2(Qg) : null;
      let bt2 = new Float32Array(0),
        Gt = new Float32Array(0);
      D &&
        (D.enable(D.BLEND),
        D.blendFunc(D.ONE, D.ONE_MINUS_SRC_ALPHA),
        D.clearColor(0, 0, 0, 0),
        je &&
          (D.bindVertexArray(je.vao),
          D.bindBuffer(D.ARRAY_BUFFER, je.vbo),
          D.vertexAttribPointer(0, 3, D.FLOAT, false, 20, 0),
          D.vertexAttribPointer(1, 2, D.FLOAT, false, 20, 12),
          D.enableVertexAttribArray(0),
          D.enableVertexAttribArray(1)),
        D.bindVertexArray(jt2.vao),
        D.bindBuffer(D.ARRAY_BUFFER, jt2.vbo),
        D.vertexAttribPointer(0, 3, D.FLOAT, false, 24, 0),
        D.vertexAttribPointer(1, 3, D.FLOAT, false, 24, 12),
        D.enableVertexAttribArray(0),
        D.enableVertexAttribArray(1));
      const Va = () => Math.min(1, (performance.now() - le) / 700),
        fa = (q) => {
          if (!D || !je) return;
          const re = new Set(
              Z2.map((V2) => Math.round(V2.x) * 1e3 + Math.round(V2.y)),
            ),
            Se = Va();
          for (let V2 = 0; V2 < T2.length; V2 += 5) {
            const ve = (T2[V2] - he) / fe,
              Ve = (T2[V2 + 1] - Fe) / fe,
              G2 = Math.round(ve),
              Ce = Math.round(Ve);
            let xe = 1;
            for (let Xe = G2 - 1; Xe <= G2 + 1; Xe++)
              for (let Ke = Ce - 1; Ke <= Ce + 1; Ke++)
                re.has(Xe * 1e3 + Ke) &&
                  Math.max(Math.abs(ve - Xe), Math.abs(Ve - Ke)) < 0.95 &&
                  (xe = 0);
            ((T2[V2 + 3] = q
              ? xe
              : T2[V2 + 3] + (T2[V2 + 4] - T2[V2 + 3]) * Se),
              (T2[V2 + 4] = xe));
          }
          ((le = performance.now()),
            D.bindBuffer(D.ARRAY_BUFFER, je.vbo),
            D.bufferData(D.ARRAY_BUFFER, T2, D.STATIC_DRAW));
        },
        ra = () => {
          ((I2 = W.clientWidth),
            (ie = W.clientHeight),
            (P = Math.min(devicePixelRatio || 1, 2)),
            (k.width = Math.round(I2 * P)),
            (k.height = Math.round(ie * P)),
            Ae?.setTransform(P, 0, 0, P, 0, 0),
            D?.viewport(0, 0, k.width, k.height));
          let q = I2 / 2,
            re = ie / 2,
            Se = Math.min(I2, ie) * 0.8;
          if (o2?.current) {
            const V2 = o2.current.getBoundingClientRect(),
              ve = W.getBoundingClientRect();
            ((q = (V2.left - ve.left + V2.width / 2) * I2 / ve.width),
              (re = (V2.top - ve.top + V2.height / 2) * ie / ve.height),
              (Se = Math.min(V2.width * I2 / ve.width, V2.height * ie / ve.height)),
              (it2 = nl()));
          }
          if (((fe = Se / 16), (he = q - 7.5 * fe), (Fe = re - 7.5 * fe), d)) {
            const V2 = Math.max(13, Math.min(18, I2 / 80)),
              ve = [],
              Ve = Math.ceil(he / V2),
              G2 = Math.ceil(Fe / V2);
            for (let Ce = Fe - G2 * V2; Ce < ie; Ce += V2)
              for (let xe = he - Ve * V2; xe < I2; xe += V2) {
                const Xe = Math.sin(xe * 12.9898 + Ce * 78.233) * 43758.5453;
                ve.push(xe, Ce, Xe - Math.floor(Xe), 1, 1);
              }
            ((T2 = new Float32Array(ve)),
              (Q = ve.length / 5),
              fa(true),
              k.style.setProperty(
                "--glow-r",
                `${Math.max(I2 * 0.55, ie * 0.85)}px`,
              ),
              k.style.setProperty("--glow-y", `${ie * 1.08}px`));
          }
        },
        Nn = (q, re) => {
          ((Z2 = q), (Jl = performance.now()), fa(re));
          const Se = q.map((V2, ve) => ve);
          for (let V2 = Se.length - 1; V2 > 0; V2--) {
            const ve = (Math.random() * (V2 + 1)) | 0;
            [Se[V2], Se[ve]] = [Se[ve], Se[V2]];
          }
          for (; ge.length < q.length;) {
            const V2 = Math.random() * 6.28,
              ve = 300 + Math.random() * 600;
            ge.push({
              x: he + 7.5 * fe + Math.cos(V2) * ve,
              y: Fe + 7.5 * fe + Math.sin(V2) * ve,
              vx: 0,
              vy: 0,
              tx: 0,
              ty: 0,
              r: 255,
              g: 130,
              b: 30,
              tr: 0,
              tg: 0,
              tb: 0,
              s: 0,
              ts: 1,
              wait: 0,
              j: -1,
            });
          }
          (ge.forEach((V2, ve) => {
            if (ve >= q.length) {
              ((V2.ts = 0), (V2.j = -1));
              return;
            }
            V2.j = re ? ve : Se[ve];
            const Ve = q[V2.j];
            ((V2.tx = he + Ve.x * fe),
              (V2.ty = Fe + Ve.y * fe),
              ([V2.tr, V2.tg, V2.tb] = Ve.c),
              (V2.ts = 1),
              (V2.wait = re
                ? Math.random() * 26 + (15 - Ve.y) * 1.6
                : Math.random() * 12),
              ue &&
                ((V2.x = V2.tx),
                (V2.y = V2.ty),
                (V2.s = 1),
                (V2.r = V2.tr),
                (V2.g = V2.tg),
                (V2.b = V2.tb)));
          }),
            ue ? wt2(0) : $ && Vt());
        },
        Yt2 = (q) =>
          q.length === Z2.length &&
          q.every((re, Se) => re.x === Z2[Se].x && re.y === Z2[Se].y),
        Mn = (q) => {
          ((Z2 = q),
            ge.forEach((re) => {
              const Se = q[re.j];
              Se && ([re.tr, re.tg, re.tb] = Se.c);
            }),
            ue ? wt2(0) : $ && Vt());
        },
        Vt = () => {
          (ge.forEach((q) => {
            ((q.x = q.tx),
              (q.y = q.ty),
              (q.vx = q.vy = 0),
              (q.wait = 0),
              (q.s = q.ts),
              (q.r = q.tr),
              (q.g = q.tg),
              (q.b = q.tb));
          }),
            (Kt = 0),
            (We = -1e9),
            wt2(performance.now()));
        },
        Ll = () => {
          (ra(),
            ge.forEach((q) => {
              const re = Z2[q.j];
              re &&
                ((q.tx = he + re.x * fe),
                (q.ty = Fe + re.y * fe),
                ([q.tr, q.tg, q.tb] = re.c));
            }),
            ue
              ? (ge.forEach((q) => {
                  ((q.x = q.tx), (q.y = q.ty));
                }),
                wt2(0))
              : $ && Vt());
        },
        nl = () => {
          const q = o2?.current?.getBoundingClientRect();
          return q
            ? `${Math.round(q.left)},${Math.round(q.top)},${Math.round(q.width)}`
            : "";
        },
        wt2 = (q) => {
          if (!ue && q - We < 12.4) {
            qt2 && !$ && (vt2 = requestAnimationFrame(wt2));
            return;
          }
          !ue &&
            q - ye > 250 &&
            ((ye = q), o2?.current && nl() !== it2 && Ll());
          const re = ue ? 9 : (q - Be) / 1e3,
            Se = ue ? 0 : Math.min(3, Math.max(1, Math.round((q - We) / 16.7)));
          ((We = q),
            (te.k += ((te.on ? 1 : 0) - te.k) * 0.1),
            (Ne += ((Kt > 0 ? 1 : 0) - Ne) * 0.08),
            D
              ? (D.clear(D.COLOR_BUFFER_BIT),
                je &&
                  Q &&
                  (D.useProgram(je.p),
                  D.uniform2f(je.R, I2, ie),
                  D.uniform1f(je.px, P),
                  D.uniform1f(je.t, re),
                  D.uniform1f(je.ice, r),
                  D.uniform3f(je.m, te.x, te.y, te.k),
                  D.uniform2f(je.h, ue ? 1 : Va(), Ne),
                  D.bindVertexArray(je.vao),
                  D.drawArrays(D.POINTS, 0, Q)),
                bt2.length < ge.length * 6 &&
                  (bt2 = new Float32Array(ge.length * 6)))
              : Ae.clearRect(0, 0, I2, ie));
          let V2 = 0;
          const ve = fe * 0.76,
            Ve = ue ? void 0 : X.current;
          Ve &&
            (Gt.length < Z2.length * 2 &&
              (Gt = new Float32Array(Z2.length * 2)),
            Ve((q - Jl) / 1e3, (G2, Ce, xe) => {
              ((Gt[G2 * 2] = Ce), (Gt[G2 * 2 + 1] = xe));
            }));
          for (const G2 of ge) {
            Ve &&
              G2.j >= 0 &&
              ((G2.tx = he + Gt[G2.j * 2] * fe),
              (G2.ty = Fe + Gt[G2.j * 2 + 1] * fe));
            for (let jn = 0; jn < Se; jn++) {
              Kt > 0
                ? ((G2.vy += 0.55), (G2.vx *= 0.985), (G2.vy *= 0.985))
                : G2.wait > 0
                  ? (G2.wait--, (G2.vx *= 0.9), (G2.vy *= 0.9))
                  : Ve &&
                      Math.abs(G2.tx - G2.x) + Math.abs(G2.ty - G2.y) < fe * 6
                    ? ((G2.vx = (G2.tx - G2.x) * 0.42),
                      (G2.vy = (G2.ty - G2.y) * 0.42))
                    : ((G2.vx = (G2.vx + (G2.tx - G2.x) * 0.045) * 0.8),
                      (G2.vy = (G2.vy + (G2.ty - G2.y) * 0.045) * 0.8));
              const Fl = G2.x - te.x,
                ma = G2.y - te.y,
                pl = Math.hypot(Fl, ma),
                Pe = fe * 4.2;
              if (pl < Pe && te.k > 0.05 && Kt <= 0) {
                const ul = (1 - pl / Pe) * te.k * fe * 0.16;
                ((G2.vx += (Fl / (pl || 1)) * ul),
                  (G2.vy += (ma / (pl || 1)) * ul));
              }
              ((G2.x += G2.vx),
                (G2.y += G2.vy),
                (G2.s += (G2.ts - G2.s) * 0.12),
                (G2.r += (G2.tr - G2.r) * 0.12),
                (G2.g += (G2.tg - G2.g) * 0.12),
                (G2.b += (G2.tb - G2.b) * 0.12));
            }
            if (G2.s < 0.02) continue;
            const Ce = Math.max(
                0,
                1 - Math.abs(((G2.x + G2.y) * 6e-3 - re * 0.55) % 5) * 2.4,
              ),
              xe = 1 + Ce * 0.3,
              Xe = ve * G2.s,
              Ke = Math.min(255, G2.r * xe),
              Tn = Math.min(255, G2.g * xe + Ce * 22),
              Hl = Math.min(255, G2.b * xe + Ce * 34);
            D
              ? ((bt2[V2++] = G2.x),
                (bt2[V2++] = G2.y),
                (bt2[V2++] = Xe),
                (bt2[V2++] = Ke / 255),
                (bt2[V2++] = Tn / 255),
                (bt2[V2++] = Hl / 255))
              : ((Ae.fillStyle = `rgb(${Ke | 0},${Tn | 0},${Hl | 0})`),
                Ae.fillRect(G2.x - Xe / 2, G2.y - Xe / 2, Xe, Xe));
          }
          (D &&
            jt2 &&
            V2 &&
            (D.useProgram(jt2.p),
            D.uniform2f(jt2.R, I2, ie),
            D.uniform1f(jt2.px, P),
            D.bindVertexArray(jt2.vao),
            D.bindBuffer(D.ARRAY_BUFFER, jt2.vbo),
            D.bufferData(D.ARRAY_BUFFER, bt2.subarray(0, V2), D.DYNAMIC_DRAW),
            D.drawArrays(D.POINTS, 0, V2 / 6)),
            (Kt -= Se),
            !ue && qt2 && !$ && (vt2 = requestAnimationFrame(wt2)));
        },
        Bl = (q) => {
          const re = k.getBoundingClientRect();
          return [(q.clientX - re.left) * I2 / re.width, (q.clientY - re.top) * ie / re.height];
        },
        $l = (q) => {
          (([te.x, te.y] = Bl(q)),
            (te.on = q.pointerType === "mouse" && te.y > 0 && te.y < ie));
        },
        da = (q) => {
          const [re, Se] = Bl(q);
          if (!(
            ue ||
            q.target.closest("button, a, input") ||
            re < he ||
            Se < Fe ||
            re > he + 16 * fe ||
            Se > Fe + 16 * fe
          )) {
            Kt = 34;
            for (const V2 of ge) {
              const ve = V2.x - re,
                Ve = V2.y - Se,
                G2 = Math.hypot(ve, Ve) || 1,
                Ce = (9 + Math.random() * 13) / (1 + G2 / 190);
              ((V2.vx += (ve / G2) * Ce),
                (V2.vy += (Ve / G2) * Ce - 5),
                (V2.wait = 10 + Math.random() * 24));
            }
          }
        },
        bl = () => {
          te.on = false;
        },
        pt2 = new ResizeObserver(Ll),
        Xa = new IntersectionObserver(([q]) => {
          ((qt2 = q.isIntersecting),
            cancelAnimationFrame(vt2),
            qt2 &&
              !ue &&
              !$ &&
              ((We = performance.now()), (vt2 = requestAnimationFrame(wt2))));
        });
      return (
        (z.current = (q) => {
          (($ = q),
            cancelAnimationFrame(vt2),
            q
              ? Vt()
              : qt2 &&
                !ue &&
                ((We = performance.now()), (vt2 = requestAnimationFrame(wt2))));
        }),
        ra(),
        (U.current = (q) => (Yt2(q) ? Mn(q) : Nn(q, false))),
        (Y2.current = Ll),
        Nn(i, true),
        pt2.observe(W),
        Xa.observe(W),
        document.fonts.ready.then(Ll),
        addEventListener("pointermove", $l, { passive: true }),
        W.addEventListener("pointerdown", da),
        document.addEventListener("pointerleave", bl),
        () => {
          (cancelAnimationFrame(vt2),
            pt2.disconnect(),
            Xa.disconnect(),
            removeEventListener("pointermove", $l),
            W.removeEventListener("pointerdown", da),
            document.removeEventListener("pointerleave", bl),
            (U.current = null),
            (Y2.current = null),
            (z.current = null),
            (se.current = true));
        }
      );
    }, []));
  const se = E.useRef(true);
  return (
    E.useEffect(() => {
      if (se.current) {
        se.current = false;
        return;
      }
      U.current?.(i);
    }, [i]),
    E.useEffect(() => {
      Y2.current?.();
    }, [h]),
    E.useEffect(() => {
      z.current?.(b);
    }, [b]),
    s.jsx("canvas", {
      ref: B,
      className: O,
      style: { position: "absolute", inset: 0, width: "100%", height: "100%" },
      "aria-hidden": "true",
    })
  );
}
var Zh = {
  "#": [255, 122, 26],
  o: [255, 178, 77],
  y: [255, 214, 107],
  d: [196, 82, 8],
  x: [122, 52, 8],
  w: [246, 242, 236],
  g: [165, 158, 149],
  k: [74, 68, 62],
  e: [127, 196, 106],
  E: [86, 150, 70],
  r: [255, 122, 102],
  b: [111, 208, 255],
};
function al(i) {
  const o2 = i
      .trim()
      .split(
        `
`,
      )
      .map((b) => b.trim()),
    d = Math.max(...o2.map((b) => b.length)),
    r = (16 - d) / 2,
    h = (16 - o2.length) / 2;
  return o2.flatMap((b, A) =>
    [...b].flatMap((O, B) => (Zh[O] ? [{ x: B + r, y: A + h, c: Zh[O] }] : [])),
  );
}
var Kh = {
  gear: al(`
    .....dddd.....
    ..dd.dood.dd..
    .doodooodddod.
    .dooyooooooyd.
    ..doyoyyoyod..
    .ddoyy..yyodd.
    doooy....yoood
    doooy....yoood
    .ddoyy..yyodd.
    ..doyoyyoyod..
    .doyooooooyod.
    .dodddoodddod.
    ..dd.dood.dd..
    .....dddd.....`),
  news: al(`
    oooooooooooo..
    owwwwwwwwwwo..
    ow########wo..
    ow#oo#oo##wooo
    ow########woko
    owwwwwwwwwwoko
    owgggg.gggwoko
    owwwwwwwwwwoko
    owgggg.gggwoko
    owwwwwwwwwwoko
    owgggggggwwoko
    owwwwwwwwwwooo
    ooooooooooooo.`),
  stats: al(`
    ....yyyyyy....
    .yyyyyyyyyyyy.
    .y.yyyooyyy.y.
    .y.yyooooyy.y.
    .y.yyyooyyy.y.
    ..yyyyyyyyyy..
    ....yyyyyy....
    .....oooo.....
    ......oo......
    ......oo......
    ....dddddd....
    ...dddddddd...`),
  rules: al(`
    .############.
    #oooooooooooo#
    #owwwwwwwwwwo#
    #owggggggwwwo#
    #owwwwwwwwwwo#
    #owgggggggwwo#
    #owwwwwwwwwwo#
    #owggggwwwwwo#
    #owwwwwwwwwwo#
    #owggggggggwo#
    #owwwwwwwwwwo#
    #oooooooooooo#
    .dddddddddddd.`),
  start: al(`
    ......oo......
    ......oo......
    ......##......
    ......##......
    ......##......
    ..#...##...#..
    ..##..##..##..
    ...########...
    ....######....
    .....####.....
    ......##......
    ..............
    d............d
    dddddddddddddd`),
  status: al(`
    ..eee....eee..
    .eeeee..eeeee.
    eeeeeeeeeeeeee
    eeewweeeeeeeee
    eewwweeeeeewee
    eeeeweeweewwee
    wwwwewwewwewww
    .eeeeeeweeeee.
    ..eeeeeweeee..
    ...eeeeeeee...
    ....EEEEEE....
    .....EEEE.....
    ......EE......`),
  media: al(`
    ..............
    .oooooooo.....
    ###########..#
    #xxxxxxxx##.##
    #xwxxxxxx#####
    #xwwxxxxx#####
    #xwwwxxxx#####
    #xwwxxxxx#####
    #xwxxxxxx#####
    #xxxxxxxx##.##
    ###########..#
    .dd......dd...`),
  doc: al(`
    .wwwwwwwww....
    .wgggggwwgw...
    .wwwwwwwwggw..
    .wggggwwwwww..
    .wwwwwwwwwww..
    .wgggggggwww..
    .wwwwwwwwwww..
    .wgggggwwwww..
    .wwwwwwwwwww..
    .wwwwww#####..
    .wwwww##yyy##.
    .wwwwww#####..
    .wwwwwww#.#...`),
  account: al(`
    ..kkkkkkkk..
    .kkkkkkkkkk.
    .koooooooko.
    .oooooooooo.
    .ooooooooko.
    .owkoookwoo.
    .oooooooooo.
    .ooodddoooo.
    .ookddddkoo.
    .ookkkkkkoo.
    ..okkkkkko..
    ...oooooo...`),
  key: al(`
    ..yyyy........
    .yyooyy.......
    yy....yy......
    yo....oy......
    yo....oyyyyyyy
    yy....yyoooooo
    .yyooyy..o.oo.
    ..yyyy...o.oo.`),
  done: al(`
    ............ee
    ...........eee
    ..........eeee
    .........eeee.
    ........eeee..
    ee.....eeee...
    eee...eeee....
    eeee.eeee.....
    .eeeeeee......
    ..eeeee.......
    ...eee........
    ....E.........`),
  fail: al(`
    rr........rr
    rrr......rrr
    .rrr....rrr.
    ..rrr..rrr..
    ...rrrrrr...
    ....rrrr....
    ....rrrr....
    ...rrrrrr...
    ..rrr..rrr..
    .rrr....rrr.
    rrr......rrr
    rr........rr`),
  lost: al(`
    #..#.ooo.#..#
    #..#.o.o.#..#
    #..#.o.o.#..#
    ####.o.o.####
    ...#.o.o....#
    ...#.o.o....#
    ...#.ooo....#`),
  support: al(`
    .############.
    ##############
    ##############
    ###ww##ww##ww#
    ###ww##ww##ww#
    ##############
    ##############
    .############.
    ...###........
    ...##.........
    ...#..........`),
};
var Ul = (i) => {
  const o2 = parseInt(i, 16);
  return [o2 >> 16, (o2 >> 8) & 255, o2 & 255];
};
var x0 = ([i, o2, d]) => i * 0.2126 + o2 * 0.7152 + d * 0.0722;
var nr = [
  null,
  [Ul("3a4a12"), Ul("8fb33a"), Ul("eef7b0")],
  [Ul("5e3d12"), Ul("d99a3c"), Ul("fff0c4")],
  [Ul("2c3236"), Ul("82909a"), Ul("eef2f4")],
];
var Kg = [Ul("221f1c"), Ul("4f4943"), Ul("8a837a")];
var _0 = oa.map((i) => x0(i.c));
var Jh = Math.min(..._0);
var Jg = Math.max(..._0);
var $g = (i, [o2, d, r]) =>
  i.map((h) => {
    const b = (x0(h.c) - Jh) / (Jg - Jh || 1),
      [A, O, B] = b < 0.5 ? [o2, d, b * 2] : [d, r, b * 2 - 1];
    return {
      ...h,
      c: [0, 1, 2].map((U) => Math.round(A[U] + (O[U] - A[U]) * B)),
    };
  });
var $h = /* @__PURE__ */ new Map();
function w0(i, o2 = false) {
  const d = o2 ? "off" : String(i % nr.length),
    r = $h.get(d);
  if (r) return r;
  const h = o2 ? Kg : nr[i % nr.length],
    b = h ? $g(oa, h) : oa;
  return ($h.set(d, b), b);
}
var Fg = [255, 122, 26];
var Wg = [255, 214, 107];
var gr = [1, 1, 2, 3, 4, 5, 5];
var fr = 7;
var Hs = fr - 1;
var vr = (i) => (i ? [-i, i] : [0]);
var Ii = [];
for (let i = -6; i <= 6; i++) Ii.push([i, -fr], [i, fr]);
gr.forEach((i, o2) => {
  for (const d of vr(o2)) Ii.push([-i, d], [i, d]);
});
var Pi = [];
for (let i = -5; i <= -1; i++)
  for (let o2 = 0; o2 < gr[-i]; o2++) for (const d of vr(o2)) Pi.push([d, i]);
var Qu = [];
for (let i = Hs; i >= 3; i--)
  for (let o2 = 0; o2 < gr[i]; o2++) for (const d of vr(o2)) Qu.push([d, i]);
Qu.sort(
  (i, o2) =>
    Hs - i[1] + Math.abs(i[0]) * 0.5 - (Hs - o2[1] + Math.abs(o2[0]) * 0.5),
);
Qu.length = Pi.length;
var Fh = Qu.map((i, o2) => Hs - Qu.slice(0, o2).filter(([d]) => !d).length);
var E0 = 0.15;
var zs = 0.34;
var A0 = 0.16;
var rr = 0.4;
var dr = 1.1;
var Rs = 0.55;
var mr = (Pi.length - 1) * E0 + 0.16 + zs + A0;
var Wh = mr + rr + dr + Rs * 0.45;
var N0 = [
  ...Ii.map(([i, o2]) => ({ x: i + 7.5, y: o2 + 7.5, c: Fg })),
  ...Pi.map(([i, o2]) => ({ x: i + 7.5, y: o2 + 7.5, c: Wg })),
];
function tv({ maximized: i, onMinimize: o2, onToggleMaximize: d, onClose: r }) {
  return s.jsxs("div", {
    className: "win-controls",
    children: [
      s.jsx("button", {
        type: "button",
        className: "win-btn",
        onClick: o2,
        title: "Свернуть",
        "aria-label": "Свернуть",
        children: s.jsx("svg", {
          viewBox: "0 0 12 12",
          width: "12",
          height: "12",
          "aria-hidden": "true",
          children: s.jsx("path", {
            d: "M1 6.5h10",
            stroke: "currentColor",
            strokeWidth: "1.2",
          }),
        }),
      }),
      s.jsx("button", {
        type: "button",
        className: "win-btn",
        onClick: d,
        title: i ? "Вернуть размер окна" : "Развернуть",
        "aria-label": i ? "Вернуть размер окна" : "Развернуть",
        children: i
          ? s.jsx("svg", {
              viewBox: "0 0 12 12",
              width: "12",
              height: "12",
              "aria-hidden": "true",
              children: s.jsx("path", {
                d: "M3.5 3.5V1.5h7v7h-2M1.5 3.5h7v7h-7z",
                fill: "none",
                stroke: "currentColor",
                strokeWidth: "1.2",
              }),
            })
          : s.jsx("svg", {
              viewBox: "0 0 12 12",
              width: "12",
              height: "12",
              "aria-hidden": "true",
              children: s.jsx("rect", {
                x: "1.5",
                y: "1.5",
                width: "9",
                height: "9",
                rx: "1",
                fill: "none",
                stroke: "currentColor",
                strokeWidth: "1.2",
              }),
            }),
      }),
      s.jsx("button", {
        type: "button",
        className: "win-btn win-close",
        onClick: r,
        title: "Закрыть",
        "aria-label": "Закрыть",
        children: s.jsx("svg", {
          viewBox: "0 0 12 12",
          width: "12",
          height: "12",
          "aria-hidden": "true",
          children: s.jsx("path", {
            d: "M1.5 1.5l9 9M10.5 1.5l-9 9",
            stroke: "currentColor",
            strokeWidth: "1.2",
          }),
        }),
      }),
    ],
  });
}
function lv({ children: i, center: o2, window: d }) {
  return s.jsxs("header", {
    className: "l-bar",
    "data-tauri-drag-region": true,
    children: [
      s.jsxs("div", {
        className: "l-logo",
        "data-tauri-drag-region": true,
        children: [
          s.jsx("img", {
            src: "/ui/logo.png",
            alt: "",
            width: 28,
            height: 28,
            className: "px",
            "data-tauri-drag-region": true,
          }),
          s.jsx("b", { "data-tauri-drag-region": true, children: "ExampleLaucnher" }),
        ],
      }),
      s.jsx("div", {
        className: "l-bar-mid",
        "data-tauri-drag-region": true,
        children: o2,
      }),
      s.jsxs("div", { className: "l-bar-right", children: [i, d] }),
    ],
  });
}
function uv(i) {
  const o2 =
      i.progress === null
        ? null
        : Math.round(Math.max(0, Math.min(1, i.progress)) * 100),
    d = (r) => ({
      type: "button",
      "aria-current": i.page === r ? "page" : void 0,
    });
  return s.jsxs("nav", {
    className: "l-tabs",
    "aria-label": "Разделы лаунчера",
    children: [
      s.jsxs("button", {
        ...d("home"),
        onClick: i.onHome,
        "data-run": o2 !== null || void 0,
        style: { "--xp": `${o2 ?? 0}%` },
        children: [
          "Играть",
          o2 !== null &&
            i.page !== "home" &&
            s.jsxs("small", {
              "aria-label": `загрузка ${o2}%`,
              children: [o2, "%"],
            }),
        ],
      }),
      s.jsxs("button", {
        ...d("news"),
        onClick: i.onNews,
        "aria-label":
          i.unread > 0 ? `Новости, непрочитанных: ${i.unread}` : void 0,
        children: [
          "Новости",
          i.unread > 0 &&
            s.jsx("b", {
              "aria-hidden": "true",
              children: i.unread > 9 ? "9+" : i.unread,
            }),
        ],
      }),
      s.jsx("button", {
        ...d("settings"),
        onClick: i.onSettings,
        disabled: i.settingsDisabled,
        title: i.settingsDisabled
          ? "Настройки откроются, когда закончится запуск"
          : void 0,
        children: "Настройки",
      }),
    ],
  });
}
var $i = ["connect", "download", "ready"];
function cv(i) {
  return i === "unknown"
    ? -1
    : i === "manifest"
      ? $i.indexOf("connect")
      : i === "verify" || i === "unpack"
        ? $i.indexOf("download")
        : $i.indexOf(i);
}
var sv =
  /^(.+?): (\d+(?:\.\d+)?) MB \/ (\d+(?:\.\d+)?) MB(?: \((\d+(?:\.\d+)?) МБ\/с\))?(?: \(переподключение (\d+)\/(\d+)\.\.\.\))?$/;
var ov = /^Загрузка модов и ресурсов: (\d+)\/(\d+) \((.+)\)$/;
function fv(i, o2) {
  const d = (i || "").trim();
  let r = sv.exec(d);
  if (r) {
    const h = Number(r[2]),
      b = Number(r[3]),
      A = o2 === 50 && Math.abs(b - h) < 0.05,
      O = {
        stage: "download",
        kind: "archive",
        task: r[1],
        doneMb: h,
        totalMb: b,
        fraction: !A && b > 0 ? Math.min(1, h / b) : null,
      };
    return (
      r[4] !== void 0 && (O.speedMbps = Number(r[4])),
      r[5] !== void 0 &&
        r[6] !== void 0 &&
        (O.retry = { attempt: Number(r[5]), max: Number(r[6]) }),
      O
    );
  }
  if (((r = ov.exec(d)), r)) {
    const h = Number(r[1]),
      b = Number(r[2]);
    return {
      stage: "download",
      kind: "mods",
      task: r[3],
      filesDone: h,
      filesTotal: b,
      fraction: b > 0 ? Math.min(1, h / b) : null,
    };
  }
  return /^Подключение к серверу/.test(d) ||
    /^Проверка обновлений сборки/.test(d)
    ? { stage: "connect", fraction: null }
    : /^Загрузка конфигурации сборки/.test(d)
      ? { stage: "manifest", fraction: null }
      : /^Проверка файлов игры/.test(d)
        ? { stage: "verify", fraction: null }
        : ((r = /^Проверка целостности SHA-256 (.+?)\.\.\.$/.exec(d)),
          r
            ? { stage: "unpack", task: r[1], fraction: null }
            : ((r = /^Распаковка (?:архива|файлов из) (.+?)\.\.\.$/.exec(d)),
              r
                ? { stage: "unpack", task: r[1], fraction: null }
                : /^Готово к запуску/.test(d)
                  ? { stage: "ready", fraction: 1 }
                  : { stage: "unknown", fraction: null }));
}
function rv(i) {
  if (
    i.kind !== "archive" ||
    !i.speedMbps ||
    i.speedMbps <= 0 ||
    i.doneMb === void 0 ||
    i.totalMb === void 0 ||
    i.fraction === null
  )
    return null;
  const o2 = i.totalMb - i.doneMb;
  return o2 > 0 ? Math.ceil(o2 / i.speedMbps) : 0;
}
function dv(i) {
  if (i < 60) return `${Math.max(1, Math.round(i))} с`;
  const o2 = Math.floor(i / 60),
    d = Math.round(i % 60);
  return o2 < 60
    ? d
      ? `${o2} мин ${d} с`
      : `${o2} мин`
    : `${Math.floor(o2 / 60)} ч ${o2 % 60} мин`;
}
var Ih = {
  connect: "Проверяем связь до сервера",
  manifest: "Проверяем связь до сервера",
  verify: "Загрузка",
  download: "Загрузка",
  ready: "Запуск",
};
var mv = (i) => `${Math.floor(i / 60)}:${String(i % 60).padStart(2, "0")}`;
function hv(i, o2, d, r) {
  const h = E.useMemo(
      () =>
        o2
          ? {
              stage: Lh(o2.stage),
              fraction: Math.min(1, Math.max(0, o2.percent / 100)),
            }
          : fv(i?.status ?? "", i?.percent),
      [o2, i?.status, i?.percent],
    ),
    [b, A] = E.useState(-1),
    O = E.useRef([]),
    B = E.useRef(Date.now()),
    [U, Y2] = E.useState(0);
  (E.useEffect(() => {
    if (!d) return;
    ((B.current = Date.now()), (O.current = []), A(-1), Y2(0));
    const ue = window.setInterval(
      () => Y2(Math.floor((Date.now() - B.current) / 1e3)),
      1e3,
    );
    return () => window.clearInterval(ue);
  }, [d]),
    E.useEffect(() => {
      if (h.stage === "unknown") return;
      const ue = cv(h.stage);
      (A(($) => Math.max($, ue)),
        h.kind === "archive" &&
          h.task &&
          !O.current.includes(h.task) &&
          (O.current = [...O.current, h.task]));
    }, [h]));
  const z =
      h.kind === "archive" && h.task
        ? O.current.indexOf(h.task) + 1 || O.current.length + 1
        : 0,
    X = rv(h),
    se = r ? $i.length : b,
    k = r ? 1 : h.fraction;
  let W;
  const D = [];
  r
    ? (W = "Игра запущена")
    : o2
      ? ((W = o2.message || Ih[Lh(o2.stage)]), D.push(...Iy(o2)))
      : h.kind === "archive"
        ? ((W = `Рейс ${z} · ${h.task}`),
          h.doneMb !== void 0 &&
            h.totalMb !== void 0 &&
            D.push(`${h.doneMb.toFixed(1)} / ${h.totalMb.toFixed(1)} МБ`),
          h.speedMbps && D.push(`${h.speedMbps.toFixed(1)} МБ/с`),
          X !== null && X > 0 && D.push(`осталось ≈ ${dv(X)}`))
        : h.kind === "mods"
          ? ((W = `Файлы сборки · ${h.filesDone} из ${h.filesTotal}`),
            h.task && D.push(h.task))
          : h.stage === "ready"
            ? (W = "Готово к запуску")
            : (W = i?.status || "Готовим запуск");
  const Ae =
    k != null && !r
      ? `${(Math.floor(k * 1e3) / 10).toLocaleString("ru-RU")}%`
      : null;
  return {
    fraction: k ?? null,
    headline: W,
    facts: D,
    percentText: Ae,
    elapsed: U,
    stages: $i.map((ue, $) => ({
      id: ue,
      label: Ih[ue],
      state: $ < se || r ? "done" : $ === se ? "current" : "pending",
    })),
    retry: h.retry,
    cancellable: !!(o2 && d && !r && ky(o2.stage)),
  };
}
var qs = (i) => {
  const o2 = i.match(/^(.*?)\s+[—–-]\s+(.+)$/);
  return o2 ? o2[2] : i;
};
var M0 = (i) => (i ? i[0].toUpperCase() + i.slice(1).toLowerCase() : "");
var yv = (i) =>
  !i.needsPrivate && (i.status === "maintenance" || i.launchable === false);
function gv({ onClose: i }) {
  return (
    E.useEffect(() => {
      const o2 = (d) => {
        d.key === "Escape" && i();
      };
      return (
        addEventListener("keydown", o2),
        () => removeEventListener("keydown", o2)
      );
    }, [i]),
    s.jsx("div", {
      className: "s-overlay",
      onClick: i,
      children: s.jsxs("div", {
        className: "s-dialog h-free",
        role: "dialog",
        "aria-modal": "true",
        "aria-labelledby": "h-free-title",
        onClick: (o2) => o2.stopPropagation(),
        children: [
          s.jsx("button", {
            type: "button",
            className: "s-x",
            "aria-label": "Закрыть",
            onClick: i,
            children: s.jsx(Bt, { size: 20 }),
          }),
          s.jsx("h3", { id: "h-free-title", children: Ds }),
          s.jsx("ol", {
            children: xy.map((o2, d) =>
              s.jsx(
                "li",
                {
                  children: o2.map((r, h) =>
                    typeof r == "string"
                      ? s.jsx(E.Fragment, { children: r }, h)
                      : s.jsx(
                          "a",
                          {
                            className: "s-link",
                            href: r.url,
                            target: "_blank",
                            rel: "noreferrer",
                            children: r.label,
                          },
                          h,
                        ),
                  ),
                },
                d,
              ),
            ),
          }),
          s.jsx("p", { children: _y }),
        ],
      }),
    })
  );
}
function vv({ onStop: i }) {
  const [o2, d] = E.useState(0);
  E.useEffect(() => {
    if (!o2) return;
    const h = window.setTimeout(() => d(0), 4e3);
    return () => window.clearTimeout(h);
  }, [o2]);
  const r = () => {
    const h = Date.now();
    if (!o2) {
      d(h);
      return;
    }
    h - o2 < 600 || (d(0), i());
  };
  return s.jsxs("button", {
    type: "button",
    className: "f-btn bad big",
    onClick: r,
    title: "Принудительно закрыть Minecraft",
    "aria-live": "polite",
    children: [
      s.jsx(Wt, { size: 18, fill: "currentColor" }),
      o2 ? "Точно остановить?" : "Остановить игру",
    ],
  });
}
function bv(i) {
  const [o2, d] = E.useState(() => Date.now()),
    r = f0(i, o2),
    h = Dy(i, o2),
    b = r > 0 || h;
  return (
    E.useEffect(() => {
      if ((d(Date.now()), !b)) return;
      const A = window.setInterval(() => d(Date.now()), 1e3);
      return () => window.clearInterval(A);
    }, [b, i?.openAt, i?.skew, i?.canPlay]),
    { left: r, fresh: h }
  );
}
function pv({
  left: i,
  downloaded: o2,
  disabled: d,
  title: r,
  label: h,
  onDownload: b,
}) {
  return o2
    ? s.jsxs("div", {
        className: "f-btn ghost big h-play h-wait",
        role: "timer",
        "aria-label": "До начала игры",
        children: [
          s.jsx(Ht, { size: 22 }),
          s.jsx("span", { className: "f-num", children: Rh(i) }),
        ],
      })
    : s.jsxs("button", {
        type: "button",
        className: "f-btn big h-play h-wait",
        onClick: b,
        disabled: d,
        title: r,
        children: [
          s.jsx(Ot, { size: 22 }),
          s.jsxs("span", {
            children: [
              h,
              s.jsxs("small", {
                children: [
                  "играть через ",
                  s.jsx("span", { className: "f-num", children: Rh(i) }),
                ],
              }),
            ],
          }),
        ],
      });
}
function Sv({ index: i, off: o2 }) {
  const d = E.useMemo(() => w0(i, o2), [i, o2]);
  return s.jsx("svg", {
    className: "h-build-mark",
    viewBox: "0 0 16 16",
    "aria-hidden": "true",
    children: d.map((r, h) =>
      s.jsx(
        "rect",
        {
          x: r.x + 0.09,
          y: r.y + 0.09,
          width: ".82",
          height: ".82",
          fill: `rgb(${r.c.join(" ")})`,
        },
        h,
      ),
    ),
  });
}
function xv({
  modes: i,
  selectedModeId: o2,
  profileBusy: d,
  profilesLoading: r,
  buildLine: h,
  onSelectMode: b,
}) {
  return s.jsx("div", {
    className: "h-builds s-enter-3",
    role: "group",
    "aria-label": "Сборка",
    children: i.map((A, O) => {
      const B = yv(A),
        U = A.id === o2,
        Y2 = A.needsPrivate
          ? "Нужен доступ"
          : B
            ? A.status === "maintenance" &&
              (!A.reason || /обслуж/i.test(A.reason))
              ? "Техработы"
              : "Закрыта"
            : U && h
              ? h
              : Gs(A)
                ? "Бесплатно"
                : A.version
                  ? `Minecraft ${A.version}`
                  : M0(A.loader);
      return s.jsxs(
        "button",
        {
          type: "button",
          className: "h-build",
          "aria-pressed": U,
          "data-off": B || void 0,
          disabled: d || r,
          title: A.reason || A.name,
          onClick: () => {
            U || b(A.id);
          },
          children: [
            s.jsx(Sv, { index: O, off: B }),
            s.jsxs("span", {
              children: [
                s.jsx("b", { children: qs(A.name) }),
                s.jsx("small", { children: Y2 }),
              ],
            }),
          ],
        },
        A.id,
      );
    }),
  });
}
function _v({ launch: i, onCancel: o2 }) {
  const d = i.fraction === null ? null : Math.round(i.fraction * 100);
  return s.jsxs("div", {
    className: "h-run s-enter",
    "aria-label": "Запуск выбранной сборки",
    children: [
      s.jsxs("p", {
        className: "h-run-head",
        children: [
          s.jsx("span", {
            role: "status",
            "aria-live": "polite",
            "aria-atomic": "true",
            children: i.headline,
          }),
          s.jsx("time", { "aria-label": "Прошло", children: mv(i.elapsed) }),
        ],
      }),
      s.jsxs("div", {
        className: "h-run-row",
        children: [
          s.jsx("b", {
            className: "h-run-num f-num",
            children: i.percentText ?? "…",
          }),
          s.jsx("div", {
            className: "h-bar",
            role: "progressbar",
            "aria-label": i.headline,
            "aria-valuemin": 0,
            "aria-valuemax": 100,
            "aria-valuenow": d ?? void 0,
            children: s.jsx("i", {
              style: { width: `${d ?? 0}%` },
              "data-unknown": d === null || void 0,
            }),
          }),
        ],
      }),
      i.facts.length > 0 &&
        s.jsx("p", { className: "h-run-facts", children: i.facts.join(" · ") }),
      i.retry &&
        s.jsxs("p", {
          className: "s-note",
          "data-tone": "bad",
          role: "alert",
          children: [
            "Связь потерялась. Докачиваем: попытка ",
            i.retry.attempt,
            " из ",
            i.retry.max,
            ".",
          ],
        }),
      s.jsxs("div", {
        className: "h-run-foot",
        children: [
          s.jsx("ol", {
            className: "h-steps",
            "aria-label": "Этапы запуска",
            children: i.stages.map((r) =>
              s.jsx(
                "li",
                {
                  "data-state": r.state,
                  "aria-current": r.state === "current" ? "step" : void 0,
                  children: r.label,
                },
                r.id,
              ),
            ),
          }),
          i.cancellable &&
            s.jsx("button", {
              type: "button",
              className: "s-plain",
              onClick: o2,
              children: "Отменить загрузку",
            }),
        ],
      }),
    ],
  });
}
function wv(i) {
  const {
      mode: o2,
      launchDisabled: d,
      launchLabel: r,
      launchTitle: h,
      isLaunching: b,
      isGameRunning: A,
      statusMessage: O,
      news: B,
      newsLoading: U,
      launch: Y2,
    } = i,
    z = i.modes.length > 1,
    X = B[0],
    se = /^(❌|⚠️)/u.test(O),
    k = O.replace(/^(❌|⚠️|🚀)\s*/u, ""),
    W = b || A,
    { left: D, fresh: Ae } = bv(i.opening ?? null),
    ue = D > 0 && !W && !o2.needsPrivate && o2.launchable !== false,
    $ = ue && i.opening ? Cy(i.opening, Date.now()) : "",
    I2 = W ? "" : wy(o2, ue || Ae ? "free" : (i.serverMode ?? null)),
    ie = Gs(o2),
    P =
      ue && i.downloaded
        ? "Всё скачано. Когда отсчёт кончится, здесь будет «Играть»."
        : o2.needsPrivate
          ? I2
          : o2.reason || (d && !W ? h : i.buildLine),
    fe = i.serverMode ? h0[i.serverMode] : "",
    he = !W && !ue && !o2.needsPrivate ? (i.memory ?? null) : null,
    [Fe, vt2] = E.useState(false);
  return s.jsxs("main", {
    className: "h-home",
    children: [
      s.jsxs("section", {
        className: "h-center",
        "aria-labelledby": "home-title",
        children: [
          s.jsx("div", {
            className: "h-stage",
            ref: i.figure,
            "aria-hidden": "true",
          }),
          i.profilesLoading && !i.modes.length
            ? s.jsxs(s.Fragment, {
                children: [
                  s.jsx("span", { className: "s-skel h-skel-title" }),
                  s.jsx("span", { className: "s-skel h-skel-meta" }),
                ],
              })
            : s.jsxs(s.Fragment, {
                children: [
                  s.jsx("h1", {
                    id: "home-title",
                    className: "s-enter",
                    title: o2.name,
                    children: qs(o2.name),
                  }),
                  s.jsxs("p", {
                    className: "h-meta s-enter-2",
                    children: [
                      o2.version &&
                        s.jsxs("span", {
                          children: ["Minecraft ", o2.version],
                        }),
                      o2.loader && s.jsx("span", { children: M0(o2.loader) }),
                      ie &&
                        s.jsx("span", {
                          className: "h-free-tag",
                          children: "Бесплатно",
                        }),
                    ],
                  }),
                ],
              }),
          b
            ? s.jsx(_v, { launch: Y2, onCancel: i.onCancelDelivery })
            : s.jsx("div", {
                className: "h-act s-enter-3",
                children: A
                  ? s.jsxs(s.Fragment, {
                      children: [
                        s.jsx(vv, { onStop: i.onStop }),
                        s.jsxs("p", {
                          className: "h-live",
                          children: [
                            s.jsx("i", {
                              className: "s-dot",
                              "data-tone": "ok",
                            }),
                            "Игра запущена",
                          ],
                        }),
                      ],
                    })
                  : s.jsxs(s.Fragment, {
                      children: [
                        ue &&
                          s.jsxs("p", {
                            className: "h-server",
                            "data-mode": "free",
                            children: [
                              s.jsx("i", { "aria-hidden": "true" }),
                              `Бесплатный доступ с ${$}`,
                            ],
                          }),
                        !ue &&
                          !Ae &&
                          fe &&
                          s.jsxs("p", {
                            className: "h-server",
                            "data-mode": i.serverMode,
                            role: "status",
                            "aria-live": "polite",
                            title: "Режим игрового сервера",
                            children: [
                              s.jsx("i", { "aria-hidden": "true" }),
                              fe,
                            ],
                          }),
                        o2.needsPrivate
                          ? s.jsxs("a", {
                              className: "f-btn big h-play",
                              href: ag,
                              target: "_blank",
                              rel: "noreferrer",
                              title:
                                "Открыть магазин на сайте: приватный доступ",
                              children: [
                                s.jsx(It, { size: 20 }),
                                "Купить доступ",
                              ],
                            })
                          : ue
                            ? s.jsx(pv, {
                                left: D,
                                downloaded: i.downloaded === true,
                                disabled: d,
                                title: d ? h : "Скачать сборку заранее",
                                label: r.endsWith("…") ? r : "Скачать сейчас",
                                onDownload: i.onLaunch,
                              })
                            : s.jsxs("button", {
                                type: "button",
                                className: "f-btn big h-play",
                                onClick: i.onLaunch,
                                disabled: d,
                                "aria-busy": r === "Проверяем вход…" || void 0,
                                title: h,
                                children: [
                                  s.jsx(Ut, { size: 22, fill: "currentColor" }),
                                  r,
                                ],
                              }),
                        ie && I2 === Ds
                          ? s.jsx("button", {
                              type: "button",
                              className: "s-link h-free-open",
                              onClick: () => vt2(true),
                              children: Ds,
                            })
                          : ie &&
                            I2 &&
                            s.jsx("p", { className: "h-note", children: I2 }),
                        he &&
                          s.jsxs("p", {
                            className: "h-memory",
                            "data-tone": he.suffix ? "warn" : void 0,
                            title: he.title,
                            children: [
                              he.text,
                              he.suffix &&
                                s.jsxs("span", {
                                  children: [" · ", he.suffix],
                                }),
                            ],
                          }),
                        i.choiceNote &&
                          s.jsx("p", {
                            className: "h-note",
                            children: i.choiceNote,
                          }),
                        i.profileError
                          ? s.jsxs("p", {
                              className: "h-note h-error",
                              role: "alert",
                              children: [
                                i.profileError,
                                " ",
                                s.jsxs("button", {
                                  type: "button",
                                  className: "s-link",
                                  disabled: i.profileBusy,
                                  onClick: i.onReloadProfiles,
                                  children: [
                                    s.jsx(Dt, { size: 14 }),
                                    "Загрузить ещё раз",
                                  ],
                                }),
                              ],
                            })
                          : P &&
                            s.jsx("p", { className: "h-note", children: P }),
                      ],
                    }),
              }),
          k &&
            !b &&
            s.jsx("p", {
              className: "s-note h-message",
              "data-tone": se ? "bad" : void 0,
              role: se ? "alert" : "status",
              children: k,
            }),
          !i.profilesLoading &&
            !i.profileError &&
            !i.modes.length &&
            s.jsx("p", {
              className: "s-empty",
              children: "Доступных сборок пока нет.",
            }),
        ],
      }),
      Fe && s.jsx(gv, { onClose: () => vt2(false) }),
      z && s.jsx(xv, { ...i }),
      !b &&
        (U && !X
          ? s.jsx("span", {
              className: "s-skel h-news h-news-skel",
              role: "status",
              "aria-label": "Загружаем новости",
            })
          : X &&
            s.jsxs("button", {
              type: "button",
              className: "h-news s-enter-4",
              onClick: () => i.onReadNews(X.id),
              "aria-label": `${X.title}${i.newsUnread ? ", не прочитано" : ""}. Открыть новость`,
              children: [
                s.jsxs("small", {
                  children: [
                    i.newsUnread &&
                      s.jsx("i", {
                        className: "launcher-news-dot",
                        "aria-hidden": "true",
                      }),
                    [X.category, or(X.date)].filter(Boolean).join(" · "),
                  ],
                }),
                s.jsx("span", { children: X.title }),
                s.jsx($t, { size: 18 }),
              ],
            })),
    ],
  });
}
var hr = oa
  .map((i, o2) => o2)
  .sort((i, o2) => oa[o2].y - oa[i].y || oa[i].x - oa[o2].x);
var Ph = [];
var jv = [
  { id: "game", name: "Игра" },
  { id: "presets", name: "Пресеты" },
  { id: "delivery", name: "Файлы" },
];
var Ms = [
  { code: "ru_ru", name: "Русский", flag: "🇷🇺", subtext: "ru_ru" },
  { code: "en_us", name: "English", flag: "🇬🇧", subtext: "en_us" },
  { code: "uk_ua", name: "Українська", flag: "🇺🇦", subtext: "uk_ua" },
  { code: "pl_pl", name: "Polski", flag: "🇵🇱", subtext: "pl_pl" },
  { code: "de_de", name: "Deutsch", flag: "🇩🇪", subtext: "de_de" },
];
var zv = 1800 * 1e3;
var Rv = 120 * 1e3;
var Ov = 10 * 6e4;
var Dv = 5 * 6e4;
function t0(i) {
  if (!Array.isArray(i)) throw new Error("Invalid news response");
  const o2 = /* @__PURE__ */ new Set(),
    d = [];
  for (const r of i) {
    if (!r || typeof r != "object") continue;
    const h = r;
    if (!Number.isSafeInteger(h.id) || h.id <= 0 || typeof h.title != "string")
      continue;
    const b = p0(h.title).trim();
    !b ||
      o2.has(h.id) ||
      (o2.add(h.id),
      d.push({
        id: h.id,
        title: b,
        category:
          typeof h.category == "string"
            ? h.category
            : typeof h.badge_text == "string"
              ? h.badge_text
              : "",
        categoryColor:
          typeof h.categoryColor == "string" &&
          /^#[0-9a-fA-F]{6}$/.test(h.categoryColor)
            ? h.categoryColor
            : "var(--sec)",
        date:
          typeof h.date == "string"
            ? h.date
            : typeof h.created_at == "string"
              ? h.created_at
              : "",
        content:
          typeof h.content == "string" && h.content
            ? h.content
            : typeof h.summary == "string"
              ? h.summary
              : "",
      }));
  }
  if (i.length && !d.length)
    throw new Error("News response contains no valid publications");
  return d;
}
var l0 = [
  "blue_1",
  "blue_2",
  "blue_3",
  "default_blue",
  "red_1",
  "red_2",
  "red_3",
  "red_4",
  "default_red",
];
function Uv(i, o2) {
  const d = [];
  if (i) {
    d.push(i);
    const A = i.split("/").pop();
    A && d.push(`/skins/${A}`);
  }
  const r = (o2 || "default").toLowerCase(),
    h = Array.from(r).reduce((A, O) => A + O.charCodeAt(0), 0),
    b = l0[h % l0.length];
  return (
    d.push(`/skins/${b}.png`),
    d.push(`https://server.invalid/skins/${b}.png`),
    d.push(`https://server.invalid/skins/${encodeURIComponent(r)}.png`),
    Array.from(new Set(d))
  );
}
function Lv({ skinUrl: i, username: o2, size: d = 32 }) {
  const r = E.useRef(null);
  E.useEffect(() => {
    const b = r.current;
    if (!b) return;
    const A = b.getContext("2d");
    if (!A) return;
    let O = true;
    const B = Uv(i, o2);
    let U = 0;
    const Y2 = (X) => {
        !O ||
          !b ||
          !A ||
          (A.clearRect(0, 0, b.width, b.height),
          (A.imageSmoothingEnabled = false),
          A.drawImage(X, 8, 8, 8, 8, 0, 0, b.width, b.height),
          A.drawImage(X, 40, 8, 8, 8, 0, 0, b.width, b.height));
      },
      z = () => {
        if (!O || !b || !A) return;
        if (U >= B.length) {
          h(A, b, o2, d);
          return;
        }
        const X = B[U];
        U++;
        const se = new Image();
        ((se.onload = () => {
          O && Y2(se);
        }),
          (se.onerror = () => {
            z();
          }),
          (se.src = X),
          se.complete && se.naturalWidth > 0 && Y2(se));
      };
    return (
      z(),
      () => {
        O = false;
      }
    );
  }, [i, o2, d]);
  const h = (b, A, O, B) => {
    b.clearRect(0, 0, A.width, A.height);
    const U = b.createLinearGradient(0, 0, A.width, A.height),
      Y2 = getComputedStyle(document.documentElement);
    (U.addColorStop(0, Y2.getPropertyValue("--acc-hover").trim()),
      U.addColorStop(1, Y2.getPropertyValue("--acc").trim()),
      (b.fillStyle = U),
      b.fillRect(0, 0, A.width, A.height),
      (b.fillStyle = "#ffffff"),
      (b.font = `600 ${Math.round(B * 0.46)}px 'Onest Variable', sans-serif`),
      (b.textAlign = "center"),
      (b.textBaseline = "middle"),
      b.fillText((O || "?").charAt(0), A.width / 2, A.height / 2));
  };
  return s.jsx("canvas", {
    ref: r,
    width: d,
    height: d,
    style: { borderRadius: "0", imageRendering: "pixelated", display: "block" },
  });
}
export {
  Lv as Avatar,
  tv as Controls,
  Zg as Field,
  lv as Header,
  wv as Home,
  S0 as Icon,
  qg as News,
  E as React,
  my as ReactDOM,
  uv as Tabs,
  Ph as empty,
  s as jsx,
  Ms as languages,
  oa as logo,
  t0 as normalizeNews,
  jv as sections,
  hv as useProgress,
};
