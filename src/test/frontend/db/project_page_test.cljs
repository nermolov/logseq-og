(ns frontend.db.project-page-test
  "How `type::` values that mark project pages (PDR 0001) are stored in the DB
  today. Also the reference example of describe/context/it with :pdr."
  (:require [cljs.test :refer [is use-fixtures]]
            [datascript.core :as d]
            [frontend.db.conn :as conn]
            [frontend.test.helper :as test-helper :include-macros true
             :refer [describe context it load-test-files]]))

(use-fixtures :each test-helper/start-and-destroy-db)

(defn- db [] (conn/get-db test-helper/test-db))

(defn- page-properties [page-name]
  (:block/properties (d/entity (db) [:block/name page-name])))

(defn- blocks-referencing [page-name]
  (when-let [page-id (:db/id (d/entity (db) [:block/name page-name]))]
    (d/q '[:find [?b ...] :in $ ?page :where [?b :block/refs ?page]]
         (db) page-id)))

;; These pin current upstream behavior that PDR 0001 builds on. Note that a
;; plain `type:: project` does not link to the `project` page, although PDR 0001
;; (line 44) assumes property values link by default.
(describe "a page's type:: property"
  (context "with a [[project]] or #project value"
    (it {:pdr :upstream} "links the page to a page called project"
      (load-test-files [{:file/path "pages/alpha.md" :file/content "type:: [[project]]\n\n- TODO first"}
                        {:file/path "pages/beta.md" :file/content "type:: #project\n\n- notes"}])
      (is (= 2 (count (blocks-referencing "project"))))))

  (context "with a plain project value"
    (it {:pdr :upstream} "does not link to a page called project"
      (load-test-files [{:file/path "pages/alpha.md" :file/content "type:: project\n\n- TODO first"}])
      (is (empty? (blocks-referencing "project"))))

    (it {:pdr :none} "keeps a comma-separated value as one string"
      (load-test-files [{:file/path "pages/beta.md" :file/content "type:: book, project\n\n- notes"}])
      (is (= "book, project" (:type (page-properties "beta")))))))

(describe "a block with a task marker"
  (it {:pdr :upstream} "stores the marker on the block"
    (load-test-files [{:file/path "pages/alpha.md" :file/content "- LATER call Sam"}])
    (is (= ["LATER"] (d/q '[:find [?m ...] :where [?b :block/marker ?m]] (db))))))
