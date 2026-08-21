(ns server-test
  (:require [clojure.test :refer [deftest is testing]]
            [db :as db]
            [server :as s]))

(defmacro with-test-db
  "Macro helper to spin up a clean in-memory Datomic DB before each test 
   and wipe it afterwards."
  [conn-binding & body]
  `(do
     (db/delete-db!)
     (let [~conn-binding (db/init-db!)]
       (try
         ~@body
         (finally
           (db/delete-db!))))))

(deftest test-get-all
  (with-test-db conn
    (testing "Can read empty database"
      (is (empty? (s/get conn))))
    (testing "Adding a server increases count"
      (s/add conn "alpha")
      (is (= 1 (count (s/get conn)))))))

(deftest test-add-and-get
  (with-test-db conn
    (s/add conn "web")
    (s/add conn "db")
    (s/add conn "web")

    (testing "Find by numeric ID returns single map"
      (let [res (s/get conn 101)]
        (is (map? res))
        (is (= 101 (:server/id res)))))

    (testing "Find by string Name returns vector of matches"
      (let [res (s/get conn "web")]
        (is (= 2 (count res)))))

    (testing "Find non-existent item returns empty vector"
      (is (empty? (s/get conn "missing"))))))

(deftest test-delete
  (with-test-db conn
    (s/add conn "alpha")
    (s/add conn "bravo")

    (testing "Remove by numeric ID"
      (is (= 200 (:status (s/delete conn 101))))
      (is (= 1 (count (s/get conn)))))

    (testing "Remove by string Name"
      (is (= 200 (:status (s/delete conn "bravo"))))
      (is (empty? (s/get conn))))

    (testing "Throws 404 Exception when missing"
      (let [ex (is (thrown? clojure.lang.ExceptionInfo (s/delete conn 999)))]
        (is (= 404 (:status (ex-data ex))))))))