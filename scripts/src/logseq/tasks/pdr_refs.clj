(ns logseq.tasks.pdr-refs
  "Lint for the PDR references that tests carry. See \"Writing tests\" in
  docs/dev-practices.md.

  Reads `(it {:pdr ...} ...)` forms in src/test and `pdr(...)` calls in
  e2e-tests, and checks each reference against docs/pdrs:
  - errors: unknown PDR, line out of range, blank or heading line, quote not on
    the line, Superseded PDR
  - warnings: Proposed (or other non-Accepted) PDR, an e2e `it(` with no `pdr(`
  - report only: Decision-section bullets of Accepted PDRs that no test cites
    (a reference to any line of a bullet covers it)"
  (:require [babashka.fs :as fs]
            [clojure.string :as string]
            [edamame.core :as e]))

(def ^:private pdr-dir "docs/pdrs")
(def ^:private pdr-line-re #"^(\d{4}):(\d+)$")

;; PDR files
;; =========

(defn- status
  [lines]
  (some #(second (re-find #"^- \*\*Status:\*\*\s*(\w+)" %)) lines))

(defn- decision-bullets
  "Top-level bullets in the Decision section, as {:start n :end m} (1-based,
  inclusive). A bullet runs until the next bullet, blank line or heading."
  [lines]
  (let [indexed (map-indexed (fn [i l] [(inc i) l]) lines)
        section (->> indexed
                     (drop-while (fn [[_ l]] (not= "## Decision" (string/trim l))))
                     rest
                     (take-while (fn [[_ l]] (not (re-find #"^## " l)))))]
    (->> section
         (partition-by (fn [[_ l]] (or (string/blank? l) (re-find #"^#" l))))
         (mapcat (fn [group]
                   (let [[_ first-line] (first group)]
                     (when-not (or (string/blank? first-line) (re-find #"^#" first-line))
                       ;; split a run of lines into bullets
                       (->> group
                            (reduce (fn [acc [n l]]
                                      (if (re-find #"^- " l)
                                        (conj acc {:start n :end n})
                                        (if (seq acc)
                                          (update-in acc [(dec (count acc)) :end] (constantly n))
                                          acc)))
                                    [])))))))))

(defn- load-pdrs
  []
  (into {}
        (for [f (fs/glob pdr-dir "[0-9][0-9][0-9][0-9]-*.md")
              :let [file (str f)
                    lines (string/split-lines (slurp file))]]
          [(subs (fs/file-name f) 0 4)
           {:file file :lines lines :status (status lines)
            :bullets (decision-bullets lines)}])))

;; Test references
;; ===============

(defn- parse-ref
  "Returns {:pdr \"0001\" :line 55 :quote q} or nil if malformed"
  [ref quote]
  (when-let [[_ pdr line] (and (string? ref) (re-matches pdr-line-re ref))]
    {:pdr pdr :line (parse-long line) :quote quote}))

(defn- cljs-pdr->refs
  [pdr]
  (cond
    (#{:upstream :none} pdr) [{:opt-out pdr}]
    (string? pdr) [(parse-ref pdr nil)]
    (map? pdr) [(parse-ref (:ref pdr) (:quote pdr))]
    (vector? pdr) (map #(first (when-not (keyword? %) (cljs-pdr->refs %))) pdr)
    :else [nil]))

(defn- it-form?
  [form]
  (and (seq? form) (symbol? (first form)) (= "it" (name (first form)))))

(defn- group-form?
  [form]
  (and (seq? form) (symbol? (first form))
       (#{"describe" "context"} (name (first form)))
       (string? (second form))))

(defn- cljs-tests
  "All `it` forms in a file, with their describe/context labels"
  [file]
  (let [forms (e/parse-string-all (slurp file)
                                  {:all true
                                   :auto-resolve (constantly 'user)
                                   :readers (fn [_] identity)
                                   :row-key :line :col-key :column})
        walk (fn walk [path form]
               (cond
                 (it-form? form)
                 (let [[_ attrs label] form]
                   (when (map? attrs)
                     [{:file file :line (:line (meta form))
                       :title (string/join " " (conj path (str label)))
                       :pdr (:pdr attrs)
                       :refs (when (contains? attrs :pdr) (cljs-pdr->refs (:pdr attrs)))}]))
                 (group-form? form)
                 (mapcat #(walk (conj path (second form)) %) (drop 2 form))
                 (seq? form) (mapcat #(walk path %) form)
                 :else nil))]
    (mapcat #(walk [] %) forms)))

(defn- balanced-call
  "The text of a call starting at `start` (just after its opening paren), up to
  the matching close paren. Ignores parens inside quotes."
  [s start]
  (loop [i start depth 1 quote-char nil]
    (when (< i (count s))
      (let [c (.charAt s i)]
        (cond
          quote-char (recur (inc i) depth (cond (= c \\) quote-char
                                                (= c quote-char) nil
                                                :else quote-char))
          (#{\' \" \`} c) (recur (inc i) depth c)
          (= c \() (recur (inc i) (inc depth) nil)
          (= c \)) (if (= 1 depth) (subs s start i) (recur (inc i) (dec depth) nil))
          :else (recur (inc i) depth nil))))))

(defn- re-seq-pos
  [re s]
  (let [m (re-matcher re s)]
    (loop [acc []]
      (if (.find m) (recur (conj acc (.start m))) acc))))

(defn- line-at [s idx] (inc (count (re-seq #"\n" (subs s 0 idx)))))

(defn- ts-pdr-args->refs
  [args]
  (let [opt-out (re-matches #"\s*['\"](upstream|none)['\"]\s*" args)
        objects (re-seq #"\{\s*ref:\s*['\"]([^'\"]*)['\"]\s*(?:,\s*quote:\s*(['\"])((?:\\.|(?!\2).)*)\2\s*)?,?\s*\}" args)
        without-objects (string/replace args #"\{[^}]*\}" "")
        strings (map second (re-seq #"['\"]([^'\"]*)['\"]" without-objects))]
    (cond
      opt-out [{:opt-out (keyword (second opt-out))}]
      :else (let [refs (concat (map (fn [[_ ref _ quote]] (parse-ref ref quote)) objects)
                               (map #(parse-ref % nil) strings))]
              (if (seq refs) refs [nil])))))

(defn- blank-comments
  "Replace // line comments and /* */ block comments with spaces, keeping
  newlines so line numbers stay correct. Only // at the start of a line (after
  whitespace) counts, so URLs in strings are left alone."
  [s]
  (let [blank #(string/replace % #"[^\n]" " ")]
    (-> s
        (string/replace #"(?s)/\*.*?\*/" blank)
        (string/replace #"(?m)^(\s*)//.*$" (fn [[m _]] (blank m))))))

(defn- ts-tests
  "pdr(...) calls in an e2e spec, plus any `it(` call that has no pdr(...)"
  [file]
  (let [s (blank-comments (slurp file))]
    (when (re-find #"from\s+['\"]\./rspec['\"]" s)
      (let [it-calls (re-seq-pos #"\bit(?:\.only|\.skip)?\(" s)]
        (for [start it-calls
              :let [call (balanced-call s (+ start (count (re-find #"^[\w.]+\(" (subs s start)))))
                    title (second (re-find #"^\s*['\"`]((?:\\.|[^'\"`])*)['\"`]" (or call "")))
                    pdr-idx (some-> call (string/index-of "pdr("))
                    ;; only the second argument counts: pdr( must come before the body
                    body-idx (some-> call (string/index-of "=>"))
                    pdr-args (when (and pdr-idx (or (nil? body-idx) (< pdr-idx body-idx)))
                               (balanced-call call (+ pdr-idx 4)))]]
          {:file file :line (line-at s start) :title title
           :pdr pdr-args
           :refs (when pdr-args (ts-pdr-args->refs pdr-args))})))))

;; Checks
;; ======

(defn- check-ref
  "Returns [level message] pairs for one reference"
  [pdrs {:keys [pdr line quote] :as ref}]
  (if-not ref
    [[:error "malformed PDR reference"]]
    (if-let [{:keys [file lines status]} (get pdrs pdr)]
      (let [text (get lines (dec line))]
        (cond-> []
          (nil? text)
          (conj [:error (str file " has no line " line " (it has " (count lines) ")")])

          (and text (string/blank? text))
          (conj [:error (str file ":" line " is blank")])

          (and text (re-find #"^#" text))
          (conj [:error (str file ":" line " is a heading: " (string/trim text))])

          (and text quote (not (string/includes? text quote)))
          (conj [:error (str file ":" line " does not contain " (pr-str quote)
                             (when-let [found (some (fn [[i l]] (when (string/includes? l quote) i))
                                                    (map-indexed (fn [i l] [(inc i) l]) lines))]
                               (str "; did you mean " pdr ":" found "?")))])

          (= "Superseded" status)
          (conj [:error (str file " is Superseded; cite the PDR that replaced it")])

          (and status (not (#{"Accepted" "Superseded"} status)))
          (conj [:warning (str file " is " status ", not Accepted")])))
      [[:error (str "no PDR " pdr " in " pdr-dir)]])))

(defn- check-test
  [pdrs {:keys [refs pdr] :as t}]
  (cond
    (nil? refs)
    (if (and (string/ends-with? (:file t) ".ts") (nil? pdr))
      [[:warning "it(...) has no pdr(...) argument (it will fail when run)"]]
      [[:error ":pdr is missing"]])
    :else (mapcat #(when-not (:opt-out %) (check-ref pdrs %)) refs)))

(defn- covered?
  [refs pdr {:keys [start end]}]
  (some #(and (= pdr (:pdr %)) (<= start (:line %) end)) refs))

(defn- print-coverage
  [pdrs all-refs]
  (println "\nPDR coverage (report only):")
  (doseq [[pdr {:keys [file lines status bullets]}] (sort pdrs)
          :when (= "Accepted" status)
          :let [uncovered (remove #(covered? all-refs pdr %) bullets)]]
    (println (format "  %s: %d of %d Decision bullets cited by a test"
                     file (- (count bullets) (count uncovered)) (count bullets)))
    (doseq [{:keys [start]} uncovered]
      (let [text (string/trim (subs (get lines (dec start)) 2))]
        (println (format "    ✗ %s:%d  %s" pdr start
                         (if (> (count text) 70) (str (subs text 0 67) "...") text)))))))

(defn lint
  "Check PDR references in tests. Exits 1 on errors."
  [& _args]
  (let [pdrs (load-pdrs)
        tests (concat (mapcat (comp cljs-tests str) (fs/glob "src/test" "**.cljs"))
                      (->> (fs/glob "e2e-tests" "**.ts")
                           (map str)
                           (remove #(string/ends-with? % "/rspec.ts"))
                           (mapcat ts-tests)))
        results (for [t tests, [level msg] (check-test pdrs t)]
                  (assoc t :level level :msg msg))
        all-refs (mapcat :refs tests)
        counts (frequencies (map #(or (:opt-out %) :pdr) (remove nil? all-refs)))]
    (doseq [{:keys [file line title level msg]} (sort-by (juxt :file :line) results)]
      (println (format "%s:%s: %s: %s (%s)" file line (name level) msg title)))
    (print-coverage pdrs all-refs)
    (println (format "\n%d tests checked: %d PDR references, %d :upstream, %d :none. %d errors, %d warnings."
                     (count tests) (:pdr counts 0) (:upstream counts 0) (:none counts 0)
                     (count (filter #(= :error (:level %)) results))
                     (count (filter #(= :warning (:level %)) results))))
    (when (some #(= :error (:level %)) results)
      (System/exit 1))))
