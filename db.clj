(ns db
  (:require [datomic.api :as d]))

(def db-uri "datomic:mem://server-db")

;; Define Datomic Schema
(def schema
  [{:db/ident       :server/id
    :db/valueType   :db.type/long
    :db/cardinality :db.cardinality/one
    :db/unique      :db.unique/identity
    :db/doc         "Unique numeric ID for the server"}

   {:db/ident       :server/name
    :db/valueType   :db.type/string
    :db/cardinality :db.cardinality/one
    :db/doc         "Name of the server"}])

(defn init-db!
  "Creates the in-memory database and loads the schema."
  []
  (d/create-database db-uri)
  (let [conn (d/connect db-uri)]
    @(d/transact conn schema)
    conn))

(defn delete-db!
  "Deletes the in-memory database (useful for resetting tests)."
  []
  (d/delete-database db-uri))