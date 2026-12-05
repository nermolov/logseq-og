(ns frontend.test.helper
  (:require [cljs.analyzer]
            [cljs.env]
            [clojure.string :as string]))

(defmacro with-config
  [config & body]
  `(let [repo# (frontend.state/get-current-repo)]
     (frontend.state/set-config! repo# ~config)
     ~@body
     (frontend.state/set-config! repo# nil)))

;; Copied from https://github.com/babashka/nbb/blob/e5d84b0fac59774f5d7a4a9e807240cce04bf252/test/nbb/test_macros.clj
(defmacro deftest-async
  "A wrapper around deftest that handles async and done in all cases.
  Importantly, it prevents unexpected failures in an async test from abruptly
  ending a test suite"
  [name opts & body]
  (let [[opts body]
        (if (map? opts)
          [opts body]
          [nil (cons opts body)])]
    `(cljs.test/deftest ~name
       ~@(when-let [pre (:before opts)]
           [pre])
       (cljs.test/async
        ~'done
        (-> (do ~@body)
            (.catch (fn [err#]
                      (cljs.test/is (= 1 0) (str err# (.-stack err#)))))
            (.finally
             (fn []
               ~@(when-let [post (:after opts)]
                   [post])
               (~'done))))))))

;; Copied from https://clojurians.slack.com/archives/C03S1L9DN/p1631221014001900?thread_ts=1631219838.001500&cid=C03S1L9DN
(defmacro with-reset
  "Like cljs.core/with-redefs, but bindings persist until the `reset` fn is
 called, allowing bindings to be used in async contexts."
  [reset bindings & body]
  ;; code adapted from https://cljs.github.io/api/cljs.core/with-redefs
  (let [names (take-nth 2 bindings)
        vals (take-nth 2 (drop 1 bindings))
        orig-val-syms (map (comp gensym #(str % "-orig-val__") name) names)
        temp-val-syms (map (comp gensym #(str % "-temp-val__") name) names)
        binds (map vector names temp-val-syms)
        redefs (reverse (map vector names orig-val-syms))
        bind-value (fn [[k v]] (list 'set! k v))]
    `(let [~@(interleave orig-val-syms names)
           ~@(interleave temp-val-syms vals)
           ~reset #(do ~@(map bind-value redefs))]
       ~@(map bind-value binds)
       ~@body)))

;; describe / context / it
;; =======================
;; RSpec-style test structure. See "Writing tests" in docs/dev-practices.md.
;;
;;   (describe "project-page?"
;;     (context "when type:: contains project"
;;       (it {:pdr "0001:32"} "accepts plain, [[project]] and #project forms"
;;         (is ...))))
;;
;; Each `it` becomes its own deftest, so ^:focus-style selection works per case.
;; The deftest name is built from the describe/context/it labels, and its body
;; is wrapped in `testing` with the full sentence so failures read naturally.
;; The attribute map is copied onto the deftest var's metadata.

(def ^:private group-macros #{"describe" "context"})

(defn- group-form?
  [form]
  (and (seq? form)
       (symbol? (first form))
       (contains? (conj group-macros "it") (name (first form)))))

(defn- inject-path
  "Pass the enclosing labels down to nested describe/context/it forms.
  Other forms (helper defns, defs) are left untouched."
  [path form]
  (if (group-form? form)
    (with-meta (list* (first form) ::path path (rest form)) (meta form))
    form))

(defn- split-path
  [args]
  (if (= ::path (first args))
    [(second args) (drop 2 args)]
    [[] args]))

(defn- expand-group
  [macro-name args]
  (let [[path [label & body]] (split-path args)]
    (when-not (string? label)
      (throw (ex-info (str macro-name " needs a string label, got: " (pr-str label)) {})))
    (let [path' (conj path label)]
      `(do ~@(map #(inject-path path' %) body)))))

(defmacro describe
  "Groups tests under a unit or feature name. Can contain describe, context and it."
  [& args]
  (expand-group "describe" args))

(defmacro context
  "Groups tests under a situation, e.g. \"when the page is unmarked\"."
  [& args]
  (expand-group "context" args))

(def ^:private pdr-ref-re #"^\d{4}:\d+$")

(defn- valid-pdr-ref?
  [r]
  (or (and (string? r) (re-matches pdr-ref-re r))
      (and (map? r)
           (string? (:ref r)) (re-matches pdr-ref-re (:ref r))
           (or (nil? (:quote r)) (string? (:quote r)))
           (empty? (dissoc r :ref :quote)))))

(defn- valid-pdr?
  [pdr]
  (or (#{:upstream :none} pdr)
      (valid-pdr-ref? pdr)
      (and (vector? pdr) (seq pdr) (every? valid-pdr-ref? pdr))))

(def ^:private pdr-help
  (str ":pdr must be \"NNNN:LINE\" (a PDR number and line), "
       "{:ref \"NNNN:LINE\" :quote \"text on that line\"}, a vector of those, "
       ":upstream (UX behavior inherited from Logseq) or :none (plumbing)."))

(defn- slug
  [s]
  (-> (string/lower-case s)
      (string/replace #"[^a-z0-9?!]+" "-")
      (string/replace #"^-+|-+$" "")))

(defn- test-sym
  [labels]
  (symbol (string/join "--" (map slug labels))))

(defn- defined-elsewhere?
  "True if a var with this name is already defined in the current namespace by
  a different form, i.e. two `it`s in one namespace share the same labels."
  [env sym]
  (let [ns-name (-> env :ns :name)
        existing (get-in @cljs.env/*compiler* [:cljs.analyzer/namespaces ns-name :defs sym])]
    (and existing
         (not= [(:line existing) (:column existing)] [(:line env) (:column env)]))))

(defmacro it
  "One test case, stated as a sentence. Takes an attribute map, a string label
  and a body:

    (it {:pdr \"0001:55\"} \"stays on after navigating back\" ...)

  :pdr is required; see `pdr-help`. Other keys become deftest var metadata, e.g.
  {:pdr :none :focus true}. Use {:async true} for a body that returns a promise;
  it is run like `deftest-async`."
  [& args]
  (let [[path args] (split-path args)
        [attrs label & body] args
        where (str "it " (if (string? label) (pr-str label) (pr-str attrs))
                   " (" (or (:file (meta &form)) cljs.analyzer/*cljs-file*)
                   ":" (:line (meta &form)) ")")]
    (when-not (map? attrs)
      (throw (ex-info (str where ": needs an attribute map with :pdr before the label. " pdr-help) {})))
    (when-not (string? label)
      (throw (ex-info (str where ": needs a string label after the attribute map") {})))
    (when-not (contains? attrs :pdr)
      (throw (ex-info (str where ": missing :pdr. " pdr-help) {})))
    (when-not (valid-pdr? (:pdr attrs))
      (throw (ex-info (str where ": invalid :pdr " (pr-str (:pdr attrs)) ". " pdr-help) {})))
    (let [labels (conj path label)
          sym (test-sym labels)
          sentence (string/join " " labels)]
      (when (defined-elsewhere? &env sym)
        (throw (ex-info (str where ": another test in this namespace has the same labels: " sentence) {})))
      (if (:async attrs)
        `(deftest-async ~(with-meta sym (dissoc attrs :async))
           (cljs.test/testing ~sentence ~@body))
        `(cljs.test/deftest ~(with-meta sym attrs)
           (cljs.test/testing ~sentence ~@body))))))
